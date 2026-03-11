package com.runsocial.app.presentation.screens.profile

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.runsocial.app.domain.repository.AuthRepository
import com.runsocial.app.domain.repository.RunRepository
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
    val userLevel: String = "",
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
                            userLevel = user.level.name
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
                        userLevel = user.level.name,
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
