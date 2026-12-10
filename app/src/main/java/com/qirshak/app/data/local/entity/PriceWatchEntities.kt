package com.qirshak.app.data.local.entity

import androidx.room.Entity
import androidx.room.ForeignKey
import androidx.room.Index
import androidx.room.PrimaryKey

@Entity(tableName = "price_watch")
data class PriceWatchEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0L,
    val name: String,
    val keywords: String,
    val unitLabel: String = "وحدة",
    val categoryId: Long? = null,
    val createdAt: Long = System.currentTimeMillis(),
)

@Entity(
    tableName = "price_point",
    foreignKeys = [
        ForeignKey(
            entity = PriceWatchEntity::class,
            parentColumns = ["id"],
            childColumns = ["watchId"],
            onDelete = ForeignKey.CASCADE,
        ),
    ],
    indices = [
        Index(value = ["watchId"]),
        Index(value = ["transactionId"]),
    ],
)
data class PricePointEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0L,
    val watchId: Long,
    val pricePerUnit: Long,
    val quantity: Double = 1.0,
    val totalAmount: Long,
    val date: Long = System.currentTimeMillis(),
    val transactionId: Long? = null,
    val note: String = "",
)
