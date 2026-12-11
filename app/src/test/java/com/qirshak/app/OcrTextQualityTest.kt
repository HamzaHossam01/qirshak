package com.qirshak.app

import com.qirshak.app.domain.ocr.OcrTextQuality
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class OcrTextQualityTest {

    @Test
    fun digitsAndPunctuationAloneAreNotReadableText() {
        assertFalse(OcrTextQuality.hasEnoughText("12.50 3 45.00 ---"))
        assertFalse(OcrTextQuality.hasEnoughText(null))
        assertFalse(OcrTextQuality.hasEnoughText(""))
    }

    @Test
    fun aReceiptWithArabicNamesCounts() {
        assertTrue(OcrTextQuality.hasEnoughText("سوبر ماركت النور\nطماطم 30.00"))
    }

    @Test
    fun aLatinReceiptCounts() {
        assertTrue(OcrTextQuality.hasEnoughText("Metro Market\nTomato 30.00"))
    }

    @Test
    fun aFewStrayLettersAreNotEnough() {
        assertFalse(OcrTextQuality.hasEnoughText("12 3 kg 45.00"))
        assertEquals(2, OcrTextQuality.letterCount("12 3 kg 45.00"))
    }

    @Test
    fun theThresholdIsTunable() {
        assertTrue(OcrTextQuality.hasEnoughText("خبز", minLetters = 3))
        assertFalse(OcrTextQuality.hasEnoughText("خبز", minLetters = 5))
    }
}
