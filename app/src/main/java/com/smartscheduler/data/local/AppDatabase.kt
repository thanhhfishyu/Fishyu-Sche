package com.smartscheduler.data.local

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase
import com.smartscheduler.data.local.dao.ReminderDao
import com.smartscheduler.data.local.dao.ScheduleDao
import com.smartscheduler.data.local.dao.TaskDao
import com.smartscheduler.data.local.entity.ReminderEntity
import com.smartscheduler.data.local.entity.ScheduleBlockEntity
import com.smartscheduler.data.local.entity.TaskEntity

@Database(
    entities = [TaskEntity::class, ReminderEntity::class, ScheduleBlockEntity::class],
    version = 1,
    exportSchema = false
)
abstract class AppDatabase : RoomDatabase() {

    abstract fun taskDao(): TaskDao
    abstract fun reminderDao(): ReminderDao
    abstract fun scheduleDao(): ScheduleDao

    companion object {
        @Volatile
        private var INSTANCE: AppDatabase? = null

        fun getInstance(context: Context): AppDatabase {
            return INSTANCE ?: synchronized(this) {
                INSTANCE ?: Room.databaseBuilder(
                    context.applicationContext,
                    AppDatabase::class.java,
                    "smart_scheduler_db"
                )
                    .fallbackToDestructiveMigration()
                    .build()
                    .also { INSTANCE = it }
            }
        }
    }
}
