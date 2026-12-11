package com.qirshak.app.data.sync

import com.qirshak.app.data.backup.DriveApi
import com.qirshak.app.data.preferences.PreferencesRepository
import com.qirshak.app.domain.sync.SyncAction
import com.qirshak.app.domain.sync.SyncPlanner

/** نتيجة محاولة مزامنة واحدة، للعرض في الإعدادات وللاختبار. */
sealed class SyncOutcome {
    /** المزامنة مقفولة من الإعدادات. */
    data object Disabled : SyncOutcome()

    /** مفيش حساب جوجل مسجل، فمفيش حاجة تتعمل. */
    data object NoAccount : SyncOutcome()

    /** الاتنين متطابقين، مفيش شغل. */
    data object UpToDate : SyncOutcome()

    /** رفعنا نسخة الجهاز على درايف. */
    data class Uploaded(val bytes: Int) : SyncOutcome()

    /** نزّلنا نسخة درايف ورجّعناها على الجهاز. */
    data class Restored(val bytes: Int) : SyncOutcome()

    data class Failed(val message: String) : SyncOutcome()
}

/**
 * نسخة البيانات اللي المزامنة بتشتغل عليها.
 * في التطبيق ده بتتنفذ بـBackupManager، وفي الاختبار بـfake.
 */
interface SyncStore {
    suspend fun exportBytes(): ByteArray
    suspend fun restoreBytes(bytes: ByteArray): Boolean
}

/**
 * الحالة اللي المزامنة بتقراها وتكتبها. في التطبيق بتتنفذ فوق PreferencesRepository،
 * وفي الاختبار بـfake، عشان منطق المزامنة يفضل نقي.
 */
interface SyncStateStore {
    suspend fun isEnabled(): Boolean
    suspend fun localChangedAtMillis(): Long
    suspend fun onSynced(remoteFileId: String, remoteModifiedAtMillis: Long)
    suspend fun onError(message: String?)
}

/** التنفيذ الحقيقي: التفضيلات المخزنة على الجهاز. */
class PreferencesSyncStateStore(
    private val preferences: PreferencesRepository,
) : SyncStateStore {
    override suspend fun isEnabled(): Boolean = preferences.getSnapshot().driveSyncEnabled

    override suspend fun localChangedAtMillis(): Long =
        preferences.getSnapshot().driveSyncLocalChangedAtMillis

    override suspend fun onSynced(remoteFileId: String, remoteModifiedAtMillis: Long) {
        preferences.setDriveSyncFileId(remoteFileId)
        preferences.markDriveSyncLocalChanged(
            remoteModifiedAtMillis.takeIf { it > 0L } ?: System.currentTimeMillis(),
        )
        preferences.setDriveSyncLastAt(System.currentTimeMillis())
        preferences.setDriveSyncLastError(null)
    }

    override suspend fun onError(message: String?) {
        preferences.setDriveSyncLastError(message)
    }
}

/**
 * المزامنة التلقائية مع مجلد التطبيق المخفي على درايف.
 * القاعدة: الأحدث يفوز، ومفيش دمج. الملف واحد بس، وبيتحدّث مكانه.
 */
class DriveSyncManager(
    private val api: DriveApi,
    private val store: SyncStore,
    private val state: SyncStateStore,
    private val tokenProvider: suspend () -> String?,
) {

    suspend fun sync(): SyncOutcome {
        if (!state.isEnabled()) return SyncOutcome.Disabled

        val token = tokenProvider() ?: return SyncOutcome.NoAccount

        return try {
            val remote = api.findInAppData(token, FILE_NAME)
            val action = SyncPlanner.decide(
                hasRemote = remote != null,
                remoteModifiedAtMillis = remote?.modifiedAtMillis ?: 0L,
                localModifiedAtMillis = state.localChangedAtMillis(),
            )

            when (action) {
                SyncAction.UPLOAD_LOCAL -> {
                    val bytes = store.exportBytes()
                    if (bytes.isEmpty()) return SyncOutcome.Failed("sync_empty_backup")
                    val uploaded = api.uploadToAppData(
                        accessToken = token,
                        name = FILE_NAME,
                        bytes = bytes,
                        existingId = remote?.id,
                    )
                    // بنسجّل وقت السيرفر كعلامة محلية، عشان ما نرفعش تاني كل مرة.
                    state.onSynced(uploaded.id, uploaded.modifiedAtMillis)
                    SyncOutcome.Uploaded(bytes.size)
                }

                SyncAction.RESTORE_REMOTE -> {
                    val file = remote ?: return SyncOutcome.UpToDate
                    val bytes = api.download(token, file.id)
                    if (bytes.isEmpty()) return SyncOutcome.Failed("sync_download_empty")
                    val ok = store.restoreBytes(bytes)
                    if (!ok) return SyncOutcome.Failed("sync_restore_failed")
                    state.onSynced(file.id, file.modifiedAtMillis)
                    SyncOutcome.Restored(bytes.size)
                }

                SyncAction.NOTHING -> {
                    remote?.let { state.onSynced(it.id, it.modifiedAtMillis) }
                    SyncOutcome.UpToDate
                }
            }
        } catch (t: Throwable) {
            val message = t.message ?: "sync_failed"
            state.onError(message)
            SyncOutcome.Failed(message)
        }
    }

    companion object {
        /** اسم ملف التقدم جوه مجلد التطبيق المخفي. */
        const val FILE_NAME = "qirshak-progress.qirshak"
    }
}
