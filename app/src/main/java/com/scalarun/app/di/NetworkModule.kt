package com.scalarun.app.di

import com.scalarun.app.BuildConfig
import com.scalarun.app.data.remote.api.AuthApi
import com.scalarun.app.data.remote.api.RunApi
import com.scalarun.app.data.remote.api.SocialApi
import dagger.Module
import dagger.Provides
import dagger.hilt.InstallIn
import dagger.hilt.components.SingletonComponent
import okhttp3.OkHttpClient
import okhttp3.logging.HttpLoggingInterceptor
import retrofit2.Retrofit
import retrofit2.converter.gson.GsonConverterFactory
import kotlinx.coroutines.runBlocking
import okhttp3.Interceptor
import java.util.concurrent.TimeUnit
import javax.inject.Provider
import javax.inject.Singleton

@Module
@InstallIn(SingletonComponent::class)
object NetworkModule {

    // Use 10.0.2.2 for Android Emulator to access localhost of the host machine
    private const val BASE_URL = "https://scala-run-production.up.railway.app/"

    @Provides
    @Singleton
    fun provideLoggingInterceptor(): HttpLoggingInterceptor {
        return HttpLoggingInterceptor().apply {
            level = if (BuildConfig.DEBUG) {
                HttpLoggingInterceptor.Level.BODY
            } else {
                HttpLoggingInterceptor.Level.NONE
            }
        }
    }

    @Provides
    @Singleton
    fun provideAuthInterceptor(authRepositoryProvider: Provider<com.scalarun.app.domain.repository.AuthRepository>): Interceptor {
        return Interceptor { chain ->
            val token = runBlocking { 
                try {
                    authRepositoryProvider.get().getAuthToken()
                } catch (e: Exception) {
                    null
                }
            }
            val path = chain.request().url.encodedPath
            val needsAuth = token != null && (
                !path.contains("auth") ||
                    path.contains("change-password") ||
                    path.contains("update-email") ||
                    path.contains("change-photo") ||
                    path.contains("upload-photo") ||
                    path.contains("logout")
                )

            val request = if (needsAuth) {
                chain.request().newBuilder()
                    .addHeader("Authorization", "Bearer $token")
                    .build()
            } else {
                chain.request()
            }
            chain.proceed(request)
        }
    }

    @Provides
    @Singleton
    fun provideOkHttpClient(
        loggingInterceptor: HttpLoggingInterceptor,
        authInterceptor: Interceptor
    ): OkHttpClient {
        return OkHttpClient.Builder()
            .addInterceptor(authInterceptor)
            .addInterceptor(loggingInterceptor)
            .connectTimeout(30, TimeUnit.SECONDS)
            .readTimeout(30, TimeUnit.SECONDS)
            .writeTimeout(30, TimeUnit.SECONDS)
            .build()
    }

    @Provides
    @Singleton
    fun provideRetrofit(okHttpClient: OkHttpClient): Retrofit {
        return Retrofit.Builder()
            .baseUrl(BASE_URL)
            .client(okHttpClient)
            .addConverterFactory(GsonConverterFactory.create())
            .build()
    }

    @Provides
    @Singleton
    fun provideAuthApi(retrofit: Retrofit): AuthApi = retrofit.create(AuthApi::class.java)

    @Provides
    @Singleton
    fun provideRunApi(retrofit: Retrofit): RunApi = retrofit.create(RunApi::class.java)

    @Provides
    @Singleton
    fun provideSocialApi(retrofit: Retrofit): SocialApi = retrofit.create(SocialApi::class.java)

    @Provides
    @Singleton
    fun provideGson(): com.google.gson.Gson {
        return com.google.gson.Gson()
    }

    @Provides
    @Singleton
    fun provideFriendsApi(retrofit: Retrofit): com.scalarun.app.data.remote.api.FriendsApi = 
        retrofit.create(com.scalarun.app.data.remote.api.FriendsApi::class.java)

    @Provides
    @Singleton
    fun provideGhostApi(retrofit: Retrofit): com.scalarun.app.data.remote.api.GhostApi =
        retrofit.create(com.scalarun.app.data.remote.api.GhostApi::class.java)

    @Provides
    @Singleton
    fun provideFriendsRepository(friendsApi: com.scalarun.app.data.remote.api.FriendsApi): com.scalarun.app.domain.repository.FriendsRepository =
        com.scalarun.app.data.repository.FriendsRepositoryImpl(friendsApi)
}
