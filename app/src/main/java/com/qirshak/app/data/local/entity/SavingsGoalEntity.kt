package com.qirshak.app.data.local.entity

import androidx.room.Entity
import androidx.room.PrimaryKey

@Entity(tableName = "savings_goals")
data class SavingsGoalEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0L,
    val title: String,
    val targetAmountMinor: Long,
    val savedAmountMinor: Long = 0L,
    val deadlineMillis: Long? = null,
    val createdAt: Long = System.currentTimeMillis(),
    val monthlyContributionMinor: Long = 0L,
    val isPrimary: Boolean = false,
)
