package com.qirshak.app.data.local.dao

import androidx.room.Dao
import androidx.room.Delete
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Update
import com.qirshak.app.data.local.entity.TransactionEntity
import kotlinx.coroutines.flow.Flow

@Dao
interface TransactionDao {

    @Query("SELECT * FROM transactions ORDER BY timestamp DESC")
    fun observeAll(): Flow<List<TransactionEntity>>

    @Query("SELECT * FROM transactions WHERE timestamp BETWEEN :startMillis AND :endMillis ORDER BY timestamp DESC")
    fun observeBetween(startMillis: Long, endMillis: Long): Flow<List<TransactionEntity>>

    @Query("SELECT * FROM transactions WHERE needsReview = 1 ORDER BY timestamp DESC")
    fun observeNeedsReview(): Flow<List<TransactionEntity>>

    @Query("SELECT COUNT(*) FROM transactions WHERE needsReview = 1")
    fun observeNeedsReviewCount(): Flow<Int>

    @Query("SELECT * FROM transactions WHERE id = :id")
    suspend fun getById(id: Long): TransactionEntity?

    @Query("SELECT * FROM transactions ORDER BY timestamp DESC")
    suspend fun getAllSnapshot(): List<TransactionEntity>

    @Query("SELECT * FROM transactions WHERE timestamp BETWEEN :startMillis AND :endMillis")
    suspend fun getBetweenSnapshot(startMillis: Long, endMillis: Long): List<TransactionEntity>

    @Query("SELECT EXISTS(SELECT 1 FROM transactions WHERE smsHash = :hash)")
    suspend fun existsBySmsHash(hash: String): Boolean

    @Query("SELECT EXISTS(SELECT 1 FROM transactions WHERE amount = :amount AND type = :type AND timestamp BETWEEN :minTs AND :maxTs AND source != :source)")
    suspend fun existsCrossSourceDuplicate(amount: Long, type: String, minTs: Long, maxTs: Long, source: String): Boolean

    /**
     * The notifications already filed with this amount and direction inside the window. Whether one
     * of them is the same notification, or a second real purchase, is decided by
     * [com.qirshak.app.domain.notification.NotificationRepeatDetector]: the amount, the merchant and
     * the app are not enough to tell a re-post from a second purchase at the same shop.
     */
    @Query(
        "SELECT * FROM transactions WHERE source = :source AND amount = :amount " +
            "AND type = :type AND timestamp BETWEEN :minTs AND :maxTs",
    )
    suspend fun notificationCandidates(
        amount: Long,
        type: String,
        minTs: Long,
        maxTs: Long,
        source: String,
    ): List<TransactionEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insert(entity: TransactionEntity): Long

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertAll(entities: List<TransactionEntity>)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertAllReturningIds(entities: List<TransactionEntity>): List<Long>

    @Update
    suspend fun update(entity: TransactionEntity)

    @Delete
    suspend fun delete(entity: TransactionEntity)

    @Query("DELETE FROM transactions WHERE id = :id")
    suspend fun deleteById(id: Long)

    @Query("UPDATE transactions SET categoryId = :newCategoryId, needsReview = 0 WHERE LOWER(merchant) = LOWER(:merchant)")
    suspend fun updateCategoryForMerchant(merchant: String, newCategoryId: Long)

    @Query("DELETE FROM transactions")
    suspend fun deleteAll()
}
