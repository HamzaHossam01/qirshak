package com.qirshak.app.data.local.dao

import androidx.room.Dao
import androidx.room.Delete
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Update
import com.qirshak.app.data.local.entity.CreditCardBillEntity
import kotlinx.coroutines.flow.Flow

@Dao
interface CreditCardBillDao {

    @Query(
        "SELECT * FROM credit_card_bill " +
            "ORDER BY CASE status WHEN 'NEEDS_CONFIRMATION' THEN 0 ELSE 1 END, dueDateEpochDay IS NULL, dueDateEpochDay ASC, id DESC",
    )
    fun observeAll(): Flow<List<CreditCardBillEntity>>

    @Query("SELECT * FROM credit_card_bill ORDER BY id DESC")
    suspend fun getAllSnapshot(): List<CreditCardBillEntity>

    @Query("SELECT * FROM credit_card_bill WHERE id = :id LIMIT 1")
    suspend fun getById(id: Long): CreditCardBillEntity?

    @Query("SELECT * FROM credit_card_bill WHERE status IN ('OPEN', 'CONFIRMED')")
    suspend fun getOpenSnapshot(): List<CreditCardBillEntity>

    @Query("SELECT COUNT(*) FROM credit_card_bill WHERE rawBody = :rawBody")
    suspend fun countByRawBody(rawBody: String): Int

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insert(bill: CreditCardBillEntity): Long

    @Update
    suspend fun update(bill: CreditCardBillEntity)

    @Delete
    suspend fun delete(bill: CreditCardBillEntity)

    @Query("DELETE FROM credit_card_bill")
    suspend fun deleteAll()
}
