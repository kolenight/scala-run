package com.runsocial.app.domain.model

import java.time.LocalDateTime
import java.util.UUID

/**
 * Represents a single running session
 */
data class Run(
    val id: String = UUID.randomUUID().toString(),
    val userId: String,
    val startTime: LocalDateTime,
    val endTime: LocalDateTime? = null,
    val distanceMeters: Double = 0.0,
    val durationMillis: Long = 0,
    val avgPaceSecondsPerKm: Int = 0,
    val maxPaceSecondsPerKm: Int = 0,
    val caloriesBurned: Int = 0,
    val routePoints: List<RoutePoint> = emptyList(),
    val status: RunStatus = RunStatus.IN_PROGRESS,
    val syncStatus: SyncStatus = SyncStatus.PENDING,
    val meetingId: String? = null, // If part of social run
    val ghostTrackId: String? = null, // If racing against ghost
    val isDeleted: Boolean = false
) {
    val distanceKm: Double get() = distanceMeters / 1000.0
    
    val formattedPace: String get() {
        if (avgPaceSecondsPerKm == 0) return "--:--"
        val minutes = avgPaceSecondsPerKm / 60
        val seconds = avgPaceSecondsPerKm % 60
        return "%d:%02d".format(java.util.Locale.US, minutes, seconds)
    }
    
    val formattedDuration: String get() {
        val totalSeconds = durationMillis / 1000
        val hours = totalSeconds / 3600
        val minutes = (totalSeconds % 3600) / 60
        val seconds = totalSeconds % 60
        return if (hours > 0) {
            "%d:%02d:%02d".format(java.util.Locale.US, hours, minutes, seconds)
        } else {
            "%02d:%02d".format(java.util.Locale.US, minutes, seconds)
        }
    }

    val avgSpeedKmh: Double get() {
        val hours = durationMillis / 3600000.0
        return if (hours > 0) distanceKm / hours else 0.0
    }
}

data class RoutePoint(
    val latitude: Double,
    val longitude: Double,
    val altitude: Double = 0.0,
    val timestamp: Long, // Milliseconds from run start
    val distanceFromStart: Double = 0.0
)

enum class RunStatus {
    IN_PROGRESS,
    PAUSED,
    COMPLETED,
    DISCARDED
}

enum class SyncStatus {
    SYNCED,
    PENDING,
    FAILED
}
