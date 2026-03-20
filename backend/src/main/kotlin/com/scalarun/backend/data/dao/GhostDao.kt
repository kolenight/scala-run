package com.scalarun.backend.data.dao

import com.scalarun.backend.data.DatabaseFactory.dbQuery
import com.scalarun.backend.data.models.*
import org.jetbrains.exposed.sql.*
import org.jetbrains.exposed.sql.SqlExpressionBuilder.eq
import java.time.LocalDateTime
import java.time.format.DateTimeFormatter
import java.util.*

class GhostDao {

    suspend fun createGhostTrack(userId: String, request: CreateGhostTrackRequest): GhostTrackDto? = dbQuery {
        val ghostId = request.id?.let { UUID.fromString(it) } ?: UUID.randomUUID()

        // Upsert: delete existing if same ID, then insert
        GhostTracks.deleteWhere { GhostTracks.id eq ghostId }

        GhostTracks.insert {
            it[id] = ghostId
            it[GhostTracks.userId] = UUID.fromString(userId)
            it[routeId] = request.routeId
            it[totalDistanceMeters] = request.totalDistanceMeters
            it[totalTimeMillis] = request.totalTimeMillis
            it[avgPaceSecondsPerKm] = request.avgPaceSecondsPerKm
            it[pointsJson] = request.pointsJson
            it[isPersonalBest] = request.isPersonalBest
            it[recordedAt] = LocalDateTime.parse(request.recordedAt, DateTimeFormatter.ISO_DATE_TIME)
        }

        GhostTracks.select { GhostTracks.id eq ghostId }
            .map(::rowToDto)
            .singleOrNull()
    }

    suspend fun getGhostTracksForUser(userId: String): List<GhostTrackDto> = dbQuery {
        GhostTracks.select { GhostTracks.userId eq UUID.fromString(userId) }
            .orderBy(GhostTracks.recordedAt, SortOrder.DESC)
            .map(::rowToDto)
    }

    private fun rowToDto(row: ResultRow): GhostTrackDto {
        return GhostTrackDto(
            id = row[GhostTracks.id].toString(),
            userId = row[GhostTracks.userId].toString(),
            routeId = row[GhostTracks.routeId],
            totalDistanceMeters = row[GhostTracks.totalDistanceMeters],
            totalTimeMillis = row[GhostTracks.totalTimeMillis],
            avgPaceSecondsPerKm = row[GhostTracks.avgPaceSecondsPerKm],
            pointsJson = row[GhostTracks.pointsJson],
            isPersonalBest = row[GhostTracks.isPersonalBest],
            recordedAt = row[GhostTracks.recordedAt].format(DateTimeFormatter.ISO_DATE_TIME)
        )
    }
}
