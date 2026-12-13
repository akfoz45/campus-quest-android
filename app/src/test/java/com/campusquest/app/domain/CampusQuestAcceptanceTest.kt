package com.campusquest.app.domain

import com.campusquest.app.data.seed.DefaultScenarioProvider
import com.campusquest.app.domain.engine.EngineOutcome
import com.campusquest.app.domain.engine.GameEngine
import com.campusquest.app.domain.model.AnswerType
import com.campusquest.app.domain.model.ClueEntry
import com.campusquest.app.domain.model.GameSession
import com.campusquest.app.domain.model.Hint
import com.campusquest.app.domain.model.TaskDefinition
import com.campusquest.app.domain.model.TaskProgress
import com.campusquest.app.domain.model.TaskStatus
import com.campusquest.app.domain.pattern.builder.ScenarioBuilder
import com.campusquest.app.domain.pattern.builder.ScenarioValidationException
import com.campusquest.app.domain.pattern.observer.GameActivityLogObserver
import com.campusquest.app.domain.pattern.observer.GameEvent
import com.campusquest.app.domain.pattern.observer.GameEventManager
import com.campusquest.app.domain.pattern.strategy.ShortTextValidationStrategy
import com.campusquest.app.domain.repository.GameRepository
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Assert.fail
import org.junit.Test

private class InMemoryGameRepository(
    var failNextCompletionSave: Boolean = false
) : GameRepository {
    private val sessions = linkedMapOf<String, GameSession>()

    override suspend fun createSession(session: GameSession) {
        sessions[session.sessionId] = session
    }

    override suspend fun getSessionById(sessionId: String): GameSession? = sessions[sessionId]

    override suspend fun getActiveSession(scenarioId: String): GameSession? =
        sessions.values.lastOrNull { it.scenarioId == scenarioId && !it.isCompleted }

    override suspend fun getAllSessions(): List<GameSession> = sessions.values.toList()

    override suspend fun saveTaskProgress(sessionId: String, progress: TaskProgress) {
        val current = sessions[sessionId] ?: return
        val updatedMap = current.taskProgressMap.toMutableMap().apply {
            put(progress.taskId, progress)
        }
        sessions[sessionId] = current.copy(taskProgressMap = updatedMap)
    }

    override suspend fun recordTaskCompletion(
        sessionId: String,
        completedProgress: TaskProgress,
        unlockedProgressList: List<TaskProgress>,
        clueEntry: ClueEntry,
        isScenarioCompleted: Boolean,
        completedAtMillis: Long
    ) {
        if (failNextCompletionSave) {
            failNextCompletionSave = false
            throw IllegalStateException("Simüle edilmiş veritabanı yazma hatası")
        }
        val current = sessions[sessionId] ?: error("Oturum bulunamadı")
        val updatedMap = current.taskProgressMap.toMutableMap()
        updatedMap[completedProgress.taskId] = completedProgress
        unlockedProgressList.forEach { updatedMap[it.taskId] = it }

        sessions[sessionId] = current.copy(
            taskProgressMap = updatedMap,
            discoveredClues = current.discoveredClues + clueEntry,
            isCompleted = isScenarioCompleted,
            completedAtMillis = if (isScenarioCompleted) completedAtMillis else current.completedAtMillis
        )
    }
}

class CampusQuestAcceptanceTest {

    private val scenario = DefaultScenarioProvider.buildMissingResearchFileScenario()

