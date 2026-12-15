package com.qirshak.app.data.local

import android.content.Context
import android.database.sqlite.SQLiteDatabase as PlatformDatabase
import android.security.keystore.KeyGenParameterSpec
import android.security.keystore.KeyProperties
import android.util.Log
import com.qirshak.app.BuildConfig
import com.qirshak.app.core.util.StartupLog
import net.zetetic.database.sqlcipher.SQLiteDatabase
import java.io.File
import java.security.KeyStore
import javax.crypto.Cipher
import javax.crypto.KeyGenerator
import javax.crypto.SecretKey
import javax.crypto.spec.GCMParameterSpec

/**
 * Makes sure the database Room opens is a plain SQLite file.
 *
 * 1.0.2 shipped an encryption layer that could not load its native library on the phone, and the
 * app died on the first database open. Encryption is out of the app now, so the normal path is
 * plain SQLite and nothing native is loaded to open the ledger.
 *
 * This object only exists for the data: if the phone holds a database that the encryption attempt
 * already turned into a SQLCipher file, it puts the plain copy back, or reads the encrypted file
 * once and exports it to plain. Every call into SQLCipher sits inside a `catch (Throwable)` and
 * this whole object is called from inside one, so a missing or broken native library can no
 * longer take the app down. When the encrypted file cannot be read it is kept, never deleted.
 */
object DatabaseRescue {

    private const val TAG = "QirshakDb"
    private const val KEY_ALIAS = "qirshak-db-key"
    private const val PASS_FILE = "db-passphrase.enc"
    private const val PLAIN_HEADER = "SQLite format 3\u0000"
    private const val IV_LENGTH_BITS = 128

    /** Called before Room builds the database. Never throws. */
    fun ensurePlain(context: Context) {
        val db = context.getDatabasePath(QirshakDatabase.DB_NAME)
        if (!db.exists()) {
            // No live file: a recovery screen or an earlier attempt may have moved his ledger
            // aside. Put the newest copy that actually opens back in place before starting blank.
            restoreFromSetAside(db)
            return
        }
        if (isPlaintext(db)) return
        StartupLog.line("db: existing file is not plain SQLite, looking for a plain copy")
        if (restorePlainBackup(db)) {
            StartupLog.line("db: restored the plain copy the encryption attempt set aside")
            return
        }
        if (exportEncryptedToPlain(context, db)) {
            StartupLog.line("db: exported the encrypted database to plain, row counts match")
            return
        }
        keepAside(db)
    }

    /**
     * Finds a ledger that an earlier build moved aside, newest first, and restores the first one
     * that is plain SQLite and actually opens. Nothing is deleted; a candidate that does not open
     * is left where it is.
     */
    private fun restoreFromSetAside(db: File): Boolean {
        val candidates = db.parentFile?.listFiles()?.filter { file ->
            (file.name.startsWith(db.name + ".kept-") ||
                file.name == db.name + ".plain.bak" ||
                file.name.startsWith(db.name + ".encrypted-")) &&
                !file.name.endsWith("-wal") && !file.name.endsWith("-shm") && !file.name.endsWith("-journal")
        }.orEmpty().sortedByDescending { it.lastModified() }
        for (candidate in candidates) {
            // الـ-wal/-shm اللي لسه باسم الملف الحالي بتاعة الدفتر اللي اتحط على جنب، لأن اللي
            // اتنقل وقتها هو الملف الأساسي بس. بتتنقل معاه قبل أي مسح، وإلا الصفوف اللي لسه في
            // الـWAL تضيع والدفتر يرجع ناقص.
            adoptSidecars(db, candidate)
            if (!isPlaintext(candidate) || !opens(candidate)) continue
            db.delete()
            deleteSidecars(db)
            if (candidate.copyTo(db, overwrite = true).length() > 0) {
                adoptSidecars(candidate, db)
                if (!opens(db)) {
                    // مانرميهوش تاني على جنب عشان فحص فاشل: الملف رجع مكانه، وده أحسن من إننا
                    // نسيب المستخدم على دفتر فاضي. بنسجّل بس إن الفحص ما نجحش.
                    StartupLog.line("db: restored " + candidate.name + " but the open check did not pass")
                }
                StartupLog.line("db: restored the ledger set aside as " + candidate.name)
                return true
            }
        }
        return false
    }

