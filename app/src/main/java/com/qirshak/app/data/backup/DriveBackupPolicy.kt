package com.qirshak.app.data.backup

/**
 * القرار الوحيد اللي بيتاخد قبل كل رفعة: إيه نوع الملف اللي هيروح درايف.
 *
 * المستخدم بيختار مرة واحدة: نسخة محمية بكلمة سر (مشفّرة، وتتفتح على أي جهاز)، أو نسخة
 * محمية بحساب جوجل (بترجع من غير كتابة، والملف مش متشفّر). اللي ما اختارش لسه بيفضل على
 * مفتاح الجهاز زي النسخ القديمة.
 */
enum class DriveUploadKind {
    /** ملف مشفّر بكلمة سر المستخدم — بيفتح على أي موبايل. */
    PASSWORD,

    /** ملف من غير تشفير، محمي بحساب جوجل بس. */
    GOOGLE_ACCOUNT,

    /** السلوك القديم: مفتاح غير قابل للتصدير على الجهاز ده. */
    DEVICE_KEY,

    /** مفيش رفع: المسار محتاج كلمة سر وهي مش متسجلة، أو المستخدم قافل الرفع التلقائي. */
    SKIP,
}

object DriveBackupPolicy {

    const val MODE_PASSWORD = "password"
    const val MODE_GOOGLE = "google"

    fun decide(
        mode: String,
        passwordSet: Boolean,
        automaticUploadEnabled: Boolean,
        hasAccount: Boolean,
    ): DriveUploadKind = when {
        !hasAccount -> DriveUploadKind.SKIP
        !automaticUploadEnabled -> DriveUploadKind.SKIP
        mode == MODE_PASSWORD && passwordSet -> DriveUploadKind.PASSWORD
        mode == MODE_PASSWORD -> DriveUploadKind.SKIP
        mode == MODE_GOOGLE -> DriveUploadKind.GOOGLE_ACCOUNT
        else -> DriveUploadKind.DEVICE_KEY
    }

    /** الاسترجاع بيظهر لما يكون فيه حساب وفيه نسخة، مش لما الرفع التلقائي يكون مفتوح. */
    fun shouldOfferRestore(signedIn: Boolean, hasBackup: Boolean): Boolean = signedIn && hasBackup
}
