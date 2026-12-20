package com.campusquest.app.data.repository

import com.campusquest.app.data.local.GameDao
import com.campusquest.app.data.local.toDomain
import com.campusquest.app.data.local.toEntity
import com.campusquest.app.domain.model.ClueEntry
import com.campusquest.app.domain.model.GameSession
import com.campusquest.app.domain.model.TaskProgress
import com.campusquest.app.domain.repository.GameRepository

/**
 * Room/SQLite tabanlı Repository uygulaması.
 * Domain katmanındaki GameRepository sözleşmesini yerel veritabanına bağlar.
 */
class RoomGameRepository(
    private val gameDao: GameDao
) : GameRepository {

    override suspend fun createSession(session: GameSession) {
        val progressEntities = session.taskProgressMap.values.map { it.toEntity(session.sessionId) }
        gameDao.createSessionWithProgress(
            session = session.toEntity(),
            progressList = progressEntities
        )
    }

    override suspend fun getSessionById(sessionId: String): GameSession? =
        gameDao.getSessionWithDetails(sessionId)?.toDomain()

    override suspend fun getActiveSession(scenarioId: String): GameSession? =
        gameDao.getActiveSessionWithDetails(scenarioId)?.toDomain()

    override suspend fun getAllSessions(): List<GameSession> =
        gameDao.getAllSessionsWithDetails().map { it.toDomain() }

    override suspend fun saveTaskProgress(sessionId: String, progress: TaskProgress) {
        gameDao.upsertTaskProgress(progress.toEntity(sessionId))
    }

    override suspend fun recordTaskCompletion(
        sessionId: String,
        completedProgress: TaskProgress,
        unlockedProgressList: List<TaskProgress>,
        clueEntry: ClueEntry,
        isScenarioCompleted: Boolean,
        completedAtMillis: Long
    ) {
        gameDao.recordTaskCompletionTransaction(
            sessionId = sessionId,
            completedProgress = completedProgress.toEntity(sessionId),
            unlockedProgressList = unlockedProgressList.map { it.toEntity(sessionId) },
            clueEntry = clueEntry.toEntity(sessionId),
            isScenarioCompleted = isScenarioCompleted,
            completedAtMillis = completedAtMillis
        )
    }
}
