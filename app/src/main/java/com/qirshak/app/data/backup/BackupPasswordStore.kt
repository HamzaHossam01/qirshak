package com.qirshak.app.data.backup

import android.security.keystore.KeyGenParameterSpec
import android.security.keystore.KeyProperties
import android.util.Base64
import java.security.KeyStore
import javax.crypto.Cipher
import javax.crypto.KeyGenerator
import javax.crypto.SecretKey
import javax.crypto.spec.GCMParameterSpec

/**
 * يحفظ كلمة سر نسخة درايف مشفّرة بمفتاح غير قابل للتصدير في Android Keystore.
 *
 * كلمة السر نفسها مش بتتخزن زي ما هي: اللي بيتخزن نسخة مشفّرة بمفتاح الجهاز، والجهاز هو
 * اللي بيفكها وقت الرفع. الملف اللي بيروح درايف بيتشفّر بكلمة السر نفسها، فبيفتح على أي
 * موبايل. لو المستخدم نسيها، النسخة اللي على درايف مش هتتفتح لحد — وده مقصود.
 */
object BackupPasswordStore {

    private const val KEY_ALIAS = "qirshak-backup-pass"
    private const val IV_LENGTH = 12
    private const val TAG_BITS = 128
    const val MIN_LENGTH = 8

    fun wrap(password: String): String? = runCatching {
        val cipher = Cipher.getInstance("AES/GCM/NoPadding")
        cipher.init(Cipher.ENCRYPT_MODE, keystoreKey())
        val iv = cipher.iv
        val body = cipher.doFinal(password.toByteArray(Charsets.UTF_8))
        Base64.encodeToString(byteArrayOf(iv.size.toByte()) + iv + body, Base64.NO_WRAP)
    }.getOrNull()

    fun unwrap(wrapped: String?): String? {
        if (wrapped.isNullOrBlank()) return null
        return runCatching {
            val payload = Base64.decode(wrapped, Base64.NO_WRAP)
            val ivLength = payload[0].toInt()
            require(ivLength in 12..16 && payload.size > ivLength + 1)
            val iv = payload.copyOfRange(1, 1 + ivLength)
            val body = payload.copyOfRange(1 + ivLength, payload.size)
            val cipher = Cipher.getInstance("AES/GCM/NoPadding")
            cipher.init(Cipher.DECRYPT_MODE, keystoreKey(), GCMParameterSpec(TAG_BITS, iv))
            String(cipher.doFinal(body), Charsets.UTF_8)
        }.getOrNull()
    }

    private fun keystoreKey(): SecretKey {
        val keyStore = KeyStore.getInstance("AndroidKeyStore").apply { load(null) }
        (keyStore.getEntry(KEY_ALIAS, null) as? KeyStore.SecretKeyEntry)?.let { return it.secretKey }
        val generator = KeyGenerator.getInstance("AES", "AndroidKeyStore")
        generator.init(
            KeyGenParameterSpec.Builder(
                KEY_ALIAS,
                KeyProperties.PURPOSE_ENCRYPT or KeyProperties.PURPOSE_DECRYPT,
            )
                .setBlockModes(KeyProperties.BLOCK_MODE_GCM)
                .setEncryptionPaddings(KeyProperties.ENCRYPTION_PADDING_NONE)
                .setKeySize(256)
                .build(),
        )
        return generator.generateKey()
    }
}
