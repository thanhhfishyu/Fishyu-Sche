package com.smartscheduler.data.repository

import com.smartscheduler.data.local.dao.TaskDao
import com.smartscheduler.data.local.entity.TaskEntity
import kotlinx.coroutines.flow.Flow

class TaskRepository(private val taskDao: TaskDao) {

    fun getAllTasks(): Flow<List<TaskEntity>> = taskDao.getAllTasks()

    fun getActiveTasks(): Flow<List<TaskEntity>> = taskDao.getActiveTasks()

    fun getTasksByCategory(category: String): Flow<List<TaskEntity>> =
        taskDao.getTasksByCategory(category)

    fun getUpcomingDeadlines(timestamp: Long): Flow<List<TaskEntity>> =
        taskDao.getUpcomingDeadlines(timestamp)

    suspend fun getTaskById(id: Long): TaskEntity? = taskDao.getTaskById(id)

    suspend fun insertTask(task: TaskEntity): Long = taskDao.insertTask(task)

    suspend fun updateTask(task: TaskEntity) = taskDao.updateTask(task)

    suspend fun deleteTask(task: TaskEntity) = taskDao.deleteTask(task)

    fun getUnscheduledTasks(): Flow<List<TaskEntity>> = taskDao.getUnscheduledTasks()

    fun getCompletedCount(): Flow<Int> = taskDao.getCompletedCount()

    fun getPendingCount(): Flow<Int> = taskDao.getPendingCount()

    fun getTasksWithDeadlineBetween(start: Long, end: Long): Flow<List<TaskEntity>> =
        taskDao.getTasksWithDeadlineBetween(start, end)
}
