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
            is HttpException -> {
                when (throwable.code()) {
                    401 -> UiText.StringResource(R.string.error_unauthorized)
                    403 -> UiText.StringResource(R.string.error_forbidden)
                    404 -> UiText.StringResource(R.string.error_not_found)
                    500 -> UiText.StringResource(R.string.error_server)
                    else -> UiText.StringResource(R.string.error_unknown)
                }
            }
            else -> {
                val message = throwable.message
                if (message != null) {
                    // Try to map specific backend message strings if they are returned as exceptions
                    mapBackendMessage(message)
                } else {
                    UiText.StringResource(R.string.error_unknown)
                }
            }
        }
    }
    
    fun mapBackendError(message: String?): UiText {
        if (message == null) return UiText.StringResource(R.string.error_unknown)
        return mapBackendMessage(message)
    }

    private fun mapBackendMessage(message: String): UiText {
        return when {
            message.contains("Email already in use", ignoreCase = true) -> UiText.StringResource(R.string.error_email_taken)
            message.contains("Invalid credentials", ignoreCase = true) -> UiText.StringResource(R.string.error_invalid_credentials)
            message.contains("User not found", ignoreCase = true) -> UiText.StringResource(R.string.error_user_not_found)
            message.contains("same as the old one", ignoreCase = true) -> UiText.StringResource(R.string.error_password_same)
            else -> UiText.DynamicString(message)
        }
    }
}
