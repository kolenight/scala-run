package com.scalarun.app.data.remote.dto

data class UpdateEmailRequest(
    val newEmail: String,
    val password: String
)
