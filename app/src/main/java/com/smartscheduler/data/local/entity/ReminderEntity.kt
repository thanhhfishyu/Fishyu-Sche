package com.smartscheduler.data.local.entity

import androidx.room.Entity
import androidx.room.PrimaryKey

@Entity(tableName = "reminders")
data class ReminderEntity(
    @PrimaryKey(autoGenerate = true)
    val id: Long = 0,
    val title: String,
    val message: String = "",
    val type: String = "quick", // quick, deadline, recurring
    val triggerTime: Long,
    val isActive: Boolean = true,
    val repeatInterval: Long? = null,
    val icon: String = "default", // drink_water, umbrella, pet, medicine, exercise, book
    val createdAt: Long = System.currentTimeMillis()
)
