package com.qirshak.app.data.local.dao

import androidx.room.Dao
import androidx.room.Delete
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Update
import com.qirshak.app.data.local.entity.DebtEntity
import com.qirshak.app.data.local.entity.DebtPaymentEntity
import kotlinx.coroutines.flow.Flow

@Dao
interface DebtDao {

    @Query("SELECT * FROM debt ORDER BY CASE WHEN status = 'OPEN' THEN 0 ELSE 1 END, createdAt DESC")
    fun observeAllDebts(): Flow<List<DebtEntity>>

    @Query("SELECT * FROM debt ORDER BY createdAt DESC")
    suspend fun getAllDebtsSnapshot(): List<DebtEntity>

    @Query("SELECT * FROM debt WHERE id = :debtId LIMIT 1")
    suspend fun getDebtById(debtId: Long): DebtEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertDebt(debt: DebtEntity): Long

    @Update
    suspend fun updateDebt(debt: DebtEntity)

    @Delete
    suspend fun deleteDebt(debt: DebtEntity)

    @Query("SELECT * FROM debt_payment ORDER BY date DESC, id DESC")
    fun observeAllPayments(): Flow<List<DebtPaymentEntity>>

    @Query("SELECT * FROM debt_payment WHERE debtId = :debtId ORDER BY date DESC, id DESC")
    fun observePaymentsForDebt(debtId: Long): Flow<List<DebtPaymentEntity>>

    @Query("SELECT * FROM debt_payment WHERE debtId = :debtId ORDER BY date DESC, id DESC")
    suspend fun getPaymentsForDebtSnapshot(debtId: Long): List<DebtPaymentEntity>

    @Query("SELECT * FROM debt_payment")
    suspend fun getAllPaymentsSnapshot(): List<DebtPaymentEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertPayment(payment: DebtPaymentEntity): Long

    @Delete
    suspend fun deletePayment(payment: DebtPaymentEntity)

    @Query("DELETE FROM debt_payment WHERE transactionId = :txId")
    suspend fun clearByTransactionId(txId: Long)

    @Query("DELETE FROM debt_payment")
    suspend fun deleteAllPayments()

    @Query("DELETE FROM debt")
    suspend fun deleteAllDebts()
}
