package com.runsocial.app.presentation.screens.profile

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.runsocial.app.R
import com.runsocial.app.domain.repository.AuthRepository
import com.runsocial.app.util.ErrorMapper
import com.runsocial.app.util.UiText
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import javax.inject.Inject

data class EditProfileUiState(
    val initialName: String = "",
    val displayName: String = "",
    val initialEmail: String = "",
    val email: String = "",
    val initialAvatarUrl: String? = null,
    val avatarUrl: String? = null,
    val hasPendingAvatarUpload: Boolean = false,
    val isLoading: Boolean = false,
    val isSaving: Boolean = false,
    val isSaved: Boolean = false,
    val error: UiText? = null,
    val showPasswordDialog: Boolean = false
)

@HiltViewModel
class EditProfileViewModel @Inject constructor(
    private val authRepository: AuthRepository
) : ViewModel() {

    private val _uiState = MutableStateFlow(EditProfileUiState())
    val uiState = _uiState.asStateFlow()
    private var pendingAvatarBytes: ByteArray? = null
    private var pendingAvatarFileName: String = "avatar.jpg"

    init {
        loadCurrentUser()
    }

    private fun loadCurrentUser() {
        viewModelScope.launch {
            _uiState.update { it.copy(isLoading = true) }
            val user = authRepository.getCurrentUser()
            if (user != null) {
                _uiState.update {
                    it.copy(
                        initialName = user.displayName,
                        displayName = user.displayName,
                        initialEmail = user.email,
                        email = user.email,
                        initialAvatarUrl = user.avatarUrl,
                        avatarUrl = user.avatarUrl,
                        isLoading = false
                    )
                }
            } else {
                _uiState.update {
                    it.copy(
                        isLoading = false,
                        error = UiText.StringResource(R.string.error_user_not_found)
                    )
                }
            }
        }
    }

    fun onDisplayNameChange(newName: String) {
        _uiState.update { it.copy(displayName = newName, error = null) }
    }

    fun onEmailChange(newEmail: String) {
        _uiState.update { it.copy(email = newEmail, error = null) }
    }

    fun onAvatarSelected(imageBytes: ByteArray, fileName: String) {
        pendingAvatarBytes = imageBytes
        pendingAvatarFileName = fileName.ifBlank { "avatar.jpg" }
        _uiState.update { it.copy(hasPendingAvatarUpload = true, error = null) }
    }

    fun onAvatarSelectionFailed() {
        _uiState.update {
            it.copy(error = UiText.StringResource(R.string.error_pick_photo_failed))
        }
    }

    fun onSaveClicked() {
        val currentState = _uiState.value
        if (currentState.email != currentState.initialEmail) {
            _uiState.update { it.copy(showPasswordDialog = true) }
        } else {
            saveProfile()
        }
    }

    fun onPasswordDialogDismiss() {
        _uiState.update { it.copy(showPasswordDialog = false) }
    }

    fun onPasswordConfirmed(password: String) {
        _uiState.update { it.copy(showPasswordDialog = false) }
        saveProfile(password)
    }

    private fun saveProfile(password: String? = null) {
        val currentState = _uiState.value

        if (currentState.displayName.isBlank()) {
            _uiState.update { it.copy(error = UiText.StringResource(R.string.error_name_empty)) }
            return
        }

        if (currentState.email.isBlank()) {
            _uiState.update { it.copy(error = UiText.StringResource(R.string.error_email_empty)) }
            return
        }

        viewModelScope.launch {
            _uiState.update { it.copy(isSaving = true, error = null) }
            val user = authRepository.getCurrentUser()
            if (user == null) {
                _uiState.update {
                    it.copy(
                        isSaving = false,
                        error = UiText.StringResource(R.string.error_user_not_found)
                    )
                }
                return@launch
            }

            var success = true
            var errorMessage: String? = null

            if (currentState.displayName != currentState.initialName) {
                val updatedUser = user.copy(displayName = currentState.displayName)
                val result = authRepository.updateProfile(updatedUser)
                if (result.isFailure) {
                    success = false
                    errorMessage = result.exceptionOrNull()?.message
                }
            }

            if (success && currentState.hasPendingAvatarUpload) {
                val bytes = pendingAvatarBytes
                if (bytes == null) {
                    success = false
                    errorMessage = "Failed to read selected photo"
                } else {
                    val result = authRepository.uploadAvatar(bytes, pendingAvatarFileName)
                    if (result.isFailure) {
                        success = false
                        errorMessage = result.exceptionOrNull()?.message
                    } else {
                        val uploadedAvatarUrl = result.getOrNull()
                        _uiState.update {
                            it.copy(
                                avatarUrl = uploadedAvatarUrl ?: it.avatarUrl,
                                hasPendingAvatarUpload = false
                            )
                        }
                        pendingAvatarBytes = null
                    }
                }
            }

            if (success && currentState.email != currentState.initialEmail && password != null) {
                val result = authRepository.updateEmail(currentState.email, password)
                if (result.isFailure) {
                    success = false
                    errorMessage = result.exceptionOrNull()?.message
                }
            }

            if (success) {
                _uiState.update { it.copy(isSaving = false, isSaved = true, hasPendingAvatarUpload = false) }
            } else {
                val error = if (errorMessage != null) {
                    ErrorMapper.mapBackendError(errorMessage)
                } else {
                    UiText.StringResource(R.string.error_update_failed)
                }
                _uiState.update { it.copy(isSaving = false, error = error) }
            }
        }
    }
}
