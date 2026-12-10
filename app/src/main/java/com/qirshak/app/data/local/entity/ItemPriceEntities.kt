package com.qirshak.app.data.local.entity

import androidx.room.Entity
import androidx.room.Index
import androidx.room.PrimaryKey

/**
 * One purchase of one item, kept so the app can show how its unit price moved.
 * Everything stays on the device.
 */
@Entity(
    tableName = "item_price",
    indices = [Index(value = ["itemKey"])],
)
data class ItemPriceEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0L,
    val itemKey: String,
    val displayName: String,
    val unit: String,
    val quantity: Double,
    val totalMinor: Long,
    val unitPriceMinor: Long,
    val recordedAt: Long = System.currentTimeMillis(),
    val transactionId: Long? = null,
)
