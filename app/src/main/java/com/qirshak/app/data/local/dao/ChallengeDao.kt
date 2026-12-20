package com.qirshak.app.data.local.dao

import androidx.room.Dao
import androidx.room.Delete
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Update
import com.qirshak.app.data.local.entity.AchievementEntity
import com.qirshak.app.data.local.entity.ChallengeDayEntity
import com.qirshak.app.data.local.entity.ChallengeEntity
import kotlinx.coroutines.flow.Flow

@Dao
interface ChallengeDao {

    @Query("SELECT * FROM challenge ORDER BY CASE WHEN status = 'ACTIVE' THEN 0 ELSE 1 END, createdAt DESC")
    fun observeAllChallenges(): Flow<List<ChallengeEntity>>

    @Query("SELECT * FROM challenge ORDER BY createdAt DESC")
    suspend fun getAllChallengesSnapshot(): List<ChallengeEntity>

    @Query("SELECT * FROM challenge WHERE status = 'ACTIVE' ORDER BY createdAt DESC")
    suspend fun getActiveChallengesSnapshot(): List<ChallengeEntity>

    @Query("SELECT * FROM challenge WHERE id = :id LIMIT 1")
    suspend fun getChallengeById(id: Long): ChallengeEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertChallenge(challenge: ChallengeEntity): Long

    @Update
    suspend fun updateChallenge(challenge: ChallengeEntity)

    @Delete
    suspend fun deleteChallenge(challenge: ChallengeEntity)

    @Query("SELECT * FROM challenge_day ORDER BY date ASC, id ASC")
    fun observeAllDays(): Flow<List<ChallengeDayEntity>>

    @Query("SELECT * FROM challenge_day WHERE challengeId = :challengeId ORDER BY date ASC, id ASC")
    fun observeDaysForChallenge(challengeId: Long): Flow<List<ChallengeDayEntity>>

    @Query("SELECT * FROM challenge_day WHERE challengeId = :challengeId ORDER BY date ASC, id ASC")
    suspend fun getDaysForChallengeSnapshot(challengeId: Long): List<ChallengeDayEntity>

    @Query("SELECT * FROM challenge_day ORDER BY date ASC, id ASC")
    suspend fun getAllDaysSnapshot(): List<ChallengeDayEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertDays(days: List<ChallengeDayEntity>)

    @Query("DELETE FROM challenge_day WHERE challengeId = :challengeId")
    suspend fun deleteDaysForChallenge(challengeId: Long)

    @Query("SELECT * FROM achievement ORDER BY unlockedAt ASC, id ASC")
    fun observeAllAchievements(): Flow<List<AchievementEntity>>

    @Query("SELECT * FROM achievement ORDER BY unlockedAt ASC, id ASC")
    suspend fun getAllAchievementsSnapshot(): List<AchievementEntity>

    @Query("SELECT EXISTS(SELECT 1 FROM achievement WHERE `key` = :key)")
    suspend fun existsAchievement(key: String): Boolean

    @Insert(onConflict = OnConflictStrategy.IGNORE)
    suspend fun insertAchievementIgnore(achievement: AchievementEntity): Long

    @Insert(onConflict = OnConflictStrategy.IGNORE)
    suspend fun insertAchievementsIgnore(achievements: List<AchievementEntity>): List<Long>

    @Query("DELETE FROM challenge_day")
    suspend fun deleteAllDays()

    @Query("DELETE FROM challenge")
    suspend fun deleteAllChallenges()

    @Query("DELETE FROM achievement")
    suspend fun deleteAllAchievements()
}
