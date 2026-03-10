package com.runsocial.app.domain.repository

import com.runsocial.app.domain.model.Run
import com.runsocial.app.domain.model.SyncStatus
import kotlinx.coroutines.flow.Flow

interface RunRepository {
    
    suspend fun saveRun(run: Run)
    
    suspend fun updateRun(run: Run)
    
    suspend fun getRunById(id: String): Run?
    
    fun getRunsByUser(userId: String): Flow<List<Run>>
    
    fun getRecentRuns(userId: String, limit: Int = 10): Flow<List<Run>>
    
    suspend fun deleteRun(id: String)
    
    suspend fun syncRun(run: Run): Result<Unit>
    
    suspend fun syncFromNetwork(): Result<Unit>
    
    suspend fun getPendingSyncRuns(): List<Run>
    
    suspend fun updateSyncStatus(runId: String, status: SyncStatus)
    
    // Statistics
    suspend fun getTotalDistance(userId: String): Double
    
    suspend fun getTotalDuration(userId: String): Long
    
    suspend fun getTotalRuns(userId: String): Int
    
    suspend fun getWeeklyDistance(userId: String): Double
    
    suspend fun getMonthlyDistance(userId: String): Double
}
