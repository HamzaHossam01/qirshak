package com.qirshak.app

import com.qirshak.app.data.backup.DriveFile
import com.qirshak.app.data.sync.DriveSyncManager
import com.qirshak.app.data.sync.SyncOutcome
import com.qirshak.app.data.sync.SyncStore
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

/**
 * منطق المزامنة: الأحدث يفوز، مفيش دمج، ومفيش حساب = مفيش شغل.
 * بنستخدم fake للدرايف وللتفضيلات عشان الاختبار يبقى نقي.
 */
class DriveSyncManagerTest {

    private class FakeDrive(
        var remote: DriveFile? = null,
        val remoteBytes: ByteArray = ByteArray(64) { 3 },
    ) : com.qirshak.app.data.backup.DriveApi {
        var uploads = 0
        var downloads = 0
        var lastUploadedBytes = 0
        var serverClock = 50_000L

        override suspend fun findFolder(accessToken: String, name: String): String? = null
        override suspend fun createFolder(accessToken: String, name: String): String = "folder"
        override suspend fun upload(accessToken: String, folderId: String, fileName: String, bytes: ByteArray) =
            DriveFile("id", fileName, 0L)
        override suspend fun listFiles(accessToken: String, folderId: String) = emptyList<DriveFile>()
        override suspend fun delete(accessToken: String, fileId: String) = Unit

        override suspend fun findInAppData(accessToken: String, name: String): DriveFile? = remote

        override suspend fun uploadToAppData(
            accessToken: String,
            name: String,
            bytes: ByteArray,
            existingId: String?,
        ): DriveFile {
            uploads++
            lastUploadedBytes = bytes.size
            remote = DriveFile(
                id = existingId ?: "new-id",
                name = name,
                createdAtMillis = serverClock,
                modifiedAtMillis = serverClock,
            )
            return remote!!
        }

        override suspend fun download(accessToken: String, fileId: String): ByteArray {
            downloads++
            return remoteBytes
        }
    }

    private class FakeStore(var restored: ByteArray? = null) : SyncStore {
        var exported = ByteArray(32) { 9 }
        override suspend fun exportBytes(): ByteArray = exported
        override suspend fun restoreBytes(bytes: ByteArray): Boolean {
            restored = bytes
            return true
        }
    }

    private class FakeState(
        var enabled: Boolean = true,
        var localChangedAt: Long = 0L,
    ) : com.qirshak.app.data.sync.SyncStateStore {
        var fileId: String = ""
        var lastError: String? = null
        var syncedAt: Long = 0L
        var syncedCount = 0

        override suspend fun isEnabled(): Boolean = enabled
        override suspend fun localChangedAtMillis(): Long = localChangedAt
        override suspend fun onSynced(remoteFileId: String, remoteModifiedAtMillis: Long) {
            fileId = remoteFileId
            syncedAt = remoteModifiedAtMillis
            syncedCount++
            lastError = null
        }
        override suspend fun onError(message: String?) {
            lastError = message
        }
    }

    private fun manager(
        drive: FakeDrive,
        store: FakeStore,
        state: FakeState,
        token: String? = "token",
    ): DriveSyncManager = DriveSyncManager(
        api = drive,
        store = store,
        state = state,
        tokenProvider = { token },
    )

    @Test
    fun disabledSyncDoesNothing() {
        val drive = FakeDrive()
        val outcome = runSync(manager(drive, FakeStore(), FakeState(enabled = false)))
        assertEquals(SyncOutcome.Disabled, outcome)
        assertEquals(0, drive.uploads)
    }

    @Test
    fun noAccountDoesNothing() {
        val drive = FakeDrive()
        val outcome = runSync(manager(drive, FakeStore(), FakeState(), token = null))
        assertEquals(SyncOutcome.NoAccount, outcome)
        assertEquals(0, drive.uploads)
    }

    @Test
    fun firstRunUploadsLocal() {
        val drive = FakeDrive(remote = null)
        val outcome = runSync(manager(drive, FakeStore(), FakeState()))
        assertEquals(SyncOutcome.Uploaded(32), outcome)
        assertEquals(1, drive.uploads)
    }

    @Test
    fun newerRemoteRestoresLocal() {
        val drive = FakeDrive(remote = DriveFile("f1", "qirshak-progress.qirshak", 0L, modifiedAtMillis = 90_000L))
        val store = FakeStore()
        val outcome = runSync(manager(drive, store, FakeState(localChangedAt = 80_000L)))
        assertEquals(SyncOutcome.Restored(64), outcome)
        assertEquals(1, drive.downloads)
        assertEquals(0, drive.uploads)
        assertEquals(64, store.restored?.size)
    }

    @Test
    fun olderRemoteKeepsLocalAndUploads() {
        val drive = FakeDrive(remote = DriveFile("f1", "qirshak-progress.qirshak", 0L, modifiedAtMillis = 70_000L))
        val store = FakeStore()
        val outcome = runSync(manager(drive, store, FakeState(localChangedAt = 80_000L)))
        assertEquals(SyncOutcome.Uploaded(32), outcome)
        assertEquals(0, drive.downloads)
        assertNull(store.restored)
        assertEquals(1, drive.uploads)
    }

    private fun runSync(manager: DriveSyncManager): SyncOutcome {
        var outcome: SyncOutcome? = null
        kotlinx.coroutines.test.runTest { outcome = manager.sync() }
        return outcome!!
    }
}
