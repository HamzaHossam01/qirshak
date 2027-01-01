package com.qirshak.app

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.PreferenceDataStoreFactory
import androidx.datastore.preferences.core.Preferences
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import java.io.File
import java.util.UUID

/**
 * متجر تفضيلات منفصل لكل حالة اختبار. المتجر العام في التطبيق بيفضل حي بين الاختبارات،
 * وبعد ما بيئة اختبار تخلص ملفه بيتمسح، فالتست اللي بعده بيفضل مستني قراءة ما بتيجيش.
 */
fun testPreferencesStore(context: Context): DataStore<Preferences> =
    PreferenceDataStoreFactory.create(
        scope = CoroutineScope(Dispatchers.IO + SupervisorJob()),
        produceFile = {
            File(context.filesDir, "test-prefs-${UUID.randomUUID()}.preferences_pb")
        },
    )
