package com.scalarun.backend.routes

import com.scalarun.backend.data.models.ChangePasswordRequest
import com.scalarun.backend.data.models.ChangePhotoRequest
import com.scalarun.backend.data.models.LoginRequest
import com.scalarun.backend.data.models.RegisterRequest
import com.scalarun.backend.data.models.UpdateEmailRequest
import com.scalarun.backend.data.models.AvatarUploadResponse
import com.scalarun.backend.repository.AuthRepository
import io.ktor.http.HttpStatusCode
import io.ktor.http.content.PartData
import io.ktor.server.application.application
import io.ktor.server.application.ApplicationCall
import io.ktor.server.application.call
import io.ktor.server.auth.authenticate
import io.ktor.server.auth.jwt.JWTPrincipal
import io.ktor.server.auth.principal
import io.ktor.server.request.host
import io.ktor.server.request.port
import io.ktor.server.request.receive
import io.ktor.server.request.receiveMultipart
import io.ktor.server.response.respond
import io.ktor.server.routing.get
import io.ktor.server.routing.Route
import io.ktor.server.routing.post
import io.ktor.server.routing.route
import kotlinx.coroutines.launch
import io.ktor.utils.io.core.readBytes
import java.io.File
import java.util.UUID

fun Route.authRoutes(repository: AuthRepository, emailService: com.scalarun.backend.service.EmailService) {
    route("/api/auth") {
        post("/register") {
            println("Registering user...")
            val request = call.receive<RegisterRequest>()
            println("Registering user: ${request.email}")

            repository.register(request)
                .onSuccess { authResponse ->
                    call.respond(authResponse)
                    call.application.launch {
                        emailService.sendWelcomeEmail(request.email, request.username)
                            .onFailure { e ->
                                println("⚠️  Failed to send welcome email: ${e.message}")
                            }
                    }
                }
                .onFailure { e ->
                    val message = e.message ?: "Registration failed"
                    val statusCode = when {
                        message.contains("already exists", ignoreCase = true) -> HttpStatusCode.Conflict
                        message.contains("already in use", ignoreCase = true) -> HttpStatusCode.Conflict
                        message.contains("already taken", ignoreCase = true) -> HttpStatusCode.Conflict
                        message.contains("invalid email", ignoreCase = true) -> HttpStatusCode.BadRequest
                        message.contains("username is required", ignoreCase = true) -> HttpStatusCode.BadRequest
                        else -> HttpStatusCode.InternalServerError
                    }
                    call.respond(statusCode, message)
                }
        }

        post("/login") {
            val request = call.receive<LoginRequest>()
            val result = repository.login(request)

            result.onSuccess { authResponse ->
                call.respond(authResponse)
            }.onFailure { e ->
                val message = e.message ?: "Invalid credentials"
                call.respond(HttpStatusCode.Unauthorized, message)
            }
        }

        post("/forgot-password") {
            val request = call.receive<com.scalarun.backend.data.models.ForgotPasswordRequest>()

            val result = repository.createPasswordResetToken(request.email)

            result.onSuccess { code ->
                println("🔑 PASSWORD RESET CODE FOR ${request.email}: $code")
                call.respond(HttpStatusCode.OK, "Reset code sent")

                call.application.launch {
                    emailService.sendPasswordResetEmail(request.email, code)
                        .onFailure { e ->
                            println("❌ Failed to send reset email: ${e.message}")
                        }
                }
            }.onFailure { e ->
                val message = e.message ?: "Failed to send reset code"
                val statusCode = when {
                    message.contains("user not found", ignoreCase = true) -> HttpStatusCode.NotFound
                    message.contains("invalid email", ignoreCase = true) -> HttpStatusCode.BadRequest
                    else -> HttpStatusCode.BadRequest
                }
                call.respond(statusCode, message)
            }
        }

        post("/verify-code") {
            val request = call.receive<com.scalarun.backend.data.models.VerifyCodeRequest>()
            val result = repository.verifyPasswordResetCode(request.email, request.code)

            result.onSuccess {
                call.respond(HttpStatusCode.OK, "Code verified")
            }.onFailure { e ->
                call.respond(HttpStatusCode.BadRequest, e.message ?: "Invalid or expired code")
            }
        }

        post("/reset-password") {
            val request = call.receive<com.scalarun.backend.data.models.ResetPasswordRequest>()

            val result = repository.resetPassword(request.email, request.code, request.newPassword)

            result.onSuccess {
                call.respond(HttpStatusCode.OK, "Password reset successful")
            }.onFailure { e ->
                call.respond(HttpStatusCode.BadRequest, e.message ?: "Invalid or expired code")
            }
        }

        authenticate("auth-jwt") {
            get("/me") {
                val principal = call.principal<JWTPrincipal>()
                val userId = principal?.getClaim("userId", String::class)
                if (userId == null) {
                    call.respond(HttpStatusCode.Unauthorized)
                    return@get
                }

                repository.getCurrentUser(userId)
                    .onSuccess { user ->
                        call.respond(user)
                    }
                    .onFailure { e ->
                        val message = e.message ?: "User not found"
                        val statusCode = if (message.contains("not found", ignoreCase = true)) {
                            HttpStatusCode.NotFound
                        } else {
                            HttpStatusCode.BadRequest
                        }
                        call.respond(statusCode, message)
                    }
            }

            post("/change-password") {
                val principal = call.principal<JWTPrincipal>()
                val userId = principal?.getClaim("userId", String::class)
                if (userId == null) {
                    call.respond(HttpStatusCode.Unauthorized)
                    return@post
                }

                val request = call.receive<ChangePasswordRequest>()
                val result = repository.changePassword(userId, request.oldPassword, request.newPassword)

                result.onSuccess {
                    call.respond(HttpStatusCode.OK, "Password changed")
                }.onFailure { e ->
                    call.respond(HttpStatusCode.BadRequest, e.message ?: "Failed to change password")
                }
            }

            post("/update-email") {
                val principal = call.principal<JWTPrincipal>()
                val userId = principal?.getClaim("userId", String::class)
                if (userId == null) {
                    call.respond(HttpStatusCode.Unauthorized)
                    return@post
                }

                val request = call.receive<UpdateEmailRequest>()
                val result = repository.updateEmail(userId, request.newEmail, request.password)

                result.onSuccess {
                    call.respond(HttpStatusCode.OK, "Email updated")
                }.onFailure { e ->
                    call.respond(HttpStatusCode.BadRequest, e.message ?: "Failed to update email")
                }
            }

            post("/change-photo") {
                val principal = call.principal<JWTPrincipal>()
                val userId = principal?.getClaim("userId", String::class)
                if (userId == null) {
                    call.respond(HttpStatusCode.Unauthorized)
                    return@post
                }

                val request = call.receive<ChangePhotoRequest>()
                val result = repository.changePhoto(userId, request.avatarUrl)

                result.onSuccess {
                    call.respond(HttpStatusCode.OK, "Photo updated")
                }.onFailure { e ->
                    val message = e.message ?: "Failed to update photo"
                    val statusCode = when {
                        message.contains("invalid photo", ignoreCase = true) -> HttpStatusCode.BadRequest
                        message.contains("user not found", ignoreCase = true) -> HttpStatusCode.NotFound
                        else -> HttpStatusCode.BadRequest
                    }
                    call.respond(statusCode, message)
                }
            }

            post("/upload-photo") {
                val principal = call.principal<JWTPrincipal>()
                val userId = principal?.getClaim("userId", String::class)
                if (userId == null) {
                    call.respond(HttpStatusCode.Unauthorized)
                    return@post
                }

                val multipart = call.receiveMultipart()
                var uploadedAvatarUrl: String? = null
                var validationError: String? = null

                while (true) {
                    val part = multipart.readPart() ?: break
                    when (part) {
                        is PartData.FileItem -> {
                            if (part.name == "photo" && uploadedAvatarUrl == null && validationError == null) {
                                val extension = extractImageExtension(
                                    originalFileName = part.originalFileName,
                                    contentSubtype = part.contentType?.contentSubtype
                                )

                                if (extension == null) {
                                    validationError = "Unsupported image format"
                                } else {
                                    val bytes = part.provider().readBytes()
                                    if (bytes.size > MAX_AVATAR_SIZE_BYTES) {
                                        validationError = "Photo is too large"
                                    } else {
                                        val avatarsDir = File("uploads/avatars").apply { mkdirs() }
                                        val fileName = "avatar_${UUID.randomUUID()}.$extension"
                                        val targetFile = File(avatarsDir, fileName)
                                        targetFile.writeBytes(bytes)
                                        uploadedAvatarUrl = buildPublicFileUrl(call, "uploads/avatars/$fileName")
                                    }
                                }
                            }
                        }

                        else -> Unit
                    }
                    part.dispose()
                }

                if (validationError != null) {
                    call.respond(HttpStatusCode.BadRequest, validationError!!)
                    return@post
                }

                val avatarUrl = uploadedAvatarUrl
                if (avatarUrl == null) {
                    call.respond(HttpStatusCode.BadRequest, "Photo file is required")
                    return@post
                }

                repository.changePhoto(userId, avatarUrl)
                    .onSuccess {
                        call.respond(AvatarUploadResponse(avatarUrl))
                    }
                    .onFailure { e ->
                        val message = e.message ?: "Failed to update photo"
                        val statusCode = when {
                            message.contains("invalid photo", ignoreCase = true) -> HttpStatusCode.BadRequest
                            message.contains("user not found", ignoreCase = true) -> HttpStatusCode.NotFound
                            else -> HttpStatusCode.BadRequest
                        }
                        call.respond(statusCode, message)
                    }
            }
        }
    }
}

