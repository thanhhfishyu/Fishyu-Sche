package com.smartscheduler.data.repository

import com.smartscheduler.data.local.dao.ReminderDao
import com.smartscheduler.data.local.entity.ReminderEntity
import kotlinx.coroutines.flow.Flow

class ReminderRepository(private val reminderDao: ReminderDao) {

    fun getActiveReminders(): Flow<List<ReminderEntity>> = reminderDao.getActiveReminders()

    fun getAllReminders(): Flow<List<ReminderEntity>> = reminderDao.getAllReminders()

    suspend fun getReminderById(id: Long): ReminderEntity? = reminderDao.getReminderById(id)

    fun getRemindersByType(type: String): Flow<List<ReminderEntity>> =
        reminderDao.getRemindersByType(type)

    suspend fun insertReminder(reminder: ReminderEntity): Long =
        reminderDao.insertReminder(reminder)

    suspend fun updateReminder(reminder: ReminderEntity) = reminderDao.updateReminder(reminder)

    suspend fun deleteReminder(reminder: ReminderEntity) = reminderDao.deleteReminder(reminder)

    suspend fun deactivateReminder(id: Long) = reminderDao.deactivateReminder(id)
}
