package com.campusquest.app.data.local

import androidx.room.Entity
import androidx.room.ForeignKey
import androidx.room.Index
import androidx.room.PrimaryKey
import com.campusquest.app.domain.model.TaskStatus

@Entity(
    tableName = "game_sessions",
    indices = [
        Index(
            name = "idx_sessions_active_lookup",
            value = ["scenarioId", "isCompleted", "startedAtMillis"]
        ),
        Index(
            name = "idx_sessions_started_at",
            value = ["startedAtMillis"]
        )
    ]
)
data class GameSessionEntity(
    @PrimaryKey
    val sessionId: String,
    val scenarioId: String,
    val scenarioTitle: String,
    val startedAtMillis: Long,
    val completedAtMillis: Long? = null,
    val isCompleted: Boolean = false
)

@Entity(
    tableName = "task_progress",
    primaryKeys = ["sessionId", "taskId"],
    foreignKeys = [
        ForeignKey(
            entity = GameSessionEntity::class,
            parentColumns = ["sessionId"],
            childColumns = ["sessionId"],
            onDelete = ForeignKey.CASCADE
        )
    ],
    indices = [Index(value = ["sessionId"])]
)
data class TaskProgressEntity(
    val sessionId: String,
    val taskId: String,
    val status: TaskStatus,
    val wrongAttempts: Int = 0,
    val usedHintIndices: Set<Int> = emptySet(),
    val earnedScore: Int = 0,
    val completedAtMillis: Long? = null
)

@Entity(
    tableName = "clue_entries",
    foreignKeys = [
        ForeignKey(
            entity = GameSessionEntity::class,
            parentColumns = ["sessionId"],
            childColumns = ["sessionId"],
            onDelete = ForeignKey.CASCADE
        )
    ],
    indices = [
        Index(value = ["sessionId"]),
        Index(value = ["sessionId", "taskId"], unique = true)
    ]
)
data class ClueEntryEntity(
    @PrimaryKey(autoGenerate = true)
    val id: Long = 0L,
    val sessionId: String,
    val taskId: String,
    val stationName: String,
    val title: String,
    val content: String,
    val discoveredAtMillis: Long
)
