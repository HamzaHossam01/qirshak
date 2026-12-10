package com.qirshak.app.data.local.entity

import androidx.room.Entity
import androidx.room.ForeignKey
import androidx.room.Index
import androidx.room.PrimaryKey
import com.qirshak.app.domain.jameya.JameyaStatus

@Entity(tableName = "jameya")
data class JameyaEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0L,
    val name: String,
    val monthlyAmount: Long,
    val currency: String = "EGP",
    val membersCount: Int,
    val startDate: Long, // epochDay
    val payoutDayOfMonth: Int,
    val myTurnIndex: Int, // 1-based
    val reminderDaysBefore: Int = 2,
    val status: String = JameyaStatus.ACTIVE.name,
    val note: String = "",
    val createdAt: Long = System.currentTimeMillis(),
)

@Entity(
    tableName = "jameya_member",
    indices = [Index(value = ["jameyaId"])],
    foreignKeys = [
        ForeignKey(
            entity = JameyaEntity::class,
            parentColumns = ["id"],
            childColumns = ["jameyaId"],
            onDelete = ForeignKey.CASCADE,
        ),
    ],
)
data class JameyaMemberEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0L,
    val jameyaId: Long,
    val name: String,
    val phone: String? = null,
    val turnIndex: Int, // 1-based
)

@Entity(
    tableName = "jameya_round",
    indices = [Index(value = ["jameyaId"])],
    foreignKeys = [
        ForeignKey(
            entity = JameyaEntity::class,
            parentColumns = ["id"],
            childColumns = ["jameyaId"],
            onDelete = ForeignKey.CASCADE,
        ),
    ],
)
data class JameyaRoundEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0L,
    val jameyaId: Long,
    val roundNumber: Int, // 1-based
    val dueDate: Long, // epochDay
    val recipientMemberId: Long? = null,
    val paidByMe: Boolean = false,
    val paidDate: Long? = null, // epochDay
    val payTransactionId: Long? = null,
    val payoutReceived: Boolean = false,
    val payoutDate: Long? = null, // epochDay
    val payoutTransactionId: Long? = null,
)
