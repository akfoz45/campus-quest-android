package com.campusquest.app.domain.engine

import com.campusquest.app.domain.model.ClueEntry
import com.campusquest.app.domain.model.GameSession
import com.campusquest.app.domain.model.Hint
import com.campusquest.app.domain.model.Scenario
import com.campusquest.app.domain.model.TaskProgress
import com.campusquest.app.domain.model.TaskStatus
import com.campusquest.app.domain.pattern.observer.GameEvent
import com.campusquest.app.domain.pattern.observer.GameEventManager
import com.campusquest.app.domain.pattern.state.TaskActionResult
import com.campusquest.app.domain.pattern.state.TaskContext
import com.campusquest.app.domain.repository.GameRepository
import java.util.UUID

sealed interface EngineOutcome {
    data class TaskActivated(
        val taskId: String,
        val message: String,
        val alreadyActive: Boolean = false
    ) : EngineOutcome

    data class AnswerAccepted(
        val taskId: String,
        val earnedScore: Int,
        val totalSessionScore: Int,
        val discoveredClue: ClueEntry,
        val newlyUnlockedTaskIds: List<String>,
        val scenarioCompleted: Boolean,
        val message: String
    ) : EngineOutcome

    data class AnswerRejected(
        val taskId: String,
        val wrongAttempts: Int,
        val message: String
    ) : EngineOutcome

    data class HintDelivered(
        val taskId: String,
        val hint: Hint,
        val wasAlreadyUnlocked: Boolean
    ) : EngineOutcome

    data class AlreadyCompletedInfo(
        val taskId: String,
        val earnedScore: Int,
        val message: String
    ) : EngineOutcome

    data class Error(
        val message: String,
        val unmetPrerequisiteIds: Set<String> = emptySet()
    ) : EngineOutcome
}

/**
 * Uygulama kurallarının merkezi orkestratörü:
 * State, Strategy, Composite ve Observer desenlerini Repository ile birleştirir.
 */
