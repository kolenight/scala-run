package com.runsocial.app.data.remote.dto

data class NetworkRun(
    val id: String,
    val userId: String,
    val startTime: String,
    val endTime: String,
    val distanceMeters: Double,
    val durationMillis: Long,
    val avgPaceMinPerKm: Double,
    val routePoints: List<NetworkLocationPoint>,
    val meetingId: String? = null
)

data class CreateRunRequest(
    val id: String? = null,
    val startTime: String,
    val endTime: String,
    val distanceMeters: Double,
    val durationMillis: Long,
    val avgPaceMinPerKm: Double,
    val routePoints: List<NetworkLocationPoint>,
    val meetingId: String? = null
)

data class NetworkLocationPoint(
    val latitude: Double,
    val longitude: Double,
    val timestamp: Long,
    val altitude: Double? = null,
    val speed: Float? = null,
    val distanceMeters: Double? = null
)