    /**
     * True when the platform SQLite can read the file, which is what the app will do.
     *
     * The probe can lose a race with a connection that is still closing (the ledger was just
     * closed, or a stale -wal is still being released). One short retry keeps a good ledger from
     * staying aside and the app from starting blank.
     */
    private fun opens(file: File): Boolean {
        if (probe(file)) return true
        runCatching { Thread.sleep(60) }
        return probe(file)
    }

    /**
     * Test hook: lets a unit test stand in for the platform SQLite probe.
     *
     * The setter does nothing unless this is a debug build, so a release APK carries no way to
     * open it. When it is null — always, in the app — [probe] does exactly one real open attempt
     * and nothing else.
     */
    @Volatile
    internal var probeOverride: ((File) -> Boolean)? = null
        set(value) {
            if (BuildConfig.DEBUG) field = value
        }

    private fun probe(file: File): Boolean {
        probeOverride?.let { return it(file) }
        return runCatching {
        PlatformDatabase.openDatabase(file.absolutePath, null, PlatformDatabase.OPEN_READONLY).use { db ->
            db.rawQuery("SELECT count(*) FROM sqlite_master", null).use { cursor -> cursor.moveToFirst() }
        }
        }.getOrDefault(false)
    }

    private fun restorePlainBackup(db: File): Boolean {
        val backup = File(db.parentFile, db.name + ".plain.bak")
        if (!backup.isFile || !isPlaintext(backup)) return false
        // نفس السبب: الـwal/-shm بتاعة الدفتر ده بتتنقل مع النسخة، مش بتتمسح.
        adoptSidecars(db, backup)
        if (!db.delete()) return false
        deleteSidecars(db)
        if (!backup.renameTo(db)) return false
        adoptSidecars(backup, db)
        if (!opens(db)) {
            StartupLog.line("db: restored the plain copy but the open check did not pass")
        }
        return true
    }

    /**
     * Reads the encrypted file with SQLCipher once and writes a plain copy of it, verifying the
     * transaction count on both sides before anything is swapped.
     */
    private fun exportEncryptedToPlain(context: Context, encrypted: File): Boolean {
        return try {
            if (!loadLibrary(context)) {
                StartupLog.line("db: sqlcipher native library did not load, cannot read the old file")
                return false
            }
            val passphrase = storedPassphrase(context) ?: return false
            val out = File(encrypted.parentFile, encrypted.name + ".rescued")
            deleteSidecars(out)
            out.delete()
            val source = SQLiteDatabase.openOrCreateDatabase(encrypted, passphrase, null, null)
            try {
                val target = out.absolutePath.replace("'", "''")
                source.rawExecSQL("ATTACH DATABASE '$target' AS rescued KEY ''")
                source.rawExecSQL("SELECT sqlcipher_export('rescued')")
                source.rawExecSQL("DETACH DATABASE rescued")
            } finally {
                runCatching { source.close() }
            }
            if (!isPlaintext(out)) {
                StartupLog.line("db: the export did not produce a plain file")
                out.delete()
                return false
            }
            val expected = countRowsEncrypted(encrypted, passphrase)
            val actual = countRowsPlain(out)
            if (expected < 0 || actual != expected) {
                StartupLog.line("db: export row count " + actual + " does not match " + expected + ", keeping the old file")
                out.delete()
                return false
            }
            val kept = File(encrypted.parentFile, encrypted.name + ".encrypted-" + System.currentTimeMillis())
            if (!encrypted.renameTo(kept)) {
                out.delete()
                return false
            }
            deleteSidecars(encrypted)
            if (!out.renameTo(encrypted)) {
                kept.renameTo(encrypted)
                out.delete()
                return false
            }
            true
        } catch (t: Throwable) {
            // A missing native library is an Error, not an Exception: catch both.
            Log.w(TAG, "encrypted database export failed", t)
            StartupLog.throwable("db export", t)
            false
        }
    }

