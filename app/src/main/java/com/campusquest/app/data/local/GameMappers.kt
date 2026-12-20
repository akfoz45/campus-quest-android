package com.campusquest.app.data.local

import com.campusquest.app.domain.model.ClueEntry
import com.campusquest.app.domain.model.GameSession
import com.campusquest.app.domain.model.TaskProgress

fun GameSession.toEntity(): GameSessionEntity = GameSessionEntity(
    sessionId = sessionId,
    scenarioId = scenarioId,
    scenarioTitle = scenarioTitle,
    startedAtMillis = startedAtMillis,
    completedAtMillis = completedAtMillis,
    isCompleted = isCompleted
)

fun TaskProgress.toEntity(sessionId: String): TaskProgressEntity = TaskProgressEntity(
    sessionId = sessionId,
    taskId = taskId,
    status = status,
    wrongAttempts = wrongAttempts,
    usedHintIndices = usedHintIndices,
    earnedScore = earnedScore,
    completedAtMillis = completedAtMillis
)

fun ClueEntry.toEntity(sessionId: String): ClueEntryEntity = ClueEntryEntity(
    sessionId = sessionId,
    taskId = taskId,
    stationName = stationName,
    title = title,
    content = content,
    discoveredAtMillis = discoveredAtMillis
)

fun TaskProgressEntity.toDomain(): TaskProgress = TaskProgress(
    taskId = taskId,
    status = status,
    wrongAttempts = wrongAttempts,
    usedHintIndices = usedHintIndices,
    earnedScore = earnedScore,
    completedAtMillis = completedAtMillis
)

fun ClueEntryEntity.toDomain(): ClueEntry = ClueEntry(
    taskId = taskId,
    stationName = stationName,
    title = title,
    content = content,
    discoveredAtMillis = discoveredAtMillis
)

fun SessionWithDetails.toDomain(): GameSession = GameSession(
    sessionId = session.sessionId,
    scenarioId = session.scenarioId,
    scenarioTitle = session.scenarioTitle,
    startedAtMillis = session.startedAtMillis,
    completedAtMillis = session.completedAtMillis,
    isCompleted = session.isCompleted,
    taskProgressMap = taskProgressList.associate { it.taskId to it.toDomain() },
    discoveredClues = clues
        .sortedWith(compareBy<ClueEntryEntity> { it.discoveredAtMillis }.thenBy { it.id })
        .map { it.toDomain() }
)
