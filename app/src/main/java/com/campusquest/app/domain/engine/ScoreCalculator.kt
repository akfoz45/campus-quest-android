package com.campusquest.app.domain.engine

import kotlin.math.max

/**
 * Görev puanlama kuralı: GörevPuanı = max(0, 100 - 10H - 5W)
 */
object ScoreCalculator {
    const val MAX_TASK_SCORE = 100
    const val HINT_PENALTY = 10
    const val WRONG_ANSWER_PENALTY = 5

    fun calculate(distinctHintsUsed: Int, wrongAttempts: Int): Int {
        require(distinctHintsUsed >= 0 && wrongAttempts >= 0) {
            "İpucu ve yanlış deneme sayıları negatif olamaz."
        }
        return max(
            0,
            MAX_TASK_SCORE - (HINT_PENALTY * distinctHintsUsed) - (WRONG_ANSWER_PENALTY * wrongAttempts)
        )
    }
}