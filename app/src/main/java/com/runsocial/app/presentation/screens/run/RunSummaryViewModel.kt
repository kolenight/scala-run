package com.runsocial.app.presentation.screens.run

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.runsocial.app.domain.model.Run
import com.runsocial.app.domain.repository.RunRepository
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import javax.inject.Inject

data class RunSummaryUiState(
    val run: Run? = null,
    val isLoading: Boolean = true
) {
    val distanceKm: Double get() = (run?.distanceMeters ?: 0.0) / 1000.0
    
    val formattedDuration: String get() {
        val totalSeconds = (run?.durationMillis ?: 0L) / 1000
        val hours = totalSeconds / 3600
        val minutes = (totalSeconds % 3600) / 60
        val seconds = totalSeconds % 60
        return if (hours > 0) {
            "%d:%02d:%02d".format(hours, minutes, seconds)
        } else {
            "%02d:%02d".format(minutes, seconds)
        }
    }
    
    val formattedSpeedKmh: String get() {
        val distanceKm = (run?.distanceMeters ?: 0.0) / 1000.0
        val durationHours = (run?.durationMillis ?: 0L) / 3600000.0
        return if (durationHours > 0) "%.1f".format(java.util.Locale.US, distanceKm / durationHours) else "0.0"
    }
}

@HiltViewModel
class RunSummaryViewModel @Inject constructor(
    private val runRepository: RunRepository
) : ViewModel() {
    
    private val _uiState = MutableStateFlow(RunSummaryUiState())
    val uiState = _uiState.asStateFlow()
    
    fun loadRun(runId: String) {
        viewModelScope.launch {
            _uiState.value = _uiState.value.copy(isLoading = true)
            val run = runRepository.getRunById(runId)
            _uiState.value = _uiState.value.copy(
                run = run,
                isLoading = false
            )
        }
    }
}
