package com.campusquest.app.ui

import com.campusquest.app.data.seed.DefaultScenarioProvider
import com.campusquest.app.domain.engine.GameEngine
import com.campusquest.app.domain.model.ClueEntry
import com.campusquest.app.domain.model.GameSession
import com.campusquest.app.domain.model.TaskProgress
import com.campusquest.app.domain.model.TaskStatus
import com.campusquest.app.domain.repository.GameRepository
import com.campusquest.app.ui.viewmodel.BannerType
import com.campusquest.app.ui.viewmodel.CampusQuestViewModel
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.advanceUntilIdle
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.test.setMain
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test

private class FakeViewModelRepository : GameRepository {
    private val sessions = linkedMapOf<String, GameSession>()
    var readCount: Int = 0
        private set

    override suspend fun createSession(session: GameSession) {
        sessions[session.sessionId] = session
    }

    override suspend fun getSessionById(sessionId: String): GameSession? {
        readCount++
        return sessions[sessionId]
    }

    override suspend fun getActiveSession(scenarioId: String): GameSession? {
        readCount++
        return sessions.values.lastOrNull { it.scenarioId == scenarioId && !it.isCompleted }
    }

    override suspend fun getAllSessions(): List<GameSession> {
        readCount++
        return sessions.values.sortedByDescending { it.startedAtMillis }
    }

    override suspend fun saveTaskProgress(sessionId: String, progress: TaskProgress) {
        val current = sessions[sessionId] ?: return
        val updated = current.taskProgressMap.toMutableMap().apply { put(progress.taskId, progress) }
        sessions[sessionId] = current.copy(taskProgressMap = updated)
    }

    override suspend fun recordTaskCompletion(
        sessionId: String,
        completedProgress: TaskProgress,
        unlockedProgressList: List<TaskProgress>,
        clueEntry: ClueEntry,
        isScenarioCompleted: Boolean,
        completedAtMillis: Long
    ) {
        val current = sessions[sessionId] ?: error("Oturum bulunamadı")
        val updated = current.taskProgressMap.toMutableMap()
        updated[completedProgress.taskId] = completedProgress
        unlockedProgressList.forEach { updated[it.taskId] = it }
        sessions[sessionId] = current.copy(
            taskProgressMap = updated,
            discoveredClues = current.discoveredClues + clueEntry,
            isCompleted = isScenarioCompleted,
            completedAtMillis = if (isScenarioCompleted) completedAtMillis else current.completedAtMillis
        )
    }
}

@OptIn(ExperimentalCoroutinesApi::class)
class CampusQuestViewModelTest {

    private val testDispatcher = StandardTestDispatcher()

    @Before
    fun setUp() {
        Dispatchers.setMain(testDispatcher)
    }

    @After
    fun tearDown() {
        Dispatchers.resetMain()
    }

    @Test
    fun initialLoad_restoresResumableSessionAndHistory() = runTest {
        val repo = FakeViewModelRepository()
        val scenario = DefaultScenarioProvider.buildMissingResearchFileScenario()
        val savedSession = GameSession(
            sessionId = "saved-1",
            scenarioId = scenario.id,
            scenarioTitle = scenario.title,
            startedAtMillis = 1000L,
            taskProgressMap = mapOf(
                "T1" to TaskProgress("T1", TaskStatus.COMPLETED, earnedScore = 90),
                "T2" to TaskProgress("T2", TaskStatus.READY)
            ),
            discoveredClues = listOf(
                ClueEntry("T1", "Araştırma Ofisi", "Rota", "Kütüphane ve Laboratuvar", 1500L)
            )
        )
        repo.createSession(savedSession)

        val viewModel = CampusQuestViewModel(
            engine = GameEngine(repo),
            scenarios = listOf(scenario)
        )
        advanceUntilIdle()

        val state = viewModel.uiState.value
        assertFalse(state.isLoading)
        assertNotNull(state.resumableSession)
        assertEquals("saved-1", state.resumableSession?.sessionId)
        assertEquals(90, state.resumableSession?.totalScore)
        assertEquals(1, state.sessionHistory.size)
        assertEquals(1, state.resumableSession?.discoveredClues?.size)
    }

