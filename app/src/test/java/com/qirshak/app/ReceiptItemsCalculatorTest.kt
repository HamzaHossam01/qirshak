package com.qirshak.app

import com.qirshak.app.domain.receipt.ReceiptItemDraft
import com.qirshak.app.domain.receipt.ReceiptItemsCalculator
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class ReceiptItemsCalculatorTest {

    @Test
    fun parsesPricesInTheWaysPeopleTypeThem() {
        assertEquals(1200L, ReceiptItemsCalculator.parsePriceMinor("12"))
        assertEquals(1250L, ReceiptItemsCalculator.parsePriceMinor("12.5"))
        assertEquals(1250L, ReceiptItemsCalculator.parsePriceMinor("12,50"))
        assertEquals(700L, ReceiptItemsCalculator.parsePriceMinor(" 7 "))
        assertEquals(5L, ReceiptItemsCalculator.parsePriceMinor("0.05"))
    }

    @Test
    fun rejectsWhatIsNotAPrice() {
        assertNull(ReceiptItemsCalculator.parsePriceMinor(""))
        assertNull(ReceiptItemsCalculator.parsePriceMinor("abc"))
        assertNull(ReceiptItemsCalculator.parsePriceMinor("1.2.3"))
        assertNull(ReceiptItemsCalculator.parsePriceMinor("-4"))
        assertNull(ReceiptItemsCalculator.parsePriceMinor("١٢")) // arabic-indic digits are typed in the amount field, not here
    }

    @Test
    fun sumsOnlyTheLinesThatHaveAPrice() {
        val items = listOf(
            ReceiptItemDraft(name = "طماطم", quantityText = "2", priceText = "30"),
            ReceiptItemDraft(name = "لبن", priceText = "18.50"),
            ReceiptItemDraft(name = "لسه بكتبه", priceText = ""),
        )
        assertEquals(4850L, ReceiptItemsCalculator.sumMinor(items))
    }

    @Test
    fun differenceIsSignedFromTheLines() {
        assertEquals(0L, ReceiptItemsCalculator.differenceMinor(4850L, 4850L))
        assertEquals(150L, ReceiptItemsCalculator.differenceMinor(5000L, 4850L))
        assertEquals(-250L, ReceiptItemsCalculator.differenceMinor(4600L, 4850L))
    }

    @Test
    fun toInputsDropsEmptyRowsAndKeepsOrder() {
        val items = listOf(
            ReceiptItemDraft(name = "طماطم", quantityText = "2", priceText = "30"),
            ReceiptItemDraft(name = "", priceText = ""),
            ReceiptItemDraft(name = "لبن", quantityText = "", priceText = "18.5"),
        )
        val inputs = ReceiptItemsCalculator.toInputs(items)
        assertEquals(2, inputs.size)
        assertEquals("طماطم", inputs[0].name)
        assertEquals(2.0, inputs[0].quantity!!, 0.0001)
        assertEquals(3000L, inputs[0].lineTotalMinor)
        assertEquals("لبن", inputs[1].name)
        assertNull(inputs[1].quantity)
        assertEquals(1850L, inputs[1].lineTotalMinor)
    }

    @Test
    fun draftsRoundTripThroughStoredLines() {
        val inputs = ReceiptItemsCalculator.toInputs(
            listOf(
                ReceiptItemDraft(name = "جبنة", quantityText = "0.5", priceText = "62.75"),
                ReceiptItemDraft(name = "خبز", priceText = "10"),
            ),
        )
        val drafts = ReceiptItemsCalculator.toDrafts(inputs)
        assertEquals("جبنة", drafts[0].name)
        assertEquals("0.5", drafts[0].quantityText)
        assertEquals("62.75", drafts[0].priceText)
        assertEquals("10", drafts[1].priceText)
        assertEquals("", drafts[1].quantityText)
    }

    @Test
    fun aLineNeedsBothANameAndAPriceToCount() {
        assertTrue(ReceiptItemsCalculator.isComplete(ReceiptItemDraft(name = "خبز", priceText = "10")))
        assertTrue(!ReceiptItemsCalculator.isComplete(ReceiptItemDraft(name = "خبز", priceText = "")))
        assertTrue(!ReceiptItemsCalculator.isComplete(ReceiptItemDraft(name = "", priceText = "10")))
    }

    @Test
    fun formatsMinorUnitsForTheFooter() {
        assertEquals("10", ReceiptItemsCalculator.formatMinor(1000L))
        assertEquals("10.50", ReceiptItemsCalculator.formatMinor(1050L))
        assertEquals("0.05", ReceiptItemsCalculator.formatMinor(5L))
    }
}
