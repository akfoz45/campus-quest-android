package com.campusquest.app.domain.model

import com.campusquest.app.domain.pattern.composite.TaskGroup
import com.campusquest.app.domain.pattern.strategy.AnswerValidationStrategy

enum class TaskStatus {
    LOCKED,
    READY,
    IN_PROGRESS,
    COMPLETED
}

enum class AnswerType {
    MULTIPLE_CHOICE,
    NUMERIC,
    SHORT_TEXT
}

data class Hint(
    val index: Int,
    val text: String
)

data class TaskDefinition(
    val id: String,
    val scenarioId: String,
    val groupId: String,
    val title: String,
    val stationName: String,
    val storyPrompt: String,
    val question: String,
    val answerType: AnswerType,
    val options: List<String> = emptyList(),
    val validationStrategy: AnswerValidationStrategy,
    val hints: List<Hint>,
    val clueTitle: String,
    val clueContent: String,
    val prerequisiteIds: Set<String> = emptySet(),
    val stationCode: String
)

data class TaskProgress(
    val taskId: String,
    val status: TaskStatus,
    val wrongAttempts: Int = 0,
    val usedHintIndices: Set<Int> = emptySet(),
    val earnedScore: Int = 0,
    val completedAtMillis: Long? = null
)

data class ClueEntry(
    val taskId: String,
    val stationName: String,
    val title: String,
    val content: String,
    val discoveredAtMillis: Long
)

data class GameSession(
    val sessionId: String,
    val scenarioId: String,
    val scenarioTitle: String,
    val startedAtMillis: Long,
    val completedAtMillis: Long? = null,
    val isCompleted: Boolean = false,
    val taskProgressMap: Map<String, TaskProgress>,
    val discoveredClues: List<ClueEntry> = emptyList()
) {
    /**
     * Oturum toplam puanı her zaman kaydedilmiş görev puanlarından hesaplanır;
     * yinelenen puan eklenmesini engeller.
     */
    val totalScore: Int
        get() = taskProgressMap.values.sumOf { it.earnedScore }
}

data class Scenario(
    val id: String,
    val title: String,
    val description: String,
    val rootGroup: TaskGroup,
    val tasksById: Map<String, TaskDefinition>
) {
    /**
     * Composite ağacının düzleştirilmiş görev listesi ilk erişimde bir kez hesaplanır;
     * tekrarlı UI ve motor erişimlerinde gereksiz ağaç gezimini önler.
     */
    val allTasks: List<TaskDefinition> by lazy { rootGroup.flattenTasks() }
}