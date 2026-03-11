package com.runsocial.app.util

import com.runsocial.app.R
import retrofit2.HttpException
import java.io.IOException
import java.net.ConnectException
import java.net.SocketTimeoutException

object ErrorMapper {

    fun mapToUiText(throwable: Throwable): UiText {
        return when (throwable) {
            is IOException -> {
                when (throwable) {
                    is SocketTimeoutException -> UiText.StringResource(R.string.error_timeout)
                    is ConnectException -> UiText.StringResource(R.string.error_no_internet)
                    else -> UiText.StringResource(R.string.error_network)
                }
            }

            is HttpException -> mapHttpCode(throwable.code())
            else -> mapBackendError(throwable.message)
        }
    }

    fun mapBackendError(message: String?): UiText {
        if (message.isNullOrBlank()) {
            return UiText.StringResource(R.string.error_unknown)
        }
        return mapBackendMessage(normalizeMessage(message))
    }

    private fun mapHttpCode(code: Int): UiText {
        return when (code) {
            400 -> UiText.StringResource(R.string.error_unknown)
            401 -> UiText.StringResource(R.string.error_unauthorized)
            403 -> UiText.StringResource(R.string.error_forbidden)
            404 -> UiText.StringResource(R.string.error_not_found)
            409 -> UiText.StringResource(R.string.error_user_exists)
            500 -> UiText.StringResource(R.string.error_server)
            else -> UiText.StringResource(R.string.error_unknown)
        }
    }

    private fun normalizeMessage(raw: String): String {
        var message = raw.trim()

        if (message.startsWith("\"") && message.endsWith("\"") && message.length >= 2) {
            message = message.substring(1, message.length - 1)
        }

        val jsonFieldRegex = Regex("\"(?:error|message)\"\\s*:\\s*\"([^\"]+)\"")
        val jsonMatch = jsonFieldRegex.find(message)
        if (jsonMatch != null) {
            message = jsonMatch.groupValues[1]
        }

        return message.trim()
    }

    private fun mapBackendMessage(message: String): UiText {
        return when {
            message.contains("invalid email format", ignoreCase = true) -> UiText.StringResource(R.string.error_invalid_email_format)
            message.contains("user already exists", ignoreCase = true) -> UiText.StringResource(R.string.error_user_exists)
            message.contains("email already in use", ignoreCase = true) -> UiText.StringResource(R.string.error_email_taken)
            message.contains("email already taken", ignoreCase = true) -> UiText.StringResource(R.string.error_email_taken)
            message.contains("username already taken", ignoreCase = true) -> UiText.StringResource(R.string.error_username_taken)
            message.contains("username is required", ignoreCase = true) -> UiText.StringResource(R.string.error_name_empty)
            message.contains("invalid credentials", ignoreCase = true) -> UiText.StringResource(R.string.error_invalid_credentials)
            message.contains("user not found", ignoreCase = true) -> UiText.StringResource(R.string.error_user_not_found)
            message.contains("wrong old password", ignoreCase = true) -> UiText.StringResource(R.string.error_wrong_old_password)
            message.contains("wrong password", ignoreCase = true) -> UiText.StringResource(R.string.error_wrong_password)
            message.contains("same as the old one", ignoreCase = true) -> UiText.StringResource(R.string.error_password_same)
            message.contains("invalid or expired code", ignoreCase = true) -> UiText.StringResource(R.string.error_invalid_expired_code)
            message.contains("registration failed", ignoreCase = true) -> UiText.StringResource(R.string.error_register)
            message.contains("login failed", ignoreCase = true) -> UiText.StringResource(R.string.error_login)
            message.contains("invalid photo url", ignoreCase = true) -> UiText.StringResource(R.string.error_invalid_photo_url)
            message.contains("photo is too large", ignoreCase = true) -> UiText.StringResource(R.string.error_photo_too_large)
            message.contains("unsupported image format", ignoreCase = true) -> UiText.StringResource(R.string.error_unsupported_photo_format)
            message.contains("photo file is required", ignoreCase = true) -> UiText.StringResource(R.string.error_pick_photo_failed)
            message.contains("failed to read selected photo", ignoreCase = true) -> UiText.StringResource(R.string.error_pick_photo_failed)
            message.contains("update failed", ignoreCase = true) -> UiText.StringResource(R.string.error_update_failed)
            message.contains("failed to update", ignoreCase = true) -> UiText.StringResource(R.string.error_update_failed)
            message.contains("failed to create meeting", ignoreCase = true) -> UiText.StringResource(R.string.error_create_meeting_failed)
            message.contains("failed to join meeting", ignoreCase = true) -> UiText.StringResource(R.string.error_join_meeting_failed)
            message.contains("failed to leave meeting", ignoreCase = true) -> UiText.StringResource(R.string.error_leave_meeting_failed)
            message.contains("failed to send reset code", ignoreCase = true) -> UiText.StringResource(R.string.error_send_email)
            else -> UiText.StringResource(R.string.error_unknown)
        }
    }
}
