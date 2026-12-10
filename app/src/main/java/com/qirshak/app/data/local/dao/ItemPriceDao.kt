package com.qirshak.app.data.local.dao

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import com.qirshak.app.data.local.entity.ItemPriceEntity
import kotlinx.coroutines.flow.Flow

@Dao
interface ItemPriceDao {

    @Query("SELECT * FROM item_price ORDER BY recordedAt DESC")
    fun observeAll(): Flow<List<ItemPriceEntity>>

    @Query("SELECT * FROM item_price ORDER BY recordedAt DESC")
    suspend fun getAllSnapshot(): List<ItemPriceEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insert(entry: ItemPriceEntity): Long

    @Query("DELETE FROM item_price WHERE id = :id")
    suspend fun delete(id: Long)
}
