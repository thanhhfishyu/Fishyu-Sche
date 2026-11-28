package com.smartscheduler.ui.screens.schedule

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.smartscheduler.ai.AIService
import com.smartscheduler.data.local.AppDatabase
import com.smartscheduler.data.local.entity.ScheduleBlockEntity
import com.smartscheduler.data.preferences.UserPreferences
import com.smartscheduler.data.repository.ScheduleRepository
import com.smartscheduler.data.repository.TaskRepository
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import java.util.Calendar

@OptIn(ExperimentalCoroutinesApi::class)
class ScheduleViewModel(application: Application) : AndroidViewModel(application) {

    private val db = AppDatabase.getInstance(application)
    private val scheduleRepository = ScheduleRepository(db.scheduleDao())
    private val taskRepository = TaskRepository(db.taskDao())
    private val userPreferences = UserPreferences(application)

    private val _selectedDay = MutableStateFlow(Calendar.getInstance().get(Calendar.DAY_OF_WEEK) - 1)
    val selectedDay: StateFlow<Int> = _selectedDay.asStateFlow()

    val dayBlocks: StateFlow<List<ScheduleBlockEntity>> = _selectedDay
        .flatMapLatest { day -> scheduleRepository.getBlocksByDay(day) }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    private val _aiSuggestion = MutableStateFlow("")
    val aiSuggestion: StateFlow<String> = _aiSuggestion.asStateFlow()

    private val _isLoading = MutableStateFlow(false)
    val isLoading: StateFlow<Boolean> = _isLoading.asStateFlow()

    fun selectDay(day: Int) {
        _selectedDay.value = day
    }

    fun addBlock(
        title: String,
        description: String,
        type: String,
        startHour: Int,
        startMinute: Int,
        endHour: Int,
        endMinute: Int,
        location: String,
        colorHex: String,
        isFixed: Boolean
    ) {
        viewModelScope.launch {
            val calStart = Calendar.getInstance().apply {
                set(Calendar.HOUR_OF_DAY, startHour)
                set(Calendar.MINUTE, startMinute)
                set(Calendar.SECOND, 0)
            }
            val calEnd = Calendar.getInstance().apply {
                set(Calendar.HOUR_OF_DAY, endHour)
                set(Calendar.MINUTE, endMinute)
                set(Calendar.SECOND, 0)
            }

            val block = ScheduleBlockEntity(
                title = title,
                description = description,
                startTime = calStart.timeInMillis,
                endTime = calEnd.timeInMillis,
                dayOfWeek = _selectedDay.value,
                type = type,
                color = colorHex,
                location = location,
                isFixed = isFixed
            )
            scheduleRepository.insertBlock(block)
        }
    }

    fun deleteBlock(block: ScheduleBlockEntity) {
        viewModelScope.launch {
            scheduleRepository.deleteBlock(block)
        }
    }

    fun requestAISuggestion() {
        viewModelScope.launch {
            _isLoading.value = true
            try {
                val providerName = userPreferences.preferredAiProvider.first()
                val googleKey = userPreferences.googleAiKey.first()
                val groqKey = userPreferences.groqKey.first()

                val provider = AIService.createProvider(providerName, googleKey, groqKey)
                val aiService = AIService(provider)

                val tasks = taskRepository.getActiveTasks().first()
                val allBlocks = scheduleRepository.getAllBlocks().first()

                val result = aiService.suggestSchedule(tasks, allBlocks)
                _aiSuggestion.value = result.getOrElse { err ->
                    "⚠️ ${err.message ?: "Không thể tạo gợi ý. Vui lòng kiểm tra API key trong Cài đặt."}"
                }
            } finally {
                _isLoading.value = false
            }
        }
    }
}
