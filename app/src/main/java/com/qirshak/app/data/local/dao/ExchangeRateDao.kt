package com.qirshak.app.data.local.dao

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import com.qirshak.app.data.local.entity.ExchangeRateCacheEntity
import kotlinx.coroutines.flow.Flow

@Dao
interface ExchangeRateDao {

    @Query("SELECT * FROM exchange_rate_cache ORDER BY code ASC")
    fun observeAll(): Flow<List<ExchangeRateCacheEntity>>

    @Query("SELECT * FROM exchange_rate_cache ORDER BY code ASC")
    suspend fun getAllSnapshot(): List<ExchangeRateCacheEntity>

    @Query("SELECT * FROM exchange_rate_cache WHERE code = :code LIMIT 1")
    suspend fun getByCode(code: String): ExchangeRateCacheEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertAll(items: List<ExchangeRateCacheEntity>)

    @Query("DELETE FROM exchange_rate_cache")
    suspend fun clearAll()
}
