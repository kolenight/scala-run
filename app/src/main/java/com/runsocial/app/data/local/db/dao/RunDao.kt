package com.runsocial.app.data.local.db.dao

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Update
import com.runsocial.app.data.local.entity.RunEntity
import com.runsocial.app.domain.model.SyncStatus
import kotlinx.coroutines.flow.Flow

@Dao
interface RunDao {
    
    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insert(run: RunEntity)
    
    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertAll(runs: List<RunEntity>)
    
    @Update
    suspend fun update(run: RunEntity)
    
    @Query("SELECT * FROM runs WHERE id = :id")
    suspend fun getById(id: String): RunEntity?
    
    @Query("SELECT * FROM runs WHERE userId = :userId AND isDeleted = 0 ORDER BY startTime DESC")
    fun getAllByUser(userId: String): Flow<List<RunEntity>>
    
    @Query("SELECT * FROM runs WHERE userId = :userId AND isDeleted = 0 ORDER BY startTime DESC LIMIT :limit")
    fun getRecentByUser(userId: String, limit: Int): Flow<List<RunEntity>>
    
    @Query("SELECT * FROM runs WHERE syncStatus = :status")
    suspend fun getBySyncStatus(status: SyncStatus): List<RunEntity>
    
    @Query("SELECT * FROM runs WHERE syncStatus = 'PENDING'")
    suspend fun getPendingSync(): List<RunEntity>
    
    @Query("UPDATE runs SET syncStatus = :status WHERE id = :id")
    suspend fun updateSyncStatus(id: String, status: SyncStatus)
    
    @Query("UPDATE runs SET isDeleted = 1 WHERE id = :id")
    suspend fun softDeleteById(id: String)
    
    @Query("DELETE FROM runs WHERE id = :id")
    suspend fun deleteById(id: String)
    
    @Query("SELECT SUM(distanceMeters) FROM runs WHERE userId = :userId AND status = 'COMPLETED'")
    suspend fun getTotalDistance(userId: String): Double?
    
    @Query("SELECT SUM(durationMillis) FROM runs WHERE userId = :userId AND status = 'COMPLETED'")
    suspend fun getTotalDuration(userId: String): Long?
    
    @Query("SELECT COUNT(*) FROM runs WHERE userId = :userId AND status = 'COMPLETED'")
    suspend fun getTotalRuns(userId: String): Int
    
    @Query("""
        SELECT SUM(distanceMeters) FROM runs 
        WHERE userId = :userId 
        AND status = 'COMPLETED'
        AND startTime >= :startOfWeek
    """)
    suspend fun getWeeklyDistance(userId: String, startOfWeek: String): Double?
    
    @Query("""
        SELECT SUM(distanceMeters) FROM runs 
        WHERE userId = :userId 
        AND status = 'COMPLETED'
        AND startTime >= :startOfMonth
    """)
    suspend fun getMonthlyDistance(userId: String, startOfMonth: String): Double?
}
