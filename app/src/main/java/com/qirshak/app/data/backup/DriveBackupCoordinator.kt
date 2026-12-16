package com.qirshak.app.data.backup

import java.io.ByteArrayOutputStream

/**
 * الباك أب الاختياري على جوجل درايف.
 * المنطق هنا نقي وقابل للاختبار: مفيش Room ولا Android فيه.
 */

/** مصدر البايتات: في التطبيق ده BackupManager، وفي الاختبار fake. */
fun interface BackupSource {
    suspend fun writeTo(output: ByteArrayOutputStream, password: String?)
}

/**
 * مصدر الرفع: بكلمة السر لو المستخدم حاطط واحدة، وبمفتاح التطبيق لو مفيش.
 * مكان واحد للاتنين (الرفع اليومي والرفع اليدوي) عشان ما يختلفوش.
 */
fun driveBackupSource(manager: BackupManager, password: String?): BackupSource =
    BackupSource { output, key ->
        val secret = key ?: password
        if (secret.isNullOrBlank()) manager.exportBackup(output)
        else manager.exportBackup(output, password = secret)
    }

sealed class DriveBackupResult {
    /** المستخدم مختارش يسجل دخول، فمفيش رفع ومفيش رسالة خطأ. */
    data object SkippedNoAccount : DriveBackupResult()

    data class Success(
        val fileName: String,
        val folderId: String,
        val bytes: Int,
        val prunedCount: Int,
    ) : DriveBackupResult()

    data class Failure(val message: String) : DriveBackupResult()
}

object DriveBackupPlan {
    /** اسم الفولدر على درايف زي ما حمزة طلب. */
    const val FOLDER_NAME = "قرشك"

    /**
     * ملف واحد بس في الفولدر، واسمه بيقول آخر مرة اتحفظ فيها.
     * كل رفعة بتشيل القديم وتحط الجديد، عشان الفولدر ما يتوهش.
     */
    const val KEEP_COUNT = 8

    fun fileName(now: java.time.LocalDateTime = java.time.LocalDateTime.now()): String =
        String.format(
            java.util.Locale.US,
            "Qirshak-backup-%04d-%02d-%02d.qirshak",
            now.year,
            now.monthValue,
            now.dayOfMonth,
        )

    /** الباك أب يشتغل بس لو المستخدم فعّله وعنده حساب مسجل. */
    fun shouldRun(enabled: Boolean, hasAccount: Boolean): Boolean = enabled && hasAccount
}

class DriveBackupCoordinator(
    private val api: DriveApi,
    private val source: BackupSource,
    private val now: () -> java.time.LocalDateTime = { java.time.LocalDateTime.now() },
) {

    /**
     * يرفع نسخة واحدة على فولدر «قرشك» ويمسح الزيادة.
     * [folderId] بيتخزن بعد أول مرة عشان مانعملش search كل مرة.
     */
    suspend fun run(
        accessToken: String?,
        folderId: String?,
        enabled: Boolean = true,
        password: String? = null,
    ): DriveBackupResult {
        if (!DriveBackupPlan.shouldRun(enabled = enabled, hasAccount = !accessToken.isNullOrBlank())) {
            return DriveBackupResult.SkippedNoAccount
        }
        val token = accessToken!!

        return try {
            val targetFolder = folderId?.takeIf { it.isNotBlank() }
                ?: api.findFolder(token, DriveBackupPlan.FOLDER_NAME)
                ?: api.createFolder(token, DriveBackupPlan.FOLDER_NAME)

            val buffer = ByteArrayOutputStream()
            source.writeTo(buffer, password)
            val bytes = buffer.toByteArray()
            if (bytes.isEmpty()) return DriveBackupResult.Failure("backup_empty")

            val name = DriveBackupPlan.fileName(now())
            val uploaded = api.upload(token, targetFolder, name, bytes)
            val pruned = prune(token, targetFolder, uploaded.id)

            DriveBackupResult.Success(
                fileName = uploaded.name,
                folderId = targetFolder,
                bytes = bytes.size,
                prunedCount = pruned,
            )
        } catch (t: Throwable) {
            DriveBackupResult.Failure(t.message ?: "drive_backup_failed")
        }
    }

    /**
     * فولدر فيه ملف واحد بس: أي نسخة قديمة بتتشال بعد ما الجديدة ترفع،
     * فالاسم بيفضل يقول آخر مرة اتحفظ فيها.
     */
    private suspend fun prune(accessToken: String, folderId: String, keepId: String): Int {
        val toDelete = api.listFiles(accessToken, folderId)
            .filter { it.name.endsWith(".qirshak") && it.id != keepId }
        toDelete.forEach { file -> runCatching { api.delete(accessToken, file.id) } }
        return toDelete.size
    }
}
