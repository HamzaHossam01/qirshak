package com.qirshak.app.domain.ocr

import org.junit.Assert.assertEquals
import org.junit.Test

class OcrTextOrderTest {

    @Test
    fun `arabic line comes back in reading order`() {
        // ده نص طالع فعلاً من الموديل على صورة حمزة (ترتيب بصري).
        assertEquals(
            "97 جم من بطاقة الائتمان رقم",
            OcrTextOrder.toLogical("مقر نامتئالا ةقاطب نم مج 97"),
        )
    }

    @Test
    fun `latin and numbers are left alone`() {
        assertEquals("NORTHERN REGION", OcrTextOrder.toLogical("NORTHERN REGION"))
        assertEquals("19623", OcrTextOrder.toLogical("19623"))
        assertEquals("", OcrTextOrder.toLogical(""))
    }

    @Test
    fun `mixed line keeps the number on the right side`() {
        assertEquals(
            "المتاح 13545.27 جم",
            OcrTextOrder.toLogical("مج 13545.27 حاتملا"),
        )
    }
}
