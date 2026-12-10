package com.qirshak.app.data.local.dao

import androidx.room.Dao
import androidx.room.Delete
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Update
import com.qirshak.app.data.local.entity.JameyaEntity
import com.qirshak.app.data.local.entity.JameyaMemberEntity
import com.qirshak.app.data.local.entity.JameyaRoundEntity
import kotlinx.coroutines.flow.Flow

@Dao
interface JameyaDao {

    @Query("SELECT * FROM jameya ORDER BY status ASC, createdAt DESC")
    fun observeAll(): Flow<List<JameyaEntity>>

    @Query("SELECT * FROM jameya ORDER BY status ASC, createdAt DESC")
    suspend fun getAllSnapshot(): List<JameyaEntity>

    @Query("SELECT * FROM jameya WHERE id = :id")
    suspend fun getById(id: Long): JameyaEntity?

    @Query("SELECT * FROM jameya_member ORDER BY jameyaId ASC, turnIndex ASC")
    fun observeAllMembers(): Flow<List<JameyaMemberEntity>>

    @Query("SELECT * FROM jameya_member WHERE jameyaId = :jameyaId ORDER BY turnIndex ASC")
    fun observeMembers(jameyaId: Long): Flow<List<JameyaMemberEntity>>

    @Query("SELECT * FROM jameya_member WHERE jameyaId = :jameyaId ORDER BY turnIndex ASC")
    suspend fun getMembersSnapshot(jameyaId: Long): List<JameyaMemberEntity>

    @Query("SELECT * FROM jameya_round ORDER BY jameyaId ASC, roundNumber ASC")
    fun observeAllRounds(): Flow<List<JameyaRoundEntity>>

    @Query("SELECT * FROM jameya_round WHERE jameyaId = :jameyaId ORDER BY roundNumber ASC")
    fun observeRounds(jameyaId: Long): Flow<List<JameyaRoundEntity>>

    @Query("SELECT * FROM jameya_round WHERE jameyaId = :jameyaId ORDER BY roundNumber ASC")
    suspend fun getRoundsSnapshot(jameyaId: Long): List<JameyaRoundEntity>

    @Query("SELECT * FROM jameya_round ORDER BY dueDate ASC")
    suspend fun getAllRoundsSnapshot(): List<JameyaRoundEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertJameya(jameya: JameyaEntity): Long

    @Update
    suspend fun updateJameya(jameya: JameyaEntity)

    @Delete
    suspend fun deleteJameya(jameya: JameyaEntity)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertMembers(members: List<JameyaMemberEntity>): List<Long>

    @Query("DELETE FROM jameya_member WHERE jameyaId = :jameyaId")
    suspend fun deleteMembersForJameya(jameyaId: Long)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertRounds(rounds: List<JameyaRoundEntity>)

    @Update
    suspend fun updateRound(round: JameyaRoundEntity)

    @Query("DELETE FROM jameya_round WHERE jameyaId = :jameyaId")
    suspend fun deleteRoundsForJameya(jameyaId: Long)

    @Query("DELETE FROM jameya_round")
    suspend fun deleteAllRounds()

    @Query("DELETE FROM jameya_member")
    suspend fun deleteAllMembers()

    @Query("DELETE FROM jameya")
    suspend fun deleteAllJameyas()
}
