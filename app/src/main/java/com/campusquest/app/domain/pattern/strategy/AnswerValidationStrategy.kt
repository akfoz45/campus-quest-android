package com.campusquest.app.domain.pattern.strategy

import java.util.Locale
import kotlin.math.abs

/**
 * Strategy Deseni: Farklı görev cevap türlerinin doğrulama algoritmalarını
 * birbirinden bağımsız ve genişletilebilir biçimde tanımlar.
 */
interface AnswerValidationStrategy {
    fun validate(userInput: String): Boolean
    fun policyDescription(): String
}

private fun String.equalsNormalized(expected: String, ignoreCase: Boolean): Boolean {
    val left = trim()
    val right = expected.trim()
    if (left.isEmpty()) return false
    if (!ignoreCase) return left == right
    if (left.equals(right, ignoreCase = true)) return true
    return left.foldForComparison() == right.foldForComparison()
}

/**
 * Türkçe ve İngilizce klavyelerde sık yaşanan I/İ/ı/i büyük-küçük harf farklarını
 * (örn. "ARSİV" vs "ARSIV") güvenli biçimde normalize eder.
 */
private fun String.foldForComparison(): String =
    replace('İ', 'I')
        .replace('ı', 'i')
        .lowercase(Locale.ROOT)

class MultipleChoiceValidationStrategy(
    private val correctOption: String,
    private val ignoreCase: Boolean = true
) : AnswerValidationStrategy {

    override fun validate(userInput: String): Boolean =
        userInput.equalsNormalized(correctOption, ignoreCase = ignoreCase)

    override fun policyDescription(): String =
        if (ignoreCase) "Baştaki/sondaki boşluklar yok sayılır; büyük/küçük harf duyarsızdır."
        else "Baştaki/sondaki boşluklar yok sayılır; büyük/küçük harf duyarlıdır."
}

class NumericValidationStrategy(
    private val expectedValue: Double,
    private val tolerance: Double = 0.01
) : AnswerValidationStrategy {

    init {
        require(expectedValue.isFinite()) { "Beklenen sayısal değer sonlu olmalıdır." }
        require(tolerance.isFinite() && tolerance >= 0.0) { "Sayısal tolerans negatif olmayan sonlu bir değer olmalıdır." }
    }

    override fun validate(userInput: String): Boolean {
        val normalized = userInput.trim().replace(',', '.')
        val parsed = normalized.toDoubleOrNull() ?: return false
        if (!parsed.isFinite()) return false
        return abs(parsed - expectedValue) <= tolerance
    }

    override fun policyDescription(): String =
        "Sayısal cevaplarda baştaki/sondaki boşluklar yok sayılır; virgül/nokta desteklenir ve ±$tolerance tolerans uygulanır."
}

class ShortTextValidationStrategy(
    private val expectedAnswer: String,
    private val ignoreCase: Boolean = true
) : AnswerValidationStrategy {

    override fun validate(userInput: String): Boolean =
        userInput.equalsNormalized(expectedAnswer, ignoreCase = ignoreCase)

    override fun policyDescription(): String =
        if (ignoreCase) "Baştaki/sondaki boşluklar yok sayılır; büyük/küçük harf duyarsızdır."
        else "Baştaki/sondaki boşluklar yok sayılır; büyük/küçük harf duyarlıdır."
}