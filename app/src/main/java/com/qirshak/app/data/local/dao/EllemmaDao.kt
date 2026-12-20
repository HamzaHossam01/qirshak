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

    @Query("SELECT * FROM ellemma_person WHERE sessionId = :sessionId ORDER BY position ASC")
    suspend fun getPeople(sessionId: Long): List<EllemmaPersonEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertSession(session: EllemmaSessionEntity): Long

    @Update
    suspend fun updateSession(session: EllemmaSessionEntity)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertPeople(people: List<EllemmaPersonEntity>)

    @Query("DELETE FROM ellemma_person WHERE sessionId = :sessionId")
    suspend fun deletePeople(sessionId: Long)

    @Query("DELETE FROM ellemma_session WHERE id = :id")
    suspend fun deleteSession(id: Long)

    @Transaction
    suspend fun saveWithPeople(session: EllemmaSessionEntity, people: List<EllemmaPersonEntity>): Long {
        val id = if (session.id == 0L) insertSession(session) else {
            updateSession(session)
            session.id
        }
        deletePeople(id)
        insertPeople(people.mapIndexed { index, person -> person.copy(sessionId = id, position = index) })
        return id
    }
}
