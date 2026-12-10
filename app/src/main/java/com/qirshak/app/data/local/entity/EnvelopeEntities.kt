package com.qirshak.app.data.local.entity

import androidx.room.Entity
import androidx.room.ForeignKey
import androidx.room.Index
import androidx.room.PrimaryKey

/** A ظرف: a pot of money that is not part of the personal balance. */
@Entity(tableName = "envelope")
data class EnvelopeEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0L,
    val name: String,
    val note: String = "",
    val createdAt: Long = System.currentTimeMillis(),
)

/** Money in or out of an envelope. Positive = money in, negative = spending from it. */
@Entity(
    tableName = "envelope_entry",
    indices = [Index(value = ["envelopeId"])],
    foreignKeys = [
        ForeignKey(
            entity = EnvelopeEntity::class,
            parentColumns = ["id"],
            childColumns = ["envelopeId"],
            onDelete = ForeignKey.CASCADE,
        ),
    ],
)
data class EnvelopeEntryEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0L,
    val envelopeId: Long,
    val amountMinor: Long,
    val note: String = "",
    val createdAt: Long = System.currentTimeMillis(),
)
