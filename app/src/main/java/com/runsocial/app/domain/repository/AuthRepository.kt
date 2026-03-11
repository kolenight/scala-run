package com.runsocial.app.domain.repository

import com.runsocial.app.domain.model.User
import kotlinx.coroutines.flow.Flow

interface AuthRepository {
    
    suspend fun login(email: String, password: String): Result<User>
    
    suspend fun register(email: String, password: String, displayName: String): Result<User>
    
    suspend fun logout()
    
    suspend fun getCurrentUser(): User?
    
    fun observeCurrentUser(): Flow<User?>
    
    suspend fun isLoggedIn(): Boolean

    suspend fun getAuthToken(): String?
    
    suspend fun refreshToken(): Result<Unit>
    
    suspend fun forgotPassword(email: String): Result<Unit>
    
    suspend fun verifyResetCode(email: String, code: String): Result<Unit>
    
    suspend fun resetPasswordWithCode(email: String, code: String, new: String): Result<Unit>
    
    suspend fun updateProfile(user: User): Result<User>
    
    suspend fun changePassword(old: String, new: String): Result<Unit>
    
    suspend fun updateEmail(newEmail: String, password: String): Result<Unit>

    suspend fun updateAvatar(avatarUrl: String?): Result<Unit>

    suspend fun uploadAvatar(imageBytes: ByteArray, fileName: String): Result<String>
}
