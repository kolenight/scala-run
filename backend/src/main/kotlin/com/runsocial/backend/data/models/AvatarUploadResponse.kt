package com.runsocial.backend.data.models

import kotlinx.serialization.Serializable

@Serializable
data class AvatarUploadResponse(
    val avatarUrl: String
)
