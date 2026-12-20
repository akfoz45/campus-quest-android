package com.campusquest.app.data

import com.campusquest.app.data.local.ClueEntryEntity
import com.campusquest.app.data.local.GameDao
import com.campusquest.app.data.local.GameSessionEntity
import com.campusquest.app.data.local.RoomConverters
import com.campusquest.app.data.local.SessionWithDetails
import com.campusquest.app.data.local.TaskProgressEntity
import com.campusquest.app.data.local.toDomain
import com.campusquest.app.data.repository.RoomGameRepository
import com.campusquest.app.domain.model.ClueEntry
import com.campusquest.app.domain.model.GameSession
import com.campusquest.app.domain.model.TaskProgress
import com.campusquest.app.domain.model.TaskStatus
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

private class FakeGameDao : GameDao {
    private val sessions = linkedMapOf<String, GameSessionEntity>()
    private val progressBySession = mutableMapOf<String, MutableMap<String, TaskProgressEntity>>()
    private val cluesBySession = mutableMapOf<String, MutableList<ClueEntryEntity>>()
    private var nextClueId = 1L

    override suspend fun insertSession(session: GameSessionEntity) {
        sessions[session.sessionId] = session
    }

    override suspend fun upsertTaskProgress(progress: TaskProgressEntity) {
        val map = progressBySession.getOrPut(progress.sessionId) { mutableMapOf() }
        map[progress.taskId] = progress
    }

    override suspend fun upsertTaskProgressList(progressList: List<TaskProgressEntity>) {
        progressList.forEach { upsertTaskProgress(it) }
    }

    override suspend fun insertClue(clue: ClueEntryEntity) {
        val list = cluesBySession.getOrPut(clue.sessionId) { mutableListOf() }
        if (list.none { it.taskId == clue.taskId }) {
            list.add(clue.copy(id = nextClueId++))
        }
    }

    override suspend fun markSessionCompleted(sessionId: String, completedAtMillis: Long) {
        val existing = sessions[sessionId] ?: return
        sessions[sessionId] = existing.copy(
            isCompleted = true,
            completedAtMillis = completedAtMillis
        )
    }

    override suspend fun getSessionWithDetails(sessionId: String): SessionWithDetails? {
        val session = sessions[sessionId] ?: return null
        return SessionWithDetails(
            session = session,
            taskProgressList = progressBySession[sessionId]?.values?.toList().orEmpty(),
            clues = cluesBySession[sessionId]?.toList().orEmpty()
        )
    }

    override suspend fun getActiveSessionWithDetails(scenarioId: String): SessionWithDetails? {
        val active = sessions.values
            .filter { it.scenarioId == scenarioId && !it.isCompleted }
            .maxByOrNull { it.startedAtMillis }
            ?: return null
        return getSessionWithDetails(active.sessionId)
    }

    override suspend fun getAllSessionsWithDetails(): List<SessionWithDetails> {
        return sessions.values
            .sortedByDescending { it.startedAtMillis }
            .mapNotNull { getSessionWithDetails(it.sessionId) }
    }
}

class RoomGameRepositoryTest {

    @Test
    fun roomConverters_roundTripTaskStatusAndIntSet() {
        val converters = RoomConverters()

        TaskStatus.entries.forEach { status ->
            val encoded = converters.fromTaskStatus(status)
            assertEquals(status, converters.toTaskStatus(encoded))
        }

        val indices = setOf(2, 0, 1)
        val encodedSet = converters.fromIntSet(indices)
        assertEquals("0,1,2", encodedSet)
        assertEquals(indices, converters.toIntSet(encodedSet))
        assertEquals(emptySet<Int>(), converters.toIntSet(""))
    }

    @Test
    fun repository_persistsSessionProgressCluesAndCompletion() = runTest {
        val repository = RoomGameRepository(FakeGameDao())
        val initialSession = GameSession(
            sessionId = "s1",
            scenarioId = "SC01",
            scenarioTitle = "Kayıp Araştırma Dosyası",
            startedAtMillis = 1000L,
            taskProgressMap = mapOf(
                "T1" to TaskProgress(taskId = "T1", status = TaskStatus.READY),
                "T2" to TaskProgress(taskId = "T2", status = TaskStatus.LOCKED)
            )
        )

        repository.createSession(initialSession)

        val active = repository.getActiveSession("SC01")
        assertNotNull(active)
        assertEquals(2, active!!.taskProgressMap.size)
        assertEquals(TaskStatus.READY, active.taskProgressMap["T1"]?.status)

        repository.saveTaskProgress(
            sessionId = "s1",
            progress = TaskProgress(
                taskId = "T1",
                status = TaskStatus.IN_PROGRESS,
                wrongAttempts = 1,
                usedHintIndices = setOf(0)
            )
        )

        repository.recordTaskCompletion(
            sessionId = "s1",
            completedProgress = TaskProgress(
                taskId = "T1",
                status = TaskStatus.COMPLETED,
                wrongAttempts = 1,
                usedHintIndices = setOf(0),
                earnedScore = 85,
                completedAtMillis = 2000L
            ),
            unlockedProgressList = listOf(
                TaskProgress(taskId = "T2", status = TaskStatus.READY)
            ),
            clueEntry = ClueEntry(
                taskId = "T1",
                stationName = "Araştırma Ofisi",
                title = "Not",
                content = "Kütüphane ve Laboratuvar",
                discoveredAtMillis = 2000L
            ),
            isScenarioCompleted = true,
            completedAtMillis = 2000L
        )

        val reloaded = repository.getSessionById("s1")!!
        assertTrue(reloaded.isCompleted)
        assertEquals(85, reloaded.totalScore)
        assertEquals(TaskStatus.READY, reloaded.taskProgressMap["T2"]?.status)
        assertEquals(1, reloaded.discoveredClues.size)
        assertNull(repository.getActiveSession("SC01"))
    }

    @Test
    fun sessionWithDetails_ordersCluesChronologically() {
        val details = SessionWithDetails(
            session = GameSessionEntity(
                sessionId = "s2",
                scenarioId = "SC01",
                scenarioTitle = "Test",
                startedAtMillis = 500L
            ),
            taskProgressList = emptyList(),
            clues = listOf(
                ClueEntryEntity(2L, "s2", "T2", "Kütüphane", "İkinci", "B", 200L),
                ClueEntryEntity(1L, "s2", "T1", "Ofis", "Birinci", "A", 100L)
            )
        )

        val domain = details.toDomain()
        assertEquals(listOf("T1", "T2"), domain.discoveredClues.map { it.taskId })
    }
}
