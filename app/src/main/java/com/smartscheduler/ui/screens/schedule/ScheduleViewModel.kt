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

    val allBlocks: StateFlow<List<ScheduleBlockEntity>> = scheduleRepository.getAllBlocks()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    /** Kết quả gần nhất của quét ảnh / AI xếp lịch, hiện trong bảng dưới. */
    private val _status = MutableStateFlow("")
    val status: StateFlow<String> = _status.asStateFlow()

    fun importFromImage(uri: android.net.Uri) {
        viewModelScope.launch {
            _isLoading.value = true
            _status.value = ""
            com.smartscheduler.ai.AIPlanner.importTimetable(getApplication(), uri)
                .onSuccess { _status.value = "### Đã quét xong\nThêm **$it buổi học** vào lịch cố định (đọc chữ trên máy, không dùng AI). Lịch tự thêm của bạn vẫn giữ nguyên. Kiểm tra lại từng ngày ở dải tuần phía trên." }
                .onFailure { _status.value = "⚠️ " + friendly(it) }
            _isLoading.value = false
        }
    }

    fun planWithAI() {
        viewModelScope.launch {
            _isLoading.value = true
            _status.value = ""
            com.smartscheduler.ai.AIPlanner.planTasks(getApplication())
                .onSuccess { _status.value = "### Đã xếp ${it.count} buổi làm việc\n${it.summary}\n\nCác buổi màu **san hô** trên lịch là do AI xếp. Bấm vào từng buổi để xem lý do." }
                .onFailure { _status.value = "⚠️ " + friendly(it) }
            _isLoading.value = false
        }
    }

    private fun friendly(e: Throwable): String = when {
        e is retrofit2.HttpException && e.code() == 429 -> "Hết lượt miễn phí, thử lại sau ít phút."
        e is retrofit2.HttpException && e.code() in 400..403 -> "Key không đúng hoặc model không hỗ trợ."
        e is retrofit2.HttpException -> "Máy chủ AI báo lỗi ${e.code()}."
        e is java.net.SocketTimeoutException || e is java.io.InterruptedIOException -> "AI trả lời quá lâu (hết thời gian chờ), thử lại nhé."
        e is java.net.UnknownHostException -> "Không kết nối được mạng."
        e is java.io.IOException -> "Lỗi kết nối: ${e.javaClass.simpleName} ${e.message.orEmpty()}".trim()
        e is com.google.gson.JsonParseException || e is IllegalStateException && e.message == null -> "AI trả về sai định dạng, thử lại nhé."
        else -> e.message ?: "Lỗi không xác định"
    }

    val planNotes: StateFlow<String> = userPreferences.planNotes
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), "")

    fun planWithNotes(notes: String) {
        viewModelScope.launch {
            userPreferences.savePlanNotes(notes.trim())
            planWithAI()
        }
    }

    /** Sửa ngày/giờ một buổi. Buổi do AI xếp sau khi sửa sẽ được khoá, lần xếp sau giữ nguyên. */
    fun editBlock(block: ScheduleBlockEntity, day: Int, start: String, end: String): Boolean {
        fun parse(t: String): Long? {
            val m = Regex("^(\\d{1,2})[:h.](\\d{2})$").find(t.trim()) ?: return null
            val h = m.groupValues[1].toInt(); val mi = m.groupValues[2].toInt()
            if (h > 23 || mi > 59) return null
            return Calendar.getInstance().apply {
                set(Calendar.HOUR_OF_DAY, h); set(Calendar.MINUTE, mi); set(Calendar.SECOND, 0); set(Calendar.MILLISECOND, 0)
            }.timeInMillis
        }
        val s = parse(start) ?: return false
        val e = parse(end) ?: return false
        if (e <= s) return false
        viewModelScope.launch {
            db.scheduleDao().updateBlock(
                block.copy(
                    dayOfWeek = day, startTime = s, endTime = e,
                    type = if (block.type == com.smartscheduler.ai.AIPlanner.TYPE_PLAN) com.smartscheduler.ai.AIPlanner.TYPE_PLAN_LOCKED else block.type
                )
            )
        }
        return true
    }

    /** Kéo thả: dời buổi sang giờ mới, giữ nguyên độ dài. */
    fun moveBlock(block: ScheduleBlockEntity, startMin: Int) {
        val dur = com.smartscheduler.ai.AIPlanner.minutes(block.endTime) - com.smartscheduler.ai.AIPlanner.minutes(block.startTime)
        fun f(m: Int) = "%02d:%02d".format(m / 60, m % 60)
        editBlock(block, block.dayOfWeek, f(startMin), f(startMin + dur))
    }
}
