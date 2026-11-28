package com.smartscheduler.ui.screens.settings

import android.app.Application
import android.net.Uri
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.smartscheduler.ai.AIService
import com.smartscheduler.ai.GoogleAIProvider
import com.smartscheduler.ai.GroqProvider
import com.smartscheduler.data.preferences.UserPreferences
import com.smartscheduler.theme.ThemeManager
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

class SettingsViewModel(application: Application) : AndroidViewModel(application) {

    private val appContext = application.applicationContext
    private val prefs = UserPreferences(application)

    val googleAiKey: StateFlow<String> = prefs.googleAiKey
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), "")

    val groqKey: StateFlow<String> = prefs.groqKey
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), "")

    val preferredAiProvider: StateFlow<String> = prefs.preferredAiProvider
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), "google")

    val selectedTheme: StateFlow<String> = prefs.selectedTheme
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), "light")

    val customThemeImageUri: StateFlow<String> = prefs.customThemeImageUri
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), "")

    val notificationsEnabled: StateFlow<Boolean> = prefs.notificationsEnabled
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), true)

    val deadlineReminderMinutes: StateFlow<Int> = prefs.deadlineReminderMinutes
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), 30)

    val userName: StateFlow<String> = prefs.userName
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), "")

    private val _testStatus = MutableStateFlow("")
    val testStatus: StateFlow<String> = _testStatus.asStateFlow()

    private val _isTesting = MutableStateFlow(false)
    val isTesting: StateFlow<Boolean> = _isTesting.asStateFlow()

    private val _extractedColors = MutableStateFlow<ThemeManager.ExtractedColors?>(null)
    val extractedColors: StateFlow<ThemeManager.ExtractedColors?> = _extractedColors.asStateFlow()

    fun saveGoogleAiKey(key: String) {
        viewModelScope.launch { prefs.saveGoogleAiKey(key.trim()) }
    }

    fun saveGroqKey(key: String) {
        viewModelScope.launch { prefs.saveGroqKey(key.trim()) }
    }

    fun savePreferredProvider(provider: String) {
        viewModelScope.launch { prefs.savePreferredAiProvider(provider) }
    }

    fun saveSelectedTheme(theme: String) {
        viewModelScope.launch { prefs.saveSelectedTheme(theme) }
    }

    fun saveCustomThemeImage(uri: Uri) {
        viewModelScope.launch {
            prefs.saveCustomThemeImageUri(uri.toString())
            prefs.saveSelectedTheme("custom")
            _extractedColors.value = ThemeManager.extractColorsFromImage(appContext, uri)
        }
    }

    fun refreshExtractedColors(uriString: String) {
        if (uriString.isBlank()) return
        viewModelScope.launch {
            _extractedColors.value = ThemeManager.extractColorsFromImage(appContext, Uri.parse(uriString))
        }
    }

    fun saveNotificationsEnabled(enabled: Boolean) {
        viewModelScope.launch { prefs.saveNotificationsEnabled(enabled) }
    }

    fun saveDeadlineReminderMinutes(minutes: Int) {
        viewModelScope.launch { prefs.saveDeadlineReminderMinutes(minutes) }
    }

    fun saveUserName(name: String) {
        viewModelScope.launch { prefs.saveUserName(name) }
    }

    fun testApiConnection(providerName: String, key: String) {
        viewModelScope.launch {
            _isTesting.value = true
            _testStatus.value = "Đang kiểm tra kết nối..."
            try {
                val provider = if (providerName == "groq") {
                    GroqProvider(key)
                } else {
                    GoogleAIProvider(key)
                }
                val result = AIService(provider).testConnection()
                _testStatus.value = result.fold(
                    onSuccess = { "✅ $it" },
                    onFailure = { "❌ Lỗi: ${it.message ?: "Không xác định"}" }
                )
            } finally {
                _isTesting.value = false
            }
        }
    }
}
