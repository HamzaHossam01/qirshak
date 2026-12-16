package com.qirshak.app.data.backup

import android.security.keystore.KeyGenParameterSpec
import android.security.keystore.KeyProperties
import android.util.Base64
import java.nio.charset.StandardCharsets
import java.security.KeyStore
import javax.crypto.Cipher
import javax.crypto.KeyGenerator
import javax.crypto.SecretKey
import javax.crypto.spec.GCMParameterSpec

/**
 * كلمة سر النسخة الاحتياطية، محفوظة على الجهاز مقفولة بمفتاح الـAndroid Keystore.
 *
 * الفرق المهم: الملف اللي بيروح درايف بيتقفل بكلمة السر دي (مش بمفتاح الجهاز)، عشان يفتح على
 * أي موبايل. الكلمة نفسها بتتخزن هنا مقفولة بمفتاح الجهاز، عشان الرفع اليومي يمشي لوحده من غير
 * ما نسأل كل مرة. على جهاز جديد مفيش كلمة محفوظة، فالتطبيق بيسأل المستخدم يكتبها.
 *
 * لو المستخدم نسي الكلمة: مفيش طريقة نرجّعها، ولا التطبيق ولا حد تاني يقدر يفتح الملف من غيرها.
 */
object DriveBackupSecret {

    private const val KEYSTORE = "AndroidKeyStore"
    private const val ALIAS = "qirshak-drive-backup-secret"
    private const val TRANSFORMATION = "AES/GCM/NoPadding"
    private const val TAG_BITS = 128
    private const val IV_LENGTH = 12

    /** أقل طول مقبول لكلمة السر — نفس شرط النسخة اليدوية. */
    const val MIN_LENGTH = 8

    /** يشيل الكلمة في صورة مشفّرة، أو null لو الـKeystore رفض. */
    fun seal(plain: String): String? = runCatching {
        val cipher = Cipher.getInstance(TRANSFORMATION)
        cipher.init(Cipher.ENCRYPT_MODE, key())
        val body = cipher.doFinal(plain.toByteArray(StandardCharsets.UTF_8))
        val iv = cipher.iv
        val both = ByteArray(iv.size + body.size)
        System.arraycopy(iv, 0, both, 0, iv.size)
        System.arraycopy(body, 0, both, iv.size, body.size)
        Base64.encodeToString(both, Base64.NO_WRAP)
    }.getOrNull()

    /** يفتح الكلمة المحفوظة، أو null لو مش موجودة أو الـKeystore مش قادر يفتحها. */
    fun open(sealed: String?): String? {
        if (sealed.isNullOrBlank()) return null
        return runCatching {
            val both = Base64.decode(sealed, Base64.NO_WRAP)
            if (both.size <= IV_LENGTH) return null
            val iv = both.copyOfRange(0, IV_LENGTH)
            val body = both.copyOfRange(IV_LENGTH, both.size)
            val cipher = Cipher.getInstance(TRANSFORMATION)
            cipher.init(Cipher.DECRYPT_MODE, key(), GCMParameterSpec(TAG_BITS, iv))
            String(cipher.doFinal(body), StandardCharsets.UTF_8)
        }.getOrNull()
    }

    private fun key(): SecretKey {
        val store = KeyStore.getInstance(KEYSTORE).apply { load(null) }
        (store.getKey(ALIAS, null) as? SecretKey)?.let { return it }
        val generator = KeyGenerator.getInstance(KeyProperties.KEY_ALGORITHM_AES, KEYSTORE)
        generator.init(
            KeyGenParameterSpec.Builder(
                ALIAS,
                KeyProperties.PURPOSE_ENCRYPT or KeyProperties.PURPOSE_DECRYPT,
            )
                .setBlockModes(KeyProperties.BLOCK_MODE_GCM)
                .setEncryptionPaddings(KeyProperties.ENCRYPTION_PADDING_NONE)
                .setKeySize(256)
                .setUserAuthenticationRequired(false)
                .build(),
        )
        return generator.generateKey()
    }
}
