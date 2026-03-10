package com.runsocial.app.presentation

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.runsocial.app.domain.repository.AppTheme
import com.runsocial.app.domain.repository.AuthRepository
import com.runsocial.app.domain.repository.PreferencesRepository
import com.runsocial.app.presentation.navigation.Screen
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.*
import kotlinx.coroutines.launch
import javax.inject.Inject

@HiltViewModel
class MainViewModel @Inject constructor(
    private val authRepository: AuthRepository,
    private val preferencesRepository: PreferencesRepository
) : ViewModel() {

    val theme = preferencesRepository.getTheme()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), AppTheme.SYSTEM)

    val language = preferencesRepository.getLanguage()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), "ru")

    private val _startDestination = MutableStateFlow<String?>(null)
    val startDestination: StateFlow<String?> = _startDestination.asStateFlow()

    init {
        viewModelScope.launch {
            val isLoggedIn = authRepository.isLoggedIn()
            _startDestination.value = if (isLoggedIn) {
                Screen.Home.route
            } else {
                Screen.Login.route
            }
        }
    }
}
