package com.runsocial.backend.data.dao

import com.runsocial.backend.data.DatabaseFactory.dbQuery
import com.runsocial.backend.data.models.*
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json
import org.jetbrains.exposed.sql.*
import java.time.LocalDateTime
import java.time.format.DateTimeFormatter
import java.util.*

class RunDao {
    
    suspend fun createRun(userId: String, request: CreateRunRequest): RunDto? = dbQuery {
        val runId = request.id?.let { UUID.fromString(it) } ?: UUID.randomUUID()
        val jsonRoute = Json.encodeToString(request.routePoints)
        
        Runs.insert {
            it[id] = runId
            it[Runs.userId] = UUID.fromString(userId)
            it[startTime] = LocalDateTime.parse(request.startTime, DateTimeFormatter.ISO_DATE_TIME)
            it[endTime] = LocalDateTime.parse(request.endTime, DateTimeFormatter.ISO_DATE_TIME)
            it[distance] = request.distanceMeters
            it[durationMillis] = request.durationMillis
            it[avgPace] = request.avgPaceMinPerKm
            it[routeJson] = jsonRoute
            it[meetingId] = request.meetingId?.let { id -> UUID.fromString(id) }
            it[isDeleted] = request.isDeleted
        }
        
        // Fetch directly within the same transaction context
        Runs.select { Runs.id eq runId }
            .map(::rowToRunDto)
            .singleOrNull()
    }

    suspend fun getRunById(runId: String): RunDto? = dbQuery {
        Runs.select { Runs.id eq UUID.fromString(runId) }
            .map(::rowToRunDto)
            .singleOrNull()
    }

    suspend fun getRunsForUser(userId: String): List<RunDto> = dbQuery {
        Runs.select { (Runs.userId eq UUID.fromString(userId)) and (Runs.isDeleted eq false) }
            .orderBy(Runs.startTime, SortOrder.DESC)
            .map(::rowToRunDto)
    }

    suspend fun getRunsForMeeting(meetingId: String): List<RunDto> = dbQuery {
        Runs.select { (Runs.meetingId eq UUID.fromString(meetingId)) and (Runs.isDeleted eq false) }
            .orderBy(Runs.distance, SortOrder.DESC) // Order by distance descending
            .map(::rowToRunDto)
    }

    private fun rowToRunDto(row: ResultRow): RunDto {
        val points = try {
            Json.decodeFromString<List<LocationPointDto>>(row[Runs.routeJson])
        } catch (e: Exception) {
            emptyList()
        }
        
        return RunDto(
            id = row[Runs.id].toString(),
            userId = row[Runs.userId].toString(),
            startTime = row[Runs.startTime].format(DateTimeFormatter.ISO_DATE_TIME),
            endTime = row[Runs.endTime].format(DateTimeFormatter.ISO_DATE_TIME),
            distanceMeters = row[Runs.distance],
            durationMillis = row[Runs.durationMillis],
            avgPaceMinPerKm = row[Runs.avgPace],
            routePoints = points,
            meetingId = row[Runs.meetingId]?.toString(),
            isDeleted = row[Runs.isDeleted]
        )
    }
}
