package com.runsocial.backend.repository

import com.auth0.jwt.JWT
import com.auth0.jwt.algorithms.Algorithm
import com.runsocial.backend.data.dao.UserDao
import com.runsocial.backend.data.models.AuthResponse
import com.runsocial.backend.data.models.LoginRequest
import com.runsocial.backend.data.models.RegisterRequest
import com.runsocial.backend.data.models.PasswordResetTokens
import com.runsocial.backend.data.DatabaseFactory.dbQuery
import org.jetbrains.exposed.sql.*
import java.time.LocalDateTime
import java.util.*

class AuthRepository(private val userDao: UserDao) {
    
    // Simplistic hash for demo (in production use bcrypt)
    private fun hashPassword(password: String): String {
        return Base64.getEncoder().encodeToString(password.toByteArray(Charsets.UTF_8))
    }

    private fun checkPassword(password: String, hash: String): Boolean {
        return hashPassword(password) == hash
    }

    suspend fun register(request: RegisterRequest): AuthResponse? {
        // Validate email format
        if (!validateEmail(request.email)) {
            return null
        }
        
        val existingUser = userDao.findUserByEmail(request.email)
        if (existingUser != null) return null // User already exists

        val user = userDao.createUser(
            email = request.email,
            username = request.username,
            passwordHash = hashPassword(request.password)
        ) ?: return null

        val token = generateToken(user.id)
        return AuthResponse(token, user.id, user.username)
    }

    suspend fun login(request: LoginRequest): Result<AuthResponse> {
        // Validate email format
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
        return Result.success(AuthResponse(token, user.id, user.username))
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


    private fun generateToken(userId: String): String {
        return JWT.create()
            .withAudience("runsocial-users")
            .withIssuer("https://runsocial.app/")
            .withClaim("userId", userId)
            .withExpiresAt(Date(System.currentTimeMillis() + 60000 * 60 * 24)) // 24 hours
            .sign(Algorithm.HMAC256("secret-key-that-should-be-changed-in-production"))
    }
    
    suspend fun createPasswordResetToken(email: String): Result<String> {
        val user = userDao.findUserByEmail(email) 
            ?: return Result.failure(Exception("User not found"))
        
        // Generate 6-digit code
        val code = (100000..999999).random().toString()
        val expiresAt = LocalDateTime.now().plusHours(1) // Token valid for 1 hour
        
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
            
            // Update password
            val updated = userDao.updatePassword(user.id, hashPassword(newPassword))
            if (!updated) {
                return@dbQuery Result.failure<Unit>(Exception("Failed to update password"))
            }
            
            // Mark all valid tokens for this user as used
            PasswordResetTokens.update({ (PasswordResetTokens.userId eq UUID.fromString(user.id)) and (PasswordResetTokens.token eq code) }) {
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

    suspend fun validateEmail(email: String): Boolean {
        return email.matches(Regex("^[A-Za-z0-9+_.-]+@[A-Za-z0-9.-]+\\.[A-Za-z]{2,}$"))
    }
}