    @Test
    fun fullPlaythrough_withHintWrongAnswerAndObserverEvents_completesScenario() = runTest {
        val repo = FakeViewModelRepository()
        val scenario = DefaultScenarioProvider.buildMissingResearchFileScenario()
        val viewModel = CampusQuestViewModel(
            engine = GameEngine(repo, clock = { 5000L }),
            scenarios = listOf(scenario)
        )
        advanceUntilIdle()

        // Blank manual code shows error banner without navigating
        viewModel.startNewGame()
        advanceUntilIdle()
        viewModel.submitManualStationCode("   ")
        assertEquals(BannerType.ERROR, viewModel.uiState.value.banner?.type)

        // T1: activate, request hint 1 twice (only penalized once), wrong answer once, then correct (100 - 10 - 5 = 85)
        viewModel.submitManualStationCode("CQ|SC01|T1")
        advanceUntilIdle()
        assertEquals("T1", viewModel.uiState.value.pendingTaskNavigationId)
        viewModel.consumeTaskNavigation()

        viewModel.requestHint("T1", 1)
        advanceUntilIdle()
        viewModel.requestHint("T1", 1)
        advanceUntilIdle()
        assertEquals(1, viewModel.uiState.value.activeSession?.taskProgressMap?.get("T1")?.usedHintIndices?.size)

        viewModel.submitAnswer("T1", "Yalnızca Güvenli Arşiv")
        advanceUntilIdle()
        assertEquals(BannerType.ERROR, viewModel.uiState.value.banner?.type)

        viewModel.submitAnswer("T1", "Kütüphane ve Laboratuvar")
        advanceUntilIdle()
        assertEquals(85, viewModel.uiState.value.activeSession?.taskProgressMap?.get("T1")?.earnedScore)
        assertTrue(viewModel.uiState.value.activityLog.isNotEmpty())

        // T3 then T2 (reverse order) -> 100 each
        viewModel.submitManualStationCode("CQ|SC01|T3")
        advanceUntilIdle()
        viewModel.submitAnswer("T3", "404")
        advanceUntilIdle()

        viewModel.submitManualStationCode("CQ|SC01|T2")
        advanceUntilIdle()
        viewModel.submitAnswer("T2", "  alfa ")
        advanceUntilIdle()

        // T4 -> 100
        viewModel.submitManualStationCode("CQ|SC01|T4")
        advanceUntilIdle()
        viewModel.submitAnswer("T4", "alfa-404")
        advanceUntilIdle()

        // T5 -> 100, triggers scenario completion & results navigation
        viewModel.submitManualStationCode("CQ|SC01|T5")
        advanceUntilIdle()
        viewModel.submitAnswer("T5", "ARSIV")
        advanceUntilIdle()

        val finalState = viewModel.uiState.value
        assertTrue(finalState.pendingResultsNavigation)
        assertEquals(true, finalState.activeSession?.isCompleted)
        assertEquals(485, finalState.activeSession?.totalScore)
        assertEquals(5, finalState.activeSession?.discoveredClues?.size)
        assertEquals(1, finalState.sessionHistory.size)
        assertTrue(finalState.activityLog.any { it.message.contains("Senaryo (SC01) tamamlandı") })
        assertFalse(finalState.isActionInProgress)
    }

    @Test
    fun invalidQrAndDuplicateHint_skipRedundantRepositoryReads() = runTest {
        val repo = FakeViewModelRepository()
        val scenario = DefaultScenarioProvider.buildMissingResearchFileScenario()
        val viewModel = CampusQuestViewModel(
            engine = GameEngine(repo, clock = { 5000L }),
            scenarios = listOf(scenario)
        )
        advanceUntilIdle()

        viewModel.startNewGame()
        advanceUntilIdle()

        val readsBeforeInvalidQr = repo.readCount
        viewModel.submitManualStationCode("HATALI_QR_FORMATI")
        advanceUntilIdle()
        // Geçersiz QR formatı QrCodeParser aşamasında reddedilir; ekstra DB okuması yapılmaz
        assertEquals(readsBeforeInvalidQr, repo.readCount)
        assertFalse(viewModel.uiState.value.isActionInProgress)

        // T1 başlat ve aynı ipucunu iki kez aç; ikinci açılışta fazladan oturum yeniden okunmaz
        viewModel.submitManualStationCode("CQ|SC01|T1")
        advanceUntilIdle()
        viewModel.requestHint("T1", 1)
        advanceUntilIdle()

        val readsBeforeDuplicateHint = repo.readCount
        viewModel.requestHint("T1", 1)
        advanceUntilIdle()
        // Yalnızca engine.requestHint içindeki 1 okuma yapılır; ViewModel ek reload yapmaz
        assertEquals(readsBeforeDuplicateHint + 1, repo.readCount)
        assertFalse(viewModel.uiState.value.isActionInProgress)
    }
}
