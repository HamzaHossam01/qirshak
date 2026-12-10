package com.qirshak.app.domain.parser

import com.qirshak.app.core.util.NumberFormatter
import com.qirshak.app.data.local.entity.CategoryRuleEntity
import com.qirshak.app.data.local.entity.TransactionType
import com.qirshak.app.domain.categorizer.RuleEngine
import java.time.LocalDate
import java.time.ZoneId
import kotlin.math.roundToLong

class VoiceCommandParser(
    private val categorizer: SmartCategorizer = SmartCategorizer(),
) {

    private val incomeCues = listOf(
        "استلمت", "قبضت", "جالي", "اتحولي", "مرتب", "راتب", "دخل", "إيداع", "ايداع", "حوالة"
    )

    private val noiseWords = setOf(
        "دفعت", "صرفت", "اشتريت", "حولت", "استلمت", "قبضت", "جالي", "اتحولي",
        "جنيه", "جنيهات", "قرش", "قروش", "بـ", "على", "في", "من", "النهاردة",
        "امبارح", "إمبارح", "اليوم", "أمس", "و", "ب", "ل"
    )

    private val numberWords = mapOf(
        "صفر" to 0.0,
        "واحد" to 1.0, "واحدة" to 1.0,
        "اتنين" to 2.0, "اثنين" to 2.0, "تنين" to 2.0,
        "تلاتة" to 3.0, "ثلاثة" to 3.0, "تلات" to 3.0,
        "أربعة" to 4.0, "اربعة" to 4.0, "اربع" to 4.0, "أربع" to 4.0,
        "خمسة" to 5.0, "خمس" to 5.0,
        "ستة" to 6.0, "ست" to 6.0,
        "سبعة" to 7.0, "سبع" to 7.0,
        "تمانية" to 8.0, "ثمانية" to 8.0, "تمن" to 8.0,
        "تسعة" to 9.0, "تسع" to 9.0,
        "عشرة" to 10.0, "عشر" to 10.0,
        "حداشر" to 11.0, "أحد عشر" to 11.0,
        "اتناشر" to 12.0, "اثنا عشر" to 12.0,
        "تلتاشر" to 13.0, "أربعتاشر" to 14.0, "خمستاشر" to 15.0,
        "ستاشر" to 16.0, "سبعتاشر" to 17.0, "تمنتاشر" to 18.0, "تسعتاشر" to 19.0,
        "عشرين" to 20.0,
        "تلاتين" to 30.0, "ثلاثين" to 30.0,
        "أربعين" to 40.0, "اربعين" to 40.0,
        "خمسين" to 50.0,
        "ستين" to 60.0,
        "سبعين" to 70.0,
        "تمانين" to 80.0, "ثمانين" to 80.0,
        "تسعين" to 90.0,
        "مية" to 100.0, "مائة" to 100.0, "مئة" to 100.0,
        "ميتين" to 200.0, "مائتين" to 200.0,
        "تلتماية" to 300.0, "تلتمية" to 300.0, "ثلاثمائة" to 300.0,
        "ربعمية" to 400.0, "ربعماية" to 400.0, "أربعمائة" to 400.0,
        "خمسمية" to 500.0, "خمسماية" to 500.0, "خمسمائة" to 500.0,
        "ستمية" to 600.0, "ستماية" to 600.0, "ستمائة" to 600.0,
        "سبعمية" to 700.0, "سبعماية" to 700.0, "سبعمائة" to 700.0,
        "تمنمية" to 800.0, "تمنماية" to 800.0, "ثمانمائة" to 800.0,
        "تسعمية" to 900.0, "تسعماية" to 900.0, "تسعمائة" to 900.0,
        "ألف" to 1000.0, "الف" to 1000.0,
        "ألفين" to 2000.0, "الفين" to 2000.0,
        "مليون" to 1_000_000.0,
    )

    private val thousandMultipliers = setOf("ألف", "الف", "تلاف", "آلاف", "الاف")
    private val fractionWords = mapOf(
        "نص" to 0.5,
        "نصف" to 0.5,
        "ونص" to 0.5,
        "ونصف" to 0.5,
        "ربع" to 0.25,
        "وربع" to 0.25,
        "تلت" to 0.33,
        "وتلت" to 0.33,
        "تلات تربع" to 0.75,
    )

    private val numericRegex = Regex("""([0-9]+(?:,[0-9]{3})*(?:\.[0-9]{1,2})?|[0-9]+(?:[.,][0-9]{1,2})?)""")

    fun parse(
        transcript: String,
        rules: List<CategoryRuleEntity> = emptyList(),
        referenceDate: LocalDate = LocalDate.now(),
        zoneId: ZoneId = ZoneId.systemDefault(),
    ): VoiceParseResult {
        val raw = transcript.trim()
        val normalized = NumberFormatter.normalizeToLatinDigits(raw)
        val lower = normalized.lowercase()

        val type = if (incomeCues.any { lower.contains(it) }) {
            TransactionType.INCOME
        } else {
            TransactionType.EXPENSE
        }

        val timestamp = when {
            lower.contains("إمبارح") || lower.contains("امبارح") || lower.contains("أمس") -> {
                referenceDate.minusDays(1).atTime(12, 0).atZone(zoneId).toInstant().toEpochMilli()
            }
            else -> System.currentTimeMillis()
        }

        val amountDouble = extractNumericAmount(normalized) ?: extractSpokenArabicNumber(lower)
        val amountMinor = amountDouble?.let { (it * 100.0).roundToLong() }

        val description = extractDescription(normalized)
        val categoryId = RuleEngine.matchCategory(description, rules)
            ?: RuleEngine.matchCategory(raw, rules)
            ?: categorizer.suggestFromDictionary("$description $lower", type)

        return VoiceParseResult(
            amountMinor = amountMinor,
            type = type,
            merchantOrDescription = description.ifBlank { if (type == TransactionType.INCOME) "دخل" else "مصروف صوتي" },
            suggestedCategoryId = categoryId,
            timestampMillis = timestamp,
            rawTranscript = raw,
        )
    }

    private fun extractNumericAmount(normalized: String): Double? {
        val match = numericRegex.find(normalized) ?: return null
        val base = NumberFormatter.normalizeDecimalSeparators(match.groupValues[1]).toDoubleOrNull()
            ?: return null
        val after = normalized.substring(match.range.last + 1).trim()
        val fractionAdd = when {
            after.startsWith("جنيه ونص") || after.contains("جنيه ونصف") -> 0.5
            after.startsWith("جنيه وربع") -> 0.25
            after.startsWith("ونص") || after.startsWith("ونصف") -> fractionalAddition(base, 0.5)
            after.startsWith("وربع") -> fractionalAddition(base, 0.25)
            else -> 0.0
        }
        return base + fractionAdd
    }

    fun extractSpokenArabicNumber(text: String): Double? {
        val tokens = text
            .replace("،", " ")
            .replace(".", " ")
            .split(Regex("""\s+"""))
            .filter { it.isNotBlank() }

        var total = 0.0
        var current = 0.0
        var foundAny = false
        var lastUnitScale = 1.0

        for (rawToken in tokens) {
            val stripped = if (rawToken.startsWith("و") && rawToken.length > 2 &&
                !numberWords.containsKey(rawToken) && !fractionWords.containsKey(rawToken)
            ) {
                rawToken.substring(1)
            } else {
                rawToken
            }

            when {
                fractionWords.containsKey(rawToken) -> {
                    val frac = fractionWords.getValue(rawToken)
                    if (foundAny) {
                        val addition = fractionalAddition(lastUnitScale.takeIf { it >= 100 } ?: current, frac)
                        current += addition
                    }
                }
                fractionWords.containsKey(stripped) -> {
                    val frac = fractionWords.getValue(stripped)
                    if (foundAny) {
                        val addition = fractionalAddition(lastUnitScale.takeIf { it >= 100 } ?: current, frac)
                        current += addition
                    }
                }
                thousandMultipliers.contains(stripped) -> {
                    foundAny = true
                    val multiplier = if (current > 0.0) current else 1.0
                    total += multiplier * 1000.0
                    current = 0.0
                    lastUnitScale = 1000.0
                }
                stripped == "مليون" -> {
                    foundAny = true
                    val multiplier = if (current > 0.0) current else 1.0
                    total += multiplier * 1_000_000.0
                    current = 0.0
                    lastUnitScale = 1_000_000.0
                }
                numberWords.containsKey(stripped) -> {
                    foundAny = true
                    val value = numberWords.getValue(stripped)
                    current += value
                    if (value >= 100.0) lastUnitScale = value
                }
            }
        }
        val result = total + current
        return if (foundAny && result > 0.0) result else null
    }

    private fun fractionalAddition(scaleBase: Double, fraction: Double): Double = when {
        scaleBase >= 1000.0 -> 1000.0 * fraction
        scaleBase >= 100.0 && scaleBase % 100.0 == 0.0 -> 100.0 * fraction
        else -> fraction
    }

    private fun extractDescription(normalized: String): String {
        val withoutNumbers = numericRegex.replace(normalized, " ")
            .replace("بـ", " ")
        val words = withoutNumbers.split(Regex("""\s+""")).mapNotNull { w ->
            var clean = w.trim()
            if (clean.startsWith("بـ")) clean = clean.removePrefix("بـ")
            if (clean.isEmpty()) return@mapNotNull null
            val noPrefix = if (clean.startsWith("و") && clean.length > 2) clean.substring(1) else clean
            val isNoise = clean in noiseWords ||
                numberWords.containsKey(clean) ||
                numberWords.containsKey(noPrefix) ||
                thousandMultipliers.contains(clean) ||
                thousandMultipliers.contains(noPrefix) ||
                fractionWords.containsKey(clean) ||
                fractionWords.containsKey(noPrefix)
            if (isNoise) null else clean
        }
        return words.joinToString(" ").trim().take(60)
    }
}
