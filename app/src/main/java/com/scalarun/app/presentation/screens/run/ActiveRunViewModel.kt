package com.scalarun.app.presentation.screens.run

import android.location.Location
import android.os.Build
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.scalarun.app.domain.model.*
import com.scalarun.app.domain.repository.*
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import com.scalarun.app.R
import java.time.LocalDateTime
import java.util.UUID
import javax.inject.Inject
import kotlin.math.*

data class ActiveRunUiState(
    val isRunning: Boolean = false,
    val isPaused: Boolean = false,
    val isCompleted: Boolean = false,
    val completedRunId: String? = null,
    
    val distanceKm: Double = 0.0,
    val durationMillis: Long = 0,
    val currentSpeedKmh: Double = 0.0,
    
    val currentLatitude: Double? = null,
    val currentLongitude: Double? = null,
    
    val routePoints: List<RoutePoint> = emptyList(),
    val ghostTrack: com.scalarun.app.domain.model.GhostTrack? = null,
    val ghostComparison: com.scalarun.app.domain.model.GhostComparison = com.scalarun.app.domain.model.GhostComparison.NotAvailable,
    
    val nearbyFriend: com.scalarun.app.domain.model.Participant? = null,
    val canInviteNearby: Boolean = false,
    
    val showInviteDialog: Boolean = false,
    val incomingInvite: com.scalarun.app.data.remote.dto.InstantInviteMessage? = null,
    val isJoiningMeeting: Boolean = false,
    val isJointRun: Boolean = false
) {
    val formattedDuration: String get() {
        val totalSeconds = durationMillis / 1000
        val hours = totalSeconds / 3600
        val minutes = (totalSeconds % 3600) / 60
        val seconds = totalSeconds % 60
        return if (hours > 0) {
            "%d:%02d:%02d".format(hours, minutes, seconds)
        } else {
            "%02d:%02d".format(minutes, seconds)
        }
    }
    
    val formattedSpeed: String get() {
        return "%.1f".format(java.util.Locale.US, currentSpeedKmh)
    }
}

