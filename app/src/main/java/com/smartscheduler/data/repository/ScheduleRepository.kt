package com.smartscheduler.data.repository

import com.smartscheduler.data.local.dao.ScheduleDao
import com.smartscheduler.data.local.entity.ScheduleBlockEntity
import kotlinx.coroutines.flow.Flow

class ScheduleRepository(private val scheduleDao: ScheduleDao) {

    fun getAllBlocks(): Flow<List<ScheduleBlockEntity>> = scheduleDao.getAllBlocks()

    fun getBlocksByDay(day: Int): Flow<List<ScheduleBlockEntity>> =
        scheduleDao.getBlocksByDay(day)

    fun getBlocksBetween(start: Long, end: Long): Flow<List<ScheduleBlockEntity>> =
        scheduleDao.getBlocksBetween(start, end)

    suspend fun getBlockById(id: Long): ScheduleBlockEntity? = scheduleDao.getBlockById(id)

    suspend fun insertBlock(block: ScheduleBlockEntity): Long = scheduleDao.insertBlock(block)

    suspend fun updateBlock(block: ScheduleBlockEntity) = scheduleDao.updateBlock(block)

    suspend fun deleteBlock(block: ScheduleBlockEntity) = scheduleDao.deleteBlock(block)

    fun getFixedBlocks(): Flow<List<ScheduleBlockEntity>> = scheduleDao.getFixedBlocks()
}
