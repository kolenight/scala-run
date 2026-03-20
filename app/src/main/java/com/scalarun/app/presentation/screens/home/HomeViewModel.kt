package com.scalarun.app.presentation.screens.home

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.scalarun.app.domain.model.Run
import com.scalarun.app.domain.repository.AchievementRepository
import com.scalarun.app.domain.repository.AuthRepository
import com.scalarun.app.domain.repository.RunRepository
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import com.scalarun.app.util.UiText
import com.scalarun.app.R
import javax.inject.Inject

data class HomeUiState(
    val userName: String = "",
    val avatarUrl: String? = null,
    val motivationText: UiText = UiText.StringResource(R.string.motivation_run_today),
    val weeklyDistanceKm: Double = 0.0,
    val monthlyDistanceKm: Double = 0.0,
    val totalRuns: Int = 0,
    val recentRuns: List<Run> = emptyList(),
    val pendingRequestsCount: Int = 0,
    val pendingMeetingsCount: Int = 0,
    val isLoading: Boolean = false,
    val isRefreshing: Boolean = false
)

@HiltViewModel
class HomeViewModel @Inject constructor(
    private val authRepository: AuthRepository,
    private val runRepository: RunRepository,
    private val achievementRepository: AchievementRepository,
    private val ghostRepository: com.scalarun.app.domain.repository.GhostRepository,
    private val friendsRepository: com.scalarun.app.domain.repository.FriendsRepository,
    private val socialRepository: com.scalarun.app.domain.repository.SocialRepository
) : ViewModel() {
    
    private val _uiState = MutableStateFlow(HomeUiState())
    val uiState: StateFlow<HomeUiState> = _uiState.asStateFlow()
    
    init {
        observeUserData()
        loadUserData()
        
        // Restore run history from server on app launch
        viewModelScope.launch {
            // Ensure achievement rows exist in local DB
            achievementRepository.initializeAchievements()
            
            runRepository.syncFromNetwork()
            ghostRepository.syncFromServer()
            
            // Recalculate achievements from synced data
            val user = authRepository.getCurrentUser()
            if (user != null) {
                val runs = runRepository.getRunsByUser(user.id).first()
                if (runs.isNotEmpty()) {
                    achievementRepository.recalculateAchievements(user.id, runs)
                }
            }
            
            loadStatistics()
            observePendingRequestsCount()
            observePendingMeetingsCount()
            observeRecentRuns()
        }
    }
    
    private fun observePendingRequestsCount() {
        viewModelScope.launch {
            friendsRepository.pendingRequestsCount.collect { count ->
                _uiState.update { it.copy(pendingRequestsCount = count) }
            }
        }
    }
    
    private fun observePendingMeetingsCount() {
        viewModelScope.launch {
            socialRepository.pendingMeetingsCount.collect { count ->
                _uiState.update { it.copy(pendingMeetingsCount = count) }
            }
        }
    }

    private fun observeUserData() {
        viewModelScope.launch {
            authRepository.observeCurrentUser().collect { user ->
                if (user != null) {
                    _uiState.update { state ->
                        state.copy(
                            userName = user.displayName,
                            avatarUrl = user.avatarUrl,
                            motivationText = getMotivationText(user.totalDistanceKm)
                        )
                    }
                } else {
                    _uiState.update { state ->
                        state.copy(
                            userName = "",
                            avatarUrl = null
                        )
                    }
                }
            }
        }
    }
    
    private fun loadUserData() {
        viewModelScope.launch {
            val user = authRepository.getCurrentUser()
            user?.let {
                _uiState.update { state ->
                    state.copy(
                        userName = it.displayName,
                        avatarUrl = it.avatarUrl,
                        motivationText = getMotivationText(it.totalDistanceKm)
                    )
                }
            }
        }
    }
    
    private fun loadStatistics() {
        viewModelScope.launch {
            val user = authRepository.getCurrentUser() ?: return@launch
            
            val weeklyDistance = runRepository.getWeeklyDistance(user.id)
            val monthlyDistance = runRepository.getMonthlyDistance(user.id)
            val totalRuns = runRepository.getTotalRuns(user.id)
            
            _uiState.update { state ->
                state.copy(
                    weeklyDistanceKm = weeklyDistance / 1000.0,
                    monthlyDistanceKm = monthlyDistance / 1000.0,
                    totalRuns = totalRuns
                )
            }
        }
    }
    
    
    private fun observeRecentRuns() {
        viewModelScope.launch {
            val user = authRepository.getCurrentUser() ?: return@launch
            
            runRepository.getRecentRuns(user.id, 5).collect { runs ->
                _uiState.update { it.copy(recentRuns = runs) }
            }
        }
    }
    
    private fun getMotivationText(totalDistanceKm: Double): UiText {
        return when {
            totalDistanceKm == 0.0 -> UiText.StringResource(R.string.motivation_start_today)
            totalDistanceKm < 10 -> UiText.StringResource(R.string.motivation_keep_going)
            totalDistanceKm < 50 -> UiText.StringResource(R.string.motivation_reached_dist, totalDistanceKm.toInt())
            totalDistanceKm < 100 -> UiText.StringResource(R.string.motivation_almost_100)
            else -> UiText.StringResource(R.string.motivation_impressive_dist, totalDistanceKm.toInt())
        }
    }
    
    fun refresh() {
        viewModelScope.launch {
            _uiState.update { it.copy(isRefreshing = true) }
            runRepository.syncFromNetwork()
            loadUserData()
            loadStatistics()
            friendsRepository.getPendingRequests()
            _uiState.update { it.copy(isRefreshing = false) }
        }
    }
}
