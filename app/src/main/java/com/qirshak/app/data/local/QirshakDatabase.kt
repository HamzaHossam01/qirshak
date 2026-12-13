package com.qirshak.app.data.local

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase
import androidx.room.TypeConverters
import androidx.room.migration.Migration
import androidx.sqlite.db.SupportSQLiteDatabase
import com.qirshak.app.data.local.dao.AccountDao
import com.qirshak.app.data.local.dao.BudgetDao
import com.qirshak.app.data.local.dao.CategoryDao
import com.qirshak.app.data.local.dao.CategoryRuleDao
import com.qirshak.app.data.local.dao.ChallengeDao
import com.qirshak.app.data.local.dao.CreditCardBillDao
import com.qirshak.app.data.local.dao.DebtDao
import com.qirshak.app.data.local.dao.EllemmaDao
import com.qirshak.app.data.local.dao.EnvelopeDao
import com.qirshak.app.data.local.dao.ExchangeRateDao
import com.qirshak.app.data.local.dao.ItemPriceDao
import com.qirshak.app.data.local.dao.GoldDao
import com.qirshak.app.data.local.dao.InstallmentDao
import com.qirshak.app.data.local.dao.JameyaDao
import com.qirshak.app.data.local.dao.MerchantRuleDao
import com.qirshak.app.data.local.dao.PriceWatchDao
import com.qirshak.app.data.local.dao.SavingsGoalDao
import com.qirshak.app.data.local.dao.SmsPatternDao
import com.qirshak.app.data.local.dao.SubscriptionDao
import com.qirshak.app.data.local.dao.TransactionDao
import com.qirshak.app.data.local.dao.TransactionItemDao
import com.qirshak.app.data.local.entity.AccountEntity
import com.qirshak.app.data.local.entity.AchievementEntity
import com.qirshak.app.data.local.entity.BudgetEntity
import com.qirshak.app.data.local.entity.CategoryEntity
import com.qirshak.app.data.local.entity.CategoryRuleEntity
import com.qirshak.app.data.local.entity.ChallengeDayEntity
import com.qirshak.app.data.local.entity.ChallengeEntity
import com.qirshak.app.data.local.entity.Converters
import com.qirshak.app.data.local.entity.CreditCardBillEntity
import com.qirshak.app.data.local.entity.DebtEntity
import com.qirshak.app.data.local.entity.DebtPaymentEntity
import com.qirshak.app.data.local.entity.EllemmaPersonEntity
import com.qirshak.app.data.local.entity.EllemmaSessionEntity
import com.qirshak.app.data.local.entity.EnvelopeEntity
import com.qirshak.app.data.local.entity.EnvelopeEntryEntity
import com.qirshak.app.data.local.entity.ExchangeRateCacheEntity
import com.qirshak.app.data.local.entity.ItemPriceEntity
import com.qirshak.app.data.local.entity.GoldHoldingEntity
import com.qirshak.app.data.local.entity.GoldPriceCacheEntity
import com.qirshak.app.data.local.entity.InstallmentEntity
import com.qirshak.app.data.local.entity.InstallmentPaymentEntity
import com.qirshak.app.data.local.entity.JameyaEntity
import com.qirshak.app.data.local.entity.JameyaMemberEntity
import com.qirshak.app.data.local.entity.JameyaRoundEntity
import com.qirshak.app.data.local.entity.MerchantRuleEntity
import com.qirshak.app.data.local.entity.PricePointEntity
import com.qirshak.app.data.local.entity.PriceWatchEntity
import com.qirshak.app.data.local.entity.SavingsGoalEntity
import com.qirshak.app.data.local.entity.SmsPatternEntity
import com.qirshak.app.data.local.entity.SubscriptionChargeEntity
import com.qirshak.app.data.local.entity.SubscriptionEntity
import com.qirshak.app.data.local.entity.TransactionEntity
import com.qirshak.app.data.local.entity.TransactionItemEntity
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch

