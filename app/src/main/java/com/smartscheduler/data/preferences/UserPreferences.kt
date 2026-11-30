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
        val THEME_ACCENT = intPreferencesKey("theme_accent")       // 0 = lấy từ ảnh / mặc định
        val THEME_DIM = intPreferencesKey("theme_dim")             // độ tối phủ lên ảnh, 0..80 (%)
        val THEME_SCOPE = stringPreferencesKey("theme_scope")
        val PLAN_NOTES = stringPreferencesKey("plan_notes")
        val ALARM_STYLE = booleanPreferencesKey("alarm_style")        // true: chuông báo thức toàn màn hình
        val CLASS_ALARM = booleanPreferencesKey("class_alarm")        // báo trước mỗi buổi trong lịch
        val CLASS_LEAD = intPreferencesKey("class_alarm_lead")        // báo trước bao nhiêu phút        // ghi chú bạn dặn AI khi xếp lịch      // "all" | "header"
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
        preferences[PREFERRED_AI_PROVIDER] ?: "groq"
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

    val themeAccent: Flow<Int> = context.dataStore.data.map { it[THEME_ACCENT] ?: 0 }
    val themeDim: Flow<Int> = context.dataStore.data.map { it[THEME_DIM] ?: 35 }
    val themeScope: Flow<String> = context.dataStore.data.map { it[THEME_SCOPE] ?: "all" }

    suspend fun saveThemeAccent(argb: Int) { context.dataStore.edit { it[THEME_ACCENT] = argb } }
    suspend fun saveThemeDim(percent: Int) { context.dataStore.edit { it[THEME_DIM] = percent } }
    suspend fun saveThemeScope(scope: String) { context.dataStore.edit { it[THEME_SCOPE] = scope } }

    val planNotes: Flow<String> = context.dataStore.data.map { it[PLAN_NOTES] ?: "" }
    suspend fun savePlanNotes(notes: String) { context.dataStore.edit { it[PLAN_NOTES] = notes } }

    val alarmStyle: Flow<Boolean> = context.dataStore.data.map { it[ALARM_STYLE] ?: true }
    val classAlarm: Flow<Boolean> = context.dataStore.data.map { it[CLASS_ALARM] ?: true }
    val classLead: Flow<Int> = context.dataStore.data.map { it[CLASS_LEAD] ?: 10 }
    suspend fun saveAlarmStyle(v: Boolean) { context.dataStore.edit { it[ALARM_STYLE] = v } }
    suspend fun saveClassAlarm(v: Boolean) { context.dataStore.edit { it[CLASS_ALARM] = v } }
    suspend fun saveClassLead(v: Int) { context.dataStore.edit { it[CLASS_LEAD] = v } }
}