@HiltViewModel
class ActiveRunViewModel @Inject constructor(
    @dagger.hilt.android.qualifiers.ApplicationContext private val context: android.content.Context,
    private val authRepository: AuthRepository,
    private val runRepository: RunRepository,
    private val ghostRepository: GhostRepository,
    private val socialRepository: com.scalarun.app.domain.repository.SocialRepository,
    private val friendsRepository: com.scalarun.app.domain.repository.FriendsRepository,
    private val achievementRepository: com.scalarun.app.domain.repository.AchievementRepository,
    private val locationTrackingManager: com.scalarun.app.data.manager.LocationTrackingManager,
    private val savedStateHandle: androidx.lifecycle.SavedStateHandle,
    private val gson: com.google.gson.Gson
) : ViewModel() {
    
    private var currentMeetingId: String? = savedStateHandle.get<String>("meetingId")
    private val ghostId: String? = savedStateHandle.get<String>("ghostId")
    
    private val _uiState = MutableStateFlow(ActiveRunUiState())
    val uiState: StateFlow<ActiveRunUiState> = _uiState.asStateFlow()
    
    // Participants State for Social Run
    private val _participants = MutableStateFlow<List<com.scalarun.app.domain.model.Participant>>(emptyList())
    val participants: StateFlow<List<com.scalarun.app.domain.model.Participant>> = _participants.asStateFlow()
    
    private var socialJob: Job? = null
    private var timerJob: Job? = null
    private var runStartTime: Long = 0
    private var pausedDuration: Long = 0
    private var pauseStartTime: Long = 0
    
    private var currentRunId: String = java.util.UUID.randomUUID().toString()
    private var lastLocation: android.location.Location? = null
    private var lastMovingLocation: android.location.Location? = null
    private var totalDistanceMeters: Double = 0.0
    private var latestSocketParticipants: List<com.scalarun.app.domain.model.Participant> = emptyList()
    private var myFriendIds: Set<String> = emptySet()
    private var currentUserId: String? = null
    private var currentUserAvatarUrl: String? = null
    private val declinedProximityFriendIds = mutableSetOf<String>()
    
    init {
        restoreRunStateIfNeeded()

        viewModelScope.launch {
            ghostId?.let { id ->
                val ghost = ghostRepository.getGhostTrackById(id)
                _uiState.update { it.copy(ghostTrack = ghost) }
            }
            
            locationTrackingManager.locationUpdates.collect { location ->
                onLocationUpdate(location)
            }
        }
        
        viewModelScope.launch {
            authRepository.observeCurrentUser().collect { user ->
                currentUserId = user?.id
                currentUserAvatarUrl = user?.avatarUrl
                publishFilteredParticipants()
            }
        }

        viewModelScope.launch {
            val friendsResult = friendsRepository.getFriends()
            if (friendsResult.isSuccess) {
                myFriendIds = friendsResult.getOrDefault(emptyList()).map { it.id }.toSet()
                publishFilteredParticipants()
            }
        }

        viewModelScope.launch {
            socialRepository.socialMessages.collect { json ->
                if (json != null) {
                    handleSocialMessage(json)
                }
            }
        }
    }

    fun startRun() {
        if (_uiState.value.isRunning && !_uiState.value.isCompleted) return

        runStartTime = System.currentTimeMillis()
        pauseStartTime = runStartTime
        pausedDuration = 0L
        currentRunId = UUID.randomUUID().toString()
        totalDistanceMeters = 0.0
        lastLocation = null
        lastMovingLocation = null
        
        _uiState.update { it.copy(
            isRunning = true, 
            isPaused = true,
            isJointRun = currentMeetingId != null && currentMeetingId != "__GLOBAL__"
        ) }
        persistRunState()
        
        // Connect to Social Meeting or Global Social
        connectSocialSession()

        // startTimer() // Don't start timer until explicit play
        startLocationService()
    }

    private fun connectSocialSession() {
        socialJob?.cancel()
        val targetMeetingId = currentMeetingId ?: "__GLOBAL__"
        socialJob = viewModelScope.launch {
            val participantsFlow = socialRepository.connectToMeeting(targetMeetingId)
            publishCurrentLocationIfAvailable(targetMeetingId)
            participantsFlow.collect { participants ->
                latestSocketParticipants = participants
                publishFilteredParticipants(targetMeetingId)
            }
        }
    }

    private suspend fun publishCurrentLocationIfAvailable(meetingId: String) {
        val latitude = _uiState.value.currentLatitude ?: lastLocation?.latitude ?: return
        val longitude = _uiState.value.currentLongitude ?: lastLocation?.longitude ?: return

        socialRepository.updateMyLocation(
            meetingId = meetingId,
            location = LatLng(latitude, longitude),
            distance = totalDistanceMeters
        )
    }

    private fun publishFilteredParticipants(targetMeetingId: String = currentMeetingId ?: "__GLOBAL__") {
        val isGlobal = targetMeetingId == "__GLOBAL__"
        val allowAllUntilIdentityReady = isGlobal && currentUserId == null

        val filteredParticipants = if (isGlobal) {
            latestSocketParticipants.filter { participant ->
                participant.isOnline && (
                    allowAllUntilIdentityReady ||
                        participant.userId in myFriendIds ||
                        participant.userId == currentUserId
                    )
            }
        } else {
            latestSocketParticipants.filter { it.isOnline }
        }

        _participants.value = filteredParticipants.map { participant ->
            if (
                participant.userId == currentUserId &&
                participant.avatarUrl.isNullOrBlank() &&
                !currentUserAvatarUrl.isNullOrBlank()
            ) {
                participant.copy(avatarUrl = currentUserAvatarUrl)
            } else {
                participant
            }
        }
        checkNearbyFriends()
    }
    
    private fun startLocationService() {
        val intent = android.content.Intent(context, com.scalarun.app.service.LocationTrackingService::class.java).apply {
            action = com.scalarun.app.service.LocationTrackingService.ACTION_START
        }
        if (android.os.Build.VERSION.SDK_INT >= android.os.Build.VERSION_CODES.O) {
            context.startForegroundService(intent)
        } else {
            context.startService(intent)
        }
    }
    
    private fun stopLocationService() {
        val intent = android.content.Intent(context, com.scalarun.app.service.LocationTrackingService::class.java).apply {
            action = com.scalarun.app.service.LocationTrackingService.ACTION_STOP
        }
        context.startService(intent)
    }
    
    fun pauseRun() {
        pauseStartTime = System.currentTimeMillis()
        timerJob?.cancel()
        lastMovingLocation = null
        _uiState.update { it.copy(isPaused = true) }
        persistRunState()
    }
    
    fun resumeRun() {
        pausedDuration += System.currentTimeMillis() - pauseStartTime
        _uiState.update { it.copy(isPaused = false) }
        persistRunState()
        startTimer()
    }
    
    fun stopRun() {
        timerJob?.cancel()
        _uiState.update { it.copy(isRunning = false, isPaused = true) }

        viewModelScope.launch {
            val meetingIdToClose = currentMeetingId

            runCatching { saveRun() }
                .onFailure { it.printStackTrace() }

            runCatching { stopLocationService() }
                .onFailure { it.printStackTrace() }

            if (!meetingIdToClose.isNullOrBlank() && meetingIdToClose != "__GLOBAL__") {
                runCatching { socialRepository.endMeeting(meetingIdToClose) }
                    .onFailure { it.printStackTrace() }
            }

            runCatching {
                socialRepository.disconnectFromMeeting(meetingIdToClose ?: "__GLOBAL__")
            }.onFailure { it.printStackTrace() }

            resetRuntimeRunState()
            clearPersistedRunState()

            _uiState.update { 
                it.copy(
                    isRunning = false,
                    isPaused = true,
                    isJointRun = false,
                    isJoiningMeeting = false,
                    nearbyFriend = null,
                    canInviteNearby = false,
                    showInviteDialog = false,
                    incomingInvite = null,
                    isCompleted = true, 
                    completedRunId = currentRunId
                )
            }
        }
    }
    
    fun discardRun() {
        timerJob?.cancel()
        viewModelScope.launch {
            val meetingIdToClose = currentMeetingId
            runCatching { stopLocationService() }
                .onFailure { it.printStackTrace() }
            runCatching {
                socialRepository.disconnectFromMeeting(meetingIdToClose ?: "__GLOBAL__")
            }.onFailure { it.printStackTrace() }

            resetRuntimeRunState()
            clearPersistedRunState()
            _uiState.update { ActiveRunUiState() }
        }
    }

    private fun resetRuntimeRunState() {
        socialJob?.cancel()
        socialJob = null
        latestSocketParticipants = emptyList()
        _participants.value = emptyList()
        declinedProximityFriendIds.clear()
        lastLocation = null
        lastMovingLocation = null
        totalDistanceMeters = 0.0
        currentMeetingId = null
        savedStateHandle["meetingId"] = null
    }
    
    private fun startTimer() {
        timerJob = viewModelScope.launch {
            while (true) {
                val elapsed = System.currentTimeMillis() - runStartTime - pausedDuration
                val speedKmh = if (elapsed > 0) {
                    (totalDistanceMeters / 1000.0) / (elapsed / 3600000.0)
                } else 0.0
                
                _uiState.update { 
                    it.copy(
                        durationMillis = elapsed,
                        currentSpeedKmh = speedKmh
                    ) 
                }
                persistRunState()
                delay(1000)
            }
        }
    }
    
    fun onLocationUpdate(location: Location) {
        val isPaused = _uiState.value.isPaused
        val isMock = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            location.isMock
        } else {
            @Suppress("DEPRECATION")
            location.isFromMockProvider
        }
        val locationAgeMs = abs(System.currentTimeMillis() - location.time)
        if (!isMock && locationAgeMs > MAX_LOCATION_AGE_MS) return

        val maxAcceptedAccuracy = when {
            isMock -> Float.MAX_VALUE
            isPaused && _uiState.value.currentLatitude == null -> INITIAL_FIX_MAX_ACCEPTED_ACCURACY_METERS
            isPaused -> PAUSED_MODE_MAX_ACCEPTED_ACCURACY_METERS
            else -> MAX_ACCEPTED_ACCURACY_METERS
        }
        if (location.accuracy > maxAcceptedAccuracy) return

        if (shouldIgnoreAsGpsDrift(location = location, previousLocation = lastLocation, isMock = isMock)) {
            return
        }

        if (!isPaused) {
            lastMovingLocation?.let { last ->
                val distance = last.distanceTo(location).toDouble()
                val maxAllowedJump = if (isMock) 1000.0 else MAX_ALLOWED_JUMP_METERS
                
                if (distance >= MIN_DISTANCE_DELTA_METERS && distance < maxAllowedJump) {
                    totalDistanceMeters += distance
                }
            }
        }
        
        lastLocation = location
        if (!isPaused) {
            lastMovingLocation = location
        }
        
        if (isPaused) {
            _uiState.update { state ->
                state.copy(
                    currentLatitude = location.latitude,
                    currentLongitude = location.longitude
                )
            }
        } else {
            val elapsed = System.currentTimeMillis() - runStartTime - pausedDuration
            val routePoint = RoutePoint(
                latitude = location.latitude,
                longitude = location.longitude,
                altitude = location.altitude,
                timestamp = elapsed,
                distanceFromStart = totalDistanceMeters
            )
            
            _uiState.update { state ->
                val comparison = state.ghostTrack?.let { ghost ->
                    val ghostPoint = ghost.points.find { it.timestampMillis >= elapsed }
                        ?: ghost.points.lastOrNull()
                    
                    if (ghostPoint != null) {
                        val diff = totalDistanceMeters - ghostPoint.distanceFromStart
                        when {
                            abs(diff) < 5 -> com.scalarun.app.domain.model.GhostComparison.OnPace
                            diff > 0 -> com.scalarun.app.domain.model.GhostComparison.Ahead(diff)
                            else -> com.scalarun.app.domain.model.GhostComparison.Behind(abs(diff))
                        }
                    } else com.scalarun.app.domain.model.GhostComparison.NotAvailable
                } ?: com.scalarun.app.domain.model.GhostComparison.NotAvailable

                state.copy(
                    distanceKm = totalDistanceMeters / 1000.0,
                    currentLatitude = location.latitude,
                    currentLongitude = location.longitude,
                    routePoints = state.routePoints + routePoint,
                    ghostComparison = comparison
                )
            }
        }
        persistRunState()
        
        checkNearbyFriends()

        viewModelScope.launch {
            socialRepository.updateMyLocation(
                currentMeetingId ?: "__GLOBAL__", 
                com.scalarun.app.domain.model.LatLng(location.latitude, location.longitude),
                totalDistanceMeters
            )
        }
    }

    private fun shouldIgnoreAsGpsDrift(
        location: Location,
        previousLocation: Location?,
        isMock: Boolean
    ): Boolean {
        if (isMock) return false
        val previous = previousLocation ?: return false

        if (previous.accuracy > DRIFT_ANCHOR_MAX_ACCURACY_METERS) {
            return false
        }

        val distance = previous.distanceTo(location).toDouble()
        val uncertaintyRadius = max(previous.accuracy.toDouble(), location.accuracy.toDouble())
        if (distance <= uncertaintyRadius) {
            return true
        }

        val timeDeltaSeconds = (location.time - previous.time) / 1000.0
        if (timeDeltaSeconds <= 0.0) {
            return true
        }

        if (timeDeltaSeconds >= DRIFT_SPEED_CHECK_WINDOW_SECONDS) {
            return false
        }

        val derivedSpeed = distance / timeDeltaSeconds
        val reportedSpeed = if (location.hasSpeed() && location.speed >= 0f) {
            location.speed.toDouble()
        } else {
            derivedSpeed
        }

        if (reportedSpeed > MAX_REALISTIC_SPEED_MPS) {
            return true
        }

        return distance < MIN_DISTANCE_DELTA_METERS && reportedSpeed < MIN_MOVEMENT_SPEED_MPS
    }

    private fun checkNearbyFriends() {
        if (_uiState.value.isJointRun) {
            if (_uiState.value.canInviteNearby || _uiState.value.nearbyFriend != null) {
                _uiState.update { it.copy(nearbyFriend = null, canInviteNearby = false) }
            }
            return
        }

        val currentLat = _uiState.value.currentLatitude ?: return
        val currentLon = _uiState.value.currentLongitude ?: return
        
        val nearby = _participants.value.find { p ->
            val loc = p.currentLocation
            if (loc != null && !declinedProximityFriendIds.contains(p.userId)) {
                val results = FloatArray(1)
                Location.distanceBetween(currentLat, currentLon, loc.latitude, loc.longitude, results)
                results[0] <= 100f && p.userId != currentUserId
            } else false
        }
        
        _uiState.update { it.copy(nearbyFriend = nearby, canInviteNearby = nearby != null) }
    }
    
    fun dismissProximityInvite(friendId: String) {
        declinedProximityFriendIds.add(friendId)
        checkNearbyFriends()
    }
    
    fun inviteNearbyFriend() {
        val friend = _uiState.value.nearbyFriend ?: return
        val myName = _participants.value.find { it.userId == currentUserId }?.userName ?: "Runner"
        
        viewModelScope.launch {
            val inviteMessage = com.scalarun.app.data.remote.dto.InstantInviteMessage(
                type = "INVITE",
                initiatorId = currentUserId ?: "",
                initiatorName = myName,
                targetId = friend.userId
            )
            socialRepository.sendSocialMessage(currentMeetingId ?: "__GLOBAL__", gson.toJson(inviteMessage))
        }
    }

    fun acceptInvite() {
        val invite = _uiState.value.incomingInvite ?: return
        viewModelScope.launch {
            val acceptMessage = com.scalarun.app.data.remote.dto.InstantInviteMessage(
                type = "ACCEPT",
                initiatorId = currentUserId ?: "",
                targetId = invite.initiatorId
            )
            socialRepository.sendSocialMessage(currentMeetingId ?: "__GLOBAL__", gson.toJson(acceptMessage))
            _uiState.update { it.copy(showInviteDialog = false, isJoiningMeeting = true) }
        }
    }

    fun declineInvite() {
        val invite = _uiState.value.incomingInvite ?: return
        viewModelScope.launch {
            val declineMessage = com.scalarun.app.data.remote.dto.InstantInviteMessage(
                type = "DECLINE",
                initiatorId = currentUserId ?: "",
                targetId = invite.initiatorId
            )
            socialRepository.sendSocialMessage(currentMeetingId ?: "__GLOBAL__", gson.toJson(declineMessage))
            invite.initiatorId.let { declinedProximityFriendIds.add(it) }
            _uiState.update { it.copy(showInviteDialog = false, incomingInvite = null) }
        }
    }

    private fun handleSocialMessage(json: String) {
        try {
            val msg = gson.fromJson(json, com.scalarun.app.data.remote.dto.InstantInviteMessage::class.java)
            when (msg.type) {
                "INVITE" -> {
                    if (msg.targetId == currentUserId && myFriendIds.contains(msg.initiatorId)) {
                        _uiState.update { it.copy(showInviteDialog = true, incomingInvite = msg) }
                    }
                }
                "ACCEPT" -> {
                    if (msg.targetId == currentUserId && myFriendIds.contains(msg.initiatorId)) {
                        // We are the initiator, friend accepted. Now create meeting.
                        createJointMeeting(msg.initiatorId)
                    }
                }
                "DECLINE" -> {
                    if (msg.targetId == currentUserId) {
                        // Friend declined our outgoing invite. 
                        // Don't bother them again during this run.
                        declinedProximityFriendIds.add(msg.initiatorId)
                        checkNearbyFriends()
                    }
                }
                "MEETING_CREATED" -> {
                    // Meeting created by friend, let's join.
                    msg.meetingId?.let { id ->
                        joinJointMeeting(id)
                    }
                }
            }
        } catch (e: Exception) {
            e.printStackTrace()
        }
    }

    private fun createJointMeeting(friendId: String) {
        viewModelScope.launch {
            val meetingRequest = com.scalarun.app.domain.model.Meeting(
                id = "",
                creatorId = currentUserId ?: "",
                title = "__JOINT_RUN__",
                description = context.getString(R.string.meeting_proximity_description),
                startPoint = com.scalarun.app.domain.model.LatLng(_uiState.value.currentLatitude ?: 0.0, _uiState.value.currentLongitude ?: 0.0),
                scheduledTime = java.time.LocalDateTime.now(),
                maxParticipants = 2,
                participants = emptyList(),
                status = com.scalarun.app.domain.model.MeetingStatus.ACTIVE,
                distanceKm = 5.0
            )
            
            val result = socialRepository.createMeeting(meetingRequest)
            if (result.isSuccess) {
                val created = result.getOrNull()!!
                // Notify friend
                val createdMsg = com.scalarun.app.data.remote.dto.InstantInviteMessage(
                    type = "MEETING_CREATED",
                    initiatorId = currentUserId ?: "",
                    targetId = friendId, // REQUIRED: Only send to the friend that accepted
                    meetingId = created.id
                )
                socialRepository.sendSocialMessage(currentMeetingId ?: "__GLOBAL__", gson.toJson(createdMsg))
                
                // Join ourselves
                joinJointMeeting(created.id)
            }
        }
    }

    private fun joinJointMeeting(id: String) {
        viewModelScope.launch {
            // First disconnect from global
            socialRepository.disconnectFromMeeting(currentMeetingId ?: "__GLOBAL__")

            // Register as participant on the backend so this meeting shows in "Мои пробежки"
            socialRepository.joinMeeting(id)
            
            currentMeetingId = id
            _uiState.update { it.copy(
                isJoiningMeeting = false,
                incomingInvite = null,
                isJointRun = true
            ) }
            
            // Reconnect to specific meeting
            connectSocialSession()
        }
    }
    
    private suspend fun saveRun() {
        val user = authRepository.getCurrentUser() ?: return
        val state = _uiState.value
        
        val run = Run(
            id = currentRunId,
            userId = user.id,
            startTime = LocalDateTime.now().minusSeconds(state.durationMillis / 1000),
            endTime = LocalDateTime.now(),
            distanceMeters = totalDistanceMeters,
            durationMillis = state.durationMillis,
            avgPaceSecondsPerKm = if (totalDistanceMeters > 0) {
                ((state.durationMillis / 1000.0) / (totalDistanceMeters / 1000.0)).toInt()
            } else 0,
            maxPaceSecondsPerKm = 0, // TODO: track max pace
            caloriesBurned = calculateCalories(totalDistanceMeters),
            routePoints = state.routePoints,
            status = RunStatus.COMPLETED,
            syncStatus = SyncStatus.PENDING,
            meetingId = currentMeetingId
        )
        
        runRepository.saveRun(run)
        
        // Sync to backend so joint run results are available via API
        runRepository.syncRun(run)
        
        // Also save as a ghost track for future use
        val ghost = com.scalarun.app.domain.model.GhostTrack(
            userId = user.id,
            routeId = "route_1", // TODO: proper route identification
            totalDistanceMeters = totalDistanceMeters,
            totalTimeMillis = state.durationMillis,
            avgPaceSecondsPerKm = run.avgPaceSecondsPerKm,
            points = state.routePoints.map { 
                com.scalarun.app.domain.model.GhostPoint(it.latitude, it.longitude, it.timestamp, it.distanceFromStart) 
            }
        )
        ghostRepository.saveGhostTrack(ghost)

        try {
            // Check and update achievements locally
            val totalDistance = runRepository.getTotalDistance(user.id)
            val totalRuns = runRepository.getTotalRuns(user.id)
            // Retrieve actual run streak from some repo if we had one, else default 0
            val streakDays = 0 
            
            achievementRepository.checkAndUpdateAchievements(
                totalDistanceKm = totalDistance / 1000.0,
                runDistanceKm = totalDistanceMeters / 1000.0,
                totalRuns = totalRuns,
                streakDays = streakDays,
                socialRunsCount = if (currentMeetingId != null) 1 else 0
            )
        } catch (e: Exception) {
            e.printStackTrace()
        }
    }
    
    private fun calculateCalories(distanceMeters: Double): Int {
        // Simple estimation: ~60 calories per km for average person
        return (distanceMeters / 1000.0 * 60).toInt()
    }

    private fun restoreRunStateIfNeeded() {
        val wasRunning = savedStateHandle.get<Boolean>(STATE_KEY_RUNNING) == true
        if (!wasRunning) return

        runStartTime = savedStateHandle.get<Long>(STATE_KEY_RUN_START_TIME) ?: 0L
        pausedDuration = savedStateHandle.get<Long>(STATE_KEY_PAUSED_DURATION) ?: 0L
        pauseStartTime = savedStateHandle.get<Long>(STATE_KEY_PAUSE_START_TIME) ?: runStartTime
        currentRunId = savedStateHandle.get<String>(STATE_KEY_RUN_ID) ?: currentRunId
        totalDistanceMeters = savedStateHandle.get<Double>(STATE_KEY_TOTAL_DISTANCE_METERS) ?: 0.0

        val wasPaused = savedStateHandle.get<Boolean>(STATE_KEY_PAUSED) ?: true
        val restoredDuration = savedStateHandle.get<Long>(STATE_KEY_DURATION_MILLIS) ?: 0L
        val restoredSpeed = savedStateHandle.get<Double>(STATE_KEY_SPEED_KMH) ?: 0.0
        val restoredLat = savedStateHandle.get<Double>(STATE_KEY_CURRENT_LATITUDE)
        val restoredLon = savedStateHandle.get<Double>(STATE_KEY_CURRENT_LONGITUDE)
        val wasJointRun = savedStateHandle.get<Boolean>(STATE_KEY_IS_JOINT_RUN)
            ?: (currentMeetingId != null && currentMeetingId != "__GLOBAL__")

        _uiState.update {
            it.copy(
                isRunning = true,
                isPaused = wasPaused,
                distanceKm = totalDistanceMeters / 1000.0,
                durationMillis = restoredDuration,
                currentSpeedKmh = restoredSpeed,
                currentLatitude = restoredLat,
                currentLongitude = restoredLon,
                isJointRun = wasJointRun
            )
        }

        connectSocialSession()
        if (!wasPaused) {
            startTimer()
        }
    }

    private fun persistRunState() {
        val state = _uiState.value
        if (!state.isRunning || state.isCompleted) return

        savedStateHandle[STATE_KEY_RUNNING] = true
        savedStateHandle[STATE_KEY_PAUSED] = state.isPaused
        savedStateHandle[STATE_KEY_IS_JOINT_RUN] = state.isJointRun
        savedStateHandle[STATE_KEY_RUN_START_TIME] = runStartTime
        savedStateHandle[STATE_KEY_PAUSED_DURATION] = pausedDuration
        savedStateHandle[STATE_KEY_PAUSE_START_TIME] = pauseStartTime
        savedStateHandle[STATE_KEY_RUN_ID] = currentRunId
        savedStateHandle[STATE_KEY_TOTAL_DISTANCE_METERS] = totalDistanceMeters
        savedStateHandle[STATE_KEY_DURATION_MILLIS] = state.durationMillis
        savedStateHandle[STATE_KEY_SPEED_KMH] = state.currentSpeedKmh

        if (state.currentLatitude != null) {
            savedStateHandle[STATE_KEY_CURRENT_LATITUDE] = state.currentLatitude
        }
        if (state.currentLongitude != null) {
            savedStateHandle[STATE_KEY_CURRENT_LONGITUDE] = state.currentLongitude
        }
    }

    private fun clearPersistedRunState() {
        savedStateHandle[STATE_KEY_RUNNING] = false
        savedStateHandle["meetingId"] = null
        savedStateHandle.remove<Long>(STATE_KEY_RUN_START_TIME)
        savedStateHandle.remove<Long>(STATE_KEY_PAUSED_DURATION)
        savedStateHandle.remove<Long>(STATE_KEY_PAUSE_START_TIME)
        savedStateHandle.remove<String>(STATE_KEY_RUN_ID)
        savedStateHandle.remove<Double>(STATE_KEY_TOTAL_DISTANCE_METERS)
        savedStateHandle.remove<Long>(STATE_KEY_DURATION_MILLIS)
        savedStateHandle.remove<Double>(STATE_KEY_SPEED_KMH)
        savedStateHandle.remove<Double>(STATE_KEY_CURRENT_LATITUDE)
        savedStateHandle.remove<Double>(STATE_KEY_CURRENT_LONGITUDE)
        savedStateHandle.remove<Boolean>(STATE_KEY_IS_JOINT_RUN)
        savedStateHandle.remove<Boolean>(STATE_KEY_PAUSED)
    }

    override fun onCleared() {
        persistRunState()
        super.onCleared()
    }

    private companion object {
        const val MAX_ACCEPTED_ACCURACY_METERS = 15f
        const val PAUSED_MODE_MAX_ACCEPTED_ACCURACY_METERS = 40f
        const val INITIAL_FIX_MAX_ACCEPTED_ACCURACY_METERS = 80f
        const val MIN_DISTANCE_DELTA_METERS = 1.5
        const val MIN_MOVEMENT_SPEED_MPS = 0.9
        const val MAX_REALISTIC_SPEED_MPS = 12.0
        const val MAX_ALLOWED_JUMP_METERS = 60.0
        const val DRIFT_SPEED_CHECK_WINDOW_SECONDS = 25.0
        const val DRIFT_ANCHOR_MAX_ACCURACY_METERS = 60f
        const val MAX_LOCATION_AGE_MS = 30_000L
        const val STATE_KEY_RUNNING = "active_run_state_running"
        const val STATE_KEY_PAUSED = "active_run_state_paused"
        const val STATE_KEY_IS_JOINT_RUN = "active_run_state_joint"
        const val STATE_KEY_RUN_START_TIME = "active_run_state_start_time"
        const val STATE_KEY_PAUSED_DURATION = "active_run_state_paused_duration"
        const val STATE_KEY_PAUSE_START_TIME = "active_run_state_pause_start_time"
        const val STATE_KEY_RUN_ID = "active_run_state_run_id"
        const val STATE_KEY_TOTAL_DISTANCE_METERS = "active_run_state_total_distance"
        const val STATE_KEY_DURATION_MILLIS = "active_run_state_duration"
        const val STATE_KEY_SPEED_KMH = "active_run_state_speed"
        const val STATE_KEY_CURRENT_LATITUDE = "active_run_state_latitude"
        const val STATE_KEY_CURRENT_LONGITUDE = "active_run_state_longitude"
    }
}
