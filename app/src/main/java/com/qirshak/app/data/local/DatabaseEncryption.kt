package com.qirshak.app.data.local

import android.content.Context
import android.security.keystore.KeyGenParameterSpec
import android.security.keystore.KeyProperties
import android.util.Log
import net.zetetic.database.sqlcipher.SQLiteDatabase
import net.zetetic.database.sqlcipher.SupportOpenHelperFactory
import java.io.File
import java.security.KeyStore
import javax.crypto.Cipher
import javax.crypto.KeyGenerator
import javax.crypto.SecretKey
import javax.crypto.spec.GCMParameterSpec

/**
 * Encrypts the local database at rest with SQLCipher.
 *
 * The SQLCipher passphrase is 32 random bytes, wrapped by an AES-256-GCM key that lives in the
 * Android Keystore (alias [KEY_ALIAS]) and stored as a small file next to the database. The
 * Keystore key never leaves the device and cannot be exported, so a copy of the database file
 * is useless without the device.
 *
 * Everything here fails soft: if the key cannot be read, if the migration throws, or if the
 * encrypted file cannot be opened, [prepare] returns null, the caller keeps using the plain
 * database exactly as before, and the reason is recorded for the UI to show. No data is ever
 * deleted before the encrypted copy has been verified.
 */
object DatabaseEncryption {

    private const val TAG = "QirshakDb"
    private const val KEY_ALIAS = "qirshak-db-key"
    private const val PASS_FILE = "db-passphrase.enc"
    private const val PLAIN_HEADER = "SQLite format 3\u0000"
    private const val IV_LENGTH = 12
    private const val TAG_BITS = 128

    /** Set when encryption could not be applied, so the UI can say so plainly. */
    const val FAILED_PREF = "db_encryption_failed"

    fun prepare(context: Context): SupportOpenHelperFactory? {
        return try {
            val passphrase = passphrase(context)
            val plain = context.getDatabasePath(QirshakDatabase.DB_NAME)
            if (!plain.exists()) {
                // Fresh install: Room creates the file encrypted from the first byte.
                return SupportOpenHelperFactory(passphrase)
            }
            if (isPlaintext(plain)) {
                migrate(context, plain, passphrase)
            }
            if (plain.exists() && !isPlaintext(plain)) {
                SupportOpenHelperFactory(passphrase)
            } else {
                // Nothing to encrypt yet (fresh install) or the migration did not complete:
                // the app keeps working on the plain database.
                null
            }
        } catch (t: Throwable) {
            Log.w(TAG, "database encryption unavailable", t)
            null
        }
    }

    /**
     * Deletes the plaintext copy the migration left behind, once the encrypted database has
     * actually opened. Until then the copy is the fallback; after that it is the only
     * unencrypted copy of the data on the device and must not stay there.
     */
    fun clearPlainBackup(context: Context) {
        runCatching {
            val plain = context.getDatabasePath(QirshakDatabase.DB_NAME)
            if (plain.exists() && !isPlaintext(plain)) {
                File(plain.parentFile, plain.name + ".plain.bak").delete()
            }
        }
    }

    fun markFailed(context: Context, failed: Boolean) {
        runCatching {
            context.getSharedPreferences("qirshak_security", Context.MODE_PRIVATE)
                .edit().putBoolean(FAILED_PREF, failed).apply()
        }
    }

    fun hasFailed(context: Context): Boolean =
        runCatching {
            context.getSharedPreferences("qirshak_security", Context.MODE_PRIVATE)
                .getBoolean(FAILED_PREF, false)
        }.getOrDefault(false)

    /** True when the file starts with the plain SQLite header. */
    fun isPlaintext(file: File): Boolean {
        if (!file.isFile || file.length() < PLAIN_HEADER.length) return false
        val head = ByteArray(PLAIN_HEADER.length)
        file.inputStream().use { input ->
            if (input.read(head) != head.size) return false
        }
        return String(head, Charsets.US_ASCII) == PLAIN_HEADER
    }

