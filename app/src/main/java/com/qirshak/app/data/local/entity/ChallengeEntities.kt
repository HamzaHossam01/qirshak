package com.qirshak.app.data.local.entity

import androidx.room.Entity
import androidx.room.ForeignKey
import androidx.room.Index
import androidx.room.PrimaryKey
import com.qirshak.app.domain.challenge.ChallengeDayStatus
import com.qirshak.app.domain.challenge.ChallengeMode
import com.qirshak.app.domain.challenge.ChallengeStatus
import com.qirshak.app.domain.challenge.ChallengeType

@Entity(tableName = "challenge")
data class ChallengeEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0L,
    val type: String = ChallengeType.WEEK.name,
    val title: String,
    val startDate: Long, // epochDay
    val endDate: Long, // epochDay
    val categoryFilter: String = "", // CSV of blocked category IDs; empty in BLOCK_ALL
    val mode: String = ChallengeMode.BLOCK_ALL.name,
    val status: String = ChallengeStatus.ACTIVE.name,
    val createdAt: Long = System.currentTimeMillis(),
)

@Entity(
    tableName = "challenge_day",
    indices = [
        Index(value = ["challengeId"]),
        Index(value = ["challengeId", "date"], unique = true),
    ],
    foreignKeys = [
        ForeignKey(
            entity = ChallengeEntity::class,
            parentColumns = ["id"],
            childColumns = ["challengeId"],
            onDelete = ForeignKey.CASCADE,
        ),
    ],
)
data class ChallengeDayEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0L,
    val challengeId: Long,
    val date: Long, // epochDay
    val status: String = ChallengeDayStatus.PENDING.name,
    val spentAmount: Long = 0L, // minor units in EGP
)

@Entity(
    tableName = "achievement",
    indices = [
        Index(value = ["key"], unique = true),
    ],
)
data class AchievementEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0L,
    val key: String,
    val unlockedAt: Long,
)
