package com.qirshak.app.domain.parser

import com.qirshak.app.data.local.entity.CategoryRuleEntity
import com.qirshak.app.data.local.entity.TransactionType
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.LocalDate
import java.time.ZoneId

class VoiceCommandParserTest {

    private val parser = VoiceCommandParser()

    @Test
    fun `extracts amount, expense type, preposition description, and applies RuleEngine override`() {
        val customRules = listOf(
            CategoryRuleEntity(id = 1, pattern = "كارفور", matchType = "CONTAINS", categoryId = 10L),
        )
        val res = parser.parse("اشتريت حاجات من كارفور بـ 250 جنيه", rules = customRules)
        assertEquals(25_000L, res.amountMinor)
        assertEquals(TransactionType.EXPENSE, res.type)
        assertTrue(res.merchantOrDescription.contains("كارفور"))
        assertEquals(10L, res.suggestedCategoryId)
    }

    @Test
    fun `parses comma thousand separator and half fraction in voice command`() {
        val res = parser.parse("دفعت 1,500 جنيه ونص على صيانة")
        assertEquals(150_050L, res.amountMinor)
        assertEquals(TransactionType.EXPENSE, res.type)
        assertTrue(res.merchantOrDescription.contains("صيانة"))
    }

    @Test
    fun `parses spoken Arabic thousands and income cue accurately`() {
        val ref = LocalDate.of(2026, 6, 10)
        val zone = ZoneId.of("Africa/Cairo")
        val res = parser.parse("جالي تحويل ألفين جنيه من عميل إمبارح", referenceDate = ref, zoneId = zone)
        assertEquals(200_000L, res.amountMinor)
        assertEquals(TransactionType.INCOME, res.type)
        val parsedDate = java.time.Instant.ofEpochMilli(res.timestampMillis).atZone(zone).toLocalDate()
        assertEquals(ref.minusDays(1), parsedDate)
    }
}
