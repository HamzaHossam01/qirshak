package com.qirshak.app.data.backup

import android.accounts.Account
import android.content.Context
import com.google.android.gms.auth.GoogleAuthUtil
import com.google.android.gms.auth.api.signin.GoogleSignIn
import com.google.android.gms.auth.api.signin.GoogleSignInAccount
import com.google.android.gms.auth.api.signin.GoogleSignInClient
import com.google.android.gms.auth.api.signin.GoogleSignInOptions
import com.google.android.gms.common.api.Scope
import com.qirshak.app.R

/**
 * تسجيل الدخول بجوجل للباك أب.
 * بنستخدم scope الـ drive.file: التطبيق يشوف بس الملفات اللي هو أنشأها، مش كل الدرايف.
 */
object GoogleDriveAuth {

    val DRIVE_FILE_SCOPE = "https://www.googleapis.com/auth/drive.file"

    fun client(context: Context): GoogleSignInClient {
        val options = GoogleSignInOptions.Builder(GoogleSignInOptions.DEFAULT_SIGN_IN)
            .requestEmail()
            .requestScopes(Scope(DRIVE_FILE_SCOPE))
            .build()
        return GoogleSignIn.getClient(context, options)
    }

    fun lastAccount(context: Context): GoogleSignInAccount? =
        runCatching { GoogleSignIn.getLastSignedInAccount(context) }.getOrNull()

    fun signedInEmail(context: Context): String? = lastAccount(context)?.email

    /**
     * توكن وصول لدرايف. بيتجاب على IO thread.
     * بيرجع null لو مفيش حساب أو لو المستخدم سحب الصلاحية.
     */
    suspend fun accessToken(context: Context): String? {
        val account = lastAccount(context) ?: return null
        val email = account.email ?: return null
        return runCatching {
            GoogleAuthUtil.getToken(
                context,
                Account(email, GoogleAuthUtil.GOOGLE_ACCOUNT_TYPE),
                "oauth2:$DRIVE_FILE_SCOPE",
            )
        }.getOrNull()
    }

    /** رسالة عربية للعرض، عشان مفيش إنجليزي ظاهر. */
    fun statusLabel(context: Context, email: String?): String =
        if (email.isNullOrBlank()) {
            context.getString(R.string.drive_backup_not_connected)
        } else {
            context.getString(R.string.drive_backup_connected_as, email)
        }
}
