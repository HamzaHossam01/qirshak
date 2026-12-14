package com.qirshak.app.data.local.entity

import androidx.room.Entity
import androidx.room.Index
import androidx.room.PrimaryKey
import androidx.room.TypeConverter

enum class TransactionType {
    EXPENSE,
    INCOME,
}

enum class TransactionSource {
    MANUAL,
    SMS,
    NOTIFICATION,
    VOICE,
    RECEIPT,
    SUBSCRIPTION,
}

enum class RuleSource {
    USER,
    LEARNED,
}

@Entity(
    tableName = "transactions",
    indices = [
        Index(value = ["timestamp"]),
        Index(value = ["categoryId"]),
        Index(value = ["smsHash"], unique = false),
        Index(value = ["needsReview"]),
    ],
)
data class TransactionEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val amount: Long, // in minor units (piasters / cents)
    val currency: String = "EGP",
    val type: TransactionType = TransactionType.EXPENSE,
    val categoryId: Long,
    val merchant: String = "",
    val note: String = "",
    val timestamp: Long = System.currentTimeMillis(),
    val source: TransactionSource = TransactionSource.MANUAL,
    val rawText: String? = null,
    val smsHash: String? = null,
    val confidence: Float = 1.0f,
    val needsReview: Boolean = false,
    val accountId: Long = 1L,
    val receiptImagePath: String? = null,
)

@Entity(tableName = "categories")
data class CategoryEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val name: String,
    val icon: String,
    val colorHex: String,
    val isDefault: Boolean = true,
    val parentId: Long? = null,
    val type: TransactionType = TransactionType.EXPENSE,
)

@Entity(tableName = "accounts")
data class AccountEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val name: String,
    val last4: String? = null,
    val currency: String = "EGP",
)

@Entity(
    tableName = "budgets",
    indices = [Index(value = ["categoryId"])],
)
data class BudgetEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val categoryId: Long? = null, // null = overall monthly budget
    val monthlyLimit: Long, // minor units
    val currency: String = "EGP",
    val rolloverEnabled: Boolean = false,
)

@Entity(tableName = "installments")
data class InstallmentEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val title: String,
    val totalAmount: Long,
    val monthlyAmount: Long,
    val startDate: Long,
    val dayOfMonth: Int,
    val monthsCount: Int,
    val paidCount: Int = 0,
    val categoryId: Long,
    val remindDaysBefore: Int = 3,
)

@Entity(
    tableName = "installment_payments",
    indices = [Index(value = ["installmentId"])],
)
data class InstallmentPaymentEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val installmentId: Long,
    val dueDate: Long,
    val paidDate: Long? = null,
    val transactionId: Long? = null,
)

@Entity(tableName = "merchant_rules")
data class MerchantRuleEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val pattern: String,
    val categoryId: Long,
    val source: RuleSource = RuleSource.USER,
    val hits: Int = 1,
    val isRegex: Boolean = false,
)

@Entity(tableName = "gold_holdings")
data class GoldHoldingEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val karat: Int, // 24, 21, 18
    val grams: Double,
    val buyPricePerGram: Double, // EGP per gram at purchase
    val buyDate: Long,
    val note: String = "",
)

@Entity(tableName = "gold_price_cache")
data class GoldPriceCacheEntity(
    @PrimaryKey val id: Int, // 24, 21, 18
    val karat: Int,
    val pricePerGramEgp: Double,
    val fetchedAt: Long,
    val source: String,
)

@Entity(tableName = "sms_patterns")
data class SmsPatternEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val senderId: String,
    val regex: String,
    val fieldsMapping: String, // JSON mapping e.g. {"amount":1,"merchant":2,"type":"EXPENSE"}
    val enabled: Boolean = true,
)

class Converters {
    @TypeConverter
    fun fromTransactionType(value: TransactionType): String = value.name

    @TypeConverter
    fun toTransactionType(value: String): TransactionType =
        runCatching { TransactionType.valueOf(value) }.getOrDefault(TransactionType.EXPENSE)

    @TypeConverter
    fun fromTransactionSource(value: TransactionSource): String = value.name

    @TypeConverter
    fun toTransactionSource(value: String): TransactionSource =
        runCatching { TransactionSource.valueOf(value) }.getOrDefault(TransactionSource.MANUAL)

    @TypeConverter
    fun fromRuleSource(value: RuleSource): String = value.name

    @TypeConverter
    fun toRuleSource(value: String): RuleSource =
        runCatching { RuleSource.valueOf(value) }.getOrDefault(RuleSource.USER)
}
