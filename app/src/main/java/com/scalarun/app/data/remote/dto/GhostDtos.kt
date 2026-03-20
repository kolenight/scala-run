package com.scalarun.app.data.remote.dto

data class NetworkGhostTrack(
    val id: String,
    val userId: String,
    val routeId: String,
    val totalDistanceMeters: Double,
    val totalTimeMillis: Long,
    val avgPaceSecondsPerKm: Int,
    val pointsJson: String,
    val isPersonalBest: Boolean,
    val recordedAt: String // ISO 8601
)

data class CreateGhostTrackRequest(
    val id: String? = null,
    val routeId: String,
    val totalDistanceMeters: Double,
    val totalTimeMillis: Long,
    val avgPaceSecondsPerKm: Int,
    val pointsJson: String,
    val isPersonalBest: Boolean = false,
    val recordedAt: String
)
