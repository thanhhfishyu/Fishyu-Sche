package com.smartscheduler.data.preferences

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

private val Context.dataStore: DataStore<Preferences> by preferencesDataStore(name = "user_preferences")

class UserPreferences(private val context: Context) {

    companion object {
        val GOOGLE_AI_KEY = stringPreferencesKey("google_ai_key")
        val GROQ_KEY = stringPreferencesKey("groq_key")
        val SELECTED_THEME = stringPreferencesKey("selected_theme")
        val CUSTOM_THEME_IMAGE_URI = stringPreferencesKey("custom_theme_image_uri")
        val NOTIFICATIONS_ENABLED = booleanPreferencesKey("notifications_enabled")
        val DEADLINE_REMINDER_MINUTES = intPreferencesKey("deadline_reminder_minutes")
        val PREFERRED_AI_PROVIDER = stringPreferencesKey("preferred_ai_provider")
        val USER_NAME = stringPreferencesKey("user_name")
    }

    val googleAiKey: Flow<String> = context.dataStore.data.map { preferences ->
        preferences[GOOGLE_AI_KEY] ?: ""
    }

    val groqKey: Flow<String> = context.dataStore.data.map { preferences ->
        preferences[GROQ_KEY] ?: ""
    }

    val selectedTheme: Flow<String> = context.dataStore.data.map { preferences ->
        preferences[SELECTED_THEME] ?: "light"
    }

    val customThemeImageUri: Flow<String> = context.dataStore.data.map { preferences ->
        preferences[CUSTOM_THEME_IMAGE_URI] ?: ""
    }

    val notificationsEnabled: Flow<Boolean> = context.dataStore.data.map { preferences ->
        preferences[NOTIFICATIONS_ENABLED] ?: true
    }

    val deadlineReminderMinutes: Flow<Int> = context.dataStore.data.map { preferences ->
        preferences[DEADLINE_REMINDER_MINUTES] ?: 30
    }

    val preferredAiProvider: Flow<String> = context.dataStore.data.map { preferences ->
        preferences[PREFERRED_AI_PROVIDER] ?: "google"
    }

    val userName: Flow<String> = context.dataStore.data.map { preferences ->
        preferences[USER_NAME] ?: ""
    }

    suspend fun saveGoogleAiKey(key: String) {
        context.dataStore.edit { preferences ->
            preferences[GOOGLE_AI_KEY] = key
        }
    }

    suspend fun saveGroqKey(key: String) {
        context.dataStore.edit { preferences ->
            preferences[GROQ_KEY] = key
        }
    }

    suspend fun saveSelectedTheme(theme: String) {
        context.dataStore.edit { preferences ->
            preferences[SELECTED_THEME] = theme
        }
    }

    suspend fun saveCustomThemeImageUri(uri: String) {
        context.dataStore.edit { preferences ->
            preferences[CUSTOM_THEME_IMAGE_URI] = uri
        }
    }

    suspend fun saveNotificationsEnabled(enabled: Boolean) {
        context.dataStore.edit { preferences ->
            preferences[NOTIFICATIONS_ENABLED] = enabled
        }
    }

    suspend fun saveDeadlineReminderMinutes(minutes: Int) {
        context.dataStore.edit { preferences ->
            preferences[DEADLINE_REMINDER_MINUTES] = minutes
        }
    }

    suspend fun savePreferredAiProvider(provider: String) {
        context.dataStore.edit { preferences ->
            preferences[PREFERRED_AI_PROVIDER] = provider
        }
    }

    suspend fun saveUserName(name: String) {
        context.dataStore.edit { preferences ->
            preferences[USER_NAME] = name
        }
    }
}
