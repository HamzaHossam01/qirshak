package com.qirshak.app.domain.sync

/**
 * قرار المزامنة مع درايف: مين الأحدث، المحلي ولا اللي على درايف.
 * القاعدة: الأحدث يفوز، ومفيش دمج نص-نص.
 */
enum class SyncAction {
    /** نرفع نسخة الجهاز على درايف. */
    UPLOAD_LOCAL,

    /** ننزّل نسخة درايف ونرجّعها على الجهاز. */
    RESTORE_REMOTE,

    /** الاتنين بنفس التوقيت، مفيش حاجة تتعمل. */
    NOTHING,
}

object SyncPlanner {

    /**
     * @param hasRemote فيه ملف تقدم على درايف أصلاً؟
     * @param remoteModifiedAtMillis وقت آخر تعديل لملف درايف (0 لو مش معروف).
     * @param localModifiedAtMillis وقت آخر تعديل محلي (0 لو الجهاز لسه فاضي/جديد).
     */
    fun decide(
        hasRemote: Boolean,
        remoteModifiedAtMillis: Long,
        localModifiedAtMillis: Long,
    ): SyncAction = when {
        !hasRemote -> SyncAction.UPLOAD_LOCAL
        localModifiedAtMillis <= 0L -> SyncAction.RESTORE_REMOTE
        remoteModifiedAtMillis > localModifiedAtMillis -> SyncAction.RESTORE_REMOTE
        remoteModifiedAtMillis < localModifiedAtMillis -> SyncAction.UPLOAD_LOCAL
        else -> SyncAction.NOTHING
    }
}
