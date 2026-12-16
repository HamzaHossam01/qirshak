package com.qirshak.app.ui

import androidx.annotation.StringRes
import com.qirshak.app.R

/**
 * الكلام اللي بيوصف حالة النسخة على درايف، في مكان واحد.
 *
 * الفرق اللي الكلام لازم يوصفه: من غير كلمة سر، الملف مقفول بمفتاح جوّه التطبيق ويفتح على أي
 * موبايل بعد تسجيل الدخول بنفس حساب جوجل؛ وبكلمة سر، مش بيفتح غير بيها. أي شاشة بتقول حاجة
 * تانية غير الواقع بتبقى كدبة على المستخدم.
 */
object DriveBackupWording {

    /** رسالة آخر رفعة: بكلمة سر، ولا بمفتاح التطبيق. */
    @StringRes
    fun uploaded(passwordSet: Boolean): Int =
        if (passwordSet) R.string.drive_backup_uploaded else R.string.drive_backup_uploaded_open

    /** سطر كلمة السر في شاشة «استرجاع من نسخ درايف». */
    @StringRes
    fun passwordRow(passwordSet: Boolean): Int =
        if (passwordSet) R.string.dr2_password_set else R.string.dr2_password_none
}
