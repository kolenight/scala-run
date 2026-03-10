package com.runsocial.app.data.remote.api

import com.runsocial.app.data.remote.dto.CreateInvitationRequest
import com.runsocial.app.data.remote.dto.MeetingDto
import com.runsocial.app.data.remote.dto.MeetingInvitationDto
import retrofit2.Response
import retrofit2.http.Body
import retrofit2.http.GET
import retrofit2.http.POST
import retrofit2.http.Path
import retrofit2.http.Query

interface SocialApi {
    
    @GET("api/meetings")
    suspend fun getMeetings(
        @Query("lat") latitude: Double,
        @Query("lon") longitude: Double,
        @Query("radius") radiusKm: Double = 10.0
    ): Response<List<MeetingDto>>
    
    @GET("api/meetings/{id}")
    suspend fun getMeetingById(@Path("id") id: String): Response<MeetingDto>
    
    @POST("api/meetings")
    suspend fun createMeeting(@Body meeting: MeetingDto): Response<MeetingDto>
    
    @POST("api/meetings/{id}/join")
    suspend fun joinMeeting(@Path("id") id: String): Response<Unit>
    
    @POST("api/meetings/{id}/leave")
    suspend fun leaveMeeting(@Path("id") id: String): Response<Unit>
    
    @POST("api/meetings/{id}/start")
    suspend fun startMeeting(@Path("id") id: String): Response<MeetingDto>
    
    @POST("api/meetings/{id}/end")
    suspend fun endMeeting(@Path("id") id: String): Response<MeetingDto>
    
    @GET("api/meetings/participating")
    suspend fun getParticipatingMeetings(): Response<List<MeetingDto>>

    @GET("api/meetings/{id}/results")
    suspend fun getMeetingResults(@Path("id") id: String): Response<List<com.runsocial.app.data.remote.dto.NetworkRun>>

    @GET("api/meetings/invites")
    suspend fun getMyInvites(): Response<List<MeetingInvitationDto>>

    @POST("api/meetings/{id}/invite")
    suspend fun sendInvite(
        @Path("id") meetingId: String, 
        @Body request: CreateInvitationRequest
    ): Response<Unit>

    @POST("api/meetings/invites/{id}/respond")
    suspend fun respondToInvite(
        @Path("id") inviteId: String, 
        @Query("accept") accept: Boolean
    ): Response<Unit>
}
