package com.qirshak.app.data.local.entity

import androidx.room.Entity
import androidx.room.Index
import androidx.room.PrimaryKey

/**
 * A credit-card statement obligation detected from a bank SMS.
 *
 * This is a commitment to pay, not a transaction: the purchases behind it were already recorded
 * when they happened, so a bill must never be logged as an expense.
 */
@Entity(
    tableName = "credit_card_bill",
    indices = [Index(value = ["status"]), Index(value = ["dueDateEpochDay"])],
)
data class CreditCardBillEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0L,
    val bankName: String,
    val bankId: String? = null,
    val totalDueMinor: Long? = null,
    val minimumDueMinor: Long? = null,
    val currency: String = "EGP",
    val dueDateEpochDay: Long? = null,
    val dueDateAmbiguous: Boolean = false,
    val yearInferred: Boolean = false,
    val cardLast4: String? = null,
    /** CERTAIN / LIKELY / NEEDS_CONFIRMATION (NOT_A_BILL never reaches storage). */
    val confidence: String,
    val score: Int = 0,
    val rawBody: String = "",
    val sender: String? = null,
    val receivedAt: Long = System.currentTimeMillis(),
    /** NEEDS_CONFIRMATION / OPEN / CONFIRMED / DISMISSED / PAID. */
    val status: String = STATUS_OPEN,
    val reminderDaysBefore: Int = DEFAULT_REMINDER_DAYS,
    val reminderAtMillis: Long? = null,
    val createdAt: Long = System.currentTimeMillis(),
) {
    companion object {
        const val STATUS_NEEDS_CONFIRMATION = "NEEDS_CONFIRMATION"
        const val STATUS_OPEN = "OPEN"
        const val STATUS_CONFIRMED = "CONFIRMED"
        const val STATUS_DISMISSED = "DISMISSED"
        const val STATUS_PAID = "PAID"

        const val DEFAULT_REMINDER_DAYS = 3
    }
}
