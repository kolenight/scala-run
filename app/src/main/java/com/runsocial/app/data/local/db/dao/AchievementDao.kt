package com.runsocial.app.data.local.db.dao

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Update
import com.runsocial.app.data.local.entity.AchievementEntity
import kotlinx.coroutines.flow.Flow

@Dao
interface AchievementDao {
    
    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insert(achievement: AchievementEntity)
    
    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertAll(achievements: List<AchievementEntity>)
    
    @Update
    suspend fun update(achievement: AchievementEntity)
    
    @Query("SELECT * FROM achievements WHERE id = :id")
    suspend fun getById(id: String): AchievementEntity?
    
    @Query("SELECT * FROM achievements WHERE type = :type")
    suspend fun getByType(type: String): AchievementEntity?
    
    @Query("SELECT * FROM achievements ORDER BY isUnlocked DESC, progress DESC")
    fun getAll(): Flow<List<AchievementEntity>>
    
    @Query("SELECT * FROM achievements WHERE isUnlocked = 1 ORDER BY unlockedAt DESC")
    fun getUnlocked(): Flow<List<AchievementEntity>>
    
    @Query("SELECT * FROM achievements WHERE isUnlocked = 0 ORDER BY progress DESC")
    fun getLocked(): Flow<List<AchievementEntity>>
    
    @Query("SELECT COUNT(*) FROM achievements WHERE isUnlocked = 1")
    suspend fun getUnlockedCount(): Int
    
    @Query("SELECT COUNT(*) FROM achievements")
    suspend fun getTotalCount(): Int
    
    @Query("UPDATE achievements SET progress = :progress, isUnlocked = :isUnlocked, unlockedAt = :unlockedAt WHERE type = :type")
    suspend fun updateProgress(type: String, progress: Float, isUnlocked: Boolean, unlockedAt: Long?)
    
    @Query("SELECT * FROM achievements")
    suspend fun getAllOnce(): List<AchievementEntity>
    
    @Query("DELETE FROM achievements WHERE type = :type")
    suspend fun deleteByType(type: String)
}
