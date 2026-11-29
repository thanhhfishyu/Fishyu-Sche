package com.smartscheduler.ui.screens.tasks

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.smartscheduler.data.local.AppDatabase
import com.smartscheduler.data.local.entity.TaskEntity
import com.smartscheduler.data.repository.TaskRepository
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

class TasksViewModel(application: Application) : AndroidViewModel(application) {

    private val db = AppDatabase.getInstance(application)
    private val taskRepository = TaskRepository(db.taskDao())

    private val _selectedCategory = MutableStateFlow<String?>(null)
    val selectedCategory: StateFlow<String?> = _selectedCategory.asStateFlow()

    private val _sortBy = MutableStateFlow("deadline")
    val sortBy: StateFlow<String> = _sortBy.asStateFlow()

    val filteredTasks: StateFlow<List<TaskEntity>> = combine(
        taskRepository.getAllTasks(),
        _selectedCategory,
        _sortBy
    ) { tasks, category, sort ->
        val filtered = if (category == null) tasks else tasks.filter { it.category == category }
        when (sort) {
            "priority" -> filtered.sortedWith(compareBy<TaskEntity> { it.isCompleted }.thenBy { it.priority }.thenBy { it.deadline ?: Long.MAX_VALUE })
            "category" -> filtered.sortedWith(compareBy<TaskEntity> { it.isCompleted }.thenBy { it.category }.thenBy { it.priority })
            else -> filtered.sortedWith(compareBy<TaskEntity> { it.isCompleted }.thenBy { it.deadline ?: Long.MAX_VALUE }.thenBy { it.priority })
        }
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    fun setCategory(category: String?) {
        _selectedCategory.value = category
    }

    fun setSortBy(sort: String) {
        _sortBy.value = sort
    }

    fun addTask(
        title: String,
        description: String,
        category: String,
        priority: Int,
        deadlineMillis: Long?,
        estimatedMinutes: Int
    ) {
        viewModelScope.launch {
            val task = TaskEntity(
                title = title,
                description = description,
                category = category,
                priority = priority,
                deadline = deadlineMillis,
                estimatedMinutes = estimatedMinutes
            )
            taskRepository.insertTask(task)
        }
    }

    fun toggleComplete(task: TaskEntity) {
        viewModelScope.launch {
            taskRepository.updateTask(task.copy(isCompleted = !task.isCompleted))
        }
    }

    fun deleteTask(task: TaskEntity) {
        viewModelScope.launch {
            taskRepository.deleteTask(task)
        }
    }

    private val _planning = MutableStateFlow(false)
    val planning: StateFlow<Boolean> = _planning.asStateFlow()

    /** Cho AI xếp toàn bộ việc chưa xong vào chỗ trống trong lịch 7 ngày tới. */
    fun planWithAI() {
        if (_planning.value) return
        viewModelScope.launch {
            _planning.value = true
            val ctx = getApplication<Application>()
            val msg = com.smartscheduler.ai.AIPlanner.planTasks(ctx).fold(
                onSuccess = { "Đã xếp ${it.count} buổi vào Lịch trình (màu san hô)" },
                onFailure = { it.message ?: "AI chưa xếp được, thử lại nhé" }
            )
            android.widget.Toast.makeText(ctx, msg, android.widget.Toast.LENGTH_LONG).show()
            _planning.value = false
        }
    }
}
