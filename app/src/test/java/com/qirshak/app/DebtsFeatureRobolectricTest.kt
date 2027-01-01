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
import com.qirshak.app.data.local.entity.TransactionType
import com.qirshak.app.data.preferences.PreferencesRepository
import com.qirshak.app.data.repository.QirshakRepository
import com.qirshak.app.domain.debt.DebtDirection
import com.qirshak.app.domain.debt.DebtStatus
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

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36], application = Application::class)
class DebtsFeatureRobolectricTest {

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
    fun `migration 5 to 6 creates debt and debt_payment tables cleanly`() {
        val dbFile = File(context.cacheDir, "test_migration_5_6.db")
        if (dbFile.exists()) dbFile.delete()

        val helperConfig = SupportSQLiteOpenHelper.Configuration.builder(context)
            .name(dbFile.absolutePath)
            .callback(object : SupportSQLiteOpenHelper.Callback(5) {
                override fun onCreate(db: SupportSQLiteDatabase) {
                    db.execSQL("CREATE TABLE IF NOT EXISTS `price_watch` (`id` INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL, `name` TEXT NOT NULL)")
                    db.execSQL("INSERT INTO `price_watch` (`name`) VALUES ('لتر لبن')")
                }

                override fun onUpgrade(db: SupportSQLiteDatabase, oldVersion: Int, newVersion: Int) = Unit
            })
            .build()
        val sqliteHelper = FrameworkSQLiteOpenHelperFactory().create(helperConfig)
        val rawDb = sqliteHelper.writableDatabase
        QirshakDatabase.MIGRATION_5_6.migrate(rawDb)

        rawDb.execSQL(
            """
            INSERT INTO `debt` (`personName`, `phone`, `direction`, `amount`, `currency`, `dueDate`, `note`, `status`, `createdAt`)
            VALUES ('طارق', '00000000000', 'THEY_OWE_ME', 50000, 'EGP', NULL, 'مشوار', 'OPEN', 1700000000000)
            """.trimIndent(),
        )
        val c = rawDb.query("SELECT personName, direction, amount FROM debt")
        assertTrue(c.moveToFirst())
        assertEquals("طارق", c.getString(0))
        assertEquals("THEY_OWE_ME", c.getString(1))
        assertEquals(50000L, c.getLong(2))
        c.close()

        rawDb.close()
        sqliteHelper.close()
        dbFile.delete()
    }

    @Test
    fun `recording payments updates settlement state and optionally logs transactions`() = runBlocking {
        val theyOweId = repository.createDebt(
            personName = "رامي",
            phone = "00000000000",
            direction = DebtDirection.THEY_OWE_ME,
            amountMinor = 60_000L, // 600 EGP
            currency = "EGP",
            dueDateEpochDay = null,
            note = "تذاكر",
        )
        val iOweId = repository.createDebt(
            personName = "ياسر",
            phone = null,
            direction = DebtDirection.I_OWE_THEM,
            amountMinor = 40_000L, // 400 EGP
            currency = "EGP",
            dueDateEpochDay = null,
            note = "حجز ملعب",
        )

        val d1 = db.debtDao().getDebtById(theyOweId)!!
        // Partial payment without tx
        repository.recordDebtPayment(
            debt = d1,
            amountMinor = 25_000L,
            dateMillis = 1700000000000L,
            note = "جزء أول",
            alsoLogTransaction = false,
        )
        assertEquals(DebtStatus.OPEN.name, db.debtDao().getDebtById(theyOweId)!!.status)
        assertTrue(repository.getAllTransactionsSnapshot().isEmpty())

        // Final payment WITH transaction logged -> INCOME
        repository.recordDebtPayment(
            debt = db.debtDao().getDebtById(theyOweId)!!,
            amountMinor = 35_000L,
            dateMillis = 1700000100000L,
            note = "باقي المبلغ",
            alsoLogTransaction = true,
        )
        assertEquals(DebtStatus.SETTLED.name, db.debtDao().getDebtById(theyOweId)!!.status)

        // Payment for I_OWE_THEM WITH transaction logged -> EXPENSE
        val d2 = db.debtDao().getDebtById(iOweId)!!
        repository.recordDebtPayment(
            debt = d2,
            amountMinor = 40_000L,
            dateMillis = 1700000200000L,
            note = "سداد كامل",
            alsoLogTransaction = true,
        )
        assertEquals(DebtStatus.SETTLED.name, db.debtDao().getDebtById(iOweId)!!.status)

        val txs = repository.getAllTransactionsSnapshot()
        assertEquals(2, txs.size)
        assertTrue(txs.any { it.type == TransactionType.INCOME && it.amount == 35_000L })
        assertTrue(txs.any { it.type == TransactionType.EXPENSE && it.amount == 40_000L })

        // Deleting a payment re-opens the debt
        val paymentsForD1 = repository.observeDebtPayments(theyOweId).first()
        repository.deleteDebtPayment(paymentsForD1.first())
        assertEquals(DebtStatus.OPEN.name, db.debtDao().getDebtById(theyOweId)!!.status)

        // Wipe clears debts and payments
        repository.deleteAllUserData()
        assertTrue(repository.debtsFlow.first().isEmpty())
        assertTrue(repository.allDebtPaymentsFlow.first().isEmpty())
    }
}
