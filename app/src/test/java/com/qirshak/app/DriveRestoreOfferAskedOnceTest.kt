package com.qirshak.app

import android.app.Application
import android.content.Context
import androidx.test.core.app.ApplicationProvider
import com.qirshak.app.data.preferences.PreferencesRepository
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

/** سؤال نسخة الدرايف بيتسأل مرة واحدة، وبعدها مفيش سؤال لوحده تاني. */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36], application = Application::class)
class DriveRestoreOfferAskedOnceTest {

    @Test
    fun `the answer is remembered`() = runBlocking {
        val context: Context = ApplicationProvider.getApplicationContext()
        val store = testPreferencesStore(context)
        val repo = PreferencesRepository(context, store)
        repo.clearAll()

        assertFalse("لسه ما اتسألش", repo.getSnapshot().driveRestoreOfferAnswered)

        repo.setDriveRestoreOfferAnswered(true)
        assertTrue("اتسأل واتحفظ", repo.getSnapshot().driveRestoreOfferAnswered)

        // وفي إعدادات جديدة اتفتحت من نفس الملف، القيمة بتفضل.
        val again = PreferencesRepository(context, store)
        assertTrue(again.getSnapshot().driveRestoreOfferAnswered)
    }
}
