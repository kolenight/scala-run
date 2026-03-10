package com.runsocial.app.presentation.screens.social

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.runsocial.app.domain.model.LatLng
import com.runsocial.app.domain.model.Meeting
import com.runsocial.app.domain.repository.SocialRepository
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import com.runsocial.app.domain.repository.FriendsRepository
import com.runsocial.app.data.remote.dto.FriendDto
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import com.runsocial.app.R
import com.runsocial.app.util.ErrorMapper
import com.runsocial.app.util.UiText
import java.time.LocalDateTime
import java.util.*
import javax.inject.Inject

data class CreateMeetingUiState(
    val title: String = "",
    val description: String = "",
    val scheduledDate: LocalDateTime = LocalDateTime.now().plusDays(1),
    val maxParticipants: String = "10",
    val distanceKm: String = "5.0",
    val isLoading: Boolean = false,
    val isSuccess: Boolean = false,
    val error: UiText? = null,
    val friends: List<FriendDto> = emptyList(),
    val selectedFriendIds: Set<String> = emptySet(),
    val showFriendSelector: Boolean = false
)

@HiltViewModel
class CreateMeetingViewModel @Inject constructor(
    private val socialRepository: SocialRepository,
    private val friendsRepository: FriendsRepository
) : ViewModel() {

    private val _uiState = MutableStateFlow(CreateMeetingUiState())
    val uiState = _uiState.asStateFlow()

    init {
        loadFriends()
    }
    
    private fun loadFriends() {
        viewModelScope.launch {
            friendsRepository.getFriends().onSuccess { friends ->
                _uiState.update { it.copy(friends = friends) }
            }
        }
    }

    fun onTitleChange(title: String) = _uiState.update { it.copy(title = title) }
    fun onDescriptionChange(desc: String) = _uiState.update { it.copy(description = desc) }
    fun onMaxParticipantsChange(max: String) = _uiState.update { it.copy(maxParticipants = max) }
    fun onDistanceChange(dist: String) = _uiState.update { it.copy(distanceKm = dist) }
    fun onDateChange(date: LocalDateTime) = _uiState.update { it.copy(scheduledDate = date) }
    
    fun toggleFriendSelection(friendId: String) {
        _uiState.update { 
            val newSelection = if (it.selectedFriendIds.contains(friendId)) {
                it.selectedFriendIds - friendId
            } else {
                it.selectedFriendIds + friendId
            }
            it.copy(selectedFriendIds = newSelection)
        }
    }
    
    fun showFriendSelector(show: Boolean) {
        _uiState.update { it.copy(showFriendSelector = show) }
    }

    fun createMeeting() {
        val state = _uiState.value
        if (state.title.isBlank()) {
            _uiState.update { it.copy(error = UiText.StringResource(R.string.error_title_empty)) }
            return
        }

        viewModelScope.launch {
            _uiState.update { it.copy(isLoading = true, error = null) }
            
            val meeting = Meeting(
                id = UUID.randomUUID().toString(),
                creatorId = "", // Set by repository/backend
                title = state.title,
                description = state.description,
                startPoint = LatLng.MOSCOW_CENTER, // Default for now
                scheduledTime = state.scheduledDate,
                maxParticipants = state.maxParticipants.toIntOrNull() ?: 10,
                distanceKm = state.distanceKm.toDoubleOrNull() ?: 5.0
            )

            val result = socialRepository.createMeeting(meeting)
            
            if (result.isSuccess) {
                // Send invites
                val createdMeeting = result.getOrNull()
                if (createdMeeting != null && state.selectedFriendIds.isNotEmpty()) {
                     state.selectedFriendIds.forEach { friendId ->
                         socialRepository.sendInvite(createdMeeting.id, friendId)
                     }
                }
                _uiState.update { it.copy(isLoading = false, isSuccess = true) }
            } else {
                val errorMsg = result.exceptionOrNull()?.message
                val error = if (errorMsg != null) {
                    ErrorMapper.mapBackendError(errorMsg)
                } else {
                    UiText.StringResource(R.string.error_create_meeting_failed)
                }
                _uiState.update { it.copy(isLoading = false, error = error) }
            }
        }
    }
}
