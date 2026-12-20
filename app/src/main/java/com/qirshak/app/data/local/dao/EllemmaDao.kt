package com.qirshak.app.data.local.dao

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Transaction
import androidx.room.Update
import com.qirshak.app.data.local.entity.EllemmaPersonEntity
import com.qirshak.app.data.local.entity.EllemmaSessionEntity
import kotlinx.coroutines.flow.Flow

@Dao
interface EllemmaDao {

    @Query("SELECT * FROM ellemma_session ORDER BY updatedAt DESC")
    fun observeSessions(): Flow<List<EllemmaSessionEntity>>

    @Query("SELECT * FROM ellemma_person ORDER BY sessionId ASC, position ASC")
    fun observeAllPeople(): Flow<List<EllemmaPersonEntity>>

    @Query("SELECT * FROM ellemma_session WHERE id = :id")
    suspend fun getSession(id: Long): EllemmaSessionEntity?

}
