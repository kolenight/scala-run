package com.scalarun.app.data.remote.api

import com.scalarun.app.data.remote.dto.CreateGhostTrackRequest
import com.scalarun.app.data.remote.dto.NetworkGhostTrack
import retrofit2.Response
import retrofit2.http.Body
import retrofit2.http.GET
import retrofit2.http.POST

interface GhostApi {

    @POST("api/ghosts")
    suspend fun saveGhostTrack(@Body request: CreateGhostTrackRequest): Response<NetworkGhostTrack>

    @GET("api/ghosts")
    suspend fun getGhostTracks(): Response<List<NetworkGhostTrack>>
}
