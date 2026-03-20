package com.scalarun.app.domain.repository

import com.scalarun.app.domain.model.GhostTrack
import kotlinx.coroutines.flow.Flow

interface GhostRepository {
    suspend fun saveGhostTrack(ghostTrack: GhostTrack)
    fun getGhostTracks(userId: String): Flow<List<GhostTrack>>
    suspend fun getGhostTrackById(id: String): GhostTrack?
    suspend fun getPersonalBestForRoute(routeId: String): GhostTrack?
    suspend fun deleteGhostTrack(id: String)
    suspend fun syncFromServer()
}
