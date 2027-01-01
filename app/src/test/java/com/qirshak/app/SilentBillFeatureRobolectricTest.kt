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
import com.qirshak.app.data.local.entity.SubscriptionEntity
import com.qirshak.app.data.local.entity.TransactionEntity
import com.qirshak.app.data.local.entity.TransactionSource
import com.qirshak.app.data.local.entity.TransactionType
import com.qirshak.app.data.preferences.PreferencesRepository
import com.qirshak.app.data.repository.QirshakRepository
import com.qirshak.app.domain.parser.SmartCategorizer
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.Shadows.shadowOf
import org.robolectric.annotation.Config
import java.io.File
import java.time.LocalDate
import java.time.ZoneId

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36], application = Application::class, qualifiers = "ar")
class SilentBillFeatureRobolectricTest {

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
        NotificationHelper.createChannels(context)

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
            smsParser = com.qirshak.app.domain.parser.SmsTransactionParser(),
        )
    }

    @After
    fun tearDown() {
        db.close()
    }

    @Test
    fun migration_7_8_creates_subscription_tables() {
        val dbFile = File(context.cacheDir, "migration_test_7_8.db")
        if (dbFile.exists()) dbFile.delete()

        val helperConfig = SupportSQLiteOpenHelper.Configuration.builder(context)
            .name(dbFile.name)
            .callback(object : SupportSQLiteOpenHelper.Callback(7) {
                override fun onCreate(db: SupportSQLiteDatabase) {
                    db.execSQL("CREATE TABLE IF NOT EXISTS `challenge` (`id` INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL, `title` TEXT NOT NULL)")
                }

                override fun onUpgrade(db: SupportSQLiteDatabase, oldVersion: Int, newVersion: Int) = Unit
            })
            .build()

        val sqliteHelper = FrameworkSQLiteOpenHelperFactory().create(helperConfig)
        val rawDb = sqliteHelper.writableDatabase
        QirshakDatabase.MIGRATION_7_8.migrate(rawDb)

        rawDb.execSQL(
            """
            INSERT INTO `subscription` (`merchantKey`, `displayName`, `amount`, `currency`, `cadence`, `lastChargeDate`, `nextExpectedDate`, `confidence`, `status`, `remindDaysBefore`, `note`, `createdAt`)
            VALUES ('spotify', 'Spotify Premium', 6000, 'EGP', 'MONTHLY', 20500, 20530, 0.9, 'SUGGESTED', 2, '', 1700000000000)
            """.trimIndent(),
        )

        val cursor = rawDb.query("SELECT displayName, cadence, amount FROM subscription WHERE merchantKey = 'spotify'")
        assertTrue(cursor.moveToFirst())
        assertEquals("Spotify Premium", cursor.getString(0))
        assertEquals("MONTHLY", cursor.getString(1))
        assertEquals(6000L, cursor.getLong(2))
        cursor.close()

        rawDb.close()
        sqliteHelper.close()
        if (dbFile.exists()) dbFile.delete()
    }

    @Test
    fun scanAndConfirmAndRecordChargeLifecycle() = runBlocking {
        val zoneId = ZoneId.systemDefault()
        fun dateMillis(year: Int, month: Int, day: Int): Long =
            LocalDate.of(year, month, day).atStartOfDay(zoneId).toInstant().toEpochMilli()

        // 1. Insert 3 monthly transactions for Spotify
        repository.saveTransaction(
            TransactionEntity(
                amount = 7500L,
                currency = "EGP",
                type = TransactionType.EXPENSE,
                categoryId = 1L,
                merchant = "Spotify *1234",
                timestamp = dateMillis(2026, 3, 5),
                accountId = 1L,
                source = TransactionSource.MANUAL,
            ),
        )
        repository.saveTransaction(
            TransactionEntity(
                amount = 7500L,
                currency = "EGP",
                type = TransactionType.EXPENSE,
                categoryId = 1L,
                merchant = "Spotify *1234",
                timestamp = dateMillis(2026, 4, 5),
                accountId = 1L,
                source = TransactionSource.MANUAL,
            ),
        )
        repository.saveTransaction(
            TransactionEntity(
                amount = 7500L,
                currency = "EGP",
                type = TransactionType.EXPENSE,
                categoryId = 1L,
                merchant = "Spotify *1234",
                timestamp = dateMillis(2026, 5, 5),
                accountId = 1L,
                source = TransactionSource.MANUAL,
            ),
        )

        // 2. Scan and suggest
        val suggestedCount = repository.scanAndSuggestSubscriptions()
        assertTrue(suggestedCount >= 1)

        val subs = repository.subscriptionsFlow.first()
        assertEquals(1, subs.size)
        val sub = subs.first()
        assertEquals("SUGGESTED", sub.status)
        assertEquals(7500L, sub.amount)

        // 3. Confirm
        repository.confirmSubscription(sub)
        val confirmedSub = repository.subscriptionsFlow.first().first()
        assertEquals("CONFIRMED", confirmedSub.status)

        // 4. Save 4th transaction -> automatic charge matching
        val tx4 = TransactionEntity(
            amount = 7500L,
            currency = "EGP",
            type = TransactionType.EXPENSE,
            categoryId = 1L,
            merchant = "Spotify *1234",
            timestamp = dateMillis(2026, 6, 5),
            accountId = 1L,
            source = TransactionSource.MANUAL,
        )
        repository.saveTransaction(tx4)

        val charges = db.subscriptionDao().getChargesForSubscriptionSnapshot(sub.id)
        assertTrue(charges.isNotEmpty())

        // 5. Delete user data wipes subscriptions
        repository.deleteAllUserData()
        assertTrue(repository.subscriptionsFlow.first().isEmpty())
    }

    @Test
    fun subscriptionReminderNotification_showsProperPrivacyText() {
        val sub = SubscriptionEntity(
            id = 42L,
            merchantKey = "netflix",
            displayName = "Netflix",
            amount = 25000L,
            currency = "EGP",
            cadence = "MONTHLY",
            lastChargeDate = 20500L,
            nextExpectedDate = 20530L,
            confidence = 0.95,
            status = "CONFIRMED",
            remindDaysBefore = 2,
        )

        NotificationHelper.showSubscriptionReminder(
            context = context,
            subscriptionId = sub.id,
            displayName = sub.displayName,
            amountMinor = sub.amount,
            currency = sub.currency,
            useArabicDigits = true,
            isPrivacyMaskEnabled = true,
        )

        val nm = context.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
        val notif = shadowOf(nm).getNotification(7000 + 42)
        assertNotNull(notif)
        assertEquals(Notification.VISIBILITY_PRIVATE, notif.visibility)

        val publicText = notif.publicVersion.extras.getString(Notification.EXTRA_TEXT).orEmpty()
        assertTrue(publicText.contains("تذكير باشتراك قادم"))
        assertFalse(publicText.contains("250"))
    }
}
