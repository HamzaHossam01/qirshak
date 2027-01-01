package com.qirshak.app

import android.app.Application
import android.content.Context
import androidx.test.core.app.ApplicationProvider
import com.qirshak.app.core.util.OnboardingGuards
import com.qirshak.app.data.preferences.PreferencesRepository
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

/** شاشة الأذونات والشرح القصير: كل واحدة بتظهر مرة واحدة، والحارس محفوظ على الجهاز. */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36], application = Application::class)
class OnboardingGuardsTest {

    @Test
    fun `the permissions welcome screen is shown once`() {
        val context: Context = ApplicationProvider.getApplicationContext()
        assertFalse("أول تشغيل: لسه ما اتفرجتش", OnboardingGuards.permissionsIntroDone(context))
        OnboardingGuards.markPermissionsIntroDone(context)
        assertTrue("اتحفظت", OnboardingGuards.permissionsIntroDone(context))
    }

    @Test
    fun `the short feature tutorial is shown once`() = runBlocking {
        val context: Context = ApplicationProvider.getApplicationContext()
        val store = testPreferencesStore(context)
        val repo = PreferencesRepository(context, store)
        repo.clearAll()
        assertFalse("أول تشغيل", repo.getSnapshot().tutorialCompleted)
        repo.setTutorialCompleted(true)
        assertTrue("اتحفظت", PreferencesRepository(context, store).getSnapshot().tutorialCompleted)
    }
}
