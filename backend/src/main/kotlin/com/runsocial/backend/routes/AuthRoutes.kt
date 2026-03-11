package com.runsocial.backend.routes

import com.runsocial.backend.data.models.ChangePasswordRequest
import com.runsocial.backend.data.models.ChangePhotoRequest
import com.runsocial.backend.data.models.LoginRequest
import com.runsocial.backend.data.models.RegisterRequest
import com.runsocial.backend.data.models.UpdateEmailRequest
import com.runsocial.backend.repository.AuthRepository
import io.ktor.http.HttpStatusCode
import io.ktor.server.application.application
import io.ktor.server.application.call
import io.ktor.server.auth.authenticate
import io.ktor.server.auth.jwt.JWTPrincipal
import io.ktor.server.auth.principal
import io.ktor.server.request.receive
import io.ktor.server.response.respond
import io.ktor.server.routing.Route
import io.ktor.server.routing.post
import io.ktor.server.routing.route
import kotlinx.coroutines.launch

fun Route.authRoutes(repository: AuthRepository, emailService: com.runsocial.backend.service.EmailService) {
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
                        message.contains("invalid email", ignoreCase = true) -> HttpStatusCode.BadRequest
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
            val request = call.receive<com.runsocial.backend.data.models.ForgotPasswordRequest>()

            val result = repository.createPasswordResetToken(request.email)

            result.onSuccess { code ->
                println("🔑 PASSWORD RESET CODE FOR ${request.email}: $code")
                call.respond(HttpStatusCode.OK, "If the email exists, a reset code has been sent")

                call.application.launch {
                    emailService.sendPasswordResetEmail(request.email, code)
                        .onFailure { e ->
                            println("❌ Failed to send reset email: ${e.message}")
                        }
                }
            }.onFailure {
                call.respond(HttpStatusCode.OK, "If the email exists, a reset code has been sent")
            }
        }

        post("/verify-code") {
            val request = call.receive<com.runsocial.backend.data.models.VerifyCodeRequest>()
            val result = repository.verifyPasswordResetCode(request.email, request.code)

            result.onSuccess {
                call.respond(HttpStatusCode.OK, "Code verified")
            }.onFailure { e ->
                call.respond(HttpStatusCode.BadRequest, e.message ?: "Invalid or expired code")
            }
        }

        post("/reset-password") {
            val request = call.receive<com.runsocial.backend.data.models.ResetPasswordRequest>()

            val result = repository.resetPassword(request.email, request.code, request.newPassword)

            result.onSuccess {
                call.respond(HttpStatusCode.OK, "Password reset successful")
            }.onFailure { e ->
                call.respond(HttpStatusCode.BadRequest, e.message ?: "Invalid or expired code")
            }
        }

        authenticate("auth-jwt") {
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
        }
    }
}
