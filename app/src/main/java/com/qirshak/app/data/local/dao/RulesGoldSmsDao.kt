package com.qirshak.app.data.local.dao

import androidx.room.Dao
import androidx.room.Delete
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Update
import com.qirshak.app.data.local.entity.GoldHoldingEntity
import com.qirshak.app.data.local.entity.GoldPriceCacheEntity
import com.qirshak.app.data.local.entity.MerchantRuleEntity
import com.qirshak.app.data.local.entity.SmsPatternEntity
import kotlinx.coroutines.flow.Flow

@Dao
interface MerchantRuleDao {

    @Query("SELECT * FROM merchant_rules ORDER BY source ASC, hits DESC")
    fun observeAll(): Flow<List<MerchantRuleEntity>>

    @Query("SELECT * FROM merchant_rules ORDER BY source ASC, hits DESC")
    suspend fun getAllSnapshot(): List<MerchantRuleEntity>

    @Query("SELECT * FROM merchant_rules WHERE LOWER(pattern) = LOWER(:pattern) LIMIT 1")
    suspend fun findByExactPattern(pattern: String): MerchantRuleEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insert(rule: MerchantRuleEntity): Long

    @Update
    suspend fun update(rule: MerchantRuleEntity)

    @Delete
    suspend fun delete(rule: MerchantRuleEntity)

    @Query("DELETE FROM merchant_rules")
    suspend fun deleteAll()
}

@Dao
interface GoldDao {

    @Query("SELECT * FROM gold_holdings ORDER BY buyDate DESC")
    fun observeHoldings(): Flow<List<GoldHoldingEntity>>

    @Query("SELECT * FROM gold_holdings")
    suspend fun getHoldingsSnapshot(): List<GoldHoldingEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertHolding(holding: GoldHoldingEntity): Long

    @Update
    suspend fun updateHolding(holding: GoldHoldingEntity)

    @Delete
    suspend fun deleteHolding(holding: GoldHoldingEntity)

    @Query("DELETE FROM gold_holdings")
    suspend fun deleteAllHoldings()

    @Query("SELECT * FROM gold_price_cache ORDER BY karat DESC")
    fun observePriceCache(): Flow<List<GoldPriceCacheEntity>>

    @Query("SELECT * FROM gold_price_cache ORDER BY karat DESC")
    suspend fun getPriceCacheSnapshot(): List<GoldPriceCacheEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertPrices(prices: List<GoldPriceCacheEntity>)

    @Query("DELETE FROM gold_price_cache")
    suspend fun clearPriceCache()
}

@Dao
interface SmsPatternDao {

    @Query("SELECT * FROM sms_patterns ORDER BY id ASC")
    fun observeAll(): Flow<List<SmsPatternEntity>>

    @Query("SELECT * FROM sms_patterns WHERE enabled = 1")
    suspend fun getEnabledSnapshot(): List<SmsPatternEntity>

    @Query("SELECT * FROM sms_patterns ORDER BY id ASC")
    suspend fun getAllSnapshot(): List<SmsPatternEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertAll(patterns: List<SmsPatternEntity>)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insert(pattern: SmsPatternEntity): Long

    @Update
    suspend fun update(pattern: SmsPatternEntity)

    @Delete
    suspend fun delete(pattern: SmsPatternEntity)
}
