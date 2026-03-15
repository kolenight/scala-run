package com.scalarun.app.data.repository

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import com.scalarun.app.data.local.db.dao.UserDao
import com.scalarun.app.data.local.entity.UserEntity
import com.scalarun.app.data.remote.api.AuthApi
import com.scalarun.app.data.remote.dto.ChangePasswordRequest
import com.scalarun.app.data.remote.dto.ChangePhotoRequest
import com.scalarun.app.data.remote.dto.LoginRequest
import com.scalarun.app.data.remote.dto.RegisterRequest
import com.scalarun.app.domain.model.User
import com.scalarun.app.domain.repository.AuthRepository
import dagger.hilt.android.qualifiers.ApplicationContext
import java.io.IOException
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map
import okhttp3.MediaType.Companion.toMediaTypeOrNull
import okhttp3.MultipartBody
import okhttp3.RequestBody.Companion.toRequestBody
import javax.inject.Inject
import javax.inject.Singleton

private val Context.dataStore: DataStore<Preferences> by preferencesDataStore(name = "auth_prefs")

@Singleton
class AuthRepositoryImpl @Inject constructor(
    @ApplicationContext private val context: Context,
    private val authApi: AuthApi,
    private val userDao: UserDao
) : AuthRepository {
    
    private object PrefsKeys {
        val ACCESS_TOKEN = stringPreferencesKey("access_token")
        val USER_ID = stringPreferencesKey("user_id")
        const val OFFLINE_TOKEN = "offline_token"
    }
    
    override suspend fun login(email: String, password: String): Result<User> {
        return try {
            val response = executeWithRetry {
                authApi.login(LoginRequest(email, password))
            }
            if (response.isSuccessful && response.body() != null) {
                val authResponse = response.body()!!
                saveTokens(authResponse.token, authResponse.userId)

                val fallbackUser = User(
                    id = authResponse.userId,
                    email = email,
                    displayName = authResponse.username,
                    avatarUrl = authResponse.avatarUrl
                )
                upsertCurrentUser(fallbackUser)

                val hydratedUser = syncCurrentUserFromNetwork().getOrNull() ?: fallbackUser
                Result.success(hydratedUser)
            } else {
                val errorMsg = response.errorBody()?.string() ?: "Login failed"
                Result.failure(Exception(errorMsg))
            }
        } catch (e: Exception) {
            Result.failure(e)
        }
    }
    
    override suspend fun register(email: String, password: String, displayName: String): Result<User> {
        return try {
            val response = executeWithRetry {
                authApi.register(RegisterRequest(email, displayName, password))
            }
            if (response.isSuccessful && response.body() != null) {
                val authResponse = response.body()!!
                saveTokens(authResponse.token, authResponse.userId)

                val fallbackUser = User(
                    id = authResponse.userId,
                    email = email,
                    displayName = authResponse.username,
                    avatarUrl = authResponse.avatarUrl
                )
                upsertCurrentUser(fallbackUser)

                val hydratedUser = syncCurrentUserFromNetwork().getOrNull() ?: fallbackUser
                Result.success(hydratedUser)
            } else {
                val errorMsg = response.errorBody()?.string()?.takeIf { it.isNotBlank() }
                    ?: "Registration failed"
                Result.failure(Exception(errorMsg))
            }
        } catch (e: Exception) {
            Result.failure(e)
        }
    }
    
    override suspend fun logout() {
        clearLocalAuthState()
    }
    
    override suspend fun getCurrentUser(): User? {
        val localUser = userDao.getCurrentUser()?.toDomain()
        if (localUser == null || localUser.avatarUrl.isNullOrBlank()) {
            return syncCurrentUserFromNetwork().getOrNull() ?: localUser
        }
        return localUser
    }
    
    override fun observeCurrentUser(): Flow<User?> {
        return userDao.observeCurrentUser().map { it?.toDomain() }
    }
    
    override suspend fun isLoggedIn(): Boolean {
        val prefs = context.dataStore.data.first()
        val userId = prefs[PrefsKeys.USER_ID]
        val token = prefs[PrefsKeys.ACCESS_TOKEN]
        val isValidSession = !userId.isNullOrBlank() &&
            !token.isNullOrBlank() &&
            token != PrefsKeys.OFFLINE_TOKEN

        if (!isValidSession && (!userId.isNullOrBlank() || !token.isNullOrBlank())) {
            clearLocalAuthState()
        }

        if (isValidSession) {
            runCatching {
                val localUser = userDao.getCurrentUser()
                if (localUser == null || localUser.avatarUrl.isNullOrBlank()) {
                    syncCurrentUserFromNetwork()
                }
            }
        }

        return isValidSession
    }

    override suspend fun getAuthToken(): String? {
        return context.dataStore.data.first()[PrefsKeys.ACCESS_TOKEN]
    }
    
    override suspend fun refreshToken(): Result<Unit> {
        // Not implemented on backend yet
        return Result.success(Unit)
    }
    
    override suspend fun forgotPassword(email: String): Result<Unit> {
        return try {
            val response = authApi.forgotPassword(com.scalarun.app.data.remote.dto.ForgotPasswordRequest(email))
            if (response.isSuccessful) {
                Result.success(Unit)
            } else {
                val errorMsg = response.errorBody()?.string() ?: "Failed to send reset code"
                Result.failure(Exception(errorMsg))
            }
        } catch (e: Exception) {
            Result.failure(e)
        }
    }
    
    override suspend fun verifyResetCode(email: String, code: String): Result<Unit> {
        return try {
            val response = authApi.verifyCode(com.scalarun.app.data.remote.dto.VerifyCodeRequest(email, code))
            if (response.isSuccessful) {
                Result.success(Unit)
            } else {
                val errorMsg = response.errorBody()?.string() ?: "Invalid code"
                Result.failure(Exception(errorMsg))
            }
        } catch (e: Exception) {
            Result.failure(e)
        }
    }
    
    override suspend fun resetPasswordWithCode(email: String, code: String, new: String): Result<Unit> {
        return try {
            val response = authApi.resetPassword(com.scalarun.app.data.remote.dto.ResetPasswordRequest(email, code, new))
            if (response.isSuccessful) {
                Result.success(Unit)
            } else {
                val errorMsg = response.errorBody()?.string() ?: "Failed to reset password"
                Result.failure(Exception(errorMsg))
            }
        } catch (e: Exception) {
            Result.failure(e)
        }
    }
    
    override suspend fun updateProfile(user: User): Result<User> {
        userDao.update(UserEntity.fromDomain(user))
        return Result.success(user)
    }

    override suspend fun changePassword(old: String, new: String): Result<Unit> {
        return try {
            val response = authApi.changePassword(ChangePasswordRequest(old, new))
            if (response.isSuccessful) {
                Result.success(Unit)
            } else {
                val errorMsg = response.errorBody()?.string() ?: "Failed to change password"
                Result.failure(Exception(errorMsg))
            }
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    override suspend fun updateEmail(newEmail: String, password: String): Result<Unit> {
        return try {
            // 1. Call API
            val response = authApi.updateEmail(com.scalarun.app.data.remote.dto.UpdateEmailRequest(newEmail, password))
            if (response.isSuccessful) {
                // 2. Update local DB
                val currentUser = userDao.getCurrentUser()
                if (currentUser != null) {
                    val updatedUser = currentUser.copy(email = newEmail)
                    userDao.update(updatedUser)
                }
                Result.success(Unit)
            } else {
                val errorMsg = response.errorBody()?.string() ?: "Failed to update email"
                Result.failure(Exception(errorMsg))
            }
        } catch (e: Exception) {
            Result.failure(e)
        }
    }


    override suspend fun updateAvatar(avatarUrl: String?): Result<Unit> {
        return try {
            val response = authApi.changePhoto(ChangePhotoRequest(avatarUrl))
            if (response.isSuccessful) {
                val currentUser = userDao.getCurrentUser()
                if (currentUser != null) {
                    userDao.update(currentUser.copy(avatarUrl = avatarUrl))
                }
                Result.success(Unit)
            } else {
                val errorMsg = response.errorBody()?.string()?.takeIf { it.isNotBlank() }
                    ?: "Failed to update photo"
                Result.failure(Exception(errorMsg))
            }
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    override suspend fun uploadAvatar(imageBytes: ByteArray, fileName: String): Result<String> {
        return try {
            val extension = fileName.substringAfterLast('.', "").lowercase()
            val mediaType = when (extension) {
                "png" -> "image/png"
                "webp" -> "image/webp"
                else -> "image/jpeg"
            }.toMediaTypeOrNull()

            val requestBody = imageBytes.toRequestBody(mediaType)
            val part = MultipartBody.Part.createFormData("photo", fileName, requestBody)
            val response = authApi.uploadPhoto(part)

            if (response.isSuccessful && response.body() != null) {
                val avatarUrl = response.body()!!.avatarUrl
                val currentUser = userDao.getCurrentUser()
                if (currentUser != null) {
                    userDao.update(currentUser.copy(avatarUrl = avatarUrl))
                }
                Result.success(avatarUrl)
            } else {
                val errorMsg = response.errorBody()?.string()?.takeIf { it.isNotBlank() }
                    ?: "Failed to update photo"
                Result.failure(Exception(errorMsg))
            }
        } catch (e: Exception) {
            Result.failure(e)
        }
    }
    
    private suspend fun saveTokens(accessToken: String, userId: String) {
        context.dataStore.edit { prefs ->
            prefs[PrefsKeys.ACCESS_TOKEN] = accessToken
            prefs[PrefsKeys.USER_ID] = userId
        }
    }

    private suspend fun syncCurrentUserFromNetwork(): Result<User> {
        return try {
            val response = authApi.getCurrentUser()
            if (response.isSuccessful && response.body() != null) {
                val dto = response.body()!!
                val remoteUser = User(
                    id = dto.id,
                    email = dto.email,
                    displayName = dto.username,
                    avatarUrl = dto.avatarUrl
                )
                upsertCurrentUser(remoteUser)
                Result.success(remoteUser)
            } else {
                val errorMsg = response.errorBody()?.string()?.takeIf { it.isNotBlank() }
                    ?: "Failed to load current user"
                Result.failure(Exception(errorMsg))
            }
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    private suspend fun upsertCurrentUser(user: User) {
        val existing = userDao.getById(user.id)
        val mergedUser = if (existing != null) {
            user.copy(
                level = existing.level,
                totalDistanceMeters = existing.totalDistanceMeters,
                totalTimeMillis = existing.totalTimeMillis,
                totalRuns = existing.totalRuns,
                weeklyDistanceMeters = existing.weeklyDistanceMeters,
                monthlyDistanceMeters = existing.monthlyDistanceMeters,
                createdAt = existing.createdAt
            )
        } else {
            user
        }

        if (existing == null) {
            userDao.deleteAll()
            userDao.insert(UserEntity.fromDomain(mergedUser))
        } else {
            userDao.update(UserEntity.fromDomain(mergedUser))
        }
    }

    private suspend fun clearLocalAuthState() {
        context.dataStore.edit { it.clear() }
        userDao.deleteAll()
    }

    private suspend fun <T> executeWithRetry(
        maxAttempts: Int = 3,
        initialDelayMs: Long = 1500,
        block: suspend () -> T
    ): T {
        var attempt = 1
        var delayMs = initialDelayMs

        while (true) {
            try {
                return block()
            } catch (e: Exception) {
                val shouldRetry = e is IOException
                if (!shouldRetry || attempt >= maxAttempts) {
                    throw e
                }
                delay(delayMs)
                delayMs *= 2
                attempt++
            }
        }
    }

}
