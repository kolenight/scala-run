package com.runsocial.app.domain.repository

import com.runsocial.app.domain.model.Achievement
import com.runsocial.app.domain.model.AchievementType
import kotlinx.coroutines.flow.Flow

interface AchievementRepository {
    
    fun getAllAchievements(): Flow<List<Achievement>>
    
    fun getUnlockedAchievements(): Flow<List<Achievement>>
    
    fun getLockedAchievements(): Flow<List<Achievement>>
    
    suspend fun getAchievementByType(type: AchievementType): Achievement?
    
    suspend fun updateProgress(type: AchievementType, progress: Float)
    
    suspend fun unlockAchievement(type: AchievementType)
    
    suspend fun checkAndUpdateAchievements(
        totalDistanceKm: Double,
        runDistanceKm: Double,
        totalRuns: Int,
        streakDays: Int,
        socialRunsCount: Int = 0
    ): List<Achievement> // Returns newly unlocked achievements
    
    suspend fun initializeAchievements()
    
    suspend fun recalculateAchievements(
        userId: String,
        runs: List<com.runsocial.app.domain.model.Run>
    )
}
