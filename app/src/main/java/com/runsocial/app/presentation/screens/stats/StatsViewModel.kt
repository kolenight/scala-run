package com.runsocial.app.presentation.screens.stats

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.runsocial.app.domain.repository.AuthRepository
import com.runsocial.app.domain.repository.RunRepository
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import javax.inject.Inject

data class StatsUiState(
    val totalDistanceKm: Double = 0.0,
    val totalDurationMillis: Long = 0,
    val totalRuns: Int = 0,
    val weeklyDistanceKm: Double = 0.0,
    val monthlyDistanceKm: Double = 0.0,
    val isLoading: Boolean = false,
    val error: String? = null
)

@HiltViewModel
class StatsViewModel @Inject constructor(
    private val runRepository: RunRepository,
    private val authRepository: AuthRepository
) : ViewModel() {

    private val _uiState = MutableStateFlow(StatsUiState())
    val uiState = _uiState.asStateFlow()

    init {
        loadStats()
    }

    fun loadStats() {
        viewModelScope.launch {
            _uiState.update { it.copy(isLoading = true) }
            try {
                val user = authRepository.getCurrentUser() ?: return@launch
                val userId = user.id
                
                val totalDistance = runRepository.getTotalDistance(userId)
                val totalDuration = runRepository.getTotalDuration(userId)
                val totalRuns = runRepository.getTotalRuns(userId)
                val weeklyDistance = runRepository.getWeeklyDistance(userId)
                val monthlyDistance = runRepository.getMonthlyDistance(userId)

                _uiState.update { it.copy(
                    totalDistanceKm = totalDistance / 1000.0,
                    totalDurationMillis = totalDuration,
                    totalRuns = totalRuns,
                    weeklyDistanceKm = weeklyDistance / 1000.0,
                    monthlyDistanceKm = monthlyDistance / 1000.0,
                    isLoading = false
                ) }
            } catch (e: Exception) {
                _uiState.update { it.copy(error = e.message, isLoading = false) }
            }
        }
    }
}
