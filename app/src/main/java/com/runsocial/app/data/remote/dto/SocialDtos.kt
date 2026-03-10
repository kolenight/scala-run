package com.runsocial.app.data.remote.dto

data class MeetingDto(
    val id: String,
    val creatorId: String,
    val title: String,
    val description: String,
    val startLatitude: Double,
    val startLongitude: Double,
    val scheduledTime: String,
    val maxParticipants: Int,
    val participants: List<ParticipantDto>,
    val status: String,
    val distanceKm: Double?
)

data class ParticipantDto(
    val userId: String,
    val userName: String,
    val avatarUrl: String?,
    val currentLatitude: Double?,
    val currentLongitude: Double?,
    val distanceCovered: Double,
    val isOnline: Boolean,
    val joinedAt: String
)
