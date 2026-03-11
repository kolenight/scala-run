package com.runsocial.backend.data.dao

import com.runsocial.backend.data.DatabaseFactory.dbQuery
import com.runsocial.backend.data.models.*
import org.jetbrains.exposed.sql.*
import org.jetbrains.exposed.sql.SqlExpressionBuilder.eq
import java.time.LocalDateTime
import java.util.UUID

class MeetingDao {

    suspend fun createMeeting(
        creatorId: UUID,
        title: String,
        description: String,
        lat: Double,
        lon: Double,
        scheduledTime: LocalDateTime,
        maxParticipants: Int,
        distanceKm: Double?
    ): MeetingDto? = dbQuery {
        val meetingId = UUID.randomUUID()
        val insertStatement = Meetings.insert {
            it[Meetings.id] = meetingId
            it[Meetings.creatorId] = creatorId
            it[Meetings.title] = title
            it[Meetings.description] = description
            it[Meetings.startLat] = lat
            it[Meetings.startLon] = lon
            it[Meetings.scheduledTime] = scheduledTime
            it[Meetings.maxParticipants] = maxParticipants
            it[Meetings.distanceKm] = distanceKm
            it[Meetings.status] = "PLANNED"
        }

        // Auto-join creator
        Participants.insert {
            it[Participants.meetingId] = meetingId
            it[Participants.userId] = creatorId
            it[Participants.joinedAt] = LocalDateTime.now()
        }

        insertStatement.resultedValues?.singleOrNull()?.let { rowToMeetingDto(it, emptyList()) }
    }

    suspend fun getMeeting(id: UUID): MeetingDto? = dbQuery {
        Meetings.select { Meetings.id eq id }
            .map { row ->
                val participants = getParticipants(id)
                rowToMeetingDto(row, participants)
            }
            .singleOrNull()
    }

    suspend fun listMeetings(lat: Double, lon: Double, radiusKm: Double): List<MeetingDto> = dbQuery {
        // Simple bounding box filter for demo, real apps use spatial index
        val latRange = radiusKm / 111.0
        val lonRange = radiusKm / (111.0 * Math.cos(Math.toRadians(lat)))

        Meetings.select {
            (Meetings.startLat greaterEq lat - latRange) and
                    (Meetings.startLat lessEq lat + latRange) and
                    (Meetings.startLon greaterEq lon - lonRange) and
                    (Meetings.startLon lessEq lon + lonRange)
        }.orderBy(Meetings.scheduledTime to SortOrder.DESC)
            .map { row ->
                val mId = row[Meetings.id]
                val participants = getParticipants(mId)
                rowToMeetingDto(row, participants)
            }
    }

    suspend fun joinMeeting(meetingId: UUID, userId: UUID): Boolean = dbQuery {
        val alreadyJoined = Participants.select {
            (Participants.meetingId eq meetingId) and (Participants.userId eq userId)
        }.any()

        if (alreadyJoined) return@dbQuery true

        Participants.insert {
            it[Participants.meetingId] = meetingId
            it[Participants.userId] = userId
            it[Participants.joinedAt] = LocalDateTime.now()
        }
        true
    }

    suspend fun leaveMeeting(meetingId: UUID, userId: UUID): Boolean = dbQuery {
        Participants.deleteWhere {
            (Participants.meetingId eq meetingId) and (Participants.userId eq userId)
        } > 0
    }

    suspend fun endMeeting(meetingId: UUID): Boolean = dbQuery {
        Meetings.update({ Meetings.id eq meetingId }) {
            it[status] = "COMPLETED"
        } > 0
    }

    suspend fun getParticipatingMeetings(userId: UUID): List<MeetingDto> = dbQuery {
        (Participants innerJoin Meetings)
            .select { Participants.userId eq userId }
            .orderBy(Meetings.scheduledTime to SortOrder.DESC)
            .map { row ->
                val mId = row[Meetings.id]
                val participants = getParticipants(mId)
                rowToMeetingDto(row, participants)
            }
    }

    private fun getParticipants(meetingId: UUID): List<ParticipantDto> {
        return (Participants innerJoin Users)
            .select { Participants.meetingId eq meetingId }
            .map { row ->
                ParticipantDto(
                    userId = row[Users.id].toString(),
                    userName = row[Users.username],
                    avatarUrl = row[Users.avatarUrl],
                    currentLatitude = null,
                    currentLongitude = null,
                    distanceCovered = 0.0,
                    isOnline = false,
                    joinedAt = row[Participants.joinedAt].toString()
                )
            }
    }

    private fun rowToMeetingDto(row: ResultRow, participants: List<ParticipantDto>): MeetingDto {
        return MeetingDto(
            id = row[Meetings.id].toString(),
            creatorId = row[Meetings.creatorId].toString(),
            title = row[Meetings.title],
            description = row[Meetings.description],
            startLatitude = row[Meetings.startLat],
            startLongitude = row[Meetings.startLon],
            scheduledTime = row[Meetings.scheduledTime].toString(),
            maxParticipants = row[Meetings.maxParticipants],
            participants = participants,
            status = row[Meetings.status],
            distanceKm = row[Meetings.distanceKm]
        )
    }
}
