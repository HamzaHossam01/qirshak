package com.qirshak.app.domain.importer

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class ImportBytesTest {

    private fun bytes(vararg v: Int): ByteArray = ByteArray(v.size) { v[it].toByte() }

    @Test
    fun jpegIsImage() {
        assertTrue(ImportBytes.isImage(bytes(0xFF, 0xD8, 0xFF, 0xE0, 0x00, 0x10)))
    }

    @Test
    fun pngIsImage() {
        assertTrue(ImportBytes.isImage(bytes(0x89, 0x50, 0x4E, 0x47, 0x0D, 0x0A, 0x1A, 0x0A)))
    }

    @Test
    fun textAndSpreadsheetAreNotImages() {
        assertFalse(ImportBytes.isImage("التاريخ,المبلغ\n2026-01-01,120".toByteArray()))
        assertFalse(ImportBytes.isImage(bytes(0x50, 0x4B, 0x03, 0x04, 0x14, 0x00)))
        assertFalse(ImportBytes.isImage(ByteArray(0)))
        assertFalse(ImportBytes.isImage(bytes(0xFF)))
    }

    @Test
    fun zipAndOldExcelAndPdfSniffedFromBytes() {
        assertTrue(ImportBytes.isZip(bytes(0x50, 0x4B, 0x03, 0x04, 0x14, 0x00)))
        assertFalse(ImportBytes.isZip(bytes(0x50, 0x4B, 0x05, 0x06)))
        assertTrue(ImportBytes.isOldExcel(bytes(0xD0, 0xCF, 0x11, 0xE0, 0xA1, 0xB1, 0x1A, 0xE1, 0x00)))
        assertFalse(ImportBytes.isOldExcel(bytes(0xD0, 0xCF)))
        assertTrue(ImportBytes.isPdf("%PDF-1.7".toByteArray()))
        assertFalse(ImportBytes.isPdf("PDF".toByteArray()))
    }

    @Test
    fun sampleSizeKeepsLongestSideUnderTheLimit() {
        assertEquals(1, ImportBytes.sampleSizeFor(1600, 1200, 2000))
        assertEquals(2, ImportBytes.sampleSizeFor(3000, 2000, 2000))
        assertEquals(4, ImportBytes.sampleSizeFor(8000, 6000, 2000))
        assertEquals(1, ImportBytes.sampleSizeFor(0, 0, 2000))
        assertEquals(1, ImportBytes.sampleSizeFor(4000, 3000, 0))
        val sample = ImportBytes.sampleSizeFor(4032, 3024, 2000)
        assertTrue(4032 / sample <= 2000)
        assertTrue(4032 / (sample / 2) > 2000)
    }
}
