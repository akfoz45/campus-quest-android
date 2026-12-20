package com.campusquest.app

import androidx.room.Room
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import com.campusquest.app.data.local.CampusQuestDatabase
import com.campusquest.app.data.repository.RoomGameRepository
import com.campusquest.app.data.seed.DefaultScenarioProvider
import com.campusquest.app.domain.engine.GameEngine
import com.campusquest.app.domain.model.TaskStatus
import kotlinx.coroutines.runBlocking
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith

/**
 * Gerçek SQLite/Room üzerinde Kabul Kontrolü #5 doğrulaması:
 * Oturum ilerlemesi, ipuçları ve puanlar yeniden yüklemede eksiksiz korunur.
 */
@RunWith(AndroidJUnit4::class)
class RoomPersistenceInstrumentedTest {

    private lateinit var database: CampusQuestDatabase
    private lateinit var repository: RoomGameRepository

    @Before
    fun setUp() {
        val context = InstrumentationRegistry.getInstrumentation().targetContext
        database = Room.inMemoryDatabaseBuilder(
            context,
            CampusQuestDatabase::class.java
        ).allowMainThreadQueries().build()
        repository = RoomGameRepository(database.gameDao())
    }

    @After
    fun tearDown() {
        database.close()
    }

    @Test
    fun roomPersistence_restoresTaskProgressCluesAndScoreAcrossReload() = runBlocking {
        val scenario = DefaultScenarioProvider.buildMissingResearchFileScenario()
        val firstEngine = GameEngine(repository)

        val session = firstEngine.startNewSession(scenario)
        firstEngine.handleStationCode(session.sessionId, scenario, "CQ|SC01|T1")
        firstEngine.requestHint(session.sessionId, scenario, "T1", 1)
        firstEngine.submitAnswer(session.sessionId, scenario, "T1", "Yalnızca Güvenli Arşiv")
        firstEngine.submitAnswer(session.sessionId, scenario, "T1", "Kütüphane ve Laboratuvar")

        // Yeni GameEngine örneği ile aynı Room veritabanından yeniden yükle
        val reloadedEngine = GameEngine(RoomGameRepository(database.gameDao()))
        val restored = reloadedEngine.getActiveSession(scenario.id)

        assertNotNull(restored)
        assertEquals(session.sessionId, restored!!.sessionId)
        assertEquals(85, restored.totalScore)
        assertEquals(TaskStatus.COMPLETED, restored.taskProgressMap["T1"]?.status)
        assertEquals(1, restored.taskProgressMap["T1"]?.wrongAttempts)
        assertEquals(setOf(1), restored.taskProgressMap["T1"]?.usedHintIndices)
        assertEquals(TaskStatus.READY, restored.taskProgressMap["T2"]?.status)
        assertEquals(TaskStatus.READY, restored.taskProgressMap["T3"]?.status)
        assertEquals(TaskStatus.LOCKED, restored.taskProgressMap["T4"]?.status)
        assertEquals(1, restored.discoveredClues.size)
        assertEquals("T1", restored.discoveredClues.first().taskId)
    }
}