    private fun passphrase(context: Context): ByteArray {
        val file = File(context.filesDir, PASS_FILE)
        if (file.isFile && file.length() > 1) {
            return decryptWithKeystore(file.readBytes())
        }
        val fresh = ByteArray(32).also { java.security.SecureRandom().nextBytes(it) }
        file.writeBytes(encryptWithKeystore(fresh))
        return fresh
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

    private fun encryptWithKeystore(plain: ByteArray): ByteArray {
        val cipher = Cipher.getInstance("AES/GCM/NoPadding")
        cipher.init(Cipher.ENCRYPT_MODE, keystoreKey())
        val iv = cipher.iv
        val body = cipher.doFinal(plain)
        return byteArrayOf(iv.size.toByte()) + iv + body
    }

    private fun decryptWithKeystore(payload: ByteArray): ByteArray {
        val ivLength = payload[0].toInt()
        require(ivLength in 12..16 && payload.size > ivLength + 1)
        val iv = payload.copyOfRange(1, 1 + ivLength)
        val body = payload.copyOfRange(1 + ivLength, payload.size)
        val cipher = Cipher.getInstance("AES/GCM/NoPadding")
        cipher.init(Cipher.DECRYPT_MODE, keystoreKey(), GCMParameterSpec(TAG_BITS, iv))
        return cipher.doFinal(body)
    }

    /**
     * Converts the existing plain database into an encrypted one:
     * copy → export into a new encrypted file → verify the row count → swap the files.
     * The original is kept as `*.plain.bak` until the encrypted file is in place.
     */
    private fun migrate(context: Context, plain: File, passphrase: ByteArray) {
        val copy = File(plain.parentFile, plain.name + ".migrating")
        val encrypted = File(plain.parentFile, plain.name + ".enc")
        // The database runs in WAL mode, so committed rows can still live in the -wal file.
        // Copying all three keeps them; SQLite replays the log when the copy is attached.
        plain.copyTo(copy, overwrite = true)
        for (suffix in listOf("-wal", "-shm")) {
            val side = File(plain.parentFile, plain.name + suffix)
            if (side.isFile) side.copyTo(File(plain.parentFile, copy.name + suffix), overwrite = true)
        }
        encrypted.delete()
        File(plain.parentFile, encrypted.name + "-wal").delete()
        File(plain.parentFile, encrypted.name + "-shm").delete()
        try {
            val db = SQLiteDatabase.openOrCreateDatabase(encrypted, passphrase, null, null)
            try {
                val source = copy.absolutePath.replace("'", "''")
                db.rawExecSQL("ATTACH DATABASE '$source' AS plaintext KEY ''")
                db.rawExecSQL("SELECT sqlcipher_export('main', 'plaintext')")
                db.rawExecSQL("DETACH DATABASE plaintext")
            } finally {
                db.close()
            }

            // Compare against the ORIGINAL database, not only the copy: if the copy itself were
            // ever incomplete, comparing copy with encrypted would still agree and we would swap
            // in a database missing rows. Both the copy and the encrypted file must match the
            // original count before anything is moved.
            val originalCount = countRows(plain, null, "transactions")
            val copyCount = countRows(copy, null, "transactions")
            val encryptedCount = countRows(encrypted, passphrase, "transactions")
            require(copyCount == originalCount) {
                "migration copy incomplete $copyCount != $originalCount"
            }
            require(encryptedCount == originalCount) {
                "row count mismatch $encryptedCount != $originalCount"
            }

            val backup = File(plain.parentFile, plain.name + ".plain.bak")
            backup.delete()
            require(plain.renameTo(backup)) { "cannot move the plain database" }
            if (!encrypted.renameTo(plain)) {
                backup.renameTo(plain)
                error("cannot move the encrypted database into place")
            }
            // The old log files belong to the plain file that is now the backup: leaving them
            // next to the encrypted database would make SQLite replay the wrong log.
            for (suffix in listOf("-wal", "-shm")) {
                File(plain.parentFile, plain.name + suffix).delete()
            }
            markFailed(context, false)
        } catch (t: Throwable) {
            Log.w(TAG, "database migration failed", t)
            markFailed(context, true)
            encrypted.delete()
            copy.delete()
            for (suffix in listOf("-wal", "-shm")) {
                File(plain.parentFile, copy.name + suffix).delete()
            }
            throw t
        }
        copy.delete()
        for (suffix in listOf("-wal", "-shm")) {
            File(plain.parentFile, copy.name + suffix).delete()
        }
    }

    private fun countRows(file: File, passphrase: ByteArray?, table: String): Long {
        val db = if (passphrase == null) {
            SQLiteDatabase.openOrCreateDatabase(file, "", null, null)
        } else {
            SQLiteDatabase.openOrCreateDatabase(file, passphrase, null, null)
        }
        return try {
            db.rawQuery("SELECT COUNT(*) FROM $table").use { cursor ->
                if (cursor.moveToFirst()) cursor.getLong(0) else -1L
            }
        } finally {
            db.close()
        }
    }
}
