package com.campusquest.app.domain.engine

sealed interface QrParseResult {
    data class Valid(val scenarioId: String, val taskId: String) : QrParseResult
    data class Invalid(val reason: String) : QrParseResult
}

/**
 * İstasyon kodlarını çözümler. Format: "CQ|<SCENARIO_ID>|<TASK_ID>"
 * QR kodları kesinlikle doğru cevabı içermez.
 */
object QrCodeParser {
    private const val PREFIX = "CQ"

    fun parse(rawCode: String): QrParseResult {
        val trimmed = rawCode.trim()
        if (trimmed.isEmpty()) {
            return QrParseResult.Invalid("QR kodu boş olamaz.")
        }

        val parts = trimmed.split("|")
        if (parts.size != 3 || parts[0].uppercase() != PREFIX) {
            return QrParseResult.Invalid(
                "Hatalı biçimlendirilmiş istasyon kodu. Beklenen format: CQ|SC01|T1"
            )
        }

        val scenarioId = parts[1].trim().uppercase()
        val taskId = parts[2].trim().uppercase()
        if (scenarioId.isEmpty() || taskId.isEmpty()) {
            return QrParseResult.Invalid("İstasyon kodunda senaryo veya görev bilgisi eksik.")
        }

        return QrParseResult.Valid(scenarioId = scenarioId, taskId = taskId)
    }
}