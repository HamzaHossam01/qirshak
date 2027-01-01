package com.qirshak.app

import android.Manifest
import android.app.Application
import android.app.Notification
import android.app.NotificationManager
import android.content.Context
import androidx.room.Room
import androidx.sqlite.db.SupportSQLiteDatabase
import androidx.sqlite.db.SupportSQLiteOpenHelper
import androidx.sqlite.db.framework.FrameworkSQLiteOpenHelperFactory
import androidx.test.core.app.ApplicationProvider
import com.qirshak.app.core.util.NotificationHelper
import com.qirshak.app.data.local.DefaultSeedData
import com.qirshak.app.data.local.QirshakDatabase
import com.qirshak.app.data.local.entity.TransactionType
import com.qirshak.app.data.preferences.PreferencesRepository
import com.qirshak.app.data.repository.QirshakRepository
import com.qirshak.app.domain.parser.SmartCategorizer
import com.qirshak.app.domain.parser.SmsTransactionParser
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.Shadows.shadowOf
import org.robolectric.annotation.Config
import java.io.File
import java.time.LocalDate

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36], application = Application::class, qualifiers = "ar")
class JameyaFeatureRobolectricTest {

    private lateinit var app: Application
    private lateinit var context: Context
    private lateinit var db: QirshakDatabase
    private lateinit var prefsRepo: PreferencesRepository
    private lateinit var repository: QirshakRepository

    @Before
    fun setup() = runBlocking {
        app = ApplicationProvider.getApplicationContext()
        context = app
        shadowOf(app).grantPermissions(Manifest.permission.POST_NOTIFICATIONS)

        db = Room.inMemoryDatabaseBuilder(context, QirshakDatabase::class.java)
            .allowMainThreadQueries()
            .build()
        db.categoryDao().insertAll(DefaultSeedData.defaultCategories)
        db.accountDao().insertAll(DefaultSeedData.defaultAccounts)
        db.smsPatternDao().insertAll(DefaultSeedData.defaultSmsPatterns)

        prefsRepo = PreferencesRepository(context, testPreferencesStore(context))
        prefsRepo.clearAll()

        repository = QirshakRepository(
            context = context,
            db = db,
            prefsRepo = prefsRepo,
            categorizer = SmartCategorizer(db.merchantRuleDao()),
            smsParser = SmsTransactionParser(),
        )
    }

    @After
    fun tearDown() {
        db.close()
    }

    @Test
    fun `migration 3 to 4 creates jameya tables cleanly and preserves existing transactions`() {
        val dbFile = File(context.cacheDir, "test_migration_3_4.db")
        if (dbFile.exists()) dbFile.delete()

        // Create a v3 SQLite schema manually with an existing transaction
        val helperConfig = SupportSQLiteOpenHelper.Configuration.builder(context)
            .name(dbFile.absolutePath)
            .callback(object : SupportSQLiteOpenHelper.Callback(3) {
                override fun onCreate(db: SupportSQLiteDatabase) {
                    db.execSQL(
                        """
                        CREATE TABLE IF NOT EXISTS `transactions` (
                            `id` INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL,
                            `amount` INTEGER NOT NULL,
                            `currency` TEXT NOT NULL,
                            `type` TEXT NOT NULL,
                            `categoryId` INTEGER NOT NULL,
                            `merchant` TEXT NOT NULL,
                            `note` TEXT NOT NULL,
                            `timestamp` INTEGER NOT NULL,
                            `source` TEXT NOT NULL,
                            `rawSmsHash` TEXT,
                            `accountId` INTEGER NOT NULL,
                            `installmentId` INTEGER
                        )
                        """.trimIndent(),
                    )
                    db.execSQL(
                        """
                        INSERT INTO `transactions` (`amount`, `currency`, `type`, `categoryId`, `merchant`, `note`, `timestamp`, `source`, `rawSmsHash`, `accountId`, `installmentId`)
                        VALUES (15000, 'EGP', 'EXPENSE', 1, 'مطعم التجربة', 'قبل التحديث', 1700000000000, 'MANUAL', NULL, 1, NULL)
                        """.trimIndent(),
                    )
                }

                override fun onUpgrade(db: SupportSQLiteDatabase, oldVersion: Int, newVersion: Int) = Unit
            })
            .build()
        val sqliteHelper = FrameworkSQLiteOpenHelperFactory().create(helperConfig)
        val rawDb = sqliteHelper.writableDatabase
        QirshakDatabase.MIGRATION_3_4.migrate(rawDb)

        // Verify existing transaction survived and new tables accept inserts
        val txCursor = rawDb.query("SELECT merchant, amount FROM transactions")
        assertTrue(txCursor.moveToFirst())
        assertEquals("مطعم التجربة", txCursor.getString(0))
        assertEquals(15000L, txCursor.getLong(1))
        txCursor.close()

        rawDb.execSQL(
            """
            INSERT INTO `jameya` (`name`, `monthlyAmount`, `currency`, `membersCount`, `startDate`, `payoutDayOfMonth`, `myTurnIndex`, `reminderDaysBefore`, `status`, `note`, `createdAt`)
            VALUES ('جمعية اختبار', 100000, 'EGP', 5, 20000, 1, 2, 2, 'ACTIVE', '', 1700000000000)
            """.trimIndent(),
        )
        val jCursor = rawDb.query("SELECT name, monthlyAmount FROM jameya")
        assertTrue(jCursor.moveToFirst())
        assertEquals("جمعية اختبار", jCursor.getString(0))
        assertEquals(100000L, jCursor.getLong(1))
        jCursor.close()

        rawDb.close()
        sqliteHelper.close()
        dbFile.delete()
    }

