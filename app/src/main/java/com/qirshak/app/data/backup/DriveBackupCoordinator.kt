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

    /** بنحتفظ بآخر ١٠ نسخ بس عشان مساحة الحساب. */
    const val KEEP_COUNT = 10

    fun fileName(now: java.time.LocalDateTime = java.time.LocalDateTime.now()): String =
        BackupManager.generateBackupFileName(now)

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

    private suspend fun prune(accessToken: String, folderId: String, keepId: String): Int {
        val files = api.listFiles(accessToken, folderId)
            .filter { it.name.endsWith(".qirshak") }
            .sortedByDescending { it.createdAtMillis }
        if (files.size <= DriveBackupPlan.KEEP_COUNT) return 0
        val toDelete = files.drop(DriveBackupPlan.KEEP_COUNT).filter { it.id != keepId }
        toDelete.forEach { file -> runCatching { api.delete(accessToken, file.id) } }
        return toDelete.size
    }
}
