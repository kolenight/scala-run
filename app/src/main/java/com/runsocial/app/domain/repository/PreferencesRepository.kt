package com.runsocial.app.domain.repository

import kotlinx.coroutines.flow.Flow

enum class AppTheme {
    LIGHT, DARK, SYSTEM
}

interface PreferencesRepository {
    fun getTheme(): Flow<AppTheme>
    suspend fun setTheme(theme: AppTheme)
    
    fun getLanguage(): Flow<String>
    suspend fun setLanguage(languageCode: String)

    fun getSeenMeetingIds(): Flow<Set<String>>
    suspend fun saveSeenMeetingIds(ids: Set<String>)

    fun getSeenInviteIds(): Flow<Set<String>>
    suspend fun saveSeenInviteIds(ids: Set<String>)
}
