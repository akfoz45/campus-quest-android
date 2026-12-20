package com.campusquest.app.data.local

import androidx.room.Dao
import androidx.room.Embedded
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Relation
import androidx.room.Transaction

data class SessionWithDetails(
    @Embedded
    val session: GameSessionEntity,
    @Relation(
        parentColumn = "sessionId",
        entityColumn = "sessionId"
    )
    val taskProgressList: List<TaskProgressEntity>,
    @Relation(
        parentColumn = "sessionId",
        entityColumn = "sessionId"
    )
    val clues: List<ClueEntryEntity>
)

@Dao
interface GameDao {
    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertSession(session: GameSessionEntity)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertTaskProgress(progress: TaskProgressEntity)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertTaskProgressList(progressList: List<TaskProgressEntity>)

    @Insert(onConflict = OnConflictStrategy.IGNORE)
    suspend fun insertClue(clue: ClueEntryEntity)

    @Query("UPDATE game_sessions SET isCompleted = 1, completedAtMillis = :completedAtMillis WHERE sessionId = :sessionId")
    suspend fun markSessionCompleted(sessionId: String, completedAtMillis: Long)

    @Transaction
    @Query("SELECT * FROM game_sessions WHERE sessionId = :sessionId LIMIT 1")
    suspend fun getSessionWithDetails(sessionId: String): SessionWithDetails?

    @Transaction
    @Query("SELECT * FROM game_sessions WHERE scenarioId = :scenarioId AND isCompleted = 0 ORDER BY startedAtMillis DESC LIMIT 1")
    suspend fun getActiveSessionWithDetails(scenarioId: String): SessionWithDetails?

    @Transaction
    @Query("SELECT * FROM game_sessions ORDER BY startedAtMillis DESC")
    suspend fun getAllSessionsWithDetails(): List<SessionWithDetails>

    @Transaction
    suspend fun createSessionWithProgress(
        session: GameSessionEntity,
        progressList: List<TaskProgressEntity>
    ) {
        insertSession(session)
        if (progressList.isNotEmpty()) {
            upsertTaskProgressList(progressList)
        }
    }

    @Transaction
    suspend fun recordTaskCompletionTransaction(
        sessionId: String,
        completedProgress: TaskProgressEntity,
        unlockedProgressList: List<TaskProgressEntity>,
        clueEntry: ClueEntryEntity,
        isScenarioCompleted: Boolean,
        completedAtMillis: Long
    ) {
        upsertTaskProgress(completedProgress)
        if (unlockedProgressList.isNotEmpty()) {
            upsertTaskProgressList(unlockedProgressList)
        }
        insertClue(clueEntry)
        if (isScenarioCompleted) {
            markSessionCompleted(sessionId, completedAtMillis)
        }
    }
}