@Database(
    entities = [
        TransactionEntity::class,
        TransactionItemEntity::class,
        CategoryEntity::class,
        AccountEntity::class,
        BudgetEntity::class,
        InstallmentEntity::class,
        InstallmentPaymentEntity::class,
        MerchantRuleEntity::class,
        GoldHoldingEntity::class,
        GoldPriceCacheEntity::class,
        SmsPatternEntity::class,
        SavingsGoalEntity::class,
        CategoryRuleEntity::class,
        JameyaEntity::class,
        JameyaMemberEntity::class,
        JameyaRoundEntity::class,
        PriceWatchEntity::class,
        PricePointEntity::class,
        DebtEntity::class,
        DebtPaymentEntity::class,
        ChallengeEntity::class,
        ChallengeDayEntity::class,
        AchievementEntity::class,
        SubscriptionEntity::class,
        SubscriptionChargeEntity::class,
        ExchangeRateCacheEntity::class,
        EllemmaSessionEntity::class,
        EllemmaPersonEntity::class,
        ItemPriceEntity::class,
        EnvelopeEntity::class,
        EnvelopeEntryEntity::class,
        CreditCardBillEntity::class,
    ],
    version = 15,
    exportSchema = true,
)
@TypeConverters(Converters::class)
abstract class QirshakDatabase : RoomDatabase() {

    abstract fun transactionDao(): TransactionDao
    abstract fun transactionItemDao(): TransactionItemDao
    abstract fun categoryDao(): CategoryDao
    abstract fun accountDao(): AccountDao
    abstract fun budgetDao(): BudgetDao
    abstract fun installmentDao(): InstallmentDao
    abstract fun merchantRuleDao(): MerchantRuleDao
    abstract fun categoryRuleDao(): CategoryRuleDao
    abstract fun goldDao(): GoldDao
    abstract fun smsPatternDao(): SmsPatternDao
    abstract fun savingsGoalDao(): SavingsGoalDao
    abstract fun jameyaDao(): JameyaDao
    abstract fun priceWatchDao(): PriceWatchDao
    abstract fun debtDao(): DebtDao
    abstract fun challengeDao(): ChallengeDao
    abstract fun subscriptionDao(): SubscriptionDao
    abstract fun exchangeRateDao(): ExchangeRateDao
    abstract fun ellemmaDao(): EllemmaDao
    abstract fun itemPriceDao(): ItemPriceDao
    abstract fun envelopeDao(): EnvelopeDao
    abstract fun creditCardBillDao(): CreditCardBillDao

