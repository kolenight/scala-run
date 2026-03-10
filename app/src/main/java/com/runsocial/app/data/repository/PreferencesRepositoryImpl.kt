package com.runsocial.app.data.repository

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.core.stringSetPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import com.runsocial.app.domain.repository.AppTheme
import com.runsocial.app.domain.repository.PreferencesRepository
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import javax.inject.Inject
import javax.inject.Singleton

private val Context.settingsDataStore: DataStore<Preferences> by preferencesDataStore(name = "settings")

@Singleton
class PreferencesRepositoryImpl @Inject constructor(
    @ApplicationContext private val context: Context
) : PreferencesRepository {

    private object Keys {
        val THEME = stringPreferencesKey("app_theme")
        val LANGUAGE = stringPreferencesKey("app_language")
        val SEEN_MEETING_IDS = stringSetPreferencesKey("seen_meeting_ids")
        val SEEN_INVITE_IDS = stringSetPreferencesKey("seen_invite_ids")
    }

    override fun getTheme(): Flow<AppTheme> {
        return context.settingsDataStore.data.map { preferences ->
            val themeName = preferences[Keys.THEME] ?: AppTheme.SYSTEM.name
            try {
                AppTheme.valueOf(themeName)
            } catch (e: Exception) {
                AppTheme.SYSTEM
            }
        }
    }

    override suspend fun setTheme(theme: AppTheme) {
        context.settingsDataStore.edit { preferences ->
            preferences[Keys.THEME] = theme.name
        }
    }

    override fun getLanguage(): Flow<String> {
        return context.settingsDataStore.data.map { preferences ->
            preferences[Keys.LANGUAGE] ?: "ru"
        }
    }

    override suspend fun setLanguage(languageCode: String) {
        context.settingsDataStore.edit { preferences ->
            preferences[Keys.LANGUAGE] = languageCode
        }
    }

    override fun getSeenMeetingIds(): Flow<Set<String>> {
        return context.settingsDataStore.data.map { preferences ->
            preferences[Keys.SEEN_MEETING_IDS] ?: emptySet()
        }
    }

    override suspend fun saveSeenMeetingIds(ids: Set<String>) {
        context.settingsDataStore.edit { preferences ->
            preferences[Keys.SEEN_MEETING_IDS] = ids
        }
    }

    override fun getSeenInviteIds(): Flow<Set<String>> {
        return context.settingsDataStore.data.map { preferences ->
            preferences[Keys.SEEN_INVITE_IDS] ?: emptySet()
        }
    }

    override suspend fun saveSeenInviteIds(ids: Set<String>) {
        context.settingsDataStore.edit { preferences ->
            preferences[Keys.SEEN_INVITE_IDS] = ids
        }
    }
}
