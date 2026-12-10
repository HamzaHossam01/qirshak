package com.qirshak.app.data.local.dao

import androidx.room.Dao
import androidx.room.Delete
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Update
import com.qirshak.app.data.local.entity.PricePointEntity
import com.qirshak.app.data.local.entity.PriceWatchEntity
import kotlinx.coroutines.flow.Flow

@Dao
interface PriceWatchDao {

    @Query("SELECT * FROM price_watch ORDER BY createdAt DESC")
    fun observeAllWatches(): Flow<List<PriceWatchEntity>>

    @Query("SELECT * FROM price_watch ORDER BY createdAt DESC")
    suspend fun getAllWatchesSnapshot(): List<PriceWatchEntity>

    @Query("SELECT * FROM price_watch WHERE id = :id")
    suspend fun getWatchById(id: Long): PriceWatchEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertWatch(watch: PriceWatchEntity): Long

    @Update
    suspend fun updateWatch(watch: PriceWatchEntity)

    @Delete
    suspend fun deleteWatch(watch: PriceWatchEntity)

    @Query("SELECT * FROM price_point ORDER BY date ASC")
    fun observeAllPoints(): Flow<List<PricePointEntity>>

    @Query("SELECT * FROM price_point WHERE watchId = :watchId ORDER BY date ASC")
    fun observePointsForWatch(watchId: Long): Flow<List<PricePointEntity>>

    @Query("SELECT * FROM price_point WHERE watchId = :watchId ORDER BY date ASC")
    suspend fun getPointsForWatchSnapshot(watchId: Long): List<PricePointEntity>

    @Query("SELECT * FROM price_point ORDER BY date ASC")
    suspend fun getAllPointsSnapshot(): List<PricePointEntity>

    @Query("SELECT EXISTS(SELECT 1 FROM price_point WHERE watchId = :watchId AND transactionId = :transactionId)")
    suspend fun existsForWatchAndTransaction(watchId: Long, transactionId: Long): Boolean

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertPoint(point: PricePointEntity): Long

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertPoints(points: List<PricePointEntity>)

    @Delete
    suspend fun deletePoint(point: PricePointEntity)

    @Query("DELETE FROM price_point")
    suspend fun deleteAllPoints()

    @Query("DELETE FROM price_watch")
    suspend fun deleteAllWatches()
}
