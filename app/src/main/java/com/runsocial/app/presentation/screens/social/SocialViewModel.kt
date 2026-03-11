package com.runsocial.app.presentation.screens.social

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.runsocial.app.data.remote.dto.MeetingInvitationDto
import com.runsocial.app.domain.model.Meeting
import com.runsocial.app.domain.repository.AuthRepository
import com.runsocial.app.domain.repository.SocialRepository
import com.runsocial.app.util.ErrorMapper
import com.runsocial.app.util.UiText
import com.runsocial.app.R
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import javax.inject.Inject

data class SocialUiState(
    val invites: List<MeetingInvitationDto> = emptyList(),
    val participatingMeetings: List<Meeting> = emptyList(),
    val currentUserId: String = "",
    val isLoading: Boolean = false,
    val error: UiText? = null
)

@HiltViewModel
class SocialViewModel @Inject constructor(
    private val socialRepository: SocialRepository,
    private val authRepository: AuthRepository
) : ViewModel() {

    private val _uiState = MutableStateFlow(SocialUiState())
    val uiState = _uiState.asStateFlow()

    init {
        viewModelScope.launch {
            val user = authRepository.getCurrentUser()
            _uiState.update { it.copy(currentUserId = user?.id ?: "") }
        }
        loadInvites()
        loadParticipatingMeetings()
    }

    fun loadInvites() {
        viewModelScope.launch {
            _uiState.update { it.copy(isLoading = true, error = null) }
            val result = socialRepository.getMyInvites()
            if (result.isSuccess) {
                _uiState.update { it.copy(invites = result.getOrDefault(emptyList()), isLoading = false) }
            } else {
                val errorMsg = result.exceptionOrNull()?.message
                _uiState.update {
                    it.copy(
                        isLoading = false,
                        error = if (errorMsg != null) {
                            ErrorMapper.mapBackendError(errorMsg)
                        } else {
                            UiText.StringResource(R.string.error_unknown)
                        }
                    )
                }
            }
        }
    }

    fun loadParticipatingMeetings() {
        viewModelScope.launch {
            _uiState.update { it.copy(isLoading = true, error = null) }
            val result = socialRepository.getParticipatingMeetings()
            if (result.isSuccess) {
                _uiState.update { it.copy(participatingMeetings = result.getOrDefault(emptyList()), isLoading = false) }
            } else {
                _uiState.update { it.copy(isLoading = false) }
            }
        }
    }

    fun markMeetingsAsSeen() {
        viewModelScope.launch {
            socialRepository.markMeetingsAsSeen()
        }
    }
    
    fun respondToInvite(inviteId: String, accept: Boolean) {
        viewModelScope.launch {
            _uiState.update { it.copy(isLoading = true) }
            val result = socialRepository.respondToInvite(inviteId, accept)
            if (result.isSuccess) {
                loadInvites()
                if (accept) loadParticipatingMeetings()
            } else {
                val errorMsg = result.exceptionOrNull()?.message
                val error = if (errorMsg != null) {
                    ErrorMapper.mapBackendError(errorMsg)
                } else {
                    UiText.StringResource(R.string.error_respond_invite_failed)
                }
                _uiState.update { it.copy(isLoading = false, error = error) }
            }
        }
    }
}