private const val MAX_AVATAR_SIZE_BYTES = 5 * 1024 * 1024
private val ALLOWED_AVATAR_EXTENSIONS = setOf("jpg", "jpeg", "png", "webp")

private fun extractImageExtension(originalFileName: String?, contentSubtype: String?): String? {
    val extensionFromName = originalFileName
        ?.substringAfterLast('.', "")
        ?.lowercase()
        ?.takeIf { it in ALLOWED_AVATAR_EXTENSIONS }

    if (extensionFromName != null) {
        return if (extensionFromName == "jpeg") "jpg" else extensionFromName
    }

    val extensionFromMime = contentSubtype?.lowercase()?.let {
        when (it) {
            "jpeg" -> "jpg"
            "jpg", "png", "webp" -> it
            else -> null
        }
    }

    return extensionFromMime
}

private fun buildPublicFileUrl(call: ApplicationCall, relativePath: String): String {
    val forwardedProto = call.request.headers["X-Forwarded-Proto"]?.substringBefore(",")?.trim()
    val forwardedHost = call.request.headers["X-Forwarded-Host"]?.substringBefore(",")?.trim()

    val scheme = forwardedProto?.takeIf { it.isNotBlank() } ?: "http"
    val hostWithPort = forwardedHost?.takeIf { it.isNotBlank() }
        ?: run {
            val host = call.request.host()
            val port = call.request.port()
            val includePort = !(
                (scheme == "http" && port == 80) ||
                    (scheme == "https" && port == 443)
                )
            if (includePort) "$host:$port" else host
        }

    return "$scheme://$hostWithPort/$relativePath"
}
