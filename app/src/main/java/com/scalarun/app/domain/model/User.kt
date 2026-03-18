package com.scalarun.app.domain.model

import java.time.LocalDateTime
import java.util.UUID

/**
 * User profile data
 */
data class User(
    val id: String = UUID.randomUUID().toString(),
    val email: String,
    val displayName: String,
    val avatarUrl: String? = null,
    val level: UserLevel = UserLevel.BEGINNER,
    val totalDistanceMeters: Double = 0.0,
    val totalTimeMillis: Long = 0,
    val totalRuns: Int = 0,
    val weeklyDistanceMeters: Double = 0.0,
    val monthlyDistanceMeters: Double = 0.0,
    val createdAt: LocalDateTime = LocalDateTime.now()
) {
    val totalDistanceKm: Double get() = totalDistanceMeters / 1000.0
    val weeklyDistanceKm: Double get() = weeklyDistanceMeters / 1000.0
    val monthlyDistanceKm: Double get() = monthlyDistanceMeters / 1000.0
    
    val formattedTotalTime: String get() {
        val totalSeconds = totalTimeMillis / 1000
        val hours = totalSeconds / 3600
        val minutes = (totalSeconds % 3600) / 60
        return "${hours}ч ${minutes}м"
    }
}

enum class UserLevel(val minDistanceKm: Int) {
    BEGINNER(0),
    RUNNER(50),
    ATHLETE(200),
    MARATHONER(500),
    ULTRAMARATHONER(1000);
    
    val labelRes: Int get() = when(this) {
        BEGINNER -> com.scalarun.app.R.string.user_level_beginner
        RUNNER -> com.scalarun.app.R.string.user_level_runner
        ATHLETE -> com.scalarun.app.R.string.user_level_athlete
        MARATHONER -> com.scalarun.app.R.string.user_level_marathoner
        ULTRAMARATHONER -> com.scalarun.app.R.string.user_level_ultramarathoner
    }
    
    companion object {
        fun fromDistance(distanceKm: Double): UserLevel {
            return entries.sortedByDescending { it.minDistanceKm }
                .firstOrNull { distanceKm >= it.minDistanceKm } ?: BEGINNER
        }
    }
}
