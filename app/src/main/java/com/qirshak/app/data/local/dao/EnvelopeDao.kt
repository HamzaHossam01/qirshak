package com.qirshak.app.data.local.dao

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import com.qirshak.app.data.local.entity.EnvelopeEntity
import com.qirshak.app.data.local.entity.EnvelopeEntryEntity
import kotlinx.coroutines.flow.Flow

@Dao
interface EnvelopeDao {

    @Query("SELECT * FROM envelope ORDER BY createdAt ASC")
    fun observeEnvelopes(): Flow<List<EnvelopeEntity>>

    @Query("SELECT * FROM envelope_entry ORDER BY createdAt DESC")
    fun observeEntries(): Flow<List<EnvelopeEntryEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertEnvelope(envelope: EnvelopeEntity): Long

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertEntry(entry: EnvelopeEntryEntity): Long

    @Query("DELETE FROM envelope WHERE id = :id")
    suspend fun deleteEnvelope(id: Long)

    @Query("DELETE FROM envelope_entry WHERE id = :id")
    suspend fun deleteEntry(id: Long)
}
