package com.qirshak.app

import android.app.Application
import android.content.Context
import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import com.qirshak.app.data.local.DefaultSeedData
import com.qirshak.app.data.local.QirshakDatabase
import com.qirshak.app.data.local.entity.TransactionEntity
import com.qirshak.app.data.local.entity.TransactionType
import com.qirshak.app.data.preferences.PreferencesRepository
import com.qirshak.app.data.repository.QirshakRepository
import com.qirshak.app.domain.parser.SmartCategorizer
import com.qirshak.app.domain.parser.SmsTransactionParser
import com.qirshak.app.domain.receipt.TransactionItemInput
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

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36], application = Application::class)
class TransactionItemsStorageTest {

    private lateinit var context: Context
    private lateinit var db: QirshakDatabase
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
        val prefsRepo = PreferencesRepository(context, testPreferencesStore(context))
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

    private suspend fun newExpense(amountMinor: Long = 4850L): Long = repository.saveTransaction(
        TransactionEntity(
            amount = amountMinor,
            type = TransactionType.EXPENSE,
            categoryId = 1L,
            merchant = "سوبر ماركت الأمانة",
            note = "",
            timestamp = 1_700_000_000_000L,
            accountId = 1L,
        ),
    )

    @Test
    fun itemsAreStoredInTheOrderTheyWereTyped() = runBlocking {
        val txId = newExpense()
        repository.replaceTransactionItems(
            txId,
            listOf(
                TransactionItemInput(name = "طماطم", quantity = 2.0, lineTotalMinor = 3000),
                TransactionItemInput(name = "لبن جهينة", quantity = null, lineTotalMinor = 1850),
            ),
        )

        val stored = repository.getTransactionItems(txId)
        assertEquals(2, stored.size)
        assertEquals("طماطم", stored[0].name)
        assertEquals(2.0, stored[0].quantity!!, 0.0001)
        assertEquals(3000L, stored[0].lineTotalMinor)
        assertEquals(0, stored[0].position)
        assertEquals("لبن جهينة", stored[1].name)
        assertEquals(1, stored[1].position)
        assertEquals(1850L, stored[1].lineTotalMinor)
        assertEquals(4850L, stored.sumOf { it.lineTotalMinor })
    }

    @Test
    fun editingReplacesTheLinesInsteadOfDuplicatingThem() = runBlocking {
        val txId = newExpense()
        repository.replaceTransactionItems(
            txId,
            listOf(TransactionItemInput(name = "طماطم", quantity = 2.0, lineTotalMinor = 3000)),
        )
        repository.replaceTransactionItems(
            txId,
            listOf(
                TransactionItemInput(name = "خبز", quantity = null, lineTotalMinor = 1000),
                TransactionItemInput(name = "جبنة", quantity = 0.5, lineTotalMinor = 6275),
            ),
        )

        val stored = repository.getTransactionItems(txId)
        assertEquals(2, stored.size)
        assertEquals("خبز", stored[0].name)
        assertEquals("جبنة", stored[1].name)
    }

    @Test
    fun clearingTheLinesLeavesTheTransactionAlone() = runBlocking {
        val txId = newExpense()
        repository.replaceTransactionItems(
            txId,
            listOf(TransactionItemInput(name = "طماطم", quantity = 2.0, lineTotalMinor = 3000)),
        )
        repository.replaceTransactionItems(txId, emptyList())

        assertTrue(repository.getTransactionItems(txId).isEmpty())
        assertEquals(4850L, repository.getTransactionById(txId)!!.amount)
    }

    @Test
    fun deletingTheTransactionTakesItsLinesWithIt() = runBlocking {
        val txId = newExpense()
        repository.replaceTransactionItems(
            txId,
            listOf(TransactionItemInput(name = "طماطم", quantity = 2.0, lineTotalMinor = 3000)),
        )
        val tx = repository.getTransactionById(txId)!!
        repository.deleteTransaction(tx)

        assertTrue(repository.getTransactionItems(txId).isEmpty())
    }

    @Test
    fun itemsSurviveTheObservationFlow() = runBlocking {
        val txId = newExpense()
        repository.replaceTransactionItems(
            txId,
            listOf(TransactionItemInput(name = "طماطم", quantity = 2.0, lineTotalMinor = 3000)),
        )

        val observed = repository.observeTransactionItems(txId).first()
        assertEquals(1, observed.size)
        assertEquals("طماطم", observed[0].name)
    }
}
