package com.qirshak.app.data.local.entity

import androidx.room.Entity
import androidx.room.PrimaryKey

@Entity(tableName = "category_rules")
data class CategoryRuleEntity(
    @PrimaryKey(autoGenerate = true)
    val id: Long = 0,
    val pattern: String,
    val matchType: String = "CONTAINS",
    val categoryId: Long,
    val createdAt: Long = System.currentTimeMillis(),
    val hitCount: Int = 1,
)
