package com.runsocial.backend.data.models

import kotlinx.serialization.Serializable
import org.jetbrains.exposed.sql.Table
import org.jetbrains.exposed.sql.javatime.datetime

@Serializable
data class MeetingDto(
    val id: String,
    val creatorId: String,
    val title: String,
    val description: String,
    val startLatitude: Double,
    val startLongitude: Double,
    val scheduledTime: String, // ISO 8601
    val maxParticipants: Int,
    val participants: List<ParticipantDto> = emptyList(),
    val status: String,
    val distanceKm: Double? = null
)

@Serializable
data class CreateMeetingRequest(
    val title: String,
    val description: String,
    val startLatitude: Double,
    val startLongitude: Double,
    val scheduledTime: String,
    val maxParticipants: Int,
    val distanceKm: Double? = null
)

@Serializable
data class ParticipantDto(
    val userId: String,
    val userName: String,
    val avatarUrl: String? = null,
    val currentLatitude: Double? = null,
    val currentLongitude: Double? = null,
    val distanceCovered: Double = 0.0,
    val isOnline: Boolean = false,
    val joinedAt: String
)

object Meetings : Table() {
    val id = uuid("id")
    val creatorId = uuid("creator_id").references(Users.id)
    val title = varchar("title", 255)
    val description = text("description")
    val startLat = double("start_lat")
    val startLon = double("start_lon")
    val scheduledTime = datetime("scheduled_time")
    val maxParticipants = integer("max_participants").default(10)
    val status = varchar("status", 20).default("PLANNED")
    val distanceKm = double("distance_km").nullable()
    
    override val primaryKey = PrimaryKey(id)
}

object Participants : Table() {
    val meetingId = uuid("meeting_id").references(Meetings.id)
    val userId = uuid("user_id").references(Users.id)
    val joinedAt = datetime("joined_at")
    
    override val primaryKey = PrimaryKey(meetingId, userId)
}
