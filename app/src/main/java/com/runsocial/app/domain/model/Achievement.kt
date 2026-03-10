package com.runsocial.app.domain.model

import androidx.annotation.StringRes
import com.runsocial.app.R
import java.util.UUID

/**
 * Achievement/Badge for gamification
 */
data class Achievement(
    val id: String = UUID.randomUUID().toString(),
    val type: AchievementType,
    val tier: AchievementTier = AchievementTier.BRONZE,
    @StringRes val titleResId: Int,
    @StringRes val descriptionResId: Int,
    val iconResId: Int? = null,
    val progress: Float = 0f, // 0.0 to 1.0
    val isUnlocked: Boolean = false,
    val unlockedAt: Long? = null
)

enum class AchievementType {
    // Distance achievements
    FIRST_KM,
    FIVE_KM,
    TEN_KM,
    HALF_MARATHON,
    MARATHON,
    HUNDRED_KM_TOTAL,
    FIVE_HUNDRED_KM_TOTAL,
    
    // Streak achievements
    THREE_DAY_STREAK,
    SEVEN_DAY_STREAK,
    THIRTY_DAY_STREAK,
    
    // Social achievements
    FIRST_SOCIAL_RUN,
    FIVE_SOCIAL_RUNS,
    TEN_SOCIAL_RUNS,
    
    // Ghost achievements
    BEAT_GHOST,
    BEAT_GHOST_TEN_TIMES,
    
    // Speed achievements
    FIVE_PACE,
    FOUR_THIRTY_PACE,
    FOUR_PACE,
    
    // Special
    RAIN_RUNNER // Run in bad weather
}

enum class AchievementTier(@StringRes val resourceId: Int) {
    BRONZE(R.string.tier_bronze),
    SILVER(R.string.tier_silver),
    GOLD(R.string.tier_gold),
    PLATINUM(R.string.tier_platinum)
}

/**
 * Predefined achievements catalog
 */
object AchievementsCatalog {
    
    val ALL_ACHIEVEMENTS = listOf(
        Achievement(
            type = AchievementType.FIRST_KM,
            tier = AchievementTier.BRONZE,
            titleResId = R.string.achievement_first_km_title,
            descriptionResId = R.string.achievement_first_km_desc
        ),
        Achievement(
            type = AchievementType.FIVE_KM,
            tier = AchievementTier.BRONZE,
            titleResId = R.string.achievement_5k_title,
            descriptionResId = R.string.achievement_5k_desc
        ),
        Achievement(
            type = AchievementType.TEN_KM,
            tier = AchievementTier.SILVER,
            titleResId = R.string.achievement_10k_title,
            descriptionResId = R.string.achievement_10k_desc
        ),
        Achievement(
            type = AchievementType.HALF_MARATHON,
            tier = AchievementTier.GOLD,
            titleResId = R.string.achievement_half_marathon_title,
            descriptionResId = R.string.achievement_half_marathon_desc
        ),
        Achievement(
            type = AchievementType.MARATHON,
            tier = AchievementTier.PLATINUM,
            titleResId = R.string.achievement_marathon_title,
            descriptionResId = R.string.achievement_marathon_desc
        ),
        Achievement(
            type = AchievementType.HUNDRED_KM_TOTAL,
            tier = AchievementTier.SILVER,
            titleResId = R.string.achievement_hundred_km_title,
            descriptionResId = R.string.achievement_hundred_km_desc
        ),
        Achievement(
            type = AchievementType.FIVE_HUNDRED_KM_TOTAL,
            tier = AchievementTier.GOLD,
            titleResId = R.string.achievement_five_hundred_km_title,
            descriptionResId = R.string.achievement_five_hundred_km_desc
        ),
        Achievement(
            type = AchievementType.SEVEN_DAY_STREAK,
            tier = AchievementTier.SILVER,
            titleResId = R.string.achievement_week_streak_title,
            descriptionResId = R.string.achievement_week_streak_desc
        ),
        Achievement(
            type = AchievementType.THIRTY_DAY_STREAK,
            tier = AchievementTier.GOLD,
            titleResId = R.string.achievement_month_streak_title,
            descriptionResId = R.string.achievement_month_streak_desc
        ),
        Achievement(
            type = AchievementType.FIRST_SOCIAL_RUN,
            tier = AchievementTier.BRONZE,
            titleResId = R.string.achievement_social_run_title,
            descriptionResId = R.string.achievement_social_run_desc
        ),
        Achievement(
            type = AchievementType.BEAT_GHOST,
            tier = AchievementTier.SILVER,
            titleResId = R.string.achievement_beat_ghost_title,
            descriptionResId = R.string.achievement_beat_ghost_desc
    )
    )
    
    fun getByType(type: AchievementType): Achievement? {
        return ALL_ACHIEVEMENTS.find { it.type == type }
    }
}
