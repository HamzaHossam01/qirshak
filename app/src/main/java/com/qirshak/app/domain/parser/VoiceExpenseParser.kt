package com.qirshak.app.domain.parser

import com.qirshak.app.data.local.entity.CategoryRuleEntity
import com.qirshak.app.data.local.entity.TransactionType
import java.time.LocalDate
import java.time.ZoneId

data class VoiceParseResult(
    val amountMinor: Long?,
    val type: TransactionType,
    val merchantOrDescription: String,
    val suggestedCategoryId: Long,
    val timestampMillis: Long,
    val rawTranscript: String,
)

class VoiceExpenseParser(
    private val categorizer: SmartCategorizer = SmartCategorizer(),
) {
    private val commandParser = VoiceCommandParser(categorizer)

    fun parse(
        transcript: String,
        referenceDate: LocalDate = LocalDate.now(),
        zoneId: ZoneId = ZoneId.systemDefault(),
    ): VoiceParseResult = commandParser.parse(
        transcript = transcript,
        rules = emptyList(),
        referenceDate = referenceDate,
        zoneId = zoneId,
    )

    fun parse(
        transcript: String,
        rules: List<CategoryRuleEntity>,
        referenceDate: LocalDate = LocalDate.now(),
        zoneId: ZoneId = ZoneId.systemDefault(),
    ): VoiceParseResult = commandParser.parse(
        transcript = transcript,
        rules = rules,
        referenceDate = referenceDate,
        zoneId = zoneId,
    )

    fun extractSpokenArabicNumber(text: String): Double? =
        commandParser.extractSpokenArabicNumber(text)
}
