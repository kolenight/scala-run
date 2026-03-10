package com.runsocial.app.data.local.entity

import androidx.room.Entity
import androidx.room.PrimaryKey
import com.runsocial.app.domain.model.Achievement
import com.runsocial.app.domain.model.AchievementTier
import com.runsocial.app.domain.model.AchievementType
import com.runsocial.app.domain.model.AchievementsCatalog

@Entity(tableName = "achievements")
data class AchievementEntity(
    @PrimaryKey val id: String,
    val type: String, // AchievementType name
    val tier: String, // AchievementTier name
    val progress: Float,
    val isUnlocked: Boolean,
    val unlockedAt: Long?
) {
    fun toDomain(): Achievement? {
        val achievementType = try {
            AchievementType.valueOf(type)
        } catch (e: Exception) {
            return null
        }
        
        val catalogItem = AchievementsCatalog.getByType(achievementType) ?: return null
        
        return Achievement(
            id = id,
            type = achievementType,
            tier = try { AchievementTier.valueOf(tier) } catch (e: Exception) { AchievementTier.BRONZE },
            titleResId = catalogItem.titleResId,
            descriptionResId = catalogItem.descriptionResId,
            progress = progress,
            isUnlocked = isUnlocked,
            unlockedAt = unlockedAt
        )
    }
    
    companion object {
        fun fromDomain(achievement: Achievement): AchievementEntity {
            return AchievementEntity(
                id = achievement.id,
                type = achievement.type.name,
                tier = achievement.tier.name,
                progress = achievement.progress,
                isUnlocked = achievement.isUnlocked,
                unlockedAt = achievement.unlockedAt
            )
        }
    }
}
