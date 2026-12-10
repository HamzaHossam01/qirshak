package com.qirshak.app.data.local.entity

import androidx.room.Entity
import androidx.room.ForeignKey
import androidx.room.Index
import androidx.room.PrimaryKey

@Entity(
    tableName = "subscription",
    indices = [
        Index(value = ["merchantKey"]),
    ],
)
data class SubscriptionEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0L,
    val merchantKey: String,
    val displayName: String,
    val amount: Long, // minor units in EGP
    val currency: String = "EGP",
    val cadence: String, // WEEKLY, MONTHLY, QUARTERLY, YEARLY
    val lastChargeDate: Long, // epochDay
    val nextExpectedDate: Long, // epochDay
    val confidence: Double,
    val status: String = "SUGGESTED", // SUGGESTED, CONFIRMED, DISMISSED
    val remindDaysBefore: Int = 2,
    val categoryId: Long? = null,
    val note: String = "",
    val createdAt: Long = System.currentTimeMillis(),
)

@Entity(
    tableName = "subscription_charge",
    indices = [
        Index(value = ["subscriptionId"]),
        Index(value = ["transactionId"]),
    ],
    foreignKeys = [
        ForeignKey(
            entity = SubscriptionEntity::class,
            parentColumns = ["id"],
            childColumns = ["subscriptionId"],
            onDelete = ForeignKey.CASCADE,
        ),
    ],
)
data class SubscriptionChargeEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0L,
    val subscriptionId: Long,
    val transactionId: Long? = null,
    val amount: Long, // minor units
    val date: Long, // epochDay
)
