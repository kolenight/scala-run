package com.runsocial.app.data.remote.dto

// Helper class to match AuthRequest usage in AuthRepositoryImpl if it differs from LoginRequest
// But AuthRepository uses AuthRequest, AuthApi uses LoginRequest (renamed).
// I should unify them.

data class AuthRequest(
    val email: String,
    val password: String
)
