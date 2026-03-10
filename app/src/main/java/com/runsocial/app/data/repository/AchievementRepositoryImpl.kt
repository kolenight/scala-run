package com.runsocial.app.data.repository

import com.runsocial.app.data.local.db.dao.AchievementDao
import com.runsocial.app.data.local.entity.AchievementEntity
import com.runsocial.app.domain.model.Achievement
import com.runsocial.app.domain.model.AchievementType
import com.runsocial.app.domain.model.AchievementsCatalog
import com.runsocial.app.domain.repository.AchievementRepository
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class AchievementRepositoryImpl @Inject constructor(
    private val achievementDao: AchievementDao
) : AchievementRepository {
    
    override fun getAllAchievements(): Flow<List<Achievement>> {
        return achievementDao.getAll().map { entities ->
            entities.mapNotNull { it.toDomain() }
        }
    }
    
    override fun getUnlockedAchievements(): Flow<List<Achievement>> {
        return achievementDao.getUnlocked().map { entities ->
            entities.mapNotNull { it.toDomain() }
        }
    }
    
    override fun getLockedAchievements(): Flow<List<Achievement>> {
        return achievementDao.getLocked().map { entities ->
            entities.mapNotNull { it.toDomain() }
        }
    }
    
    override suspend fun getAchievementByType(type: AchievementType): Achievement? {
        return achievementDao.getByType(type.name)?.toDomain()
    }
    
    override suspend fun updateProgress(type: AchievementType, progress: Float) {
        val isUnlocked = progress >= 1.0f
        val unlockedAt = if (isUnlocked) System.currentTimeMillis() else null
        achievementDao.updateProgress(type.name, progress.coerceIn(0f, 1f), isUnlocked, unlockedAt)
    }
    
    override suspend fun unlockAchievement(type: AchievementType) {
        achievementDao.updateProgress(type.name, 1f, true, System.currentTimeMillis())
    }
    
    override suspend fun checkAndUpdateAchievements(
        totalDistanceKm: Double,
        runDistanceKm: Double,
        totalRuns: Int,
        streakDays: Int,
        socialRunsCount: Int
    ): List<Achievement> {
        val newlyUnlocked = mutableListOf<Achievement>()
        
        // Distance achievements for single run
        val singleRunAchievements = mapOf(
            AchievementType.FIRST_KM to 1.0,
            AchievementType.FIVE_KM to 5.0,
            AchievementType.TEN_KM to 10.0,
            AchievementType.HALF_MARATHON to 21.1,
            AchievementType.MARATHON to 42.2
        )
        
        singleRunAchievements.forEach { (type, requiredDistance) ->
            val current = getAchievementByType(type)
            if (current != null && !current.isUnlocked) {
                if (runDistanceKm >= requiredDistance) {
                    unlockAchievement(type)
                    newlyUnlocked.add(current.copy(isUnlocked = true))
                } else {
                    updateProgress(type, (runDistanceKm / requiredDistance).toFloat())
                }
            }
        }
        
        // Total distance achievements
        val totalDistanceAchievements = mapOf(
            AchievementType.HUNDRED_KM_TOTAL to 100.0,
            AchievementType.FIVE_HUNDRED_KM_TOTAL to 500.0
        )
        
        totalDistanceAchievements.forEach { (type, requiredDistance) ->
            val current = getAchievementByType(type)
            if (current != null && !current.isUnlocked) {
                if (totalDistanceKm >= requiredDistance) {
                    unlockAchievement(type)
                    newlyUnlocked.add(current.copy(isUnlocked = true))
                } else {
                    updateProgress(type, (totalDistanceKm / requiredDistance).toFloat())
                }
            }
        }
        
        // Streak achievements
        val streakAchievements = mapOf(
            AchievementType.THREE_DAY_STREAK to 3,
            AchievementType.SEVEN_DAY_STREAK to 7,
            AchievementType.THIRTY_DAY_STREAK to 30
        )
        
        streakAchievements.forEach { (type, requiredDays) ->
            val current = getAchievementByType(type)
            if (current != null && !current.isUnlocked) {
                if (streakDays >= requiredDays) {
                    unlockAchievement(type)
                    newlyUnlocked.add(current.copy(isUnlocked = true))
                } else {
                    updateProgress(type, (streakDays.toFloat() / requiredDays))
                }
            }
        }
        
        // Social achievements
        val currentSocial = getAchievementByType(AchievementType.FIRST_SOCIAL_RUN)
        if (currentSocial != null && !currentSocial.isUnlocked && socialRunsCount >= 1) {
            unlockAchievement(AchievementType.FIRST_SOCIAL_RUN)
            newlyUnlocked.add(currentSocial.copy(isUnlocked = true))
        }
        
        return newlyUnlocked
    }
    
    override suspend fun recalculateAchievements(
        userId: String,
        runs: List<com.runsocial.app.domain.model.Run>
    ) {
        if (runs.isEmpty()) return
        
        val totalDistanceKm = runs.sumOf { it.distanceMeters } / 1000.0
        val totalRuns = runs.size
        val maxRunDistanceKm = runs.maxOf { it.distanceMeters } / 1000.0
        val socialRunsCount = runs.count { it.meetingId != null }
        
        // Simple streak calculation (distinct days)
        val streakDays = try {
            val dates = runs.mapNotNull {
                it.startTime.toLocalDate()
            }.distinct().sortedDescending()
            
            var streak = 0
            if (dates.isNotEmpty()) {
                var current = java.time.LocalDate.now()
                // If the most recent run wasn't today or yesterday, streak is 0
                if (dates[0] == current || dates[0] == current.minusDays(1)) {
                    streak = 1
                    for (i in 0 until dates.size - 1) {
                        if (dates[i].minusDays(1) == dates[i+1]) {
                            streak++
                        } else {
                            break
                        }
                    }
                }
            }
            streak
        } catch (e: Exception) { 0 }

        // Update each achievement based on full history
        checkAndUpdateAchievements(
            totalDistanceKm = totalDistanceKm,
            runDistanceKm = maxRunDistanceKm,
            totalRuns = totalRuns,
            streakDays = streakDays,
            socialRunsCount = socialRunsCount
        )
    }

    override suspend fun initializeAchievements() {
        // 1. Cleanup: Remove any entries from DB that are no longer in the catalog
        val allEntities = achievementDao.getAllOnce()
        val validTypes = AchievementsCatalog.ALL_ACHIEVEMENTS.map { it.type.name }
        
        allEntities.forEach { entity ->
            if (entity.type !in validTypes) {
                achievementDao.deleteByType(entity.type)
            }
        }

        // 2. Initialize: Ensure all catalog items exist in DB
        val existingCount = achievementDao.getTotalCount()
        if (existingCount < AchievementsCatalog.ALL_ACHIEVEMENTS.size) {
            val existingTypes = achievementDao.getAllOnce().map { it.type }
            val missingAchievements = AchievementsCatalog.ALL_ACHIEVEMENTS.filter { 
                it.type.name !in existingTypes 
            }
            
            if (missingAchievements.isNotEmpty()) {
                val newEntities = missingAchievements.map { achievement ->
                    AchievementEntity.fromDomain(achievement)
                }
                achievementDao.insertAll(newEntities)
            }
        }
    }
}
