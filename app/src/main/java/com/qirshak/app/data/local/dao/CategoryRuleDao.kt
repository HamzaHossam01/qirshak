package com.qirshak.app.data.local.dao

import androidx.room.Dao
import androidx.room.Delete
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Update
import com.qirshak.app.data.local.entity.CategoryRuleEntity
import kotlinx.coroutines.flow.Flow

@Dao
interface CategoryRuleDao {

    @Query("SELECT * FROM category_rules ORDER BY LENGTH(pattern) DESC, hitCount DESC")
    fun observeAll(): Flow<List<CategoryRuleEntity>>

    @Query("SELECT * FROM category_rules ORDER BY LENGTH(pattern) DESC, hitCount DESC")
    suspend fun getAllSnapshot(): List<CategoryRuleEntity>

    @Query("SELECT * FROM category_rules WHERE pattern LIKE '%' || :query || '%' ORDER BY LENGTH(pattern) DESC")
    fun search(query: String): Flow<List<CategoryRuleEntity>>

    @Query("SELECT * FROM category_rules WHERE LOWER(pattern) = LOWER(:pattern) LIMIT 1")
    suspend fun findByExactPattern(pattern: String): CategoryRuleEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insert(rule: CategoryRuleEntity): Long

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertAll(rules: List<CategoryRuleEntity>)

    @Update
    suspend fun update(rule: CategoryRuleEntity)

    @Delete
    suspend fun delete(rule: CategoryRuleEntity)

    @Query("DELETE FROM category_rules WHERE id = :id")
    suspend fun deleteById(id: Long)

    @Query("DELETE FROM category_rules")
    suspend fun deleteAll()
}
