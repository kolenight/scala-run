package com.runsocial.app.presentation.screens.social

import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.runsocial.app.data.remote.dto.FriendProfileDto
import com.runsocial.app.domain.repository.FriendsRepository
import com.runsocial.app.util.ErrorMapper
import com.runsocial.app.util.UiText
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import javax.inject.Inject

data class FriendProfileUiState(
    val isLoading: Boolean = false,
    val profile: FriendProfileDto? = null,
    val error: UiText? = null
)

@HiltViewModel
class FriendProfileViewModel @Inject constructor(
    private val friendsRepository: FriendsRepository,
    savedStateHandle: SavedStateHandle
) : ViewModel() {

    private val userId: String = checkNotNull(savedStateHandle["userId"])

    private val _uiState = MutableStateFlow(FriendProfileUiState())
    val uiState: StateFlow<FriendProfileUiState> = _uiState.asStateFlow()

    init {
        loadProfile()
    }

    private fun loadProfile() {
        viewModelScope.launch {
            _uiState.update { it.copy(isLoading = true, error = null) }
            val result = friendsRepository.getFriendProfile(userId)

            result.onSuccess { profileDto ->
                _uiState.update { it.copy(isLoading = false, profile = profileDto) }
            }.onFailure { exception ->
                _uiState.update {
                    it.copy(
                        isLoading = false,
                        error = ErrorMapper.mapToUiText(exception)
                    )
                }
            }
        }
    }
}
