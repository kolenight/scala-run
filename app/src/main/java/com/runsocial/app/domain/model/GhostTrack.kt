package com.runsocial.app.domain.model

import java.time.LocalDateTime
import java.util.UUID

/**
 * Ghost track for racing against yourself
 */
data class GhostTrack(
    val id: String = UUID.randomUUID().toString(),
    val userId: String,
    val routeId: String, // Identifier for the route/area
    val totalDistanceMeters: Double,
    val totalTimeMillis: Long,
    val avgPaceSecondsPerKm: Int,
    val points: List<GhostPoint>,
    val isPersonalBest: Boolean = false,
    val recordedAt: LocalDateTime = LocalDateTime.now()
) {
    val formattedPace: String get() {
        val minutes = avgPaceSecondsPerKm / 60
        val seconds = avgPaceSecondsPerKm % 60
        return "%d:%02d".format(minutes, seconds)
    }
}

data class GhostPoint(
    val latitude: Double,
    val longitude: Double,
    val timestampMillis: Long, // Milliseconds from start
    val distanceFromStart: Double
)

/**
 * Real-time ghost comparison result
 */
sealed class GhostComparison {
    data class Ahead(val distanceMeters: Double) : GhostComparison()
    data class Behind(val distanceMeters: Double) : GhostComparison()
    data object OnPace : GhostComparison()
    data object NotAvailable : GhostComparison()
}
