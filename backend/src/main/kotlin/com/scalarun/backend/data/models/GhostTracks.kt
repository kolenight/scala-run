package com.scalarun.backend.data.models

import kotlinx.serialization.Serializable
import org.jetbrains.exposed.sql.Table
import org.jetbrains.exposed.sql.javatime.datetime

@Serializable
data class GhostTrackDto(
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

@Serializable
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

object GhostTracks : Table() {
    val id = uuid("id")
    val userId = uuid("user_id").references(Users.id)
    val routeId = varchar("route_id", 255)
    val totalDistanceMeters = double("total_distance_meters")
    val totalTimeMillis = long("total_time_millis")
    val avgPaceSecondsPerKm = integer("avg_pace_seconds_per_km")
    val pointsJson = text("points_json")
    val isPersonalBest = bool("is_personal_best").default(false)
    val recordedAt = datetime("recorded_at")

    override val primaryKey = PrimaryKey(id)
}
