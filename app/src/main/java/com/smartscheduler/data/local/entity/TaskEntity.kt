package com.smartscheduler.data.local.entity

import androidx.room.Entity
import androidx.room.PrimaryKey

@Entity(tableName = "tasks")
data class TaskEntity(
    @PrimaryKey(autoGenerate = true)
    val id: Long = 0,
    val title: String,
    val description: String = "",
    val category: String = "study", // study, work, personal
    val priority: Int = 2, // 1 = high, 2 = medium, 3 = low
    val deadline: Long? = null,
    val estimatedMinutes: Int = 60,
    val isCompleted: Boolean = false,
    val createdAt: Long = System.currentTimeMillis(),
    val scheduledStartTime: Long? = null,
    val scheduledEndTime: Long? = null,
    val recurrence: String? = null, // daily, weekly, monthly, none
    val tags: String = "", // comma separated
    val aiSuggestion: String? = null
)