    @Test
    fun `jameya create, pay round, delete transaction sync, receive payout, and member edit block`() = runBlocking {
        val members = listOf(
            QirshakRepository.JameyaMemberInput(name = "أحمد", phone = null, turnIndex = 1),
            QirshakRepository.JameyaMemberInput(name = "أنا", phone = null, turnIndex = 2),
            QirshakRepository.JameyaMemberInput(name = "سارة", phone = null, turnIndex = 3),
        )
        val jameyaId = repository.createJameya(
            name = "البيت",
            monthlyAmountMinor = 100_000L,
            currency = "EGP",
            startDateEpochDay = LocalDate.of(2026, 1, 5).toEpochDay(),
            payoutDayOfMonth = 5,
            myTurnIndex = 2,
            reminderDaysBefore = 2,
            note = "جمعية تجريبية",
            members = members,
        )
        assertTrue(jameyaId > 0L)

        // Editable before first payment
        val reordered = listOf(
            QirshakRepository.JameyaMemberInput(name = "سارة", phone = null, turnIndex = 1),
            QirshakRepository.JameyaMemberInput(name = "أنا", phone = null, turnIndex = 2),
            QirshakRepository.JameyaMemberInput(name = "أحمد", phone = null, turnIndex = 3),
        )
        assertTrue(repository.updateJameyaMembers(jameyaId, reordered, 2).isSuccess)

        val jameya = db.jameyaDao().getById(jameyaId)!!
        val rounds = db.jameyaDao().getRoundsSnapshot(jameyaId)
        assertEquals(3, rounds.size)

        // Pay round 1 -> creates expense in "جمعية" category
        repository.payJameyaRound(jameya, rounds[0])
        val roundsAfterPay = db.jameyaDao().getRoundsSnapshot(jameyaId)
        val paidRound = roundsAfterPay[0]
        assertTrue(paidRound.paidByMe)
        assertNotNull(paidRound.payTransactionId)

        val linkedExpense = repository.getTransactionById(paidRound.payTransactionId!!)
        assertNotNull(linkedExpense)
        assertEquals(TransactionType.EXPENSE, linkedExpense!!.type)
        assertEquals(100_000L, linkedExpense.amount)
        assertEquals(context.getString(R.string.repo_jameya_pay_note, "البيت", 1), linkedExpense.note)
        val jameyaCat = db.categoryDao().getAllSnapshot().firstOrNull {
            it.name == "جمعية" && it.type == TransactionType.EXPENSE
        }
        assertNotNull(jameyaCat)
        assertEquals(jameyaCat!!.id, linkedExpense.categoryId)

        // Editing members after payment must fail cleanly
        val editAfterPayResult = repository.updateJameyaMembers(jameyaId, reordered, 2)
        assertTrue(editAfterPayResult.isFailure)

        // Deleting the linked transaction reverts paidByMe automatically
        repository.deleteTransaction(linkedExpense)
        val roundsAfterDelete = db.jameyaDao().getRoundsSnapshot(jameyaId)
        assertFalse(roundsAfterDelete[0].paidByMe)
        assertNull(roundsAfterDelete[0].payTransactionId)

        // Receiving payout on my turn (round 2) creates income transaction for 3 * 1000 = 3000 EGP
        repository.receiveJameyaPayout(jameya, roundsAfterDelete[1])
        val roundsAfterPayout = db.jameyaDao().getRoundsSnapshot(jameyaId)
        assertTrue(roundsAfterPayout[1].payoutReceived)
        val payoutTx = repository.getTransactionById(roundsAfterPayout[1].payoutTransactionId!!)
        assertNotNull(payoutTx)
        assertEquals(TransactionType.INCOME, payoutTx!!.type)
        assertEquals(300_000L, payoutTx.amount)
        assertEquals("استلمت جمعية البيت", payoutTx.merchant)
        assertEquals(1, repository.transactionsFlow.first().size)
    }

    @Test
    fun `jameya reminder notification respects privacy mask and redacts lock screen`() {
        NotificationHelper.createChannels(context)
        NotificationHelper.showJameyaReminder(
            context = context,
            jameyaId = 9L,
            jameyaName = "العمل",
            amountMinor = 150_000L,
            currency = "EGP",
            daysUntilDue = 2,
            useArabicDigits = true,
            isPrivacyMaskEnabled = true,
        )

        val nm = context.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
        val notif = shadowOf(nm).getNotification(5009)
        assertNotNull(notif)
        assertEquals(Notification.VISIBILITY_PRIVATE, notif.visibility)
        val text = notif.extras.getString(Notification.EXTRA_TEXT).orEmpty()
        assertTrue(text.contains("••••"))
        val publicText = notif.publicVersion.extras.getString(Notification.EXTRA_TEXT).orEmpty()
        assertFalse(publicText.any { it.isDigit() })
    }
}
