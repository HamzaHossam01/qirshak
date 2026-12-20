package com.qirshak.app.data.local.dao

import androidx.room.Dao
import androidx.room.Delete
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Update
import com.qirshak.app.data.local.entity.SubscriptionChargeEntity
import com.qirshak.app.data.local.entity.SubscriptionEntity
import kotlinx.coroutines.flow.Flow

@Dao
interface SubscriptionDao {

    @Query("SELECT * FROM subscription ORDER BY CASE WHEN status = 'CONFIRMED' THEN 0 WHEN status = 'SUGGESTED' THEN 1 ELSE 2 END, nextExpectedDate ASC")
    fun observeAllSubscriptions(): Flow<List<SubscriptionEntity>>

    @Query("SELECT * FROM subscription ORDER BY nextExpectedDate ASC")
    suspend fun getAllSubscriptionsSnapshot(): List<SubscriptionEntity>

    @Query("SELECT * FROM subscription WHERE status = 'CONFIRMED' ORDER BY nextExpectedDate ASC")
    suspend fun getConfirmedSubscriptionsSnapshot(): List<SubscriptionEntity>

    @Query("SELECT * FROM subscription WHERE id = :id LIMIT 1")
    suspend fun getById(id: Long): SubscriptionEntity?

    @Query("SELECT * FROM subscription WHERE merchantKey = :merchantKey LIMIT 1")
    suspend fun findByMerchantKey(merchantKey: String): SubscriptionEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertSubscription(sub: SubscriptionEntity): Long

    @Update
    suspend fun updateSubscription(sub: SubscriptionEntity)

    @Delete
    suspend fun deleteSubscription(sub: SubscriptionEntity)

    @Query("SELECT * FROM subscription_charge WHERE subscriptionId = :subId ORDER BY date DESC, id DESC")
    fun observeChargesForSubscription(subId: Long): Flow<List<SubscriptionChargeEntity>>

    @Query("SELECT * FROM subscription_charge WHERE subscriptionId = :subId ORDER BY date DESC, id DESC")
    suspend fun getChargesForSubscriptionSnapshot(subId: Long): List<SubscriptionChargeEntity>

    @Query("SELECT * FROM subscription_charge ORDER BY date DESC")
    suspend fun getAllChargesSnapshot(): List<SubscriptionChargeEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertCharge(charge: SubscriptionChargeEntity): Long

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertCharges(charges: List<SubscriptionChargeEntity>)

    @Query("DELETE FROM subscription_charge WHERE transactionId = :txId")
    suspend fun deleteChargeByTransactionId(txId: Long)

    @Query("DELETE FROM subscription_charge")
    suspend fun deleteAllCharges()

    @Query("DELETE FROM subscription")
    suspend fun deleteAllSubscriptions()
}
