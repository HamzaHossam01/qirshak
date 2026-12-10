package com.qirshak.app.data.local.dao

import androidx.room.Dao
import androidx.room.Delete
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Update
import com.qirshak.app.data.local.entity.BudgetEntity
import com.qirshak.app.data.local.entity.InstallmentEntity
import com.qirshak.app.data.local.entity.InstallmentPaymentEntity
import kotlinx.coroutines.flow.Flow

@Dao
interface BudgetDao {

    @Query("SELECT * FROM budgets ORDER BY categoryId IS NOT NULL, id ASC")
    fun observeAll(): Flow<List<BudgetEntity>>

    @Query("SELECT * FROM budgets")
    suspend fun getAllSnapshot(): List<BudgetEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insert(budget: BudgetEntity): Long

    @Update
    suspend fun update(budget: BudgetEntity)

    @Delete
    suspend fun delete(budget: BudgetEntity)

    @Query("DELETE FROM budgets")
    suspend fun deleteAll()
}

@Dao
interface InstallmentDao {

    @Query("SELECT * FROM installments ORDER BY dayOfMonth ASC")
    fun observeAll(): Flow<List<InstallmentEntity>>

    @Query("SELECT * FROM installments")
    suspend fun getAllSnapshot(): List<InstallmentEntity>

    @Query("SELECT * FROM installment_payments WHERE installmentId = :installmentId ORDER BY dueDate ASC")
    fun observePayments(installmentId: Long): Flow<List<InstallmentPaymentEntity>>

    @Query("SELECT * FROM installment_payments WHERE installmentId = :installmentId ORDER BY dueDate ASC")
    suspend fun getPaymentsSnapshot(installmentId: Long): List<InstallmentPaymentEntity>

    @Query("SELECT * FROM installment_payments")
    fun observeAllPayments(): Flow<List<InstallmentPaymentEntity>>

    @Query("SELECT * FROM installment_payments")
    suspend fun getAllPaymentsSnapshot(): List<InstallmentPaymentEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertInstallment(installment: InstallmentEntity): Long

    @Update
    suspend fun updateInstallment(installment: InstallmentEntity)

    @Delete
    suspend fun deleteInstallment(installment: InstallmentEntity)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertPayments(payments: List<InstallmentPaymentEntity>)

    @Update
    suspend fun updatePayment(payment: InstallmentPaymentEntity)

    @Query("DELETE FROM installment_payments WHERE installmentId = :installmentId")
    suspend fun deletePaymentsForInstallment(installmentId: Long)

    @Query("DELETE FROM installment_payments")
    suspend fun deleteAllPayments()

    @Query("DELETE FROM installments")
    suspend fun deleteAllInstallments()
}