    private fun keepAside(db: File) {
        runCatching {
            val kept = File(db.parentFile, db.name + ".encrypted-" + System.currentTimeMillis())
            if (db.renameTo(kept)) {
                // الـ-wal/-shm بتاعة الملف ده بتتنقل معاه، مش بتتمسح. لو فضلت مكانها هتتطبق على
                // الدفتر الجديد الفاضي، ولو اتمسحت ممكن تضيع صفوف لسه ما اتكتبتش في الملف.
                moveSidecars(db, kept)
                StartupLog.line("db: kept the unreadable file as " + kept.name + " and starting a plain one")
            }
        }
    }

    /**
     * Hands the `-wal`/`-shm` of one ledger over to another name, without overwriting anything
     * that is already there. Used when a ledger is moved aside or brought back, so the rows that
     * are still in the write-ahead log travel with it.
     */
    private fun adoptSidecars(from: File, to: File) {
        for (suffix in listOf("-wal", "-shm")) {
            val source = File(from.parentFile, from.name + suffix)
            if (!source.isFile) continue
            val target = File(to.parentFile, to.name + suffix)
            if (target.exists()) continue
            runCatching { source.renameTo(target) }
        }
    }

    /** Moves `<name>-wal` and `<name>-shm` next to the file they belong to. */
    private fun moveSidecars(from: File, to: File) {
        for (suffix in listOf("-wal", "-shm")) {
            val sidecar = File(from.parentFile, from.name + suffix)
            if (!sidecar.isFile) continue
            runCatching { sidecar.renameTo(File(to.parentFile, to.name + suffix)) }
        }
    }

    private fun loadLibrary(context: Context): Boolean {
        if (runCatching { System.loadLibrary("sqlcipher") }.isSuccess) return true
        // Fall back to the copy the installer unpacked next to the app.
        val packaged = File(context.applicationInfo.nativeLibraryDir, "libsqlcipher.so")
        return runCatching { System.load(packaged.absolutePath) }.isSuccess
    }

    private fun storedPassphrase(context: Context): ByteArray? {
        val file = File(context.filesDir, PASS_FILE)
        if (!file.isFile || file.length() < 2) return null
        return runCatching { decryptWithKeystore(file.readBytes()) }.getOrNull()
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

    private fun decryptWithKeystore(payload: ByteArray): ByteArray {
        val ivLength = payload[0].toInt()
        require(ivLength in 12..16 && payload.size > ivLength + 1)
        val iv = payload.copyOfRange(1, 1 + ivLength)
        val body = payload.copyOfRange(1 + ivLength, payload.size)
        val cipher = Cipher.getInstance("AES/GCM/NoPadding")
        cipher.init(Cipher.DECRYPT_MODE, keystoreKey(), GCMParameterSpec(IV_LENGTH_BITS, iv))
        return cipher.doFinal(body)
    }

    fun isPlaintext(file: File): Boolean {
        if (!file.isFile || file.length() < PLAIN_HEADER.length) return false
        val head = ByteArray(PLAIN_HEADER.length)
        file.inputStream().use { input ->
            if (input.read(head) != head.size) return false
        }
        return String(head, Charsets.US_ASCII) == PLAIN_HEADER
    }

    private fun countRowsEncrypted(file: File, passphrase: ByteArray): Long = try {
        val db = SQLiteDatabase.openOrCreateDatabase(file, passphrase, null, null)
        try {
            db.rawQuery("SELECT COUNT(*) FROM transactions").use { cursor ->
                if (cursor.moveToFirst()) cursor.getLong(0) else -1L
            }
        } finally {
            runCatching { db.close() }
        }
    } catch (t: Throwable) {
        -1L
    }

    /** Counts with the platform SQLite, which is what the app itself will use from now on. */
    private fun countRowsPlain(file: File): Long = runCatching {
        PlatformDatabase.openDatabase(file.absolutePath, null, PlatformDatabase.OPEN_READONLY).use { db ->
            db.rawQuery("SELECT COUNT(*) FROM transactions", null).use { cursor ->
                if (cursor.moveToFirst()) cursor.getLong(0) else -1L
            }
        }
    }.getOrDefault(-1L)

    private fun deleteSidecars(file: File) {
        for (suffix in listOf("-wal", "-shm", "-journal")) {
            runCatching { File(file.parentFile, file.name + suffix).delete() }
        }
    }
}
