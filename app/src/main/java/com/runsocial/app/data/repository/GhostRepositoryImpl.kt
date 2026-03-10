package com.runsocial.app.data.repository

import com.runsocial.app.data.local.db.Converters
import com.runsocial.app.data.local.db.dao.GhostDao
import com.runsocial.app.data.local.entity.GhostTrackEntity
import com.runsocial.app.domain.model.GhostTrack
import com.runsocial.app.domain.repository.GhostRepository
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class GhostRepositoryImpl @Inject constructor(
    private val ghostDao: GhostDao,
    private val converters: Converters
) : GhostRepository {

    override suspend fun saveGhostTrack(ghostTrack: GhostTrack) {
        if (ghostTrack.isPersonalBest) {
            ghostDao.clearPersonalBestForRoute(ghostTrack.routeId)
        }
        val pointsJson = converters.fromGhostPointList(ghostTrack.points)
        ghostDao.insert(GhostTrackEntity.fromDomain(ghostTrack, pointsJson))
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
}
