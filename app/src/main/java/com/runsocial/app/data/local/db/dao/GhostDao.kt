package com.runsocial.app.data.local.db.dao

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import com.runsocial.app.data.local.entity.GhostTrackEntity
import kotlinx.coroutines.flow.Flow

@Dao
interface GhostDao {
    
    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insert(ghost: GhostTrackEntity)
    
    @Query("SELECT * FROM ghost_tracks WHERE id = :id")
    suspend fun getById(id: String): GhostTrackEntity?
    
    @Query("SELECT * FROM ghost_tracks WHERE userId = :userId ORDER BY recordedAt DESC")
    fun getAllByUser(userId: String): Flow<List<GhostTrackEntity>>
    
    @Query("SELECT * FROM ghost_tracks WHERE routeId = :routeId AND isPersonalBest = 1 LIMIT 1")
    suspend fun getPersonalBestForRoute(routeId: String): GhostTrackEntity?
    
    @Query("SELECT * FROM ghost_tracks WHERE routeId = :routeId ORDER BY avgPaceSecondsPerKm ASC LIMIT 1")
    suspend fun getFastestForRoute(routeId: String): GhostTrackEntity?
    
    @Query("UPDATE ghost_tracks SET isPersonalBest = 0 WHERE routeId = :routeId")
    suspend fun clearPersonalBestForRoute(routeId: String)
    
    @Query("DELETE FROM ghost_tracks WHERE id = :id")
    suspend fun deleteById(id: String)
}