    companion object {
        const val DB_NAME = "qirshak_db"

        val MIGRATION_1_2 = object : Migration(1, 2) {
            override fun migrate(db: SupportSQLiteDatabase) {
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
                    """.trimIndent()
                )
            }
        }

        val MIGRATION_2_3 = object : Migration(2, 3) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL(
                    """
                    CREATE TABLE IF NOT EXISTS `category_rules` (
                        `id` INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL,
                        `pattern` TEXT NOT NULL,
                        `matchType` TEXT NOT NULL,
                        `categoryId` INTEGER NOT NULL,
                        `createdAt` INTEGER NOT NULL,
                        `hitCount` INTEGER NOT NULL
                    )
                    """.trimIndent()
                )
                db.execSQL(
                    """
                    INSERT OR IGNORE INTO `category_rules` (`pattern`, `matchType`, `categoryId`, `createdAt`, `hitCount`)
                    SELECT `pattern`, 'CONTAINS', `categoryId`, 0, `hits` FROM `merchant_rules` WHERE `pattern` != ''
                    """.trimIndent()
                )
            }
        }

        val MIGRATION_3_4 = object : Migration(3, 4) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL(
                    """
                    CREATE TABLE IF NOT EXISTS `jameya` (
                        `id` INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL,
                        `name` TEXT NOT NULL,
                        `monthlyAmount` INTEGER NOT NULL,
                        `currency` TEXT NOT NULL,
                        `membersCount` INTEGER NOT NULL,
                        `startDate` INTEGER NOT NULL,
                        `payoutDayOfMonth` INTEGER NOT NULL,
                        `myTurnIndex` INTEGER NOT NULL,
                        `reminderDaysBefore` INTEGER NOT NULL,
                        `status` TEXT NOT NULL,
                        `note` TEXT NOT NULL,
                        `createdAt` INTEGER NOT NULL
                    )
                    """.trimIndent()
                )
                db.execSQL(
                    """
                    CREATE TABLE IF NOT EXISTS `jameya_member` (
                        `id` INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL,
                        `jameyaId` INTEGER NOT NULL,
                        `name` TEXT NOT NULL,
                        `phone` TEXT,
                        `turnIndex` INTEGER NOT NULL,
                        FOREIGN KEY(`jameyaId`) REFERENCES `jameya`(`id`) ON UPDATE NO ACTION ON DELETE CASCADE
                    )
                    """.trimIndent()
                )
                db.execSQL("CREATE INDEX IF NOT EXISTS `index_jameya_member_jameyaId` ON `jameya_member` (`jameyaId`)")
                db.execSQL(
                    """
                    CREATE TABLE IF NOT EXISTS `jameya_round` (
                        `id` INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL,
                        `jameyaId` INTEGER NOT NULL,
                        `roundNumber` INTEGER NOT NULL,
                        `dueDate` INTEGER NOT NULL,
                        `recipientMemberId` INTEGER,
                        `paidByMe` INTEGER NOT NULL,
                        `paidDate` INTEGER,
                        `payTransactionId` INTEGER,
                        `payoutReceived` INTEGER NOT NULL,
                        `payoutDate` INTEGER,
                        `payoutTransactionId` INTEGER,
                        FOREIGN KEY(`jameyaId`) REFERENCES `jameya`(`id`) ON UPDATE NO ACTION ON DELETE CASCADE
                    )
                    """.trimIndent()
                )
                db.execSQL("CREATE INDEX IF NOT EXISTS `index_jameya_round_jameyaId` ON `jameya_round` (`jameyaId`)")
            }
        }

        val MIGRATION_4_5 = object : Migration(4, 5) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL(
                    """
                    CREATE TABLE IF NOT EXISTS `price_watch` (
                        `id` INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL,
                        `name` TEXT NOT NULL,
                        `keywords` TEXT NOT NULL,
                        `unitLabel` TEXT NOT NULL,
                        `categoryId` INTEGER,
                        `createdAt` INTEGER NOT NULL
                    )
                    """.trimIndent()
                )
                db.execSQL(
                    """
                    CREATE TABLE IF NOT EXISTS `price_point` (
                        `id` INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL,
                        `watchId` INTEGER NOT NULL,
                        `pricePerUnit` INTEGER NOT NULL,
                        `quantity` REAL NOT NULL,
                        `totalAmount` INTEGER NOT NULL,
                        `date` INTEGER NOT NULL,
                        `transactionId` INTEGER,
                        `note` TEXT NOT NULL,
                        FOREIGN KEY(`watchId`) REFERENCES `price_watch`(`id`) ON UPDATE NO ACTION ON DELETE CASCADE
                    )
                    """.trimIndent()
                )
                db.execSQL("CREATE INDEX IF NOT EXISTS `index_price_point_watchId` ON `price_point` (`watchId`)")
                db.execSQL("CREATE INDEX IF NOT EXISTS `index_price_point_transactionId` ON `price_point` (`transactionId`)")
            }
        }

        val MIGRATION_5_6 = object : Migration(5, 6) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL(
                    """
                    CREATE TABLE IF NOT EXISTS `debt` (
                        `id` INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL,
                        `personName` TEXT NOT NULL,
                        `phone` TEXT,
                        `direction` TEXT NOT NULL,
                        `amount` INTEGER NOT NULL,
                        `currency` TEXT NOT NULL,
                        `dueDate` INTEGER,
                        `note` TEXT NOT NULL,
                        `status` TEXT NOT NULL,
                        `createdAt` INTEGER NOT NULL
                    )
                    """.trimIndent()
                )
                db.execSQL(
                    """
                    CREATE TABLE IF NOT EXISTS `debt_payment` (
                        `id` INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL,
                        `debtId` INTEGER NOT NULL,
                        `amount` INTEGER NOT NULL,
                        `date` INTEGER NOT NULL,
                        `note` TEXT NOT NULL,
                        `transactionId` INTEGER,
                        FOREIGN KEY(`debtId`) REFERENCES `debt`(`id`) ON UPDATE NO ACTION ON DELETE CASCADE
                    )
                    """.trimIndent()
                )
                db.execSQL("CREATE INDEX IF NOT EXISTS `index_debt_payment_debtId` ON `debt_payment` (`debtId`)")
                db.execSQL("CREATE INDEX IF NOT EXISTS `index_debt_payment_transactionId` ON `debt_payment` (`transactionId`)")
            }
        }

        val MIGRATION_6_7 = object : Migration(6, 7) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL(
                    """
                    CREATE TABLE IF NOT EXISTS `challenge` (
                        `id` INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL,
                        `type` TEXT NOT NULL,
                        `title` TEXT NOT NULL,
                        `startDate` INTEGER NOT NULL,
                        `endDate` INTEGER NOT NULL,
                        `categoryFilter` TEXT NOT NULL,
                        `mode` TEXT NOT NULL,
                        `status` TEXT NOT NULL,
                        `createdAt` INTEGER NOT NULL
                    )
                    """.trimIndent()
                )
                db.execSQL(
                    """
                    CREATE TABLE IF NOT EXISTS `challenge_day` (
                        `id` INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL,
                        `challengeId` INTEGER NOT NULL,
                        `date` INTEGER NOT NULL,
                        `status` TEXT NOT NULL,
                        `spentAmount` INTEGER NOT NULL,
                        FOREIGN KEY(`challengeId`) REFERENCES `challenge`(`id`) ON UPDATE NO ACTION ON DELETE CASCADE
                    )
                    """.trimIndent()
                )
                db.execSQL("CREATE INDEX IF NOT EXISTS `index_challenge_day_challengeId` ON `challenge_day` (`challengeId`)")
                db.execSQL("CREATE UNIQUE INDEX IF NOT EXISTS `index_challenge_day_challengeId_date` ON `challenge_day` (`challengeId`, `date`)")
                db.execSQL(
                    """
                    CREATE TABLE IF NOT EXISTS `achievement` (
                        `id` INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL,
                        `key` TEXT NOT NULL,
                        `unlockedAt` INTEGER NOT NULL
                    )
                    """.trimIndent()
                )
                db.execSQL("CREATE UNIQUE INDEX IF NOT EXISTS `index_achievement_key` ON `achievement` (`key`)")
            }
        }

        val MIGRATION_7_8 = object : Migration(7, 8) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL(
                    """
                    CREATE TABLE IF NOT EXISTS `subscription` (
                        `id` INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL,
                        `merchantKey` TEXT NOT NULL,
                        `displayName` TEXT NOT NULL,
                        `amount` INTEGER NOT NULL,
                        `currency` TEXT NOT NULL,
                        `cadence` TEXT NOT NULL,
                        `lastChargeDate` INTEGER NOT NULL,
                        `nextExpectedDate` INTEGER NOT NULL,
                        `confidence` REAL NOT NULL,
                        `status` TEXT NOT NULL,
                        `remindDaysBefore` INTEGER NOT NULL,
                        `categoryId` INTEGER,
                        `note` TEXT NOT NULL,
                        `createdAt` INTEGER NOT NULL
                    )
                    """.trimIndent()
                )
                db.execSQL("CREATE INDEX IF NOT EXISTS `index_subscription_merchantKey` ON `subscription` (`merchantKey`)")
                db.execSQL(
                    """
                    CREATE TABLE IF NOT EXISTS `subscription_charge` (
                        `id` INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL,
                        `subscriptionId` INTEGER NOT NULL,
                        `transactionId` INTEGER,
                        `amount` INTEGER NOT NULL,
                        `date` INTEGER NOT NULL,
                        FOREIGN KEY(`subscriptionId`) REFERENCES `subscription`(`id`) ON UPDATE NO ACTION ON DELETE CASCADE
                    )
                    """.trimIndent()
                )
                db.execSQL("CREATE INDEX IF NOT EXISTS `index_subscription_charge_subscriptionId` ON `subscription_charge` (`subscriptionId`)")
                db.execSQL("CREATE INDEX IF NOT EXISTS `index_subscription_charge_transactionId` ON `subscription_charge` (`transactionId`)")
            }
        }

        val MIGRATION_8_9 = object : Migration(8, 9) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL("ALTER TABLE `savings_goals` ADD COLUMN `monthlyContributionMinor` INTEGER NOT NULL DEFAULT 0")
                db.execSQL("ALTER TABLE `savings_goals` ADD COLUMN `isPrimary` INTEGER NOT NULL DEFAULT 0")
            }
        }

        val MIGRATION_9_10 = object : Migration(9, 10) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL(
                    """
                    CREATE TABLE IF NOT EXISTS `exchange_rate_cache` (
                        `code` TEXT NOT NULL,
                        `rateToEgp` TEXT NOT NULL,
                        `ratePerUsd` TEXT NOT NULL,
                        `rateDate` TEXT NOT NULL,
                        `source` TEXT NOT NULL,
                        `fetchedAt` INTEGER NOT NULL,
                        PRIMARY KEY(`code`)
                    )
                    """.trimIndent()
                )
            }
        }

        val MIGRATION_10_11 = object : Migration(10, 11) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL(
                    """
                    CREATE TABLE IF NOT EXISTS `ellemma_session` (
                        `id` INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL,
                        `title` TEXT NOT NULL,
                        `totalMinor` INTEGER NOT NULL,
                        `currency` TEXT NOT NULL,
                        `note` TEXT NOT NULL,
                        `createdAt` INTEGER NOT NULL,
                        `updatedAt` INTEGER NOT NULL
                    )
                    """.trimIndent()
                )
                db.execSQL(
                    """
                    CREATE TABLE IF NOT EXISTS `ellemma_person` (
                        `id` INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL,
                        `sessionId` INTEGER NOT NULL,
                        `name` TEXT NOT NULL,
                        `adjustmentMinor` INTEGER NOT NULL,
                        `paidMinor` INTEGER NOT NULL,
                        `position` INTEGER NOT NULL,
                        FOREIGN KEY(`sessionId`) REFERENCES `ellemma_session`(`id`) ON UPDATE NO ACTION ON DELETE CASCADE
                    )
                    """.trimIndent()
                )
                db.execSQL("CREATE INDEX IF NOT EXISTS `index_ellemma_person_sessionId` ON `ellemma_person` (`sessionId`)")
            }
        }

        val MIGRATION_11_12 = object : Migration(11, 12) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL(
                    """
                    CREATE TABLE IF NOT EXISTS `item_price` (
                        `id` INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL,
                        `itemKey` TEXT NOT NULL,
                        `displayName` TEXT NOT NULL,
                        `unit` TEXT NOT NULL,
                        `quantity` REAL NOT NULL,
                        `totalMinor` INTEGER NOT NULL,
                        `unitPriceMinor` INTEGER NOT NULL,
                        `recordedAt` INTEGER NOT NULL,
                        `transactionId` INTEGER
                    )
                    """.trimIndent()
                )
                db.execSQL("CREATE INDEX IF NOT EXISTS `index_item_price_itemKey` ON `item_price` (`itemKey`)")
            }
        }

        val MIGRATION_12_13 = object : Migration(12, 13) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL(
                    """
                    CREATE TABLE IF NOT EXISTS `envelope` (
                        `id` INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL,
                        `name` TEXT NOT NULL,
                        `note` TEXT NOT NULL,
                        `createdAt` INTEGER NOT NULL
                    )
                    """.trimIndent()
                )
                db.execSQL(
                    """
                    CREATE TABLE IF NOT EXISTS `envelope_entry` (
                        `id` INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL,
                        `envelopeId` INTEGER NOT NULL,
                        `amountMinor` INTEGER NOT NULL,
                        `note` TEXT NOT NULL,
                        `createdAt` INTEGER NOT NULL,
                        FOREIGN KEY(`envelopeId`) REFERENCES `envelope`(`id`) ON UPDATE NO ACTION ON DELETE CASCADE
                    )
                    """.trimIndent()
                )
                db.execSQL("CREATE INDEX IF NOT EXISTS `index_envelope_entry_envelopeId` ON `envelope_entry` (`envelopeId`)")
            }
        }

        val MIGRATION_13_14 = object : Migration(13, 14) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL(
                    """
                    CREATE TABLE IF NOT EXISTS `credit_card_bill` (
                        `id` INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL,
                        `bankName` TEXT NOT NULL,
                        `bankId` TEXT,
                        `totalDueMinor` INTEGER,
                        `minimumDueMinor` INTEGER,
                        `currency` TEXT NOT NULL,
                        `dueDateEpochDay` INTEGER,
                        `dueDateAmbiguous` INTEGER NOT NULL,
                        `yearInferred` INTEGER NOT NULL,
                        `cardLast4` TEXT,
                        `confidence` TEXT NOT NULL,
                        `score` INTEGER NOT NULL,
                        `rawBody` TEXT NOT NULL,
                        `sender` TEXT,
                        `receivedAt` INTEGER NOT NULL,
                        `status` TEXT NOT NULL,
                        `reminderDaysBefore` INTEGER NOT NULL,
                        `reminderAtMillis` INTEGER,
                        `createdAt` INTEGER NOT NULL
                    )
                    """.trimIndent()
                )
                db.execSQL("CREATE INDEX IF NOT EXISTS `index_credit_card_bill_status` ON `credit_card_bill` (`status`)")
                db.execSQL("CREATE INDEX IF NOT EXISTS `index_credit_card_bill_dueDateEpochDay` ON `credit_card_bill` (`dueDateEpochDay`)")
            }
        }

        val MIGRATION_14_15 = object : Migration(14, 15) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL(
                    """
                    CREATE TABLE IF NOT EXISTS `transaction_items` (
                        `id` INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL,
                        `transactionId` INTEGER NOT NULL,
                        `name` TEXT NOT NULL,
                        `quantity` REAL,
                        `lineTotalMinor` INTEGER NOT NULL,
                        `unitHint` TEXT,
                        `position` INTEGER NOT NULL,
                        FOREIGN KEY(`transactionId`) REFERENCES `transactions`(`id`) ON UPDATE NO ACTION ON DELETE CASCADE
                    )
                    """.trimIndent()
                )
                db.execSQL("CREATE INDEX IF NOT EXISTS `index_transaction_items_transactionId` ON `transaction_items` (`transactionId`)")
            }
        }

        val ALL_MIGRATIONS: Array<Migration> = arrayOf(
            MIGRATION_1_2,
            MIGRATION_2_3,
            MIGRATION_3_4,
            MIGRATION_4_5,
            MIGRATION_5_6,
            MIGRATION_6_7,
            MIGRATION_7_8,
            MIGRATION_8_9,
            MIGRATION_9_10,
            MIGRATION_10_11,
            MIGRATION_11_12,
            MIGRATION_12_13,
            MIGRATION_13_14,
            MIGRATION_14_15,
        )

        fun create(context: Context): QirshakDatabase {
            lateinit var instance: QirshakDatabase
            val callback = object : Callback() {
                override fun onOpen(db: SupportSQLiteDatabase) {
                    super.onOpen(db)
                    // The encrypted database opened: the plaintext migration copy is no longer
                    // needed and must not stay on the device.
                    DatabaseEncryption.clearPlainBackup(context.applicationContext)
                }

                override fun onCreate(db: SupportSQLiteDatabase) {
                    super.onCreate(db)
                    CoroutineScope(Dispatchers.IO).launch {
                        seedDefaults(instance)
                    }
                }
            }
            val builder = Room.databaseBuilder(
                context.applicationContext,
                QirshakDatabase::class.java,
                DB_NAME,
            )
                .addMigrations(*ALL_MIGRATIONS)
                .addCallback(callback)
            // SQLCipher opens the file with a key held by the Android Keystore. If the key or
            // the migration is unavailable the builder stays plain, so the app always opens.
            DatabaseEncryption.prepare(context.applicationContext)?.let(builder::openHelperFactory)
            instance = builder.build()
            return instance
        }

        suspend fun seedDefaults(db: QirshakDatabase) {
            if (db.categoryDao().getAllSnapshot().isEmpty()) {
                db.categoryDao().insertAll(DefaultSeedData.defaultCategories)
            }
            if (db.accountDao().getAllSnapshot().isEmpty()) {
                db.accountDao().insertAll(DefaultSeedData.defaultAccounts)
            }
            if (db.smsPatternDao().getAllSnapshot().isEmpty()) {
                db.smsPatternDao().insertAll(DefaultSeedData.defaultSmsPatterns)
            }
        }
    }
}
