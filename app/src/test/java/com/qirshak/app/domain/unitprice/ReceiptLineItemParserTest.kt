package com.qirshak.app.domain.unitprice

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class ReceiptLineItemParserTest {

    @Test
    fun `reads arabic receipt lines with quantity and price`() {
        val text = """
            سوبر ماركت النور
            طماطم 2 كجم 30.00
            بطاطس 1.5 كجم 22.50
            الإجمالي 52.50
        """.trimIndent()
        val items = ReceiptLineItemParser.parse(text)
        assertEquals(2, items.size)
        assertEquals("طماطم", items[0].name)
        assertEquals(2.0, items[0].quantity!!, 0.001)
        assertEquals(3000L, items[0].lineTotalMinor)
        assertEquals("بطاطس", items[1].name)
        assertEquals(1.5, items[1].quantity!!, 0.001)
        assertEquals(2250L, items[1].lineTotalMinor)
    }

    @Test
    fun `total lines are never treated as items`() {
        val text = """
            Total 145.00
            VAT 10.00
            Cash 200.00
            Change 55.00
        """.trimIndent()
        assertTrue(ReceiptLineItemParser.parse(text).isEmpty())
    }

    @Test
    fun `english line without a unit keeps quantity blank`() {
        val items = ReceiptLineItemParser.parse("Tomato paste 12.75")
        assertEquals(1, items.size)
        assertEquals("Tomato paste", items[0].name)
        assertNull(items[0].quantity)
        assertEquals(1275L, items[0].lineTotalMinor)
    }

    @Test
    fun `english line with kg reads the quantity`() {
        val items = ReceiptLineItemParser.parse("Bananas 3 kg 45.00")
        assertEquals(1, items.size)
        assertEquals(3.0, items[0].quantity!!, 0.001)
        assertEquals(4500L, items[0].lineTotalMinor)
        assertEquals("Bananas", items[0].name)
    }

    @Test
    fun `thousand separators are parsed`() {
        val items = ReceiptLineItemParser.parse("Olive oil 1 L 1,250.00")
        assertEquals(1, items.size)
        assertEquals(125000L, items[0].lineTotalMinor)
        assertEquals(1.0, items[0].quantity!!, 0.001)
    }

    @Test
    fun `unreadable name stays null so the field is left blank`() {
        val items = ReceiptLineItemParser.parse("12 3 kg 45.00")
        assertEquals(1, items.size)
        assertNull(items[0].name)
        assertEquals(4500L, items[0].lineTotalMinor)
    }

    @Test
    fun `lines without a number are skipped`() {
        assertTrue(ReceiptLineItemParser.parse("مرحبا بكم في النور").isEmpty())
    }

    @Test
    fun `blank input returns nothing`() {
        assertTrue(ReceiptLineItemParser.parse("").isEmpty())
        assertTrue(ReceiptLineItemParser.parse("   \n  \n").isEmpty())
    }

    @Test
    fun `date and phone lines are skipped`() {
        val text = """
            12/05/2026 14:22
            Tel 0000 000 0000
            زيت 1 لتر 89.00
        """.trimIndent()
        val items = ReceiptLineItemParser.parse(text)
        assertEquals(1, items.size)
        assertEquals("زيت", items[0].name)
        assertEquals(8900L, items[0].lineTotalMinor)
    }

    @Test
    fun `unit hint is reported for the screen to preselect a chip`() {
        val items = ReceiptLineItemParser.parse("لبن 2 لتر 60.00")
        assertEquals(1, items.size)
        assertEquals("لتر", items[0].unitHint)
    }
}
