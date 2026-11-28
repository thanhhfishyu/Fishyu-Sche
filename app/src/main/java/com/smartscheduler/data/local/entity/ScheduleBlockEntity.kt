package com.smartscheduler.data.local.entity

import androidx.room.Entity
import androidx.room.PrimaryKey

@Entity(tableName = "schedule_blocks")
data class ScheduleBlockEntity(
    @PrimaryKey(autoGenerate = true)
    val id: Long = 0,
    val title: String,
    val description: String = "",
    val startTime: Long,
    val endTime: Long,
    val dayOfWeek: Int = 0, // 0 = Sunday .. 6 = Saturday
    val type: String = "class", // class, study, work, break, personal
    val color: String = "#4CAF50",
    val location: String = "",
    val isFixed: Boolean = false,
    val taskId: Long? = null
)
