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
import com.qirshak.app.data.local.entity.SavingsGoalEntity
import com.qirshak.app.data.preferences.PreferencesRepository
import com.qirshak.app.data.repository.QirshakRepository
import com.qirshak.app.domain.goal.GoalDelayCalculator
import com.qirshak.app.domain.parser.SmartCategorizer
import com.qirshak.app.domain.parser.SmsTransactionParser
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
import org.robolectric.annotation.Config
import java.io.File

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36], application = Application::class)
class GoalDelayFeatureRobolectricTest {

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
    fun migration_8_9_addsMonthlyContributionAndPrimaryColumnsSafely() {
        val dbFile = File(context.cacheDir, "migration_test_8_9.db")
        if (dbFile.exists()) dbFile.delete()

        val helperConfig = SupportSQLiteOpenHelper.Configuration.builder(context)
            .name(dbFile.name)
            .callback(object : SupportSQLiteOpenHelper.Callback(8) {
                override fun onCreate(db: SupportSQLiteDatabase) {
                    db.execSQL(
                        """
                        CREATE TABLE IF NOT EXISTS `savings_goals` (
                            `id` INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL,
                            `title` TEXT NOT NULL,
                            `targetAmountMinor` INTEGER NOT NULL,
                            `savedAmountMinor` INTEGER NOT NULL,
                            `deadlineMillis` INTEGER,
                            `createdAt` INTEGER NOT NULL
                        )
                        """.trimIndent(),
                    )
                    db.execSQL(
                        """
                        INSERT INTO `savings_goals` (`title`, `targetAmountMinor`, `savedAmountMinor`, `deadlineMillis`, `createdAt`)
                        VALUES ('صندوق طوارئ قديم', 500000, 100000, NULL, 1700000000000)
                        """.trimIndent(),
                    )
                }

                override fun onUpgrade(db: SupportSQLiteDatabase, oldVersion: Int, newVersion: Int) = Unit
            })
            .build()

        val sqliteHelper = FrameworkSQLiteOpenHelperFactory().create(helperConfig)
        val rawDb = sqliteHelper.writableDatabase
        QirshakDatabase.MIGRATION_8_9.migrate(rawDb)

        val cursor = rawDb.query(
            "SELECT title, monthlyContributionMinor, isPrimary FROM savings_goals WHERE title = 'صندوق طوارئ قديم'",
        )
        assertTrue(cursor.moveToFirst())
        assertEquals("صندوق طوارئ قديم", cursor.getString(0))
        assertEquals(0L, cursor.getLong(1))
        assertEquals(0, cursor.getInt(2))
        cursor.close()

        rawDb.close()
        sqliteHelper.close()
        if (dbFile.exists()) dbFile.delete()
    }

    @Test
    fun saveAndSwitchPrimaryGoal_tracksSinglePrimaryAndComputesDelay() = runBlocking {
        val id1 = repository.saveSavingsGoal(
            SavingsGoalEntity(
                title = "موبايل جديد",
                targetAmountMinor = 1000000L,
                savedAmountMinor = 200000L,
                monthlyContributionMinor = 300000L,
                isPrimary = false,
            ),
        )
        val id2 = repository.saveSavingsGoal(
            SavingsGoalEntity(
                title = "لابتوب",
                targetAmountMinor = 2000000L,
                savedAmountMinor = 500000L,
                monthlyContributionMinor = 600000L,
                isPrimary = true,
            ),
        )

        var goals = repository.getSavingsGoalsSnapshot()
        assertEquals(2, goals.size)
        assertFalse(goals.first { it.id == id1 }.isPrimary)
        assertTrue(goals.first { it.id == id2 }.isPrimary)

        repository.setPrimarySavingsGoal(id1)
        goals = repository.savingsGoalsFlow.first()
        val tracked = GoalDelayCalculator.pickTrackedGoal(goals)
        assertNotNull(tracked)
        assertEquals(id1, tracked!!.id)

        val impact = GoalDelayCalculator.calculateExpenseDelay(tracked, expenseMinor = 30000L)
        assertEquals(3, impact.delayDays)
    }
}
