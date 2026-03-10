package com.runsocial.app.data.local.entity

import androidx.room.Entity
import androidx.room.PrimaryKey
import androidx.room.TypeConverters
import com.runsocial.app.data.local.db.Converters
import com.runsocial.app.domain.model.GhostPoint
import com.runsocial.app.domain.model.GhostTrack
import java.time.LocalDateTime

@Entity(tableName = "ghost_tracks")
@TypeConverters(Converters::class)
data class GhostTrackEntity(
    @PrimaryKey val id: String,
    val userId: String,
    val routeId: String,
    val totalDistanceMeters: Double,
    val totalTimeMillis: Long,
    val avgPaceSecondsPerKm: Int,
    val pointsJson: String, // JSON serialized ghost points
    val isPersonalBest: Boolean,
    val recordedAt: LocalDateTime
) {
    fun toDomain(points: List<GhostPoint>): GhostTrack {
        return GhostTrack(
            id = id,
            userId = userId,
            routeId = routeId,
            totalDistanceMeters = totalDistanceMeters,
            totalTimeMillis = totalTimeMillis,
            avgPaceSecondsPerKm = avgPaceSecondsPerKm,
            points = points,
            isPersonalBest = isPersonalBest,
            recordedAt = recordedAt
        )
    }
    
    companion object {
        fun fromDomain(ghost: GhostTrack, pointsJson: String): GhostTrackEntity {
            return GhostTrackEntity(
                id = ghost.id,
                userId = ghost.userId,
                routeId = ghost.routeId,
                totalDistanceMeters = ghost.totalDistanceMeters,
                totalTimeMillis = ghost.totalTimeMillis,
                avgPaceSecondsPerKm = ghost.avgPaceSecondsPerKm,
                pointsJson = pointsJson,
                isPersonalBest = ghost.isPersonalBest,
                recordedAt = ghost.recordedAt
            )
        }
    }
}
