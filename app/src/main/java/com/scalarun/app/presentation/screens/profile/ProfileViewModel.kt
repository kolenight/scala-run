package com.scalarun.app.presentation.screens.profile

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.scalarun.app.domain.repository.AuthRepository
import com.scalarun.app.domain.repository.RunRepository
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.collect
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import javax.inject.Inject

data class ProfileUiState(
    val userName: String = "",
    val avatarUrl: String? = null,
    val userLevel: com.scalarun.app.util.UiText = com.scalarun.app.util.UiText.StringResource(com.scalarun.app.R.string.user_level_beginner),
    val totalDistanceKm: Double = 0.0,
    val totalTimeHours: Long = 0,
    val totalRuns: Int = 0,
    val isLoading: Boolean = false
)

@HiltViewModel
class ProfileViewModel @Inject constructor(
    private val authRepository: AuthRepository,
    private val runRepository: RunRepository
) : ViewModel() {

    private val _uiState = MutableStateFlow(ProfileUiState())
    val uiState: StateFlow<ProfileUiState> = _uiState.asStateFlow()

    init {
        observeUser()
        loadProfile()
    }

    private fun observeUser() {
        viewModelScope.launch {
            authRepository.observeCurrentUser().collect { user ->
                if (user != null) {
                    _uiState.update {
                        it.copy(
                            userName = user.displayName,
                            avatarUrl = user.avatarUrl,
                            userLevel = com.scalarun.app.util.UiText.StringResource(user.level.labelRes)
                        )
                    }
                }
            }
        }
    }

    private fun loadProfile() {
        viewModelScope.launch {
            _uiState.update { it.copy(isLoading = true) }
            val user = authRepository.getCurrentUser()
            if (user != null) {
                val distance = runRepository.getTotalDistance(user.id)
                val duration = runRepository.getTotalDuration(user.id)
                val runs = runRepository.getTotalRuns(user.id)

                _uiState.update {
                    it.copy(
                        userName = user.displayName,
                        avatarUrl = user.avatarUrl,
                        userLevel = com.scalarun.app.util.UiText.StringResource(user.level.labelRes),
                        totalDistanceKm = distance / 1000.0,
                        totalTimeHours = duration / 3600000,
                        totalRuns = runs,
                        isLoading = false
                    )
                }
            } else {
                _uiState.update { it.copy(isLoading = false) }
            }
        }
    }

    fun logout() {
        viewModelScope.launch {
            authRepository.logout()
        }
    }
}
