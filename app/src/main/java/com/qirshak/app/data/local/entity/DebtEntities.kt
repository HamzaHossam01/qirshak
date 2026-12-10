package com.qirshak.app.data.local.entity

import androidx.room.Entity
import androidx.room.ForeignKey
import androidx.room.Index
import androidx.room.PrimaryKey
import com.qirshak.app.domain.debt.DebtStatus

@Entity(tableName = "debt")
data class DebtEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0L,
    val personName: String,
    val phone: String? = null,
    val direction: String, // DebtDirection.THEY_OWE_ME or I_OWE_THEM
    val amount: Long, // minor units (piastres / cents)
    val currency: String = "EGP",
    val dueDate: Long? = null, // epochDay (optional)
    val note: String = "",
    val status: String = DebtStatus.OPEN.name,
    val createdAt: Long = System.currentTimeMillis(),
)

@Entity(
    tableName = "debt_payment",
    indices = [
        Index(value = ["debtId"]),
        Index(value = ["transactionId"]),
    ],
    foreignKeys = [
        ForeignKey(
            entity = DebtEntity::class,
            parentColumns = ["id"],
            childColumns = ["debtId"],
            onDelete = ForeignKey.CASCADE,
        ),
    ],
)
data class DebtPaymentEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0L,
    val debtId: Long,
    val amount: Long, // minor units
    val date: Long, // epochMillis
    val note: String = "",
    val transactionId: Long? = null,
)
