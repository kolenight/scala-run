package com.scalarun.app.presentation.screens.profile

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.scalarun.app.domain.repository.AppTheme
import com.scalarun.app.domain.repository.AuthRepository
import com.scalarun.app.domain.repository.PreferencesRepository
import com.scalarun.app.util.ErrorMapper
import com.scalarun.app.util.UiText
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import javax.inject.Inject

data class SettingsUiState(
    val theme: AppTheme = AppTheme.SYSTEM,
    val language: String = "ru",
    val isChangingPassword: Boolean = false,
    val passwordError: UiText? = null,
    val passwordSuccess: Boolean = false
)

@HiltViewModel
class SettingsViewModel @Inject constructor(
    private val preferencesRepository: PreferencesRepository,
    private val authRepository: AuthRepository
) : ViewModel() {

    val theme = preferencesRepository.getTheme()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), AppTheme.SYSTEM)

    val language = preferencesRepository.getLanguage()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), "ru")

    private val _uiState = MutableStateFlow(SettingsUiState())
    val uiState = _uiState.asStateFlow()

    fun setTheme(theme: AppTheme) {
        viewModelScope.launch {
            preferencesRepository.setTheme(theme)
        }
    }

    fun setLanguage(language: String) {
        viewModelScope.launch {
            preferencesRepository.setLanguage(language)
        }
    }

    fun changePassword(old: String, new: String) {
        if (old == new) {
            _uiState.value = _uiState.value.copy(
                passwordError = UiText.StringResource(com.scalarun.app.R.string.error_password_same)
            )
            return
        }
        viewModelScope.launch {
            _uiState.value = _uiState.value.copy(isChangingPassword = true, passwordError = null, passwordSuccess = false)
            val result = authRepository.changePassword(old, new)
            if (result.isSuccess) {
                _uiState.value = _uiState.value.copy(isChangingPassword = false, passwordSuccess = true)
            } else {
                _uiState.value = _uiState.value.copy(
                    isChangingPassword = false, 
                    passwordError = ErrorMapper.mapBackendError(result.exceptionOrNull()?.message)
                )
            }
        }
    }
    
    fun clearPasswordStatus() {
        _uiState.value = _uiState.value.copy(passwordError = null, passwordSuccess = false)
    }
}
