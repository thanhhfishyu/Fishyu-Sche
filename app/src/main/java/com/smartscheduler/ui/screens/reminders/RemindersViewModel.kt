package com.smartscheduler.ui.screens.reminders

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.smartscheduler.ai.AIService
import com.smartscheduler.data.local.AppDatabase
import com.smartscheduler.data.local.entity.ReminderEntity
import com.smartscheduler.data.preferences.UserPreferences
import com.smartscheduler.data.repository.ReminderRepository
import com.smartscheduler.notification.NotificationHelper
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import java.util.Calendar

data class QuickReminderPreset(
    val iconKey: String,
    val emoji: String,
    val title: String,
    val message: String,
    val defaultMinutes: Int
)

class RemindersViewModel(application: Application) : AndroidViewModel(application) {

    private val appContext = application.applicationContext
    private val db = AppDatabase.getInstance(application)
    private val reminderRepository = ReminderRepository(db.reminderDao())
    private val userPreferences = UserPreferences(application)

    val allReminders: StateFlow<List<ReminderEntity>> = reminderRepository.getAllReminders()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    private val _aiSuggestions = MutableStateFlow("")
    val aiSuggestions: StateFlow<String> = _aiSuggestions.asStateFlow()

    private val _isAiLoading = MutableStateFlow(false)
    val isAiLoading: StateFlow<Boolean> = _isAiLoading.asStateFlow()

    val quickPresets = listOf(
        QuickReminderPreset("drink_water", "💧", "Uống nước", "Đừng quên uống một cốc nước cho tỉnh táo nhé!", 30),
        QuickReminderPreset("umbrella", "☂️", "Mang ô trước khi ra ngoài", "Kiểm tra thời tiết và mang theo ô/áo mưa!", 15),
        QuickReminderPreset("pet", "🐱", "Cho pet ăn", "Đến giờ cho thú cưng ăn và thay nước rồi!", 120),
        QuickReminderPreset("medicine", "💊", "Uống thuốc / Vitamin", "Nhớ uống thuốc đúng giờ để giữ sức khỏe.", 60),
        QuickReminderPreset("exercise", "🏃", "Đứng dậy vận động", "Giãn cơ 5 phút sau khi ngồi học lâu nào!", 45),
        QuickReminderPreset("book", "📖", "Chuẩn bị bài vở", "Kiểm tra sách vở, laptop trước khi lên giảng đường.", 30)
    )

    fun addReminder(title: String, message: String, minutesFromNow: Int, icon: String = "default") {
        viewModelScope.launch {
            val triggerTime = System.currentTimeMillis() + minutesFromNow.coerceAtLeast(1) * 60_000L
            val entity = ReminderEntity(
                title = title,
                message = message,
                type = "quick",
                triggerTime = triggerTime,
                isActive = true,
                icon = icon
            )
            val id = reminderRepository.insertReminder(entity)
            NotificationHelper.scheduleReminder(
                context = appContext,
                reminderId = id,
                title = title,
                message = message.ifBlank { "Nhắc nhở từ SmartScheduler" },
                triggerTime = triggerTime
            )
        }
    }

    fun toggleReminder(reminder: ReminderEntity, isActive: Boolean) {
        viewModelScope.launch {
            val updated = reminder.copy(isActive = isActive)
            reminderRepository.updateReminder(updated)
            if (isActive && updated.triggerTime > System.currentTimeMillis()) {
                NotificationHelper.scheduleReminder(
                    context = appContext,
                    reminderId = updated.id,
                    title = updated.title,
                    message = updated.message,
                    triggerTime = updated.triggerTime
                )
            } else {
                NotificationHelper.cancelReminder(appContext, updated.id)
            }
        }
    }

    fun deleteReminder(reminder: ReminderEntity) {
        viewModelScope.launch {
            NotificationHelper.cancelReminder(appContext, reminder.id)
            reminderRepository.deleteReminder(reminder)
        }
    }

    fun requestAISuggestions() {
        viewModelScope.launch {
            _isAiLoading.value = true
            try {
                val providerName = userPreferences.preferredAiProvider.first()
                val googleKey = userPreferences.googleAiKey.first()
                val groqKey = userPreferences.groqKey.first()

                val provider = AIService.createProvider(providerName, googleKey, groqKey)
                val aiService = AIService(provider)

                val currentHour = Calendar.getInstance().get(Calendar.HOUR_OF_DAY)
                val existingTitles = allReminders.value.map { it.title }
                val result = aiService.generateSmartReminders(currentHour, existingTitles)

                _aiSuggestions.value = result.getOrElse { err ->
                    "⚠️ ${err.message ?: "Không thể lấy gợi ý AI. Hãy kiểm tra API key."}"
                }
            } finally {
                _isAiLoading.value = false
            }
        }
    }
}