class GameEngine(
    private val repository: GameRepository,
    val eventManager: GameEventManager = GameEventManager(),
    private val clock: () -> Long = { System.currentTimeMillis() }
) {

    suspend fun startNewSession(scenario: Scenario): GameSession {
        val now = clock()
        val initialProgress = scenario.allTasks.associate { task ->
            val initialStatus = if (task.prerequisiteIds.isEmpty()) {
                TaskStatus.READY
            } else {
                TaskStatus.LOCKED
            }
            task.id to TaskProgress(
                taskId = task.id,
                status = initialStatus
            )
        }

        val session = GameSession(
            sessionId = UUID.randomUUID().toString(),
            scenarioId = scenario.id,
            scenarioTitle = scenario.title,
            startedAtMillis = now,
            taskProgressMap = initialProgress,
            discoveredClues = emptyList()
        )
        repository.createSession(session)
        return session
    }

    suspend fun getActiveSession(scenarioId: String): GameSession? =
        repository.getActiveSession(scenarioId)

    suspend fun getSession(sessionId: String): GameSession? =
        repository.getSessionById(sessionId)

    suspend fun getSessionHistory(): List<GameSession> =
        repository.getAllSessions()

    suspend fun handleStationCode(
        sessionId: String,
        scenario: Scenario,
        rawCode: String
    ): EngineOutcome {
        val parsed = when (val result = QrCodeParser.parse(rawCode)) {
            is QrParseResult.Invalid -> return EngineOutcome.Error(result.reason)
            is QrParseResult.Valid -> result
        }

        if (parsed.scenarioId != scenario.id.uppercase()) {
            return EngineOutcome.Error(
                "Bu QR kodu farklı bir senaryoya ait (${parsed.scenarioId}). Mevcut senaryo: ${scenario.id}."
            )
        }

        val taskDef = scenario.tasksById[parsed.taskId]
            ?: return EngineOutcome.Error(
                "Bilinmeyen istasyon/görev kodu: '${parsed.taskId}'. İlerleme değiştirilmedi."
            )

        val session = repository.getSessionById(sessionId)
            ?: return EngineOutcome.Error("Aktif oyun oturumu bulunamadı.")

        val progress = session.taskProgressMap[taskDef.id]
            ?: return EngineOutcome.Error("Görev ilerleme kaydı bulunamadı: ${taskDef.id}")

        val unmetPrereqs = findUnmetPrerequisites(taskDef.prerequisiteIds, session.taskProgressMap)
        val context = TaskContext(
            definition = taskDef,
            progress = progress,
            unmetPrerequisiteIds = unmetPrereqs,
            nowMillis = clock()
        )

        return when (val action = context.scanStation()) {
            is TaskActionResult.Started -> {
                repository.saveTaskProgress(sessionId, action.updatedProgress)
                eventManager.publish(
                    GameEvent.TaskStarted(
                        sessionId = sessionId,
                        taskId = taskDef.id,
                        stationName = taskDef.stationName,
                        timestampMillis = context.nowMillis
                    )
                )
                EngineOutcome.TaskActivated(
                    taskId = taskDef.id,
                    message = action.message,
                    alreadyActive = false
                )
            }

            is TaskActionResult.AlreadyInProgress -> EngineOutcome.TaskActivated(
                taskId = taskDef.id,
                message = action.message,
                alreadyActive = true
            )

            is TaskActionResult.AlreadyCompleted -> EngineOutcome.AlreadyCompletedInfo(
                taskId = taskDef.id,
                earnedScore = action.currentProgress.earnedScore,
                message = action.message
            )

            is TaskActionResult.Rejected -> EngineOutcome.Error(
                message = action.reason,
                unmetPrerequisiteIds = action.unmetPrerequisiteIds
            )

            else -> EngineOutcome.Error("Beklenmeyen durum geçişi.")
        }
    }

    suspend fun submitAnswer(
        sessionId: String,
        scenario: Scenario,
        taskId: String,
        answer: String
    ): EngineOutcome {
        val taskDef = scenario.tasksById[taskId]
            ?: return EngineOutcome.Error("Görev bulunamadı: $taskId")

        val session = repository.getSessionById(sessionId)
            ?: return EngineOutcome.Error("Aktif oyun oturumu bulunamadı.")

        val progress = session.taskProgressMap[taskId]
            ?: return EngineOutcome.Error("Görev ilerleme kaydı bulunamadı: $taskId")

        val unmetPrereqs = findUnmetPrerequisites(taskDef.prerequisiteIds, session.taskProgressMap)
        val now = clock()
        val context = TaskContext(
            definition = taskDef,
            progress = progress,
            unmetPrerequisiteIds = unmetPrereqs,
            nowMillis = now
        )

        return when (val action = context.submitAnswer(answer)) {
            is TaskActionResult.WrongAnswer -> {
                repository.saveTaskProgress(sessionId, action.updatedProgress)
                eventManager.publish(
                    GameEvent.WrongAnswerRecorded(
                        sessionId = sessionId,
                        taskId = taskId,
                        wrongAttempts = action.updatedProgress.wrongAttempts,
                        timestampMillis = now
                    )
                )
                EngineOutcome.AnswerRejected(
                    taskId = taskId,
                    wrongAttempts = action.updatedProgress.wrongAttempts,
                    message = action.message
                )
            }

            is TaskActionResult.CorrectAnswer -> {
                val updatedMap = session.taskProgressMap.toMutableMap()
                updatedMap[taskId] = action.updatedProgress

                // Önkoşulları yeni tamamlanan kilitli görevleri HAZIR (READY) durumuna geçir
                val newlyUnlocked = mutableListOf<TaskProgress>()
                for (candidate in scenario.allTasks) {
                    val candidateProgress = updatedMap[candidate.id] ?: continue
                    if (candidateProgress.status == TaskStatus.LOCKED) {
                        val allPrereqsDone = candidate.prerequisiteIds.all { prereqId ->
                            updatedMap[prereqId]?.status == TaskStatus.COMPLETED
                        }
                        if (allPrereqsDone) {
                            val readyProgress = candidateProgress.copy(status = TaskStatus.READY)
                            updatedMap[candidate.id] = readyProgress
                            newlyUnlocked.add(readyProgress)
                        }
                    }
                }

                val clueEntry = ClueEntry(
                    taskId = taskDef.id,
                    stationName = taskDef.stationName,
                    title = taskDef.clueTitle,
                    content = taskDef.clueContent,
                    discoveredAtMillis = now
                )

                val isScenarioCompleted = scenario.rootGroup.isCompleted(updatedMap)
                val newTotalScore = updatedMap.values.sumOf { it.earnedScore }

                // Önce atomik kayıt; hata fırlarsa hiçbir olay yayımlanmaz
                repository.recordTaskCompletion(
                    sessionId = sessionId,
                    completedProgress = action.updatedProgress,
                    unlockedProgressList = newlyUnlocked,
                    clueEntry = clueEntry,
                    isScenarioCompleted = isScenarioCompleted,
                    completedAtMillis = now
                )

                // Kayıt başarılı olduktan sonra Observer olaylarını yayımla
                eventManager.publish(
                    GameEvent.TaskCompleted(
                        sessionId = sessionId,
                        taskId = taskDef.id,
                        taskTitle = taskDef.title,
                        earnedScore = action.earnedScore,
                        totalSessionScore = newTotalScore,
                        timestampMillis = now
                    )
                )
                eventManager.publish(
                    GameEvent.ClueDiscovered(
                        sessionId = sessionId,
                        clue = clueEntry,
                        timestampMillis = now
                    )
                )
                newlyUnlocked.forEach { unlocked ->
                    val unlockedTitle = scenario.tasksById[unlocked.taskId]?.title ?: unlocked.taskId
                    eventManager.publish(
                        GameEvent.TaskUnlocked(
                            sessionId = sessionId,
                            taskId = unlocked.taskId,
                            taskTitle = unlockedTitle,
                            timestampMillis = now
                        )
                    )
                }
                if (isScenarioCompleted) {
                    eventManager.publish(
                        GameEvent.ScenarioCompleted(
                            sessionId = sessionId,
                            scenarioId = scenario.id,
                            finalScore = newTotalScore,
                            timestampMillis = now
                        )
                    )
                }

                EngineOutcome.AnswerAccepted(
                    taskId = taskDef.id,
                    earnedScore = action.earnedScore,
                    totalSessionScore = newTotalScore,
                    discoveredClue = clueEntry,
                    newlyUnlockedTaskIds = newlyUnlocked.map { it.taskId },
                    scenarioCompleted = isScenarioCompleted,
                    message = action.message
                )
            }

            is TaskActionResult.AlreadyCompleted -> EngineOutcome.AlreadyCompletedInfo(
                taskId = taskId,
                earnedScore = action.currentProgress.earnedScore,
                message = action.message
            )

            is TaskActionResult.Rejected -> EngineOutcome.Error(
                message = action.reason,
                unmetPrerequisiteIds = action.unmetPrerequisiteIds
            )

            else -> EngineOutcome.Error("Beklenmeyen durum geçişi.")
        }
    }

    suspend fun requestHint(
        sessionId: String,
        scenario: Scenario,
        taskId: String,
        hintIndex: Int
    ): EngineOutcome {
        val taskDef = scenario.tasksById[taskId]
            ?: return EngineOutcome.Error("Görev bulunamadı: $taskId")

        val session = repository.getSessionById(sessionId)
            ?: return EngineOutcome.Error("Aktif oyun oturumu bulunamadı.")

        val progress = session.taskProgressMap[taskId]
            ?: return EngineOutcome.Error("Görev ilerleme kaydı bulunamadı: $taskId")

        val unmetPrereqs = findUnmetPrerequisites(taskDef.prerequisiteIds, session.taskProgressMap)
        val now = clock()
        val context = TaskContext(
            definition = taskDef,
            progress = progress,
            unmetPrerequisiteIds = unmetPrereqs,
            nowMillis = now
        )

        return when (val action = context.requestHint(hintIndex)) {
            is TaskActionResult.HintProvided -> {
                if (!action.wasAlreadyUnlocked) {
                    repository.saveTaskProgress(sessionId, action.updatedProgress)
                    eventManager.publish(
                        GameEvent.HintUnlocked(
                            sessionId = sessionId,
                            taskId = taskId,
                            hintIndex = hintIndex,
                            timestampMillis = now
                        )
                    )
                }
                EngineOutcome.HintDelivered(
                    taskId = taskId,
                    hint = action.hint,
                    wasAlreadyUnlocked = action.wasAlreadyUnlocked
                )
            }

            is TaskActionResult.Rejected -> EngineOutcome.Error(
                message = action.reason,
                unmetPrerequisiteIds = action.unmetPrerequisiteIds
            )

            else -> EngineOutcome.Error("İpucu isteği işlenemedi.")
        }
    }

    private fun findUnmetPrerequisites(
        prerequisiteIds: Set<String>,
        progressMap: Map<String, TaskProgress>
    ): Set<String> = prerequisiteIds.filter { prereqId ->
        progressMap[prereqId]?.status != TaskStatus.COMPLETED
    }.toSet()
}