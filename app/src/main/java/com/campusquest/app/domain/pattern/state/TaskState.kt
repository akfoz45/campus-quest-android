package com.campusquest.app.domain.pattern.state

import com.campusquest.app.domain.engine.ScoreCalculator
import com.campusquest.app.domain.model.Hint
import com.campusquest.app.domain.model.TaskDefinition
import com.campusquest.app.domain.model.TaskProgress
import com.campusquest.app.domain.model.TaskStatus

sealed interface TaskActionResult {
    data class Started(
        val updatedProgress: TaskProgress,
        val message: String
    ) : TaskActionResult

    data class AlreadyInProgress(
        val currentProgress: TaskProgress,
        val message: String
    ) : TaskActionResult

    data class CorrectAnswer(
        val updatedProgress: TaskProgress,
        val earnedScore: Int,
        val message: String
    ) : TaskActionResult

    data class WrongAnswer(
        val updatedProgress: TaskProgress,
        val message: String
    ) : TaskActionResult

    data class HintProvided(
        val updatedProgress: TaskProgress,
        val hint: Hint,
        val wasAlreadyUnlocked: Boolean
    ) : TaskActionResult

    data class AlreadyCompleted(
        val currentProgress: TaskProgress,
        val message: String
    ) : TaskActionResult

    data class Rejected(
        val reason: String,
        val unmetPrerequisiteIds: Set<String> = emptySet()
    ) : TaskActionResult
}

/**
 * State Deseni (Context): Görevin anlık durum nesnesini tutar ve eylemleri ona devreder.
 */
class TaskContext(
    val definition: TaskDefinition,
    val progress: TaskProgress,
    val unmetPrerequisiteIds: Set<String> = emptySet(),
    val nowMillis: Long = System.currentTimeMillis()
) {
    val state: TaskState = TaskStateFactory.fromStatus(progress.status)

    fun scanStation(): TaskActionResult = state.onStationScanned(this)
    fun submitAnswer(answer: String): TaskActionResult = state.onSubmitAnswer(this, answer)
    fun requestHint(hintIndex: Int): TaskActionResult = state.onRequestHint(this, hintIndex)
}

/**
 * State Deseni (State): Her görev durumunda izin verilen eylemleri tanımlar.
 */
interface TaskState {
    val status: TaskStatus
    fun onStationScanned(context: TaskContext): TaskActionResult
    fun onSubmitAnswer(context: TaskContext, answer: String): TaskActionResult
    fun onRequestHint(context: TaskContext, hintIndex: Int): TaskActionResult
}

object TaskStateFactory {
    fun fromStatus(status: TaskStatus): TaskState = when (status) {
        TaskStatus.LOCKED -> LockedState
        TaskStatus.READY -> ReadyState
        TaskStatus.IN_PROGRESS -> InProgressState
        TaskStatus.COMPLETED -> CompletedState
    }
}

object LockedState : TaskState {
    override val status: TaskStatus = TaskStatus.LOCKED

    override fun onStationScanned(context: TaskContext): TaskActionResult =
        TaskActionResult.Rejected(
            reason = "Bu görev kilitli. Önce şu önkoşulları tamamlamalısınız: ${context.unmetPrerequisiteIds.joinToString(", ")}",
            unmetPrerequisiteIds = context.unmetPrerequisiteIds
        )

    override fun onSubmitAnswer(context: TaskContext, answer: String): TaskActionResult =
        TaskActionResult.Rejected(
            reason = "Kilitli bir göreve cevap gönderilemez.",
            unmetPrerequisiteIds = context.unmetPrerequisiteIds
        )

    override fun onRequestHint(context: TaskContext, hintIndex: Int): TaskActionResult =
        TaskActionResult.Rejected(
            reason = "Kilitli görevde ipucu kullanılamaz.",
            unmetPrerequisiteIds = context.unmetPrerequisiteIds
        )
}

object ReadyState : TaskState {
    override val status: TaskStatus = TaskStatus.READY

    override fun onStationScanned(context: TaskContext): TaskActionResult {
        val updated = context.progress.copy(status = TaskStatus.IN_PROGRESS)
        return TaskActionResult.Started(
            updatedProgress = updated,
            message = "${context.definition.stationName} istasyonu doğrulandı. Görev başlatıldı!"
        )
    }

