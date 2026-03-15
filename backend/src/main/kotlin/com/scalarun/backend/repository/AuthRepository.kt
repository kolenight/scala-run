package com.scalarun.backend.repository

import com.auth0.jwt.JWT
import com.auth0.jwt.algorithms.Algorithm
import com.scalarun.backend.data.DatabaseFactory.dbQuery
import com.scalarun.backend.data.dao.UserDao
import com.scalarun.backend.data.models.AuthResponse
import com.scalarun.backend.data.models.LoginRequest
import com.scalarun.backend.data.models.PasswordResetTokens
import com.scalarun.backend.data.models.RegisterRequest
import com.scalarun.backend.data.models.User
import org.jetbrains.exposed.sql.*
import java.net.URI
import java.time.LocalDateTime
import java.util.Base64
import java.util.Date
import java.util.UUID

class AuthRepository(private val userDao: UserDao) {

    private fun hashPassword(password: String): String {
        return Base64.getEncoder().encodeToString(password.toByteArray(Charsets.UTF_8))
    }

    private fun checkPassword(password: String, hash: String): Boolean {
        return hashPassword(password) == hash
    }

    suspend fun register(request: RegisterRequest): Result<AuthResponse> {
        val normalizedEmail = request.email.trim().lowercase()
        val normalizedUsername = request.username.trim()

        if (!validateEmail(normalizedEmail)) {
            return Result.failure(Exception("Invalid email format"))
        }

        if (normalizedUsername.isBlank()) {
            return Result.failure(Exception("Username is required"))
        }

        if (userDao.findUserByEmail(normalizedEmail) != null) {
            return Result.failure(Exception("Email already in use"))
        }

        if (userDao.findUserByUsername(normalizedUsername) != null) {
            return Result.failure(Exception("Username already taken"))
        }

        val user = try {
            userDao.createUser(
                email = normalizedEmail,
                username = normalizedUsername,
                passwordHash = hashPassword(request.password)
            ) ?: return Result.failure(Exception("Failed to create user"))
        } catch (e: Exception) {
            val message = e.message?.lowercase().orEmpty()
            val registrationError = when {
                message.contains("users_email") || (message.contains("email") && message.contains("duplicate")) ->
                    Exception("Email already in use")
                message.contains("users_username") || (message.contains("username") && message.contains("duplicate")) ->
                    Exception("Username already taken")
                message.contains("duplicate key") || message.contains("unique constraint") ->
                    Exception("User already exists")
                else -> Exception("Registration failed")
            }
            return Result.failure(registrationError)
        }

        val token = generateToken(user.id)
        return Result.success(
            AuthResponse(
                token = token,
                userId = user.id,
                username = user.username,
                avatarUrl = user.avatarUrl
            )
        )
    }

    suspend fun login(request: LoginRequest): Result<AuthResponse> {
        if (!validateEmail(request.email)) {
            return Result.failure(Exception("Invalid email format"))
        }

        val user = userDao.findUserByEmail(request.email)
            ?: return Result.failure(Exception("User not found"))

        val storedHash = userDao.getPasswordHash(request.email)
            ?: return Result.failure(Exception("Password hash missing"))

        if (!checkPassword(request.password, storedHash)) {
            return Result.failure(Exception("Wrong password"))
        }

        val token = generateToken(user.id)
        return Result.success(
            AuthResponse(
                token = token,
                userId = user.id,
                username = user.username,
                avatarUrl = user.avatarUrl
            )
        )
    }

    suspend fun changePassword(userId: String, old: String, new: String): Result<Unit> {
        val storedHash = userDao.getPasswordHashById(userId) ?: return Result.failure(Exception("User not found"))
        if (!checkPassword(old, storedHash)) {
            return Result.failure(Exception("Wrong old password"))
        }
        if (checkPassword(new, storedHash)) {
            return Result.failure(Exception("New password cannot be the same as the old one"))
        }
        val updated = userDao.updatePassword(userId, hashPassword(new))
        return if (updated) Result.success(Unit) else Result.failure(Exception("Update failed"))
    }

    suspend fun changePhoto(userId: String, avatarUrl: String?): Result<Unit> {
        val normalizedAvatarUrl = avatarUrl?.trim()?.takeIf { it.isNotEmpty() }

        if (normalizedAvatarUrl != null && !validatePhotoUrl(normalizedAvatarUrl)) {
            return Result.failure(Exception("Invalid photo URL"))
        }

        val updated = userDao.updateAvatar(userId, normalizedAvatarUrl)
        return if (updated) {
            Result.success(Unit)
        } else {
            Result.failure(Exception("User not found"))
        }
    }