    @Test
    fun acceptance1_t2AndT3CanBeCompletedInAnyOrder_andT4RemainsLockedUntilBothCompleted() = runTest {
        val repo = InMemoryGameRepository()
        val engine = GameEngine(repo)
        val session = engine.startNewSession(scenario)

        // Başlangıçta sadece T1 READY, diğerleri LOCKED
        assertEquals(TaskStatus.READY, session.taskProgressMap["T1"]?.status)
        assertEquals(TaskStatus.LOCKED, session.taskProgressMap["T2"]?.status)
        assertEquals(TaskStatus.LOCKED, session.taskProgressMap["T3"]?.status)
        assertEquals(TaskStatus.LOCKED, session.taskProgressMap["T4"]?.status)

        // T1'i tamamla -> T2 ve T3 READY olmalı
        engine.handleStationCode(session.sessionId, scenario, "CQ|SC01|T1")
        engine.submitAnswer(session.sessionId, scenario, "T1", "Kütüphane ve Laboratuvar")

        val afterT1 = engine.getSession(session.sessionId)!!
        assertEquals(TaskStatus.READY, afterT1.taskProgressMap["T2"]?.status)
        assertEquals(TaskStatus.READY, afterT1.taskProgressMap["T3"]?.status)
        assertEquals(TaskStatus.LOCKED, afterT1.taskProgressMap["T4"]?.status)

        // Önce T3'ü tamamla -> T4 hâlâ LOCKED kalmalı
        engine.handleStationCode(session.sessionId, scenario, "CQ|SC01|T3")
        engine.submitAnswer(session.sessionId, scenario, "T3", "404")

        val afterT3 = engine.getSession(session.sessionId)!!
        assertEquals(TaskStatus.LOCKED, afterT3.taskProgressMap["T4"]?.status)
        val scanLockedT4 = engine.handleStationCode(session.sessionId, scenario, "CQ|SC01|T4")
        assertTrue(scanLockedT4 is EngineOutcome.Error)
        assertEquals(setOf("T2"), (scanLockedT4 as EngineOutcome.Error).unmetPrerequisiteIds)

        // Şimdi T2'yi tamamla -> T4 READY olmalı
        engine.handleStationCode(session.sessionId, scenario, "CQ|SC01|T2")
        engine.submitAnswer(session.sessionId, scenario, "T2", "  alfa ")

        val afterT2 = engine.getSession(session.sessionId)!!
        assertEquals(TaskStatus.READY, afterT2.taskProgressMap["T4"]?.status)
        assertEquals(TaskStatus.LOCKED, afterT2.taskProgressMap["T5"]?.status)
    }

    @Test
    fun acceptance2_wrongAnswersDoNotComplete_andInvalidQrCodesDoNotChangeProgress() = runTest {
        val repo = InMemoryGameRepository()
        val engine = GameEngine(repo)
        val session = engine.startNewSession(scenario)

        // Geçersiz QR ve yanlış senaryo QR'ı ilerlemeyi değiştirmez
        val malformed = engine.handleStationCode(session.sessionId, scenario, "HATALI_KOD")
        val wrongScenario = engine.handleStationCode(session.sessionId, scenario, "CQ|SC99|T1")
        val unknownTask = engine.handleStationCode(session.sessionId, scenario, "CQ|SC01|T99")
        assertTrue(malformed is EngineOutcome.Error)
        assertTrue(wrongScenario is EngineOutcome.Error)
        assertTrue(unknownTask is EngineOutcome.Error)

        val unchanged = engine.getSession(session.sessionId)!!
        assertEquals(TaskStatus.READY, unchanged.taskProgressMap["T1"]?.status)
        assertEquals(0, unchanged.taskProgressMap["T1"]?.wrongAttempts)

        // T1'i başlat ve yanlış cevap ver -> IN_PROGRESS kalmalı, wrongAttempts = 1 olmalı
        engine.handleStationCode(session.sessionId, scenario, "CQ|SC01|T1")
        val wrongOutcome = engine.submitAnswer(session.sessionId, scenario, "T1", "Yalnızca Güvenli Arşiv")
        assertTrue(wrongOutcome is EngineOutcome.AnswerRejected)

        val afterWrong = engine.getSession(session.sessionId)!!
        assertEquals(TaskStatus.IN_PROGRESS, afterWrong.taskProgressMap["T1"]?.status)
        assertEquals(1, afterWrong.taskProgressMap["T1"]?.wrongAttempts)
        assertEquals(0, afterWrong.totalScore)
    }

    @Test
    fun acceptance3_reopeningSameHintDoesNotApplyDuplicatePenalty() = runTest {
        val repo = InMemoryGameRepository()
        val engine = GameEngine(repo)
        val session = engine.startNewSession(scenario)

        // Başlamamış görevde ipucu reddedilir
        val hintBeforeStart = engine.requestHint(session.sessionId, scenario, "T1", 1)
        assertTrue(hintBeforeStart is EngineOutcome.Error)

        engine.handleStationCode(session.sessionId, scenario, "CQ|SC01|T1")

        // Aynı ipucunu (index=1) 3 kez iste -> yalnızca 1 farklı ipucu cezası (-10) uygulanmalı
        val firstHint = engine.requestHint(session.sessionId, scenario, "T1", 1) as EngineOutcome.HintDelivered
        val secondHint = engine.requestHint(session.sessionId, scenario, "T1", 1) as EngineOutcome.HintDelivered
        val thirdHint = engine.requestHint(session.sessionId, scenario, "T1", 1) as EngineOutcome.HintDelivered
        assertFalse(firstHint.wasAlreadyUnlocked)
        assertTrue(secondHint.wasAlreadyUnlocked)
        assertTrue(thirdHint.wasAlreadyUnlocked)

        // 2 yanlış deneme ekle -> 100 - 10(1) - 5(2) = 80 puan
        engine.submitAnswer(session.sessionId, scenario, "T1", "Yanlış 1")
        engine.submitAnswer(session.sessionId, scenario, "T1", "Yanlış 2")
        val accepted = engine.submitAnswer(session.sessionId, scenario, "T1", "Kütüphane ve Laboratuvar")
        assertTrue(accepted is EngineOutcome.AnswerAccepted)
        assertEquals(80, (accepted as EngineOutcome.AnswerAccepted).earnedScore)
    }

