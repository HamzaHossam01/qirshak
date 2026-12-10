package com.qirshak.app.data.local.entity

import androidx.room.Entity
import androidx.room.PrimaryKey

@Entity(tableName = "exchange_rate_cache")
data class ExchangeRateCacheEntity(
    @PrimaryKey val code: String,
    val rateToEgp: String,
    val ratePerUsd: String,
    val rateDate: String,
    val source: String,
    val fetchedAt: Long,
)