    override fun onSubmitAnswer(context: TaskContext, answer: String): TaskActionResult =
        TaskActionResult.Rejected(
            reason = "Cevap göndermeden önce istasyon QR kodunu tarayarak görevi başlatmalısınız."
        )

    override fun onRequestHint(context: TaskContext, hintIndex: Int): TaskActionResult =
        TaskActionResult.Rejected(
            reason = "İpuçları yalnızca görev başlatıldıktan sonra kullanılabilir."
        )
}

object InProgressState : TaskState {
    override val status: TaskStatus = TaskStatus.IN_PROGRESS

    override fun onStationScanned(context: TaskContext): TaskActionResult =
        TaskActionResult.AlreadyInProgress(
            currentProgress = context.progress,
            message = "Görev zaten devam ediyor. Mevcut ilerlemeniz korundu."
        )

    override fun onSubmitAnswer(context: TaskContext, answer: String): TaskActionResult {
        val isCorrect = context.definition.validationStrategy.validate(answer)
        if (isCorrect) {
            val score = ScoreCalculator.calculate(
                distinctHintsUsed = context.progress.usedHintIndices.size,
                wrongAttempts = context.progress.wrongAttempts
            )
            val completedProgress = context.progress.copy(
                status = TaskStatus.COMPLETED,
                earnedScore = score,
                completedAtMillis = context.nowMillis
            )
            return TaskActionResult.CorrectAnswer(
                updatedProgress = completedProgress,
                earnedScore = score,
                message = "Doğru cevap! $score puan kazandınız ve yeni bir ipucu keşfettiniz."
            )
        } else {
            val failedProgress = context.progress.copy(
                wrongAttempts = context.progress.wrongAttempts + 1
            )
            return TaskActionResult.WrongAnswer(
                updatedProgress = failedProgress,
                message = "Yanlış cevap. Tekrar deneyin (Yanlış deneme: ${failedProgress.wrongAttempts})."
            )
        }
    }

    override fun onRequestHint(context: TaskContext, hintIndex: Int): TaskActionResult {
        val hint = context.definition.hints.find { it.index == hintIndex }
            ?: return TaskActionResult.Rejected("Geçersiz ipucu numarası: $hintIndex.")

        val alreadyUsed = hintIndex in context.progress.usedHintIndices
        if (alreadyUsed) {
            return TaskActionResult.HintProvided(
                updatedProgress = context.progress,
                hint = hint,
                wasAlreadyUnlocked = true
            )
        }

        val updated = context.progress.copy(
            usedHintIndices = context.progress.usedHintIndices + hintIndex
        )
        return TaskActionResult.HintProvided(
            updatedProgress = updated,
            hint = hint,
            wasAlreadyUnlocked = false
        )
    }
}

object CompletedState : TaskState {
    override val status: TaskStatus = TaskStatus.COMPLETED

    override fun onStationScanned(context: TaskContext): TaskActionResult =
        TaskActionResult.AlreadyCompleted(
            currentProgress = context.progress,
            message = "Bu görev zaten ${context.progress.earnedScore} puanla tamamlandı. Tekrar ödül verilmez."
        )

    override fun onSubmitAnswer(context: TaskContext, answer: String): TaskActionResult =
        TaskActionResult.AlreadyCompleted(
            currentProgress = context.progress,
            message = "Bu görev zaten tamamlandı. Tekrar puan eklenmez."
        )

    override fun onRequestHint(context: TaskContext, hintIndex: Int): TaskActionResult {
        val hint = context.definition.hints.find { it.index == hintIndex }
            ?: return TaskActionResult.Rejected("Geçersiz ipucu numarası: $hintIndex.")

        return if (hintIndex in context.progress.usedHintIndices) {
            TaskActionResult.HintProvided(
                updatedProgress = context.progress,
                hint = hint,
                wasAlreadyUnlocked = true
            )
        } else {
            TaskActionResult.Rejected("Tamamlanmış bir görevde yeni ipucu açılamaz.")
        }
    }
}