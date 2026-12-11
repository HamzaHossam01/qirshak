package com.qirshak.app.data.backup

import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.ByteArrayOutputStream
import java.time.LocalDateTime

/**
 * الباك أب على درايف: الحالات اللي بتفرق فعلاً — مسجل/مش مسجل، فولدر موجود/جديد،
 * مسح الزيادة، والفشل.
 */
class DriveBackupCoordinatorTest {

    private class FakeDriveApi(
        private val existingFolderId: String? = null,
        private val failUpload: Boolean = false,
        private val failFolder: Boolean = false,
        private val existingFiles: List<DriveFile> = emptyList(),
    ) : DriveApi {
        var createdFolder = false
        val deleted = mutableListOf<String>()
        var uploadedBytes = 0
        var uploadedName = ""

        override suspend fun findFolder(accessToken: String, name: String): String? = existingFolderId

        override suspend fun createFolder(accessToken: String, name: String): String {
            if (failFolder) error("folder_failed")
            createdFolder = true
            return "folder-new"
        }

        override suspend fun upload(
            accessToken: String,
            folderId: String,
            fileName: String,
            bytes: ByteArray,
        ): DriveFile {
            if (failUpload) error("upload_failed")
            uploadedBytes = bytes.size
            uploadedName = fileName
            return DriveFile(id = "file-new", name = fileName, createdAtMillis = 1_000L)
        }

        override suspend fun listFiles(accessToken: String, folderId: String): List<DriveFile> =
            existingFiles

        override suspend fun delete(accessToken: String, fileId: String) {
            deleted += fileId
        }

        // مزامنة مجلد التطبيق المخفي: مش مستخدمة في اختبارات الباك أب اليدوي.
        override suspend fun findInAppData(accessToken: String, name: String): DriveFile? = null

        override suspend fun uploadToAppData(
            accessToken: String,
            name: String,
            bytes: ByteArray,
            existingId: String?,
        ): DriveFile = DriveFile(id = "appdata-file", name = name, createdAtMillis = 0L)

        override suspend fun download(accessToken: String, fileId: String): ByteArray = ByteArray(0)
    }

    private val source = BackupSource { output: ByteArrayOutputStream, _: String? ->
        output.write(ByteArray(2048) { 7 })
    }

    private val fixedNow = { LocalDateTime.of(2026, 12, 11, 18, 30) }

    @Test
    fun `signed out user gets skipped with no error`() = runTest {
        val api = FakeDriveApi()
        val result = DriveBackupCoordinator(api, source, fixedNow)
            .run(accessToken = null, folderId = null, enabled = true)
        assertEquals(DriveBackupResult.SkippedNoAccount, result)
        assertEquals(0, api.uploadedBytes)
    }

    @Test
    fun `disabled backup uploads nothing`() = runTest {
        val api = FakeDriveApi()
        val result = DriveBackupCoordinator(api, source, fixedNow)
            .run(accessToken = "token", folderId = null, enabled = false)
        assertEquals(DriveBackupResult.SkippedNoAccount, result)
        assertEquals(0, api.uploadedBytes)
    }

    @Test
    fun `first run creates the folder then uploads`() = runTest {
        val api = FakeDriveApi(existingFolderId = null)
        val result = DriveBackupCoordinator(api, source, fixedNow)
            .run(accessToken = "token", folderId = null)
        assertTrue(api.createdFolder)
        assertTrue(result is DriveBackupResult.Success)
        result as DriveBackupResult.Success
        assertEquals("folder-new", result.folderId)
        assertEquals(2048, result.bytes)
        assertEquals("Qirshak-backup-2026-12-11.qirshak", api.uploadedName)
    }

    @Test
    fun `stored folder id is reused instead of searching`() = runTest {
        val api = FakeDriveApi(existingFolderId = null)
        val result = DriveBackupCoordinator(api, source, fixedNow)
            .run(accessToken = "token", folderId = "folder-known")
        assertTrue(result is DriveBackupResult.Success)
        assertEquals("folder-known", (result as DriveBackupResult.Success).folderId)
        assertEquals(false, api.createdFolder)
    }

    @Test
    fun `old backups beyond keep count are deleted`() = runTest {
        val old = (1..12).map { index ->
            DriveFile(id = "old-$index", name = "qirshak-old-$index.qirshak", createdAtMillis = 100L - index)
        }
        val api = FakeDriveApi(existingFolderId = "folder-1", existingFiles = old)
        val result = DriveBackupCoordinator(api, source, fixedNow)
            .run(accessToken = "token", folderId = null)
        result as DriveBackupResult.Success
        // ملف واحد بس: الـ١٢ القديمين بيتشالوا كلهم والجديد بيفضل.
        assertEquals(12, result.prunedCount)
        assertEquals(12, api.deleted.size)
    }

    @Test
    fun `upload failure is reported not thrown`() = runTest {
        val api = FakeDriveApi(existingFolderId = "folder-1", failUpload = true)
        val result = DriveBackupCoordinator(api, source, fixedNow)
            .run(accessToken = "token", folderId = null)
        assertTrue(result is DriveBackupResult.Failure)
    }

    @Test
    fun `empty backup is a failure not an upload`() = runTest {
        val api = FakeDriveApi(existingFolderId = "folder-1")
        val emptySource = BackupSource { _: ByteArrayOutputStream, _: String? -> }
        val result = DriveBackupCoordinator(api, emptySource, fixedNow)
            .run(accessToken = "token", folderId = null)
        assertEquals(DriveBackupResult.Failure("backup_empty"), result)
        assertEquals(0, api.uploadedBytes)
    }

    @Test
    fun `folder name is the arabic name the user asked for`() {
        assertEquals("قرشك", DriveBackupPlan.FOLDER_NAME)
        assertTrue(DriveBackupPlan.shouldRun(enabled = true, hasAccount = true))
        assertEquals(false, DriveBackupPlan.shouldRun(enabled = true, hasAccount = false))
        assertEquals(false, DriveBackupPlan.shouldRun(enabled = false, hasAccount = true))
    }
}
