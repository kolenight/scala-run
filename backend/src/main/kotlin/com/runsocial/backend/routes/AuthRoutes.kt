package com.runsocial.backend.routes

import com.runsocial.backend.data.models.ChangePasswordRequest
import com.runsocial.backend.data.models.LoginRequest
import com.runsocial.backend.data.models.RegisterRequest
import com.runsocial.backend.repository.AuthRepository
import io.ktor.http.*
import io.ktor.server.application.*
import io.ktor.server.auth.*
import io.ktor.server.auth.jwt.*
import io.ktor.server.request.*
import io.ktor.server.response.*
import io.ktor.server.routing.*
import kotlinx.coroutines.launch

fun Route.authRoutes(repository: AuthRepository, emailService: com.runsocial.backend.service.EmailService) {
    route("/api/auth") {
        post("/register") {
            println("Registering user...")
            val request = call.receive<RegisterRequest>()
            println("Registering user: ${request.email}")
            val result = repository.register(request)

            if (result != null) {
                call.respond(result)
                call.application.launch {
                    emailService.sendWelcomeEmail(request.email, request.username)
                        .onFailure { e ->
                            println("⚠️  Failed to send welcome email: ${e.message}")
                        }
                }
            } else {
                call.respond(HttpStatusCode.Conflict, "User already exists, invalid email, or error creating user")
            }
        }

        post("/login") {
            val request = call.receive<LoginRequest>()
            val result = repository.login(request)

            result.onSuccess { authResponse ->
                call.respond(authResponse)
            }.onFailure { e ->
                val message = e.message ?: "Invalid credentials"
                // Use 401 but with specific message
                call.respond(HttpStatusCode.Unauthorized, message)
            }
        }

        post("/forgot-password") {
            val request = call.receive<com.runsocial.backend.data.models.ForgotPasswordRequest>()

            val result = repository.createPasswordResetToken(request.email)

            result.onSuccess { code ->
                // In production, send email. For now, print to console as requested.
                println("🔑 PASSWORD RESET CODE FOR ${request.email}: $code")
                call.respond(HttpStatusCode.OK, "If the email exists, a reset code has been sent")

                call.application.launch {
                    emailService.sendPasswordResetEmail(request.email, code)
                        .onFailure { e ->
                            println("❌ Failed to send reset email: ${e.message}")
                        }
                }
            }.onFailure { e ->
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

                val request = call.receive<com.runsocial.backend.data.models.UpdateEmailRequest>()
                val result = repository.updateEmail(userId, request.newEmail, request.password)

                result.onSuccess {
                    call.respond(HttpStatusCode.OK, "Email updated")
                }.onFailure { e ->
                    call.respond(HttpStatusCode.BadRequest, e.message ?: "Failed to update email")
                }
            }
        }
    }
}
