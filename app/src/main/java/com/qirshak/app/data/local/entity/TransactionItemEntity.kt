package com.qirshak.app.data.local.entity

import androidx.room.Entity
import androidx.room.ForeignKey
import androidx.room.Index
import androidx.room.PrimaryKey

/**
 * One manually entered line on an expense receipt, e.g. "2 كيلو طماطم — 30".
 *
 * The line is the primary way a receipt gets recorded: nothing here depends on
 * OCR. [lineTotalMinor] is the price of the whole line in minor units.
 */
@Entity(
    tableName = "transaction_items",
    foreignKeys = [
        ForeignKey(
            entity = TransactionEntity::class,
            parentColumns = ["id"],
            childColumns = ["transactionId"],
            onDelete = ForeignKey.CASCADE,
        ),
    ],
    indices = [Index(value = ["transactionId"])],
)
data class TransactionItemEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val transactionId: Long,
    val name: String,
    /** Quantity as typed. Null when the user only wrote a price. */
    val quantity: Double? = null,
    /** Price for the whole line, in minor units. */
    val lineTotalMinor: Long,
    /** Free-form unit typed next to the quantity, e.g. "كجم" or "قطعة". */
    val unitHint: String? = null,
    val position: Int = 0,
)