    @Test
    fun acceptance4_repeatedCorrectAnswersOrScansDoNotAwardDuplicatePoints() = runTest {
        val repo = InMemoryGameRepository()
        val logObserver = GameActivityLogObserver()
        val eventManager = GameEventManager().apply { subscribe(logObserver) }
        val engine = GameEngine(repo, eventManager)
        val session = engine.startNewSession(scenario)

        engine.handleStationCode(session.sessionId, scenario, "CQ|SC01|T1")
        val firstSuccess = engine.submitAnswer(session.sessionId, scenario, "T1", "Kütüphane ve Laboratuvar")
        assertTrue(firstSuccess is EngineOutcome.AnswerAccepted)
        assertEquals(100, engine.getSession(session.sessionId)!!.totalScore)

        // Tekrar doğru cevap ve tekrar QR tarama puan eklememeli
        val repeatAnswer = engine.submitAnswer(session.sessionId, scenario, "T1", "Kütüphane ve Laboratuvar")
        val repeatScan = engine.handleStationCode(session.sessionId, scenario, "CQ|SC01|T1")
        assertTrue(repeatAnswer is EngineOutcome.AlreadyCompletedInfo)
        assertTrue(repeatScan is EngineOutcome.AlreadyCompletedInfo)
        assertEquals(100, engine.getSession(session.sessionId)!!.totalScore)

        // TaskCompleted olayı yalnızca bir kez yayımlanmış olmalı
        val completionEvents = logObserver.events.filterIsInstance<GameEvent.TaskCompleted>()
        assertEquals(1, completionEvents.size)
    }

    @Test
    fun acceptance5_appRestartRestoresProgressAndClues_andNewSessionPreservesHistory() = runTest {
        val sharedRepo = InMemoryGameRepository()
        val engineBeforeRestart = GameEngine(sharedRepo)
        val session1 = engineBeforeRestart.startNewSession(scenario)

        engineBeforeRestart.handleStationCode(session1.sessionId, scenario, "CQ|SC01|T1")
        engineBeforeRestart.requestHint(session1.sessionId, scenario, "T1", 1)
        engineBeforeRestart.submitAnswer(session1.sessionId, scenario, "T1", "Kütüphane ve Laboratuvar")

        // Uygulama yeniden başlatılmış gibi yeni GameEngine oluştur
        val engineAfterRestart = GameEngine(sharedRepo)
        val restored = engineAfterRestart.getActiveSession(scenario.id)!!
        assertEquals(session1.sessionId, restored.sessionId)
        assertEquals(90, restored.totalScore)
        assertEquals(TaskStatus.COMPLETED, restored.taskProgressMap["T1"]?.status)
        assertEquals(setOf(1), restored.taskProgressMap["T1"]?.usedHintIndices)
        assertEquals(1, restored.discoveredClues.size)

        // Yeni oturum sıfırlanmış başlar, önceki oturum geçmişte kalır
        val session2 = engineAfterRestart.startNewSession(scenario)
        assertEquals(0, session2.totalScore)
        assertEquals(TaskStatus.READY, session2.taskProgressMap["T1"]?.status)
        assertEquals(2, engineAfterRestart.getSessionHistory().size)
    }

