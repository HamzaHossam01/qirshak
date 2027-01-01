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
import com.qirshak.app.data.local.entity.TransactionEntity
import com.qirshak.app.data.local.entity.TransactionType
import com.qirshak.app.data.preferences.PreferencesRepository
import com.qirshak.app.data.repository.QirshakRepository
import com.qirshak.app.domain.challenge.AchievementKey
import com.qirshak.app.domain.challenge.ChallengeDayStatus
import com.qirshak.app.domain.challenge.ChallengeMode
import com.qirshak.app.domain.challenge.ChallengeStatus
import com.qirshak.app.domain.challenge.ChallengeType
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
import org.robolectric.Shadows.shadowOf
import org.robolectric.annotation.Config
import java.io.File
import java.time.LocalDate
import java.time.ZoneId

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36], application = Application::class, qualifiers = "ar")
class ChallengeFeatureRobolectricTest {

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
            smsParser = SmsTransactionParser(),
        )
    }

    @After
    fun tearDown() {
        db.close()
    }

    @Test
    fun `migration 6 to 7 creates challenge, challenge_day, and achievement tables safely`() {
        val dbFile = File(context.cacheDir, "test_migration_6_7.db")
        if (dbFile.exists()) dbFile.delete()

        val helperConfig = SupportSQLiteOpenHelper.Configuration.builder(context)
            .name(dbFile.absolutePath)
            .callback(object : SupportSQLiteOpenHelper.Callback(6) {
                override fun onCreate(db: SupportSQLiteDatabase) {
                    db.execSQL("CREATE TABLE IF NOT EXISTS `debt` (`id` INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL, `personName` TEXT NOT NULL)")
                    db.execSQL("INSERT INTO `debt` (`personName`) VALUES ('كريم')")
                }

                override fun onUpgrade(db: SupportSQLiteDatabase, oldVersion: Int, newVersion: Int) = Unit
            })
            .build()

        val sqliteHelper = FrameworkSQLiteOpenHelperFactory().create(helperConfig)
        val rawDb = sqliteHelper.writableDatabase
        QirshakDatabase.MIGRATION_6_7.migrate(rawDb)

        rawDb.execSQL(
            """
            INSERT INTO `challenge` (`type`, `title`, `startDate`, `endDate`, `categoryFilter`, `mode`, `status`, `createdAt`)
            VALUES ('WEEK', 'أسبوع توفير', 20500, 20506, '', 'BLOCK_ALL', 'ACTIVE', 1700000000000)
            """.trimIndent(),
        )
        rawDb.execSQL(
            """
            INSERT OR IGNORE INTO `achievement` (`key`, `unlockedAt`)
            VALUES ('FIRST_CHALLENGE', 1700000000000)
            """.trimIndent(),
        )
        val c1 = rawDb.query("SELECT title, status FROM challenge")
        assertTrue(c1.moveToFirst())
        assertEquals("أسبوع توفير", c1.getString(0))
        assertEquals("ACTIVE", c1.getString(1))
        c1.close()

        val c2 = rawDb.query("SELECT `key` FROM achievement")
        assertTrue(c2.moveToFirst())
        assertEquals("FIRST_CHALLENGE", c2.getString(0))
        c2.close()

        rawDb.close()
        sqliteHelper.close()
        dbFile.delete()
    }

    @Test
    fun `creating challenge, evaluating clean and broken days, unlocking unique achievements, and wipe`() = runBlocking {
        val zone = ZoneId.systemDefault()
        val today = LocalDate.now(zone)
        val startDay = today.minusDays(3) // 3 past days clean, today pending

        // Block only category 2 (groceries)
        val challengeId = repository.createChallenge(
            title = "أسبوع بلا أكل بره",
            type = ChallengeType.WEEK,
            mode = ChallengeMode.BLOCK_CATEGORIES,
            blockedCategoryIds = setOf(2L),
            startDateEpochDay = startDay.toEpochDay(),
        )

        // Adding expense in non-blocked category 1 keeps challenge ACTIVE and unlocks FIRST_CHALLENGE + STREAK_3
        val unrelatedMillis = today.atTime(10, 0).atZone(zone).toInstant().toEpochMilli()
        repository.saveTransaction(
            TransactionEntity(
                amount = 15_000L,
                currency = "EGP",
                type = TransactionType.EXPENSE,
                categoryId = 1L,
                merchant = "سوبرماركت",
                timestamp = unrelatedMillis,
                accountId = 1L,
            ),
        )

        val afterCleanEval = db.challengeDao().getChallengeById(challengeId)!!
        assertEquals(ChallengeStatus.ACTIVE.name, afterCleanEval.status)

        val achievementsAfter3 = db.challengeDao().getAllAchievementsSnapshot()
        assertEquals(
            setOf(AchievementKey.FIRST_CHALLENGE.key, AchievementKey.STREAK_3.key),
            achievementsAfter3.map { it.key }.toSet(),
        )

        // Re-evaluating preserves unique achievements without duplication
        val secondPortfolio = repository.evaluateAllChallenges(notifyUser = false)
        assertEquals(3, secondPortfolio.currentStreak)
        assertTrue(secondPortfolio.newlyUnlockedAchievements.isEmpty())
        assertEquals(2, db.challengeDao().getAllAchievementsSnapshot().size)

        // Now spend in blocked category 2 today -> marks today SPENT, breaks challenge, and fires broken notification
        val blockedMillis = today.atTime(15, 0).atZone(zone).toInstant().toEpochMilli()
        repository.saveTransaction(
            TransactionEntity(
                amount = 9_500L,
                currency = "EGP",
                type = TransactionType.EXPENSE,
                categoryId = 2L,
                merchant = "مطعم",
                timestamp = blockedMillis,
                accountId = 1L,
            ),
        )

        val brokenChallenge = db.challengeDao().getChallengeById(challengeId)!!
        assertEquals(ChallengeStatus.FAILED.name, brokenChallenge.status)
        val days = db.challengeDao().getDaysForChallengeSnapshot(challengeId)
        val todayRow = days.first { it.date == today.toEpochDay() }
        assertEquals(ChallengeDayStatus.SPENT.name, todayRow.status)
        assertEquals(9_500L, todayRow.spentAmount)

        val nm = context.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
        val brokenNotif = shadowOf(nm).getNotification(6002)
        assertNotNull(brokenNotif)
        assertEquals(Notification.VISIBILITY_PRIVATE, brokenNotif.visibility)

        // Wipe deletes challenges, days, and achievements
        repository.deleteAllUserData()
        assertTrue(repository.challengesFlow.first().isEmpty())
        assertTrue(repository.allChallengeDaysFlow.first().isEmpty())
        assertTrue(repository.achievementsFlow.first().isEmpty())
    }

    @Test
    fun `streak notification formats digits cleanly and hides digits under privacy lockscreen`() {
        NotificationHelper.showChallengeStreakNotification(
            context = context,
            streakDays = 5,
            useArabicDigits = true,
            isPrivacyMaskEnabled = false,
        )
        val nm = context.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
        val notif = shadowOf(nm).getNotification(6001)
        assertNotNull(notif)
        assertEquals(Notification.VISIBILITY_PRIVATE, notif.visibility)
        val body = notif.extras.getString(Notification.EXTRA_TEXT).orEmpty()
        // Counts are Western digits app-wide (design rule, 8:02 PM); the public version carries none.
        assertTrue(body.contains("5"))
        val publicText = notif.publicVersion.extras.getString(Notification.EXTRA_TEXT).orEmpty()
        assertFalse(publicText.any { it.isDigit() })
    }
}
