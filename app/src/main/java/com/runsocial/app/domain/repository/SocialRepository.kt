package com.runsocial.app.domain.repository

import com.runsocial.app.domain.model.LatLng
import com.runsocial.app.domain.model.Meeting
import com.runsocial.app.domain.model.Participant
import kotlinx.coroutines.flow.Flow

interface SocialRepository {
    
    suspend fun createMeeting(meeting: Meeting): Result<Meeting>
    
    suspend fun getParticipatingMeetings(): Result<List<Meeting>>
    
    suspend fun getMeetingById(id: String): Meeting?
    
    suspend fun getMeetingResults(meetingId: String): Result<List<com.runsocial.app.domain.model.Run>>
    
    suspend fun getNearbyMeetings(location: LatLng, radiusKm: Double = 10.0): Result<List<Meeting>>
    
    fun observeMeetingParticipants(meetingId: String): Flow<List<Participant>>
    
    val socialMessages: Flow<String?>
    
    val pendingMeetingsCount: Flow<Int>
    
    suspend fun markMeetingsAsSeen()
    
    suspend fun joinMeeting(meetingId: String): Result<Unit>
    
    suspend fun leaveMeeting(meetingId: String): Result<Unit>
    
    suspend fun updateMyLocation(meetingId: String, location: LatLng, distance: Double)
    
    suspend fun startMeeting(meetingId: String): Result<Unit>
    
    suspend fun endMeeting(meetingId: String): Result<Unit>
    
    // WebSocket connection
    suspend fun connectToMeeting(meetingId: String): Flow<List<Participant>>
    
    fun disconnectFromMeeting(meetingId: String)

    suspend fun getMyInvites(): Result<List<com.runsocial.app.data.remote.dto.MeetingInvitationDto>>
    suspend fun sendInvite(meetingId: String, friendId: String): Result<Unit>
    suspend fun respondToInvite(inviteId: String, accept: Boolean): Result<Unit>
    
    suspend fun sendSocialMessage(meetingId: String, message: String)
}
