package com.runsocial.app.data.repository

import com.runsocial.app.data.remote.api.SocialApi
import com.runsocial.app.domain.model.LatLng
import com.runsocial.app.domain.model.Meeting
import com.runsocial.app.domain.model.MeetingStatus
import com.runsocial.app.domain.model.Participant
import com.runsocial.app.domain.repository.SocialRepository
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.*
import java.time.LocalDateTime
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class SocialRepositoryImpl @Inject constructor(
    private val socialApi: SocialApi,
    private val socket: com.runsocial.app.data.remote.websocket.RunningSessionSocket,
    private val authRepository: com.runsocial.app.domain.repository.AuthRepository,
    private val preferencesRepository: com.runsocial.app.domain.repository.PreferencesRepository
) : SocialRepository {
    
    private val _participants = MutableStateFlow<List<Participant>>(emptyList())
    override val socialMessages: Flow<String?> = socket.socialMessages
    
    private val _pendingMeetingsCount = MutableStateFlow(0)
    override val pendingMeetingsCount: Flow<Int> = _pendingMeetingsCount.asStateFlow()

    private var lastSeenMeetingIds = mutableSetOf<String>()
    private var lastSeenInviteIds = mutableSetOf<String>()
    private var pollingJob: kotlinx.coroutines.Job? = null

    init {
        CoroutineScope(Dispatchers.IO).launch {
            lastSeenMeetingIds = preferencesRepository.getSeenMeetingIds().first().toMutableSet()
            lastSeenInviteIds = preferencesRepository.getSeenInviteIds().first().toMutableSet()
            startPolling()
        }
    }

    private fun startPolling() {
        pollingJob?.cancel()
        pollingJob = CoroutineScope(Dispatchers.IO).launch {
            while (true) {
                refreshPendingCount()
                delay(30000) // 30 seconds
            }
        }
    }

    private suspend fun refreshPendingCount() {
        val invites = getMyInvites().getOrDefault(emptyList())
        val meetings = getParticipatingMeetings().getOrDefault(emptyList())
            .filter { it.status == MeetingStatus.PLANNED || it.status == MeetingStatus.ACTIVE }

        val newInvites = invites.filter { it.id !in lastSeenInviteIds }
        val newMeetings = meetings.filter { it.id !in lastSeenMeetingIds }

        _pendingMeetingsCount.value = newInvites.size + newMeetings.size
    }

    override suspend fun markMeetingsAsSeen() {
        val invites = getMyInvites().getOrDefault(emptyList())
        val meetings = getParticipatingMeetings().getOrDefault(emptyList())
            .filter { it.status == MeetingStatus.PLANNED || it.status == MeetingStatus.ACTIVE }

        val inviteIds = invites.map { it.id }.toSet()
        val meetingIds = meetings.map { it.id }.toSet()

        lastSeenInviteIds.addAll(inviteIds)
        lastSeenMeetingIds.addAll(meetingIds)
        
        preferencesRepository.saveSeenInviteIds(lastSeenInviteIds)
        preferencesRepository.saveSeenMeetingIds(lastSeenMeetingIds)
        
        _pendingMeetingsCount.value = 0
    }
    
    override suspend fun createMeeting(meeting: Meeting): Result<Meeting> {
        return try {
            val user = authRepository.getCurrentUser() ?: return Result.failure(Exception("Not logged in"))
            
            // Convert to DTO
            val dto = com.runsocial.app.data.remote.dto.MeetingDto(
                id = meeting.id,
                creatorId = user.id,
                title = meeting.title,
                description = meeting.description ?: "",
                startLatitude = meeting.startPoint.latitude,
                startLongitude = meeting.startPoint.longitude,
                scheduledTime = meeting.scheduledTime.toString(),
                maxParticipants = meeting.maxParticipants,
                participants = emptyList(),
                status = "PLANNED",
                distanceKm = meeting.distanceKm
            )
            
            val response = socialApi.createMeeting(dto)
            if (response.isSuccessful && response.body() != null) {
                val createdDto = response.body()!!
                // Update meeting with backend ID
                val createdMeeting = meeting.copy(id = createdDto.id)
                Result.success(createdMeeting)
            } else {
                Result.failure(Exception("Failed to create meeting: ${response.message()}"))
            }
        } catch (e: Exception) {
            Result.failure(e)
        }
    }
    
    override suspend fun getMeetingById(id: String): Meeting? {
        return try {
            val response = socialApi.getMeetingById(id)
            if (response.isSuccessful && response.body() != null) {
                // Map DTO to Domain (simplified for brevity)
                val dto = response.body()!!
                Meeting(
                    id = dto.id,
                    creatorId = dto.creatorId,
                    title = dto.title,
                    description = dto.description,
                    startPoint = LatLng(dto.startLatitude, dto.startLongitude),
                    scheduledTime = LocalDateTime.parse(dto.scheduledTime),
                    maxParticipants = dto.maxParticipants,
                    participants = dto.participants.map { p -> 
                        Participant(
                            userId = p.userId, 
                            userName = p.userName,
                            avatarUrl = p.avatarUrl,
                            currentLocation = if (p.currentLatitude != null && p.currentLongitude != null) LatLng(p.currentLatitude, p.currentLongitude) else null,
                            distanceCovered = p.distanceCovered,
                            isOnline = p.isOnline
                        ) 
                    },
                    status = MeetingStatus.valueOf(dto.status),
                    distanceKm = dto.distanceKm ?: 5.0
                )
            } else {
                null
            }
        } catch (e: Exception) {
            null
        }
    }
    
    override suspend fun getNearbyMeetings(location: LatLng, radiusKm: Double): Result<List<Meeting>> {
        return try {
            val response = socialApi.getMeetings(location.latitude, location.longitude, radiusKm)
            if (response.isSuccessful && response.body() != null) {
                val meetings = response.body()!!.map { dto ->
                     Meeting(
                        id = dto.id,
                        creatorId = dto.creatorId,
                        title = dto.title,
                        description = dto.description,
                        startPoint = LatLng(dto.startLatitude, dto.startLongitude),
                        scheduledTime = LocalDateTime.parse(dto.scheduledTime),
                        maxParticipants = dto.maxParticipants,
                        participants = dto.participants.map { p -> 
                            Participant(
                                userId = p.userId, 
                                userName = p.userName,
                                avatarUrl = p.avatarUrl,
                                currentLocation = if (p.currentLatitude != null && p.currentLongitude != null) LatLng(p.currentLatitude, p.currentLongitude) else null,
                                distanceCovered = p.distanceCovered,
                                isOnline = p.isOnline
                            ) 
                        },
                        status = MeetingStatus.valueOf(dto.status),
                        distanceKm = dto.distanceKm ?: 5.0
                    )
                }
                Result.success(meetings)
            } else {
                Result.failure(Exception("Failed to load meetings"))
            }
        } catch (e: Exception) {
            Result.failure(e)
        }
    }
    
    override fun observeMeetingParticipants(meetingId: String): Flow<List<Participant>> {
        return socket.participants
    }
    
    override suspend fun joinMeeting(meetingId: String): Result<Unit> {
        return try {
            val response = socialApi.joinMeeting(meetingId)
            if (response.isSuccessful) {
                Result.success(Unit)
            } else {
                Result.failure(Exception("Failed to join meeting"))
            }
        } catch (e: Exception) {
            Result.failure(e)
        }
    }
    
    override suspend fun leaveMeeting(meetingId: String): Result<Unit> {
        return try {
            val response = socialApi.leaveMeeting(meetingId)
            if (response.isSuccessful) {
                Result.success(Unit)
            } else {
                Result.failure(Exception("Failed to leave meeting"))
            }
        } catch (e: Exception) {
            Result.failure(e)
        }
    }
    
    override suspend fun updateMyLocation(meetingId: String, location: LatLng, distance: Double) {
        socket.sendLocation(
            com.runsocial.app.data.remote.dto.NetworkLocationPoint(
                latitude = location.latitude,
                longitude = location.longitude,
                timestamp = System.currentTimeMillis(),
                speed = null,
                distanceMeters = distance
            )
        )
    }

    override suspend fun sendSocialMessage(meetingId: String, message: String) {
        socket.sendMessage(message)
    }
    
    override suspend fun startMeeting(meetingId: String): Result<Unit> {
        return try {
            val response = socialApi.startMeeting(meetingId)
            if (response.isSuccessful) Result.success(Unit) else Result.failure(Exception("Error"))
        } catch (e: Exception) { Result.failure(e) }
    }
    
    override suspend fun endMeeting(meetingId: String): Result<Unit> {
        return try {
            val response = socialApi.endMeeting(meetingId)
            if (response.isSuccessful) Result.success(Unit) else Result.failure(Exception("Error"))
        } catch (e: Exception) { Result.failure(e) }
    }
    
    override suspend fun connectToMeeting(meetingId: String): Flow<List<Participant>> {
        val token = authRepository.getAuthToken()
            ?: return socket.participants // неавторизован — просто вернём пустой поток

        socket.connect(meetingId, token)
        return socket.participants
    }
    
    override fun disconnectFromMeeting(meetingId: String) {
        socket.disconnect()
    }

    override suspend fun getMyInvites(): Result<List<com.runsocial.app.data.remote.dto.MeetingInvitationDto>> {
        return try {
            val response = socialApi.getMyInvites()
            if (response.isSuccessful && response.body() != null) {
                Result.success(response.body()!!)
            } else {
                Result.failure(Exception("Failed to load invites"))
            }
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    override suspend fun sendInvite(meetingId: String, friendId: String): Result<Unit> {
        return try {
            val response = socialApi.sendInvite(meetingId, com.runsocial.app.data.remote.dto.CreateInvitationRequest(friendId))
            if (response.isSuccessful) Result.success(Unit) else Result.failure(Exception("Failed to invite"))
        } catch (e: Exception) { Result.failure(e) }
    }

    override suspend fun respondToInvite(inviteId: String, accept: Boolean): Result<Unit> {
        return try {
            val response = socialApi.respondToInvite(inviteId, accept)
            if (response.isSuccessful) Result.success(Unit) else Result.failure(Exception("Failed to respond"))
        } catch (e: Exception) { Result.failure(e) }
    }

    override suspend fun getParticipatingMeetings(): Result<List<Meeting>> {
        return try {
            val response = socialApi.getParticipatingMeetings()
            if (response.isSuccessful && response.body() != null) {
                val meetings = response.body()!!.map { dto ->
                    Meeting(
                        id = dto.id,
                        creatorId = dto.creatorId,
                        title = dto.title,
                        description = dto.description,
                        startPoint = LatLng(dto.startLatitude, dto.startLongitude),
                        scheduledTime = LocalDateTime.parse(dto.scheduledTime),
                        maxParticipants = dto.maxParticipants,
                        participants = dto.participants.map { p -> 
                            Participant(
                                userId = p.userId, 
                                userName = p.userName,
                                avatarUrl = p.avatarUrl,
                                currentLocation = if (p.currentLatitude != null && p.currentLongitude != null) LatLng(p.currentLatitude, p.currentLongitude) else null,
                                distanceCovered = p.distanceCovered,
                                isOnline = p.isOnline
                            ) 
                        },
                        status = MeetingStatus.valueOf(dto.status),
                        distanceKm = dto.distanceKm ?: 5.0
                    )
                }
                Result.success(meetings)
            } else {
                Result.failure(Exception("Failed to load meetings"))
            }
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    override suspend fun getMeetingResults(meetingId: String): Result<List<com.runsocial.app.domain.model.Run>> {
        return try {
            val response = socialApi.getMeetingResults(meetingId)
            if (response.isSuccessful && response.body() != null) {
                val runs = response.body()!!.map { dto ->
                    com.runsocial.app.domain.model.Run(
                        id = dto.id,
                        userId = dto.userId,
                        startTime = java.time.LocalDateTime.parse(dto.startTime),
                        endTime = java.time.LocalDateTime.parse(dto.endTime),
                        distanceMeters = dto.distanceMeters,
                        durationMillis = dto.durationMillis,
                        avgPaceSecondsPerKm = (dto.avgPaceMinPerKm * 60.0).toInt(),
                        routePoints = dto.routePoints.map { p ->
                            com.runsocial.app.domain.model.RoutePoint(
                                latitude = p.latitude,
                                longitude = p.longitude,
                                timestamp = p.timestamp,
                                altitude = p.altitude ?: 0.0
                            )
                        },
                        meetingId = dto.meetingId,
                        ghostTrackId = null
                    )
                }
                Result.success(runs)
            } else {
                Result.failure(Exception("Failed to load meeting results"))
            }
        } catch (e: Exception) {
            Result.failure(e)
        }
    }
}
