package com.runsocial.app.presentation.screens.auth

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.runsocial.app.R
import com.runsocial.app.domain.repository.AuthRepository
import com.runsocial.app.util.ErrorMapper
import com.runsocial.app.util.UiText
import com.runsocial.app.util.ValidationUtils
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import javax.inject.Inject

enum class PasswordResetStep {
    EMAIL, CODE, PASSWORD
}

data class AuthUiState(
    val isLoading: Boolean = false,
    val isLoggedIn: Boolean = false,
    val error: UiText? = null,
    val emailError: UiText? = null,
    val passwordError: UiText? = null,
    val codeError: UiText? = null,
    val isForgotPasswordMode: Boolean = false,
    val forgotPasswordSuccess: Boolean = false,
    val passwordResetStep: PasswordResetStep = PasswordResetStep.EMAIL,
    val resetEmail: String = ""
)

@HiltViewModel
class AuthViewModel @Inject constructor(
    private val authRepository: AuthRepository
) : ViewModel() {
    
    private val _uiState = MutableStateFlow(AuthUiState())
    val uiState: StateFlow<AuthUiState> = _uiState.asStateFlow()
    
    init {
        checkLoginStatus()
    }
    
    private fun checkLoginStatus() {
        viewModelScope.launch {
            val isLoggedIn = authRepository.isLoggedIn()
            _uiState.update { it.copy(isLoggedIn = isLoggedIn) }
        }
    }
    
    fun login(email: String, password: String) {
        // Clear previous errors
        _uiState.update { it.copy(emailError = null, passwordError = null, error = null) }
        
        // Validate email
        if (!ValidationUtils.isValidEmail(email)) {
            _uiState.update { it.copy(emailError = UiText.StringResource(R.string.error_enter_valid_email)) }
            return
        }
        
        // Validate password
        if (password.isBlank()) {
            _uiState.update { it.copy(passwordError = UiText.StringResource(R.string.error_enter_password)) }
            return
        }
        
        viewModelScope.launch {
            _uiState.update { it.copy(isLoading = true, error = null) }
            
            authRepository.login(email, password)
                .onSuccess {
                    _uiState.update { it.copy(isLoading = false, isLoggedIn = true) }
                }
                .onFailure { exception ->
                    _uiState.update { 
                        it.copy(
                            isLoading = false, 
                            error = ErrorMapper.mapBackendError(exception.message)
                        ) 
                    }
                }
        }
    }
    
    fun register(email: String, password: String, displayName: String) {
        // Clear previous errors
        _uiState.update { it.copy(emailError = null, passwordError = null, error = null) }
        
        // Validate display name
        if (!ValidationUtils.isValidDisplayName(displayName)) {
            _uiState.update { it.copy(error = UiText.StringResource(R.string.error_name_length)) }
            return
        }
        
        // Validate email
        if (!ValidationUtils.isValidEmail(email)) {
            _uiState.update { it.copy(emailError = UiText.StringResource(R.string.error_enter_valid_email)) }
            return
        }
        
        // Validate password
        val (isValidPassword, passwordErrorRes) = ValidationUtils.validatePassword(password)
        if (!isValidPassword) {
            _uiState.update { 
                it.copy(passwordError = if (passwordErrorRes != null) UiText.StringResource(passwordErrorRes) else null) 
            }
            return
        }
        
        viewModelScope.launch {
            _uiState.update { it.copy(isLoading = true, error = null) }
            
            authRepository.register(email, password, displayName)
                .onSuccess {
                    _uiState.update { it.copy(isLoading = false, isLoggedIn = true) }
                }
                .onFailure { exception ->
                    _uiState.update { 
                        it.copy(
                            isLoading = false, 
                            error = ErrorMapper.mapBackendError(exception.message)
                        ) 
                    }
                }
        }
    }
    
    fun logout() {
        viewModelScope.launch {
            authRepository.logout()
            _uiState.update { AuthUiState() }
        }
    }
    
    fun clearError() {
        _uiState.update { it.copy(error = null, emailError = null, passwordError = null) }
    }
    
    fun forgotPassword(email: String) {
        // Clear previous errors
        _uiState.update { it.copy(emailError = null, error = null, forgotPasswordSuccess = false) }
        
        // Validate email
        if (!ValidationUtils.isValidEmail(email)) {
            _uiState.update { it.copy(emailError = UiText.StringResource(R.string.error_enter_valid_email)) }
            return
        }
        
        viewModelScope.launch {
            _uiState.update { it.copy(isLoading = true) }
            
            authRepository.forgotPassword(email)
                .onSuccess {
                    _uiState.update { 
                        it.copy(
                            isLoading = false,
                            passwordResetStep = PasswordResetStep.CODE,
                            resetEmail = email
                        ) 
                    }
                }
                .onFailure { exception ->
                    _uiState.update { 
                        it.copy(
                            isLoading = false, 
                            error = ErrorMapper.mapBackendError(exception.message)
                        ) 
                    }
                }
        }
    }
    
    fun verifyResetCode(code: String) {
        val email = _uiState.value.resetEmail
        _uiState.update { it.copy(codeError = null, error = null) }
        
        if (code.length != 6) {
            _uiState.update { it.copy(codeError = UiText.StringResource(R.string.error_invalid_code)) }
            return
        }
        
        viewModelScope.launch {
            _uiState.update { it.copy(isLoading = true) }
            authRepository.verifyResetCode(email, code)
                .onSuccess {
                    _uiState.update { it.copy(isLoading = false, passwordResetStep = PasswordResetStep.PASSWORD) }
                }
                .onFailure { exception ->
                    _uiState.update { 
                        it.copy(
                            isLoading = false,
                            error = ErrorMapper.mapBackendError(exception.message)
                        )
                    }
                }
        }
    }
    
    fun resetPasswordWithCode(code: String, new: String) {
        val email = _uiState.value.resetEmail
        _uiState.update { it.copy(passwordError = null, error = null) }
        
        val (isValid, msgRes) = ValidationUtils.validatePassword(new)
        if (!isValid) {
            _uiState.update { it.copy(passwordError = if (msgRes != null) UiText.StringResource(msgRes) else null) }
            return
        }
        
        viewModelScope.launch {
            _uiState.update { it.copy(isLoading = true) }
            authRepository.resetPasswordWithCode(email, code, new)
                .onSuccess {
                    _uiState.update { 
                        it.copy(
                            isLoading = false,
                            forgotPasswordSuccess = true,
                            passwordResetStep = PasswordResetStep.EMAIL
                        ) 
                    }
                }
                .onFailure { exception ->
                    _uiState.update { 
                        it.copy(
                            isLoading = false,
                            error = ErrorMapper.mapBackendError(exception.message)
                        )
                    }
                }
        }
    }
    
    fun setForgotPasswordMode(enabled: Boolean) {
        _uiState.update { 
            it.copy(
                isForgotPasswordMode = enabled,
                error = null,
                emailError = null,
                passwordError = null,
                codeError = null,
                forgotPasswordSuccess = false,
                passwordResetStep = PasswordResetStep.EMAIL,
                resetEmail = ""
            ) 
        }
    }
    
    fun clearForgotPasswordSuccess() {
        _uiState.update { it.copy(forgotPasswordSuccess = false) }
    }
}
