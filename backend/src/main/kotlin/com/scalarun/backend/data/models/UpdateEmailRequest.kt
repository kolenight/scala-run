package com.scalarun.backend.data.models

import kotlinx.serialization.Serializable

@Serializable
data class UpdateEmailRequest(
    val newEmail: String,
    val password: String
)
