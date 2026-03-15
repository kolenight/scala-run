package com.scalarun.app.data.remote.dto

data class RegisterRequest(
    val email: String, 
    val username: String, 
    val password: String
)

data class LoginRequest(
    val email: String,
    val password: String
)

data class AuthResponse(
    val token: String,
    val userId: String,
    val username: String,
    val avatarUrl: String? = null
)

data class CurrentUserResponse(
    val id: String,
    val email: String,
    val username: String,
    val avatarUrl: String? = null
)

data class ChangePasswordRequest(
    val oldPassword: String,
    val newPassword: String
)

data class ForgotPasswordRequest(
    val email: String
)

data class VerifyCodeRequest(
    val email: String,
    val code: String
)

data class ResetPasswordRequest(
    val email: String,
    val code: String,
    val newPassword: String
)


data class ChangePhotoRequest(
    val avatarUrl: String? = null
)

data class AvatarUploadResponse(
    val avatarUrl: String
)
