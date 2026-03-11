package com.runsocial.backend.data.models

import kotlinx.serialization.Serializable

@Serializable
data class AuthResponse(
    val token: String,
    val userId: String,
    val username: String,
    val avatarUrl: String? = null
)
