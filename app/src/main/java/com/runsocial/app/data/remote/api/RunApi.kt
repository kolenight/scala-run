package com.runsocial.app.data.remote.api

import com.runsocial.app.data.remote.dto.NetworkRun
import com.runsocial.app.data.remote.dto.CreateRunRequest
import retrofit2.Response
import retrofit2.http.Body
import retrofit2.http.DELETE
import retrofit2.http.GET
import retrofit2.http.POST
import retrofit2.http.Path
import retrofit2.http.Query

interface RunApi {
    
    @GET("api/runs")
    suspend fun getRuns(
        @Query("page") page: Int = 0,
        @Query("size") size: Int = 20
    ): Response<List<NetworkRun>>
    
    @GET("api/runs/{id}")
    suspend fun getRunById(@Path("id") id: String): Response<NetworkRun>
    
    @POST("api/runs")
    suspend fun saveRun(@Body run: CreateRunRequest): Response<NetworkRun>
    
    @POST("api/runs/sync")
    suspend fun syncRuns(@Body runs: List<NetworkRun>): Response<List<NetworkRun>>
    
    @DELETE("api/runs/{id}")
    suspend fun deleteRun(@Path("id") id: String): Response<Unit>
}
