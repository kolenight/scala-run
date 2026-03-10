package com.runsocial.app.data.local.entity

import androidx.room.Entity
import androidx.room.PrimaryKey
import androidx.room.TypeConverters
import com.runsocial.app.data.local.db.Converters
import com.runsocial.app.domain.model.RoutePoint
import com.runsocial.app.domain.model.Run
import com.runsocial.app.domain.model.RunStatus
import com.runsocial.app.domain.model.SyncStatus
import java.time.LocalDateTime

@Entity(tableName = "runs")
@TypeConverters(Converters::class)
data class RunEntity(
    @PrimaryKey val id: String,
    val userId: String,
    val startTime: LocalDateTime,
    val endTime: LocalDateTime?,
    val distanceMeters: Double,
    val durationMillis: Long,
    val avgPaceSecondsPerKm: Int,
    val maxPaceSecondsPerKm: Int,
    val caloriesBurned: Int,
    val routePointsJson: String, // JSON serialized route points
    val status: RunStatus,
    val syncStatus: SyncStatus,
    val meetingId: String?,
    val ghostTrackId: String?,
    val isDeleted: Boolean = false
) {
    fun toDomain(routePoints: List<RoutePoint>): Run {
        return Run(
            id = id,
            userId = userId,
            startTime = startTime,
            endTime = endTime,
            distanceMeters = distanceMeters,
            durationMillis = durationMillis,
            avgPaceSecondsPerKm = avgPaceSecondsPerKm,
            maxPaceSecondsPerKm = maxPaceSecondsPerKm,
            caloriesBurned = caloriesBurned,
            routePoints = routePoints,
            status = status,
            syncStatus = syncStatus,
            meetingId = meetingId,
            ghostTrackId = ghostTrackId,
            isDeleted = isDeleted
        )
    }
    
    companion object {
        fun fromDomain(run: Run, routePointsJson: String): RunEntity {
            return RunEntity(
                id = run.id,
                userId = run.userId,
                startTime = run.startTime,
                endTime = run.endTime,
                distanceMeters = run.distanceMeters,
                durationMillis = run.durationMillis,
                avgPaceSecondsPerKm = run.avgPaceSecondsPerKm,
                maxPaceSecondsPerKm = run.maxPaceSecondsPerKm,
                caloriesBurned = run.caloriesBurned,
                routePointsJson = routePointsJson,
                status = run.status,
                syncStatus = run.syncStatus,
                meetingId = run.meetingId,
                ghostTrackId = run.ghostTrackId,
                isDeleted = run.isDeleted
            )
        }
    }
}
