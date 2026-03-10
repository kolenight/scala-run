package com.runsocial.app.domain.model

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

enum class UserLevel(val displayName: String, val minDistanceKm: Int) {
    BEGINNER("Новичок", 0),
    RUNNER("Бегун", 50),
    ATHLETE("Атлет", 200),
    MARATHONER("Марафонец", 500),
    ULTRAMARATHONER("Ультрамарафонец", 1000);
    
    companion object {
        fun fromDistance(distanceKm: Double): UserLevel {
            return entries.sortedByDescending { it.minDistanceKm }
                .firstOrNull { distanceKm >= it.minDistanceKm } ?: BEGINNER
        }
    }
}