    suspend fun getCurrentUser(userId: String): Result<User> {
        val user = userDao.findUserById(userId)
            ?: return Result.failure(Exception("User not found"))
        return Result.success(user)
    }

    private fun generateToken(userId: String): String {
        return JWT.create()
            .withAudience("scalarun-users")
            .withIssuer("https://scalarun.app/")
            .withClaim("userId", userId)
            .withExpiresAt(Date(System.currentTimeMillis() + 60000 * 60 * 24))
            .sign(Algorithm.HMAC256("secret-key-that-should-be-changed-in-production"))
    }

    suspend fun createPasswordResetToken(email: String): Result<String> {
        val normalizedEmail = email.trim()
        if (!validateEmail(normalizedEmail)) {
            return Result.failure(Exception("Invalid email format"))
        }

        val user = userDao.findUserByEmail(normalizedEmail)
            ?: return Result.failure(Exception("User not found"))

        val code = (100000..999999).random().toString()
        val expiresAt = LocalDateTime.now().plusHours(1)

        dbQuery {
            PasswordResetTokens.insert {
                it[PasswordResetTokens.userId] = UUID.fromString(user.id)
                it[PasswordResetTokens.token] = code
                it[PasswordResetTokens.expiresAt] = expiresAt
            }
        }

        return Result.success(code)
    }

    suspend fun verifyPasswordResetCode(email: String, code: String): Result<Unit> {
        val user = userDao.findUserByEmail(email)
            ?: return Result.failure(Exception("User not found"))

        return dbQuery {
            val resetToken = PasswordResetTokens.selectAll()
                .where {
                    (PasswordResetTokens.userId eq UUID.fromString(user.id)) and
                        (PasswordResetTokens.token eq code) and
                        (PasswordResetTokens.used eq false) and
                        (PasswordResetTokens.expiresAt greater LocalDateTime.now())
                }
                .orderBy(PasswordResetTokens.createdAt, SortOrder.DESC)
                .limit(1)
                .singleOrNull()

            if (resetToken != null) {
                Result.success(Unit)
            } else {
                Result.failure(Exception("Invalid or expired code"))
            }
        }
    }

    suspend fun resetPassword(email: String, code: String, newPassword: String): Result<Unit> {
        val user = userDao.findUserByEmail(email)
            ?: return Result.failure(Exception("User not found"))

        val storedHash = userDao.getPasswordHash(email)
        if (storedHash != null && checkPassword(newPassword, storedHash)) {
            return Result.failure(Exception("New password cannot be the same as the old one"))
        }

        return dbQuery {
            val resetToken = PasswordResetTokens.selectAll()
                .where {
                    (PasswordResetTokens.userId eq UUID.fromString(user.id)) and
                        (PasswordResetTokens.token eq code) and
                        (PasswordResetTokens.used eq false) and
                        (PasswordResetTokens.expiresAt greater LocalDateTime.now())
                }
                .orderBy(PasswordResetTokens.createdAt, SortOrder.DESC)
                .limit(1)
                .singleOrNull()
                ?: return@dbQuery Result.failure<Unit>(Exception("Invalid or expired code"))

            val updated = userDao.updatePassword(user.id, hashPassword(newPassword))
            if (!updated) {
                return@dbQuery Result.failure<Unit>(Exception("Failed to update password"))
            }

            PasswordResetTokens.update({
                (PasswordResetTokens.userId eq UUID.fromString(user.id)) and
                    (PasswordResetTokens.token eq code)
            }) {
                it[used] = true
            }

            Result.success(Unit)
        }
    }

    suspend fun updateEmail(userId: String, newEmail: String, password: String): Result<Unit> {
        if (!validateEmail(newEmail)) {
            return Result.failure(Exception("Invalid email format"))
        }

        val storedHash = userDao.getPasswordHashById(userId) ?: return Result.failure(Exception("User not found"))
        if (!checkPassword(password, storedHash)) {
            return Result.failure(Exception("Wrong password"))
        }

        val updated = userDao.updateEmail(userId, newEmail)
        return if (updated) Result.success(Unit) else Result.failure(Exception("Email already taken or update failed"))
    }

    private fun validateEmail(email: String): Boolean {
        return email.matches(Regex("^[A-Za-z0-9+_.-]+@[A-Za-z0-9.-]+\\.[A-Za-z]{2,}$"))
    }

    private fun validatePhotoUrl(url: String): Boolean {
        return try {
            val uri = URI(url)
            val scheme = uri.scheme?.lowercase()
            (scheme == "http" || scheme == "https") && !uri.host.isNullOrBlank()
        } catch (_: Exception) {
            false
        }
    }
}
