package com.smartscheduler.data.local.dao

import androidx.room.Dao
import androidx.room.Delete
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Update
import com.smartscheduler.data.local.entity.ScheduleBlockEntity
import kotlinx.coroutines.flow.Flow

@Dao
interface ScheduleDao {

    @Query("SELECT * FROM schedule_blocks ORDER BY startTime ASC")
    fun getAllBlocks(): Flow<List<ScheduleBlockEntity>>

    @Query("SELECT * FROM schedule_blocks WHERE dayOfWeek = :day ORDER BY startTime ASC")
    fun getBlocksByDay(day: Int): Flow<List<ScheduleBlockEntity>>

    @Query("SELECT * FROM schedule_blocks WHERE startTime >= :start AND endTime <= :end ORDER BY startTime ASC")
    fun getBlocksBetween(start: Long, end: Long): Flow<List<ScheduleBlockEntity>>

    @Query("SELECT * FROM schedule_blocks WHERE id = :id")
    suspend fun getBlockById(id: Long): ScheduleBlockEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertBlock(block: ScheduleBlockEntity): Long

    @Update
    suspend fun updateBlock(block: ScheduleBlockEntity)

    @Delete
    suspend fun deleteBlock(block: ScheduleBlockEntity)

    @Query("SELECT * FROM schedule_blocks WHERE isFixed = 1 ORDER BY startTime ASC")
    fun getFixedBlocks(): Flow<List<ScheduleBlockEntity>>

    @Query("DELETE FROM schedule_blocks WHERE type = :type")
    suspend fun deleteByType(type: String)

    @Query("DELETE FROM schedule_blocks WHERE description LIKE :tag")
    suspend fun deleteImported(tag: String)
}
