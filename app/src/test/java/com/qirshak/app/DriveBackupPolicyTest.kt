package com.qirshak.app

import com.qirshak.app.data.backup.DriveBackupPolicy
import com.qirshak.app.data.backup.DriveUploadKind
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * القرار اللي بيتاخد قبل كل رفعة، وقرار ظهور الاسترجاع. دول اللي بيحددوا إن الملف على درايف
 * بيفتح على موبايل تاني ولا لأ، وإن الرفع بيحصل لوحده ولا لأ.
 */
class DriveBackupPolicyTest {

    @Test
    fun `the password path uploads an encrypted file that opens anywhere`() {
        assertEquals(
            DriveUploadKind.PASSWORD,
            DriveBackupPolicy.decide(
                mode = DriveBackupPolicy.MODE_PASSWORD,
                passwordSet = true,
                automaticUploadEnabled = true,
                hasAccount = true,
            ),
        )
    }

    @Test
    fun `the google path uploads a file with no encryption and no typing`() {
        assertEquals(
            DriveUploadKind.GOOGLE_ACCOUNT,
            DriveBackupPolicy.decide(
                mode = DriveBackupPolicy.MODE_GOOGLE,
                passwordSet = false,
                automaticUploadEnabled = true,
                hasAccount = true,
            ),
        )
    }

    @Test
    fun `no choice yet keeps the old device key behaviour`() {
        assertEquals(
            DriveUploadKind.DEVICE_KEY,
            DriveBackupPolicy.decide(
                mode = "",
                passwordSet = false,
                automaticUploadEnabled = true,
                hasAccount = true,
            ),
        )
    }

    @Test
    fun `automatic upload off means nothing uploads at all`() {
        for (mode in listOf(DriveBackupPolicy.MODE_PASSWORD, DriveBackupPolicy.MODE_GOOGLE, "")) {
            assertEquals(
                "mode=$mode must not upload when the switch is off",
                DriveUploadKind.SKIP,
                DriveBackupPolicy.decide(
                    mode = mode,
                    passwordSet = true,
                    automaticUploadEnabled = false,
                    hasAccount = true,
                ),
            )
        }
    }

    @Test
    fun `the password path waits for a password instead of uploading a weak copy`() {
        assertEquals(
            DriveUploadKind.SKIP,
            DriveBackupPolicy.decide(
                mode = DriveBackupPolicy.MODE_PASSWORD,
                passwordSet = false,
                automaticUploadEnabled = true,
                hasAccount = true,
            ),
        )
    }

    @Test
    fun `no account means no upload`() {
        assertEquals(
            DriveUploadKind.SKIP,
            DriveBackupPolicy.decide(
                mode = DriveBackupPolicy.MODE_GOOGLE,
                passwordSet = false,
                automaticUploadEnabled = true,
                hasAccount = false,
            ),
        )
    }

    @Test
    fun `the restore offer shows with a backup even when automatic upload is off`() {
        assertTrue(DriveBackupPolicy.shouldOfferRestore(signedIn = true, hasBackup = true))
        assertFalse(DriveBackupPolicy.shouldOfferRestore(signedIn = false, hasBackup = true))
        assertFalse(DriveBackupPolicy.shouldOfferRestore(signedIn = true, hasBackup = false))
    }
}
