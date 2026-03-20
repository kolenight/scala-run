package com.scalarun.app.data.repository

import com.scalarun.app.data.local.db.Converters
import com.scalarun.app.data.local.db.dao.GhostDao
import com.scalarun.app.data.local.entity.GhostTrackEntity
import com.scalarun.app.data.remote.api.GhostApi
import com.scalarun.app.data.remote.dto.CreateGhostTrackRequest
import com.scalarun.app.domain.model.GhostTrack
import com.scalarun.app.domain.repository.GhostRepository
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import java.time.format.DateTimeFormatter
import java.time.LocalDateTime
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class GhostRepositoryImpl @Inject constructor(
    private val ghostDao: GhostDao,
    private val ghostApi: GhostApi,
    private val converters: Converters
) : GhostRepository {

    override suspend fun saveGhostTrack(ghostTrack: GhostTrack) {
        if (ghostTrack.isPersonalBest) {
            ghostDao.clearPersonalBestForRoute(ghostTrack.routeId)
        }
        val pointsJson = converters.fromGhostPointList(ghostTrack.points)
        ghostDao.insert(GhostTrackEntity.fromDomain(ghostTrack, pointsJson))

        // Sync to server (fire-and-forget)
        try {
            val request = CreateGhostTrackRequest(
                id = ghostTrack.id,
                routeId = ghostTrack.routeId,
                totalDistanceMeters = ghostTrack.totalDistanceMeters,
                totalTimeMillis = ghostTrack.totalTimeMillis,
                avgPaceSecondsPerKm = ghostTrack.avgPaceSecondsPerKm,
                pointsJson = pointsJson,
                isPersonalBest = ghostTrack.isPersonalBest,
                recordedAt = ghostTrack.recordedAt.format(DateTimeFormatter.ISO_DATE_TIME)
            )
            ghostApi.saveGhostTrack(request)
        } catch (e: Exception) {
            e.printStackTrace()
        }
    }

    override fun getGhostTracks(userId: String): Flow<List<GhostTrack>> {
        return ghostDao.getAllByUser(userId).map { entities ->
            entities.map { entity ->
                val points = converters.toGhostPointList(entity.pointsJson)
                entity.toDomain(points)
            }
        }
    }

    override suspend fun getGhostTrackById(id: String): GhostTrack? {
        return ghostDao.getById(id)?.let { entity ->
            val points = converters.toGhostPointList(entity.pointsJson)
            entity.toDomain(points)
        }
    }

    override suspend fun getPersonalBestForRoute(routeId: String): GhostTrack? {
        return ghostDao.getPersonalBestForRoute(routeId)?.let { entity ->
            val points = converters.toGhostPointList(entity.pointsJson)
            entity.toDomain(points)
        }
    }

    override suspend fun deleteGhostTrack(id: String) {
        ghostDao.deleteById(id)
    }

    override suspend fun syncFromServer() {
        try {
            val response = ghostApi.getGhostTracks()
            if (response.isSuccessful && response.body() != null) {
                val networkGhosts = response.body()!!
                for (dto in networkGhosts) {
                    val entity = GhostTrackEntity(
                        id = dto.id,
                        userId = dto.userId,
                        routeId = dto.routeId,
                        totalDistanceMeters = dto.totalDistanceMeters,
                        totalTimeMillis = dto.totalTimeMillis,
                        avgPaceSecondsPerKm = dto.avgPaceSecondsPerKm,
                        pointsJson = dto.pointsJson,
                        isPersonalBest = dto.isPersonalBest,
                        recordedAt = LocalDateTime.parse(dto.recordedAt, DateTimeFormatter.ISO_DATE_TIME)
                    )
                    ghostDao.insert(entity)
                }
            }
        } catch (e: Exception) {
            e.printStackTrace()
        }
    }
}
