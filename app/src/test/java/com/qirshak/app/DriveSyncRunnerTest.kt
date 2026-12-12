package com.qirshak.app

import com.qirshak.app.data.backup.DriveApi
import com.qirshak.app.data.backup.DriveFile
import com.qirshak.app.data.sync.DriveSyncManager
import com.qirshak.app.data.sync.DriveSyncRunner
import com.qirshak.app.data.sync.SyncStateStore
import com.qirshak.app.data.sync.SyncStore
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.test.advanceTimeBy
import kotlinx.coroutines.test.runCurrent
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Test

/** التغييرات المتتالية بتتجمع في مزامنة واحدة، مش واحدة لكل تغيير. */
@OptIn(ExperimentalCoroutinesApi::class)
class DriveSyncRunnerTest {

    private class CountingApi : DriveApi {
        var uploads = 0
        override suspend fun findFolder(accessToken: String, name: String): String? = null
        override suspend fun createFolder(accessToken: String, name: String): String = "folder"
        override suspend fun upload(accessToken: String, folderId: String, fileName: String, bytes: ByteArray) =
            DriveFile("id", fileName, 0L)
        override suspend fun listFiles(accessToken: String, folderId: String) = emptyList<DriveFile>()
        override suspend fun delete(accessToken: String, fileId: String) = Unit
        override suspend fun findInAppData(accessToken: String, name: String): DriveFile? = null
        override suspend fun uploadToAppData(
            accessToken: String,
            name: String,
            bytes: ByteArray,
            existingId: String?,
        ): DriveFile {
            uploads++
            return DriveFile("id", name, 0L, modifiedAtMillis = uploads.toLong())
        }
        override suspend fun download(accessToken: String, fileId: String) = ByteArray(0)
    }

    private object NoopStore : SyncStore {
        override suspend fun exportBytes(): ByteArray = ByteArray(8)
        override suspend fun restoreBytes(bytes: ByteArray): Boolean = true
    }

    private class OnState : SyncStateStore {
        override suspend fun isEnabled() = true
        override suspend fun localChangedAtMillis() = 0L
        override suspend fun onSynced(remoteFileId: String, remoteModifiedAtMillis: Long) = Unit
        override suspend fun onError(message: String?) = Unit
    }

    @Test
    fun burstOfChangesBecomesOneSync() = runTest {
        val api = CountingApi()
        val manager = DriveSyncManager(
            api = api,
            store = NoopStore,
            state = OnState(),
            tokenProvider = { "token" },
        )
        val runner = DriveSyncRunner(manager = manager, scope = backgroundScope, debounceMillis = 4_000L)
        runner.start()
        runCurrent() // خلي الـcollector يشترك قبل أول emit

        runner.notifyLocalChange()
        advanceTimeBy(1_000)
        runner.notifyLocalChange()
        advanceTimeBy(1_000)
        runner.notifyLocalChange()
        advanceTimeBy(1_000)
        assertEquals(0, api.uploads)

        advanceTimeBy(5_000)
        assertEquals(1, api.uploads)
    }
}
