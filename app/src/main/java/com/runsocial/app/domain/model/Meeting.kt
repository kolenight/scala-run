package com.runsocial.app.domain.model

import java.time.LocalDateTime
import java.util.UUID

/**
 * Social running meeting
 */
data class Meeting(
    val id: String = UUID.randomUUID().toString(),
    val creatorId: String,
    val title: String,
    val description: String = "",
    val startPoint: LatLng,
    val plannedRoute: List<LatLng>? = null,
    val scheduledTime: LocalDateTime,
    val maxParticipants: Int = 10,
    val participants: List<Participant> = emptyList(),
    val status: MeetingStatus = MeetingStatus.PLANNED,
    val distanceKm: Double? = null
)

data class Participant(
    val userId: String,
    val userName: String,
    val avatarUrl: String? = null,
    val currentLocation: LatLng? = null,
    val distanceCovered: Double = 0.0,
    val isOnline: Boolean = false,
    val joinedAt: LocalDateTime = LocalDateTime.now()
)

enum class MeetingStatus {
    PLANNED,
    ACTIVE,
    COMPLETED,
    CANCELLED
}

/**
 * Simple LatLng class for coordinates
 */
data class LatLng(
    val latitude: Double,
    val longitude: Double
) {
    companion object {
        val MOSCOW_CENTER = LatLng(55.7558, 37.6173)
    }
}
