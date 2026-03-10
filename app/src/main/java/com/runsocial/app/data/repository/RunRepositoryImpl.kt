package com.runsocial.app.data.repository

import com.runsocial.app.data.local.db.Converters
import com.runsocial.app.data.local.db.dao.RunDao
import com.runsocial.app.data.local.entity.RunEntity
import com.runsocial.app.data.remote.api.RunApi
import com.runsocial.app.domain.model.Run
import com.runsocial.app.domain.model.SyncStatus
import com.runsocial.app.domain.repository.RunRepository
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import java.time.DayOfWeek
import java.time.LocalDateTime
import java.time.format.DateTimeFormatter
import java.time.temporal.TemporalAdjusters
import com.runsocial.app.data.remote.dto.NetworkRun
import com.runsocial.app.data.remote.dto.NetworkLocationPoint
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class RunRepositoryImpl @Inject constructor(
    private val runDao: RunDao,
    private val runApi: RunApi
) : RunRepository {
    
    private val converters = Converters()
    
    override suspend fun saveRun(run: Run) {
        val routePointsJson = converters.fromRoutePointList(run.routePoints)
        runDao.insert(RunEntity.fromDomain(run, routePointsJson))
    }
    
    override suspend fun updateRun(run: Run) {
        val routePointsJson = converters.fromRoutePointList(run.routePoints)
        runDao.update(RunEntity.fromDomain(run, routePointsJson))
    }
    
    override suspend fun getRunById(id: String): Run? {
        return runDao.getById(id)?.let { entity ->
            val routePoints = converters.toRoutePointList(entity.routePointsJson)
            entity.toDomain(routePoints)
        }
    }
    
    override fun getRunsByUser(userId: String): Flow<List<Run>> {
        return runDao.getAllByUser(userId).map { entities ->
            entities.map { entity ->
                val routePoints = converters.toRoutePointList(entity.routePointsJson)
                entity.toDomain(routePoints)
            }
        }
    }
    
    override fun getRecentRuns(userId: String, limit: Int): Flow<List<Run>> {
        return runDao.getRecentByUser(userId, limit).map { entities ->
            entities.map { entity ->
                val routePoints = converters.toRoutePointList(entity.routePointsJson)
                entity.toDomain(routePoints)
            }
        }
    }
    
    override suspend fun deleteRun(id: String) {
        runDao.softDeleteById(id)
    }
    
    override suspend fun syncRun(run: Run): Result<Unit> {
        return try {
            val runDto = com.runsocial.app.data.remote.dto.CreateRunRequest(
                id = run.id,
                startTime = run.startTime.format(DateTimeFormatter.ISO_DATE_TIME),
                endTime = run.endTime?.format(DateTimeFormatter.ISO_DATE_TIME) ?: "",
                distanceMeters = run.distanceMeters,
                durationMillis = run.durationMillis,
                avgPaceMinPerKm = run.avgPaceSecondsPerKm / 60.0,
                routePoints = run.routePoints.map { point ->
                    NetworkLocationPoint(
                        latitude = point.latitude,
                        longitude = point.longitude,
                        timestamp = point.timestamp,
                        altitude = point.altitude,
                        distanceMeters = point.distanceFromStart
                    )
                },
                meetingId = run.meetingId
            )
            
            val response = runApi.saveRun(runDto)
            if (response.isSuccessful) {
                Result.success(Unit)
            } else {
                Result.failure(Exception("Failed to sync run: ${response.message()}"))
            }
        } catch (e: Exception) {
            Result.failure(e)
        }
    }
    
    override suspend fun syncFromNetwork(): Result<Unit> {
        println("DEBUG: syncFromNetwork starting")
        return try {
            val response = runApi.getRuns()
            println("DEBUG: syncFromNetwork response received: ${response.code()}")
            if (response.isSuccessful) {
                val runs = response.body() ?: emptyList()
                println("DEBUG: syncFromNetwork fetched ${runs.size} runs")
                runs.forEach { dto ->
                    val existing = runDao.getById(dto.id)
                    if (existing == null) {
                        try {
                            println("DEBUG: syncFromNetwork inserting new run: ${dto.id}")
                            val start = java.time.LocalDateTime.parse(dto.startTime)
                            val end = java.time.LocalDateTime.parse(dto.endTime)
                            
                            val run = com.runsocial.app.domain.model.Run(
                                id = dto.id,
                                userId = dto.userId,
                                startTime = start,
                                endTime = end,
                                distanceMeters = dto.distanceMeters,
                                durationMillis = dto.durationMillis,
                                avgPaceSecondsPerKm = (dto.avgPaceMinPerKm * 60.0).toInt(),
                                caloriesBurned = (dto.distanceMeters / 1000.0 * 60.0).toInt(),
                                routePoints = dto.routePoints.map { p ->
                                    com.runsocial.app.domain.model.RoutePoint(
                                        latitude = p.latitude,
                                        longitude = p.longitude,
                                        timestamp = p.timestamp,
                                        altitude = p.altitude ?: 0.0,
                                        distanceFromStart = p.distanceMeters ?: 0.0
                                    )
                                },
                                status = com.runsocial.app.domain.model.RunStatus.COMPLETED,
                                meetingId = dto.meetingId,
                                ghostTrackId = null
                            )
                            val routePointsJson = converters.fromRoutePointList(run.routePoints)
                            runDao.insert(com.runsocial.app.data.local.entity.RunEntity.fromDomain(run, routePointsJson).copy(syncStatus = SyncStatus.SYNCED))
                        } catch (e: Exception) {
                            println("DEBUG: syncFromNetwork error parsing run ${dto.id}: ${e.message}")
                        }
                    } else {
                        println("DEBUG: syncFromNetwork run ${dto.id} already exists locally")
                    }
                }
                Result.success(Unit)
            } else {
                println("DEBUG: syncFromNetwork failed with code ${response.code()}: ${response.errorBody()?.string()}")
                Result.failure(Exception("Failed to fetch runs from network"))
            }
        } catch (e: Exception) {
            println("DEBUG: syncFromNetwork exception: ${e.message}")
            e.printStackTrace()
            Result.failure(e)
        }
    }
    
    override suspend fun getPendingSyncRuns(): List<Run> {
        return runDao.getPendingSync().map { entity ->
            val routePoints = converters.toRoutePointList(entity.routePointsJson)
            entity.toDomain(routePoints)
        }
    }
    
    override suspend fun updateSyncStatus(runId: String, status: SyncStatus) {
        runDao.updateSyncStatus(runId, status)
    }
    
    override suspend fun getTotalDistance(userId: String): Double {
        return runDao.getTotalDistance(userId) ?: 0.0
    }
    
    override suspend fun getTotalDuration(userId: String): Long {
        return runDao.getTotalDuration(userId) ?: 0L
    }
    
    override suspend fun getTotalRuns(userId: String): Int {
        return runDao.getTotalRuns(userId)
    }
    
    override suspend fun getWeeklyDistance(userId: String): Double {
        val startOfWeek = LocalDateTime.now()
            .with(TemporalAdjusters.previousOrSame(DayOfWeek.MONDAY))
            .withHour(0).withMinute(0).withSecond(0)
        return runDao.getWeeklyDistance(userId, startOfWeek.toString()) ?: 0.0
    }
    
    override suspend fun getMonthlyDistance(userId: String): Double {
        val startOfMonth = LocalDateTime.now()
            .withDayOfMonth(1)
            .withHour(0).withMinute(0).withSecond(0)
        return runDao.getMonthlyDistance(userId, startOfMonth.toString()) ?: 0.0
    }
}
