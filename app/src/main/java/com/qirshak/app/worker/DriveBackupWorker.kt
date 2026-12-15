package com.qirshak.app.worker

import android.content.Context
import androidx.work.CoroutineWorker
import androidx.work.Constraints
import androidx.work.ExistingPeriodicWorkPolicy
import androidx.work.NetworkType
import androidx.work.PeriodicWorkRequestBuilder
import androidx.work.WorkManager
import androidx.work.WorkerParameters
import com.qirshak.app.data.backup.BackupManager
import com.qirshak.app.data.backup.BackupPasswordStore
import com.qirshak.app.data.backup.BackupSource
import com.qirshak.app.data.backup.DriveBackupCoordinator
import com.qirshak.app.data.backup.DriveBackupResult
import com.qirshak.app.data.backup.GoogleDriveAuth
import com.qirshak.app.data.backup.OkHttpDriveApi
import com.qirshak.app.data.preferences.PreferencesRepository
import org.koin.core.component.KoinComponent
import org.koin.core.component.inject
import java.io.ByteArrayOutputStream
import java.util.concurrent.TimeUnit

/**
 * رفع دوري لنسخة احتياطية مشفرة على فولدر «قرشك» في جوجل درايف.
 * لو المستخدم مش مسجل أو قافل الخيار، الشغل بيخرج بهدوء من غير أي خطأ.
 */
class DriveBackupWorker(
    appContext: Context,
    params: WorkerParameters,
) : CoroutineWorker(appContext, params), KoinComponent {

    private val backupManager: BackupManager by inject()
    private val preferences: PreferencesRepository by inject()

    override suspend fun doWork(): Result {
        val prefs = preferences.getSnapshot()
        if (!prefs.driveBackupEnabled) return Result.success()

        val token = GoogleDriveAuth.accessToken(applicationContext) ?: return Result.success()

        // المسار اللي اختاره: بكلمة سر (مشفّرة، وتتكتب مرة على أي جهاز) أو بحساب جوجل
        // (بترجع لوحدها، والملف مش متشفّر). اللي ما اختارش لسه بيفضل على مفتاح الجهاز زي الأول.
        val mode = prefs.driveBackupMode
        val password = if (mode == MODE_PASSWORD) {
            BackupPasswordStore.unwrap(preferences.wrappedDriveBackupPassword())
        } else {
            null
        }
        if (mode == MODE_PASSWORD && password.isNullOrBlank()) {
            // مستني كلمة السر، ومفيش رفع من غيرها.
            return Result.success()
        }
        val useDeviceKey = mode != MODE_PASSWORD && mode != MODE_GOOGLE

        val coordinator = DriveBackupCoordinator(
            api = OkHttpDriveApi(),
            source = BackupSource { output: ByteArrayOutputStream, backupPassword: String? ->
                backupManager.exportBackup(output, backupPassword, useDeviceKey = useDeviceKey)
            },
        )

        return when (
            val result = coordinator.run(
                accessToken = token,
                folderId = prefs.driveBackupFolderId.ifBlank { null },
                enabled = true,
                password = password,
            )
        ) {
            is DriveBackupResult.Success -> {
                preferences.setDriveBackupFolderId(result.folderId)
                preferences.setDriveBackupLastAt(System.currentTimeMillis())
                Result.success()
            }
            is DriveBackupResult.SkippedNoAccount -> Result.success()
            is DriveBackupResult.Failure -> Result.retry()
        }
    }

    companion object {
        const val WORK_DRIVE_BACKUP = "qirshak_drive_backup_24h"
        const val MODE_PASSWORD = "password"
        const val MODE_GOOGLE = "google"

        fun schedule(context: Context) {
            val request = PeriodicWorkRequestBuilder<DriveBackupWorker>(24, TimeUnit.HOURS)
                .setConstraints(
                    Constraints.Builder()
                        .setRequiredNetworkType(NetworkType.CONNECTED)
                        .build(),
                )
                .build()
            WorkManager.getInstance(context).enqueueUniquePeriodicWork(
                WORK_DRIVE_BACKUP,
                ExistingPeriodicWorkPolicy.KEEP,
                request,
            )
        }

        fun cancel(context: Context) {
            WorkManager.getInstance(context).cancelUniqueWork(WORK_DRIVE_BACKUP)
        }
    }
}
