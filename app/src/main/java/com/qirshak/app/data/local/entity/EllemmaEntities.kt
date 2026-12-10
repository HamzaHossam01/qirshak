package com.qirshak.app.data.local.entity

import androidx.room.Entity
import androidx.room.ForeignKey
import androidx.room.Index
import androidx.room.PrimaryKey

/** One saved "لمّة": a bill that gets split between people. */
@Entity(tableName = "ellemma_session")
data class EllemmaSessionEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0L,
    val title: String,
    val totalMinor: Long,
    val currency: String = "EGP",
    val note: String = "",
    val createdAt: Long = System.currentTimeMillis(),
    val updatedAt: Long = System.currentTimeMillis(),
)

/** A person inside a لمّة, with what they carry extra (العزومة) and what they already paid. */
@Entity(
    tableName = "ellemma_person",
    indices = [Index(value = ["sessionId"])],
    foreignKeys = [
        ForeignKey(
            entity = EllemmaSessionEntity::class,
            parentColumns = ["id"],
            childColumns = ["sessionId"],
            onDelete = ForeignKey.CASCADE,
        ),
    ],
)
data class EllemmaPersonEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0L,
    val sessionId: Long,
    val name: String,
    val adjustmentMinor: Long = 0L,
    val paidMinor: Long = 0L,
    val position: Int = 0,
)
