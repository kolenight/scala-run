package com.runsocial.app.data.remote.api

import com.runsocial.app.data.remote.dto.AuthResponse
import com.runsocial.app.data.remote.dto.ChangePasswordRequest
import com.runsocial.app.data.remote.dto.ChangePhotoRequest
import com.runsocial.app.data.remote.dto.LoginRequest
import com.runsocial.app.data.remote.dto.RegisterRequest
import com.runsocial.app.data.remote.dto.UpdateEmailRequest
import com.runsocial.app.data.remote.dto.ForgotPasswordRequest
import com.runsocial.app.data.remote.dto.VerifyCodeRequest
import com.runsocial.app.data.remote.dto.ResetPasswordRequest
import okhttp3.ResponseBody
import retrofit2.Response
import retrofit2.http.Body
import retrofit2.http.POST

interface AuthApi {
    @POST("api/auth/register")
    suspend fun register(@Body request: RegisterRequest): Response<AuthResponse>

    @POST("api/auth/login")
    suspend fun login(@Body request: LoginRequest): Response<AuthResponse>

    @POST("api/auth/change-password")
    suspend fun changePassword(@Body request: ChangePasswordRequest): Response<ResponseBody>

    @POST("api/auth/update-email")
    suspend fun updateEmail(@Body request: UpdateEmailRequest): Response<ResponseBody>

    @POST("api/auth/change-photo")
    suspend fun changePhoto(@Body request: ChangePhotoRequest): Response<ResponseBody>

    @POST("api/auth/forgot-password")
    suspend fun forgotPassword(@Body request: ForgotPasswordRequest): Response<ResponseBody>

    @POST("api/auth/verify-code")
    suspend fun verifyCode(@Body request: VerifyCodeRequest): Response<ResponseBody>

    @POST("api/auth/reset-password")
    suspend fun resetPassword(@Body request: ResetPasswordRequest): Response<ResponseBody>
}
