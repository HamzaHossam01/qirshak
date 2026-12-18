package com.qirshak.app

import com.qirshak.app.domain.update.AppUpdate
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

/** «ثبت التحديث» ميتعرضش تاني لنفس الملف، ولا لملف مش أحدث من المثبت. */
class UpdatePromptAskedOnceTest {

    @Test
    fun `an older or equal staged build is never offered`() {
        assertFalse(AppUpdate.shouldOfferStaged(stagedCode = 55, installedCode = 57, dismissedCode = 0))
        assertFalse(AppUpdate.shouldOfferStaged(stagedCode = 57, installedCode = 57, dismissedCode = 0))
    }

    @Test
    fun `a newer build is offered until it is dismissed`() {
        assertTrue(AppUpdate.shouldOfferStaged(stagedCode = 58, installedCode = 57, dismissedCode = 0))
        assertTrue(AppUpdate.shouldOfferStaged(stagedCode = 58, installedCode = 57, dismissedCode = 57))
        assertFalse(AppUpdate.shouldOfferStaged(stagedCode = 58, installedCode = 57, dismissedCode = 58))
    }
}
