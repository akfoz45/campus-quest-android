package com.campusquest.app.domain.repository

import com.campusquest.app.domain.model.ClueEntry
import com.campusquest.app.domain.model.GameSession
import com.campusquest.app.domain.model.TaskProgress

/**
 * Repository Deseni: Domain katmanının yerel veritabanına (Room/SQLite)
 * bağımlı olmadan kalıcı ilerleme ve oturum geçmişi yönetmesini sağlar.
 */
interface GameRepository {
    suspend fun createSession(session: GameSession)
    suspend fun getSessionById(sessionId: String): GameSession?
    suspend fun getActiveSession(scenarioId: String): GameSession?
    suspend fun getAllSessions(): List<GameSession>
    suspend fun saveTaskProgress(sessionId: String, progress: TaskProgress)

    /**
     * Görev tamamlanmasını, kazanılan puanı, keşfedilen ipucunu ve yeni açılan görevleri
     * tek bir atomik işlemde kaydeder.
     */
    suspend fun recordTaskCompletion(
        sessionId: String,
        completedProgress: TaskProgress,
        unlockedProgressList: List<TaskProgress>,
        clueEntry: ClueEntry,
        isScenarioCompleted: Boolean,
        completedAtMillis: Long
    )
}