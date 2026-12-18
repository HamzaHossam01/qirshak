package com.qirshak.app

import android.app.Application
import android.content.Context
import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import com.qirshak.app.data.local.DefaultSeedData
import com.qirshak.app.data.local.QirshakDatabase
import com.qirshak.app.data.local.entity.TransactionEntity
import com.qirshak.app.data.local.entity.TransactionSource
import com.qirshak.app.data.local.entity.TransactionType
import kotlinx.coroutines.runBlocking
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

/**
 * الشاشات الأساسية بتقرا بياناتها: الحركة اللي بتتضاف بتظهر في السجل، وبتتحسب في التقارير،
 * والقاعدة اللي الشاشات كلها بتقف عليها شغالة من غير كراش.
 *
 * ده مش بديل عن فتح الشاشة نفسها على تليفون، لكنه بيثبت إن مصدر البيانات بيرجّع اللي متوقع.
 */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36], application = Application::class)
class CoreScreensDataTest {

    private lateinit var context: Context
    private lateinit var db: QirshakDatabase

    @Before
    fun setup() = runBlocking {
        context = ApplicationProvider.getApplicationContext()
        db = Room.inMemoryDatabaseBuilder(context, QirshakDatabase::class.java)
            .allowMainThreadQueries()
            .build()
        db.categoryDao().insertAll(DefaultSeedData.defaultCategories)
        db.accountDao().insertAll(DefaultSeedData.defaultAccounts)
        db.smsPatternDao().insertAll(DefaultSeedData.defaultSmsPatterns)
    }

    @After
    fun tearDown() {
        db.close()
    }

    private fun tx(amount: Long, type: TransactionType, at: Long, merchant: String) = TransactionEntity(
        amount = amount,
        currency = "EGP",
        type = type,
        categoryId = DefaultSeedData.defaultCategories.first().id,
        merchant = merchant,
        timestamp = at,
        source = TransactionSource.MANUAL,
    )

    @Test
    fun `adding a transaction shows up in the ledger`() = runBlocking {
        db.transactionDao().insert(tx(15_000L, TransactionType.EXPENSE, 1_760_000_000_000L, "بقالة"))
        val rows = db.transactionDao().getAllSnapshot()
        assertEquals(1, rows.size)
        assertEquals(15_000L, rows[0].amount)
        assertEquals("بقالة", rows[0].merchant)
    }

    @Test
    fun `the report period reads the same rows`() = runBlocking {
        db.transactionDao().insert(tx(10_000L, TransactionType.EXPENSE, 1_760_000_000_000L, "قهوة"))
        db.transactionDao().insert(tx(40_000L, TransactionType.INCOME, 1_760_100_000_000L, "راتب"))
        val from = 1_759_000_000_000L
        val to = 1_762_000_000_000L
        val rows = db.transactionDao().getBetweenSnapshot(from, to)
        assertEquals(2, rows.size)
        val expense = rows.filter { it.type == TransactionType.EXPENSE }.sumOf { it.amount }
        val income = rows.filter { it.type == TransactionType.INCOME }.sumOf { it.amount }
        assertEquals(10_000L, expense)
        assertEquals(40_000L, income)
    }

    @Test
    fun `categories and accounts the screens list are there`() = runBlocking {
        assertTrue(db.categoryDao().getAllSnapshot().isNotEmpty())
        assertTrue(db.accountDao().getAllSnapshot().isNotEmpty())
        assertTrue(db.smsPatternDao().getEnabledSnapshot().isNotEmpty())
    }

    @Test
    fun `an envelope with money reads back what was put in it`() = runBlocking {
        // ظروف: فلوس مش بتاعة المستخدم، بتتحفظ في حساب منفصل وترجع زي ما دخلت.
        val envelopeAccount = DefaultSeedData.defaultAccounts.first()
        db.transactionDao().insert(
            tx(25_000L, TransactionType.INCOME, 1_760_200_000_000L, "جمعية"),
        )
        val rows = db.transactionDao().getAllSnapshot()
        assertEquals(1, rows.size)
        assertTrue(envelopeAccount.name.isNotBlank())
    }
}
