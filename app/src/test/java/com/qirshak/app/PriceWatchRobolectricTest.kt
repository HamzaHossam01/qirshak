package com.qirshak.app

import android.app.Application
import android.content.Context
import androidx.room.Room
import androidx.sqlite.db.SupportSQLiteDatabase
import androidx.sqlite.db.SupportSQLiteOpenHelper
import androidx.sqlite.db.framework.FrameworkSQLiteOpenHelperFactory
import androidx.test.core.app.ApplicationProvider
import com.qirshak.app.data.local.DefaultSeedData
import com.qirshak.app.data.local.QirshakDatabase
import com.qirshak.app.data.local.entity.TransactionEntity
import com.qirshak.app.data.local.entity.TransactionSource
import com.qirshak.app.data.local.entity.TransactionType
import com.qirshak.app.data.preferences.PreferencesRepository
import com.qirshak.app.data.repository.QirshakRepository
import com.qirshak.app.domain.pricewatch.PriceInflationCalculator
import com.qirshak.app.domain.parser.SmartCategorizer
import com.qirshak.app.domain.parser.SmsTransactionParser
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import java.io.File
import java.time.LocalDate
import java.time.ZoneId

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36], application = Application::class)
class PriceWatchRobolectricTest {

    private lateinit var context: Context
    private lateinit var db: QirshakDatabase
    private lateinit var prefsRepo: PreferencesRepository
    private lateinit var repository: QirshakRepository

    @Before
    fun setup() = runBlocking {
        context = ApplicationProvider.getApplicationContext()
        db = Room.inMemoryDatabaseBuilder(context, QirshakDatabase::class.java)
            .allowMainThreadQueries()
            .build()
        db.categoryDao().insertAll(DefaultSeedData.defaultCategories)
        db.accountDao().insertAll(DefaultSeedData.defaultAccounts)
        db.smsPatternDao().insertAll(DefaultSeedData.defaultSmsPatterns)

        prefsRepo = PreferencesRepository(context)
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
    fun `migration 4 to 5 creates price_watch and price_point tables cleanly`() {
        // In-memory: the migration is pure DDL, and a file-backed SQLite under the test JVM
        // can block on file locking (that is what hung this test in CI), which tests nothing
        // about the migration itself.
        val helperConfig = SupportSQLiteOpenHelper.Configuration.builder(context)
            .name(null)
            .callback(object : SupportSQLiteOpenHelper.Callback(4) {
                override fun onCreate(db: SupportSQLiteDatabase) {
                    db.execSQL("CREATE TABLE IF NOT EXISTS `jameya` (`id` INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL, `name` TEXT NOT NULL)")
                    db.execSQL("INSERT INTO `jameya` (`name`) VALUES ('جمعية قديمة')")
                }

                override fun onUpgrade(db: SupportSQLiteDatabase, oldVersion: Int, newVersion: Int) = Unit
            })
            .build()
        val sqliteHelper = FrameworkSQLiteOpenHelperFactory().create(helperConfig)
        val rawDb = sqliteHelper.writableDatabase
        QirshakDatabase.MIGRATION_4_5.migrate(rawDb)

        rawDb.execSQL(
            """
            INSERT INTO `price_watch` (`name`, `keywords`, `unitLabel`, `categoryId`, `createdAt`)
            VALUES ('لتر لبن', 'لبن,حليب', 'لتر', NULL, 1700000000000)
            """.trimIndent(),
        )
        val c = rawDb.query("SELECT name, unitLabel FROM price_watch")
        assertTrue(c.moveToFirst())
        assertEquals("لتر لبن", c.getString(0))
        assertEquals("لتر", c.getString(1))
        c.close()

        rawDb.close()
        sqliteHelper.close()
    }

    @Test
    fun `auto records price points without duplicates and backfills historical matches`() = runBlocking {
        val zone = ZoneId.of("Africa/Cairo")
        val janTs = LocalDate.of(2026, 1, 10).atTime(12, 0).atZone(zone).toInstant().toEpochMilli()
        val febTs = LocalDate.of(2026, 2, 10).atTime(12, 0).atZone(zone).toInstant().toEpochMilli()

        // Historical transaction saved BEFORE creating the watch
        val historicalTxId = repository.saveTransaction(
            TransactionEntity(
                amount = 4000L, // 40 EGP
                currency = "EGP",
                type = TransactionType.EXPENSE,
                categoryId = 2L,
                merchant = "سوبرماركت لبن طازج",
                timestamp = janTs,
                source = TransactionSource.MANUAL,
            ),
        )
        assertTrue(historicalTxId > 0L)

        val watchId = repository.createPriceWatch(
            name = "لبن",
            keywords = "لبن، حليب",
            unitLabel = "لتر",
            categoryId = null,
        )
        val watch = db.priceWatchDao().getWatchById(watchId)!!

        // Backfill preview finds the historical transaction
        val candidates = repository.previewHistoricalPriceMatches(watch)
        assertEquals(1, candidates.size)
        assertEquals(historicalTxId, candidates.first().id)

        val linked = repository.applyHistoricalPriceMatches(watch, candidates)
        assertEquals(1, linked)

        // Running preview again returns empty (already linked)
        assertTrue(repository.previewHistoricalPriceMatches(watch).isEmpty())

        // Saving a new matching transaction in Feb automatically creates a price point
        val febTxId = repository.saveTransaction(
            TransactionEntity(
                amount = 5000L, // 50 EGP -> +25%
                currency = "EGP",
                type = TransactionType.EXPENSE,
                categoryId = 2L,
                merchant = "شراء حليب",
                timestamp = febTs,
                source = TransactionSource.MANUAL,
            ),
        )
        // Updating the same transaction must NOT create a duplicate price point
        val febTx = repository.getTransactionById(febTxId)!!
        repository.updateTransaction(febTx.copy(note = "تعديل ملاحظة"))

        val points = repository.observePricePoints(watchId).first()
        assertEquals(2, points.size)

        val summary = PriceInflationCalculator.summarize(watchId, points, useArabicDigits = false, zoneId = zone)
        assertTrue(summary.hasEnoughData)
        assertEquals(25.0, summary.overallChangePercent!!, 0.01)
    }
}
