package com.campusquest.app.domain.pattern.strategy

import kotlin.math.abs

/**
 * Strategy Deseni: Farklı görev cevap türlerinin doğrulama algoritmalarını
 * birbirinden bağımsız ve genişletilebilir biçimde tanımlar.
 */
interface AnswerValidationStrategy {
    fun validate(userInput: String): Boolean
    fun policyDescription(): String
}

class MultipleChoiceValidationStrategy(
    private val correctOption: String,
    private val ignoreCase: Boolean = true
) : AnswerValidationStrategy {

    override fun validate(userInput: String): Boolean {
        val normalizedInput = userInput.trim()
        if (normalizedInput.isEmpty()) return false
        return normalizedInput.equals(correctOption.trim(), ignoreCase = ignoreCase)
    }

    override fun policyDescription(): String =
        if (ignoreCase) "Baştaki/sondaki boşluklar yok sayılır; büyük/küçük harf duyarsızdır."
        else "Baştaki/sondaki boşluklar yok sayılır; büyük/küçük harf duyarlıdır."
}

class NumericValidationStrategy(
    private val expectedValue: Double,
    private val tolerance: Double = 0.01
) : AnswerValidationStrategy {

    init {
        require(tolerance >= 0.0) { "Sayısal tolerans negatif olamaz." }
    }

    override fun validate(userInput: String): Boolean {
        val normalized = userInput.trim().replace(',', '.')
        val parsed = normalized.toDoubleOrNull() ?: return false
        return abs(parsed - expectedValue) <= tolerance
    }

    override fun policyDescription(): String =
        "Sayısal cevaplarda baştaki/sondaki boşluklar yok sayılır; ±$tolerance tolerans uygulanır."
}

class ShortTextValidationStrategy(
    private val expectedAnswer: String,
    private val ignoreCase: Boolean = true
) : AnswerValidationStrategy {

    override fun validate(userInput: String): Boolean {
        val normalizedInput = userInput.trim()
        if (normalizedInput.isEmpty()) return false
        return normalizedInput.equals(expectedAnswer.trim(), ignoreCase = ignoreCase)
    }

    override fun policyDescription(): String =
        if (ignoreCase) "Baştaki/sondaki boşluklar yok sayılır; büyük/küçük harf duyarsızdır."
        else "Baştaki/sondaki boşluklar yok sayılır; büyük/küçük harf duyarlıdır."
}