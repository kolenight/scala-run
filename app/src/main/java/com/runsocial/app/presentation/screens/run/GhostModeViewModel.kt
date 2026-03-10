package com.runsocial.app.presentation.screens.run

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.runsocial.app.domain.model.GhostTrack
import com.runsocial.app.domain.repository.AuthRepository
import com.runsocial.app.domain.repository.GhostRepository
import com.runsocial.app.domain.repository.RunRepository
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.*
import kotlinx.coroutines.launch
import javax.inject.Inject

data class GhostModeUiState(
    val ghosts: List<GhostTrack> = emptyList(),
    val isLoading: Boolean = false,
    val error: String? = null
)

@HiltViewModel
class GhostModeViewModel @Inject constructor(
    private val ghostRepository: GhostRepository,
    private val runRepository: RunRepository,
    private val authRepository: AuthRepository
) : ViewModel() {

    private val _uiState = MutableStateFlow(GhostModeUiState())
    val uiState = _uiState.asStateFlow()

    init {
        loadGhosts()
    }

    private fun loadGhosts() {
        viewModelScope.launch {
            val user = authRepository.getCurrentUser() ?: return@launch
            _uiState.update { it.copy(isLoading = true) }
            
            ghostRepository.getGhostTracks(user.id)
                .onEach { ghosts ->
                    _uiState.update { it.copy(ghosts = ghosts, isLoading = false) }
                }
                .catch { e ->
                    _uiState.update { it.copy(error = e.message, isLoading = false) }
                }
                .launchIn(viewModelScope)
        }
    }

    fun deleteGhost(id: String) {
        viewModelScope.launch {
            ghostRepository.deleteGhostTrack(id)
        }
    }
}
