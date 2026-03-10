package com.runsocial.app.presentation.screens.social

import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.runsocial.app.domain.model.Meeting
import com.runsocial.app.domain.repository.AuthRepository
import com.runsocial.app.domain.repository.SocialRepository
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import com.runsocial.app.R
import com.runsocial.app.util.ErrorMapper
import com.runsocial.app.util.UiText
import javax.inject.Inject

data class MeetingDetailUiState(
    val meeting: Meeting? = null,
    val currentUserId: String = "",
    val isLoading: Boolean = false,
    val isJoining: Boolean = false,
    val isJoined: Boolean = false,
    val results: List<com.runsocial.app.domain.model.Run> = emptyList(),
    val error: UiText? = null
)

@HiltViewModel
class MeetingDetailViewModel @Inject constructor(
    private val socialRepository: SocialRepository,
    private val authRepository: AuthRepository,
    savedStateHandle: SavedStateHandle
) : ViewModel() {

    private val meetingId: String = checkNotNull(savedStateHandle["meetingId"])
    
    private val _uiState = MutableStateFlow(MeetingDetailUiState())
    val uiState = _uiState.asStateFlow()

    init {
        loadMeeting()
    }

    fun loadMeeting() {
        viewModelScope.launch {
            _uiState.update { it.copy(isLoading = true, error = null) }
            val meeting = socialRepository.getMeetingById(meetingId)
            val user = authRepository.getCurrentUser()
            
            if (meeting != null) {
                val isJoined = user != null && meeting.participants.any { it.userId == user.id }
                val resultsResponse = socialRepository.getMeetingResults(meetingId)
                
                _uiState.update { it.copy(
                    meeting = meeting,
                    currentUserId = user?.id ?: "",
                    isJoined = isJoined,
                    results = resultsResponse.getOrDefault(emptyList()),
                    isLoading = false
                ) }
            } else {
                _uiState.update { it.copy(isLoading = false, error = UiText.StringResource(R.string.error_meeting_not_found)) }
            }
        }
    }

    fun joinMeeting() {
        viewModelScope.launch {
            _uiState.update { it.copy(isJoining = true, error = null) }
            val result = socialRepository.joinMeeting(meetingId)
            if (result.isSuccess) {
                _uiState.update { it.copy(isJoining = false, isJoined = true) }
                loadMeeting() // Refresh data
            } else {
                val errorMsg = result.exceptionOrNull()?.message
                val error = if (errorMsg != null) {
                    ErrorMapper.mapBackendError(errorMsg)
                } else {
                    UiText.StringResource(R.string.error_join_meeting_failed)
                }
                _uiState.update { it.copy(isJoining = false, error = error) }
            }
        }
    }

    fun leaveMeeting() {
        viewModelScope.launch {
            _uiState.update { it.copy(isJoining = true, error = null) }
            val result = socialRepository.leaveMeeting(meetingId)
            if (result.isSuccess) {
                _uiState.update { it.copy(isJoining = false, isJoined = false) }
                loadMeeting() // Refresh data
            } else {
                val errorMsg = result.exceptionOrNull()?.message
                val error = if (errorMsg != null) {
                    ErrorMapper.mapBackendError(errorMsg)
                } else {
                    UiText.StringResource(R.string.error_leave_meeting_failed)
                }
                _uiState.update { it.copy(isJoining = false, error = error) }
            }
        }
    }
}