    @Test
    fun acceptance6_builderRejectsDuplicateIds_unknownPrereqs_andCycles() {
        fun sampleTask(id: String, prereqs: Set<String> = emptySet(), code: String = "CQ|TEST|$id") =
            TaskDefinition(
                id = id,
                scenarioId = "TEST",
                groupId = "G1",
                title = "Task $id",
                stationName = "Station $id",
                storyPrompt = "Story",
                question = "Question",
                answerType = AnswerType.SHORT_TEXT,
                validationStrategy = ShortTextValidationStrategy("OK"),
                hints = listOf(Hint(1, "İpucu")),
                clueTitle = "Clue",
                clueContent = "Content",
                prerequisiteIds = prereqs,
                stationCode = code
            )

        // 1. Yinelenen görev ID'si reddedilmeli
        try {
            ScenarioBuilder()
                .setMetadata("TEST", "Test", "Desc")
                .addGroup("G1", "Grup 1")
                .addTask(sampleTask("T1", code = "CQ|TEST|1"))
                .addTask(sampleTask("T1", code = "CQ|TEST|2"))
                .build()
            fail("Yinelenen görev kimliği reddedilmeliydi.")
        } catch (_: ScenarioValidationException) {
            // Beklenen durum
        }

        // 2. Bilinmeyen önkoşul referansı reddedilmeli
        try {
            ScenarioBuilder()
                .setMetadata("TEST", "Test", "Desc")
                .addGroup("G1", "Grup 1")
                .addTask(sampleTask("T1", prereqs = setOf("T_UNKNOWN")))
                .build()
            fail("Bilinmeyen önkoşul referansı reddedilmeliydi.")
        } catch (_: ScenarioValidationException) {
            // Beklenen durum
        }

        // 3. Döngüsel önkoşul bağımlılığı (T1 -> T2 -> T3 -> T1) reddedilmeli
        try {
            ScenarioBuilder()
                .setMetadata("TEST", "Test", "Desc")
                .addGroup("G1", "Grup 1")
                .addTask(sampleTask("T1", prereqs = setOf("T3")))
                .addTask(sampleTask("T2", prereqs = setOf("T1")))
                .addTask(sampleTask("T3", prereqs = setOf("T2")))
                .build()
            fail("Döngüsel önkoşul bağımlılığı reddedilmeliydi.")
        } catch (_: ScenarioValidationException) {
            // Beklenen durum
        }
    }

    @Test
    fun observerDoesNotPublishCompletionEventWhenPersistenceFails() = runTest {
        val repo = InMemoryGameRepository(failNextCompletionSave = true)
        val logObserver = GameActivityLogObserver()
        val eventManager = GameEventManager().apply { subscribe(logObserver) }
        val engine = GameEngine(repo, eventManager)
        val session = engine.startNewSession(scenario)

        engine.handleStationCode(session.sessionId, scenario, "CQ|SC01|T1")

        try {
            engine.submitAnswer(session.sessionId, scenario, "T1", "Kütüphane ve Laboratuvar")
            fail("Veritabanı hatası fırlatılmalıydı.")
        } catch (_: IllegalStateException) {
            // Beklenen hata
        }

        // Kayıt başarısız olduğu için hiçbir TaskCompleted olayı yayımlanmamalı
        assertTrue(logObserver.events.filterIsInstance<GameEvent.TaskCompleted>().isEmpty())
    }

    @Test
    fun compositeGroupCalculatesProgressIndependentlyFromPrerequisites() = runTest {
        val repo = InMemoryGameRepository()
        val engine = GameEngine(repo)
        val session = engine.startNewSession(scenario)

        // Tüm 5 görevi sırayla tamamla ve maksimum 500 puanı + Composite tamamlanmasını doğrula
        engine.handleStationCode(session.sessionId, scenario, "CQ|SC01|T1")
        engine.submitAnswer(session.sessionId, scenario, "T1", "Kütüphane ve Laboratuvar")
        engine.handleStationCode(session.sessionId, scenario, "CQ|SC01|T2")
        engine.submitAnswer(session.sessionId, scenario, "T2", "ALFA")
        engine.handleStationCode(session.sessionId, scenario, "CQ|SC01|T3")
        engine.submitAnswer(session.sessionId, scenario, "T3", "404")

        val midSession = engine.getSession(session.sessionId)!!
        val fieldGroup = scenario.rootGroup.children[0]
        val archiveGroup = scenario.rootGroup.children[1]
        assertTrue(fieldGroup.isCompleted(midSession.taskProgressMap))
        assertFalse(archiveGroup.isCompleted(midSession.taskProgressMap))
        assertEquals(300, fieldGroup.getEarnedScore(midSession.taskProgressMap))

        engine.handleStationCode(session.sessionId, scenario, "CQ|SC01|T4")
        engine.submitAnswer(session.sessionId, scenario, "T4", "ALFA-404")
        engine.handleStationCode(session.sessionId, scenario, "CQ|SC01|T5")
        val finalOutcome = engine.submitAnswer(session.sessionId, scenario, "T5", "ARSIV")

        assertTrue(finalOutcome is EngineOutcome.AnswerAccepted)
        assertTrue((finalOutcome as EngineOutcome.AnswerAccepted).scenarioCompleted)

        val finalSession = engine.getSession(session.sessionId)!!
        assertEquals(500, finalSession.totalScore)
        assertTrue(scenario.rootGroup.isCompleted(finalSession.taskProgressMap))
        assertEquals(5, finalSession.discoveredClues.size)
    }
}