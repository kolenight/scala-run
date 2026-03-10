package com.runsocial.backend.data.models

import kotlinx.serialization.Serializable
import org.jetbrains.exposed.sql.Table
import org.jetbrains.exposed.sql.javatime.datetime

@Serializable
data class RunDto(
    val id: String,
    val userId: String,
    val startTime: String, // ISO 8601
    val endTime: String,   // ISO 8601
    val distanceMeters: Double,
    val durationMillis: Long,
    val avgPaceMinPerKm: Double,
    val routePoints: List<LocationPointDto>,
    val meetingId: String? = null,
    val isDeleted: Boolean = false
)

@Serializable
data class CreateRunRequest(
    val id: String? = null,
    val startTime: String,
    val endTime: String,
    val distanceMeters: Double,
    val durationMillis: Long,
    val avgPaceMinPerKm: Double,
    val routePoints: List<LocationPointDto>,
    val meetingId: String? = null,
    val isDeleted: Boolean = false
)

@Serializable
data class LocationPointDto(
    val latitude: Double,
    val longitude: Double,
    val timestamp: Long, // Epoch millis
    val altitude: Double? = null,
    val speed: Float? = null
)

object Runs : Table() {
    val id = uuid("id")
    val userId = uuid("user_id").references(Users.id)
    val startTime = datetime("start_time")
    val endTime = datetime("end_time")
    val distance = double("distance_meters")
    val durationMillis = long("duration_millis").default(0L)
    val avgPace = double("avg_pace")
    val routeJson = text("route_json") // Store points as JSON string
    val meetingId = uuid("meeting_id").references(Meetings.id).nullable()
    val isDeleted = bool("is_deleted").default(false)
    
    override val primaryKey = PrimaryKey(id)
}
