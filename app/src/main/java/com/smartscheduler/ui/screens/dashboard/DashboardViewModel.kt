package com.smartscheduler.ui.screens.dashboard

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.smartscheduler.ai.AIService
import com.smartscheduler.data.local.AppDatabase
import com.smartscheduler.data.local.entity.ScheduleBlockEntity
import com.smartscheduler.data.local.entity.TaskEntity
import com.smartscheduler.data.preferences.UserPreferences
import com.smartscheduler.data.repository.ScheduleRepository
import com.smartscheduler.data.repository.TaskRepository
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import java.util.Calendar

class DashboardViewModel(application: Application) : AndroidViewModel(application) {

    private val db = AppDatabase.getInstance(application)
    private val taskRepository = TaskRepository(db.taskDao())
    private val scheduleRepository = ScheduleRepository(db.scheduleDao())
    private val userPreferences = UserPreferences(application)

    private val todayDayOfWeek: Int = Calendar.getInstance().get(Calendar.DAY_OF_WEEK) - 1
    private val next24hTimestamp: Long = System.currentTimeMillis() + 24 * 60 * 60 * 1000L

    val userName: StateFlow<String> = userPreferences.userName
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), "")

    val pendingCount: StateFlow<Int> = taskRepository.getPendingCount()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), 0)

    val completedCount: StateFlow<Int> = taskRepository.getCompletedCount()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), 0)

    val todayBlocks: StateFlow<List<ScheduleBlockEntity>> = scheduleRepository.getBlocksByDay(todayDayOfWeek)
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val upcomingDeadlines: StateFlow<List<TaskEntity>> = taskRepository.getUpcomingDeadlines(next24hTimestamp)
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val activeTasks: StateFlow<List<TaskEntity>> = taskRepository.getActiveTasks()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    private val _aiInsight = MutableStateFlow("")
    val aiInsight: StateFlow<String> = _aiInsight.asStateFlow()

    private val _isAiLoading = MutableStateFlow(false)
    val isAiLoading: StateFlow<Boolean> = _isAiLoading.asStateFlow()

    fun requestAIAnalysis() {
        viewModelScope.launch {
            _isAiLoading.value = true
            try {
                val providerName = userPreferences.preferredAiProvider.first()
                val googleKey = userPreferences.googleAiKey.first()
                val groqKey = userPreferences.groqKey.first()

                val provider = AIService.createProvider(providerName, googleKey, groqKey)
                val aiService = AIService(provider)

                val tasks = activeTasks.value
                val categories = tasks.groupingBy { it.category }.eachCount()

                val result = aiService.analyzeProductivity(
                    completedCount = completedCount.value,
                    pendingCount = pendingCount.value,
                    categories = categories,
                    upcomingDeadlinesCount = upcomingDeadlines.value.size
                )

                _aiInsight.value = result.getOrElse { err ->
                    "⚠️ ${err.message ?: "Không thể kết nối AI. Hãy kiểm tra API key trong Cài đặt."}"
                }
            } finally {
                _isAiLoading.value = false
            }
        }
    }

    fun requestAIScheduleQuick() {
        viewModelScope.launch {
            _isAiLoading.value = true
            try {
                val providerName = userPreferences.preferredAiProvider.first()
                val googleKey = userPreferences.googleAiKey.first()
                val groqKey = userPreferences.groqKey.first()

                val provider = AIService.createProvider(providerName, googleKey, groqKey)
                val aiService = AIService(provider)

                val result = aiService.suggestSchedule(
                    tasks = activeTasks.value,
                    existingBlocks = todayBlocks.value
                )

                _aiInsight.value = result.getOrElse { err ->
                    "⚠️ ${err.message ?: "Không thể gợi ý lịch. Hãy kiểm tra API key trong Cài đặt."}"
                }
            } finally {
                _isAiLoading.value = false
            }
        }
    }

    fun toggleTaskComplete(task: TaskEntity) {
        viewModelScope.launch {
            taskRepository.updateTask(task.copy(isCompleted = !task.isCompleted))
        }
    }

    fun deleteTask(task: TaskEntity) {
        viewModelScope.launch {
            taskRepository.deleteTask(task)
        }
    }
}
