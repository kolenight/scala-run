package com.runsocial.backend.data.models

import kotlinx.serialization.Serializable

@Serializable
data class ChangePhotoRequest(
    val avatarUrl: String? = null
)
