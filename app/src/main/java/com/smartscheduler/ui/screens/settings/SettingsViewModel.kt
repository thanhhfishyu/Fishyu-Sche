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
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), "groq")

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

    private fun saved(msg: String) =
        android.widget.Toast.makeText(appContext, msg, android.widget.Toast.LENGTH_SHORT).show()

    fun saveGoogleAiKey(key: String, notify: Boolean = true) {
        viewModelScope.launch { prefs.saveGoogleAiKey(key.trim()); if (notify) saved("Đã lưu key Google AI") }
    }

    fun saveGroqKey(key: String, notify: Boolean = true) {
        viewModelScope.launch { prefs.saveGroqKey(key.trim()); if (notify) saved("Đã lưu key Groq") }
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
        viewModelScope.launch { prefs.saveUserName(name); saved("Đã lưu tên") }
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
                    onFailure = { "❌ " + friendlyError(it) }
                )
            } finally {
                _isTesting.value = false
            }
        }
    }

    private fun friendlyError(e: Throwable): String = when {
        e is retrofit2.HttpException && e.code() in listOf(400, 401, 403) -> "Key không đúng hoặc chưa được bật quyền dùng API."
        e is retrofit2.HttpException && e.code() == 404 -> "Không tìm thấy model AI, hãy cập nhật app."
        e is retrofit2.HttpException && e.code() == 429 -> "Đã hết lượt miễn phí, thử lại sau ít phút."
        e is retrofit2.HttpException -> "Máy chủ AI báo lỗi ${e.code()}, thử lại sau."
        e is java.net.SocketTimeoutException || e is java.io.InterruptedIOException -> "AI trả lời quá lâu (hết thời gian chờ), thử lại nhé."
        e is java.net.UnknownHostException -> "Không kết nối được mạng."
        e is java.io.IOException -> "Lỗi kết nối: ${e.javaClass.simpleName} ${e.message.orEmpty()}".trim()
        else -> e.message ?: "Lỗi không xác định"
    }

    val themeAccent: StateFlow<Int> = prefs.themeAccent.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), 0)
    val themeDim: StateFlow<Int> = prefs.themeDim.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), 35)
    val themeScope: StateFlow<String> = prefs.themeScope.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), "all")
    fun saveThemeAccent(argb: Int) { viewModelScope.launch { prefs.saveThemeAccent(argb) } }
    fun saveThemeDim(p: Int) { viewModelScope.launch { prefs.saveThemeDim(p) } }
    fun saveThemeScope(s: String) { viewModelScope.launch { prefs.saveThemeScope(s) } }

    val alarmStyle: StateFlow<Boolean> = prefs.alarmStyle.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), true)
    val classAlarm: StateFlow<Boolean> = prefs.classAlarm.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), true)
    val classLead: StateFlow<Int> = prefs.classLead.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), 10)
    fun saveAlarmStyle(v: Boolean) { viewModelScope.launch { prefs.saveAlarmStyle(v) } }
    fun saveClassAlarm(v: Boolean) { viewModelScope.launch { prefs.saveClassAlarm(v) } }
    fun saveClassLead(v: Int) { viewModelScope.launch { prefs.saveClassLead(v) } }
}
