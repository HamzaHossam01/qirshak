package com.qirshak.app.data.backup

/** قرار واحد: النسخة دي محتاجة كلمة سر من المستخدم قبل ما نلمس أي حاجة؟ */
object DriveRestorePrompt {
    /**
     * مقفولة بكلمة سر ومفيش كلمة مكتوبة. النسخة اللي بمفتاح التطبيق مش محتاجة سؤال،
     * فالسؤال بيظهر بس لما يبقى ليه لازمة.
     */
    fun needsPassword(bytes: ByteArray, typedPassword: String?): Boolean =
        typedPassword.isNullOrBlank() && BackupManager.isPasswordProtected(bytes)
}
