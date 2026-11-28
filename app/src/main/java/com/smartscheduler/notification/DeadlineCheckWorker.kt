package com.smartscheduler.notification

import android.content.Context
import androidx.work.CoroutineWorker
import androidx.work.ExistingPeriodicWorkPolicy
import androidx.work.PeriodicWorkRequestBuilder
import androidx.work.WorkManager
import androidx.work.WorkerParameters
import com.smartscheduler.data.local.AppDatabase
import com.smartscheduler.data.preferences.UserPreferences
import kotlinx.coroutines.flow.first
import java.util.concurrent.TimeUnit

/**
 * Periodically checks for tasks whose deadlines fall within the user-configured
 * reminder window and posts a notification for each approaching deadline.
 */
class DeadlineCheckWorker(
    appContext: Context,
    params: WorkerParameters
) : CoroutineWorker(appContext, params) {

    override suspend fun doWork(): Result {
        val prefs = UserPreferences(applicationContext)
        val notificationsEnabled = prefs.notificationsEnabled.first()
        if (!notificationsEnabled) return Result.success()

        val reminderMinutes = prefs.deadlineReminderMinutes.first().coerceAtLeast(15)
        val db = AppDatabase.getInstance(applicationContext)
        val now = System.currentTimeMillis()
        val windowEnd = now + reminderMinutes * 60 * 1000L

        val approachingTasks = db.taskDao()
            .getTasksWithDeadlineBetween(now, windowEnd)
            .first()
            .filter { !it.isCompleted }

        // Worker chạy mỗi 15 phút; nhớ các deadline đã báo để không báo lặp lại cùng một việc.
        val sent = applicationContext.getSharedPreferences("deadline_notified", Context.MODE_PRIVATE)
        val sentKeys = sent.getStringSet("keys", emptySet()).orEmpty()
            .filter { it.substringAfter(':').toLongOrNull()?.let { d -> d > now } == true }
            .toMutableSet()
        for (task in approachingTasks) {
            val deadline = task.deadline ?: continue
            val key = "${task.id}:$deadline"
            if (!sentKeys.add(key)) continue
            val timeLeft = formatTimeLeftVietnamese(deadline - now)

            NotificationHelper.showDeadlineNotification(
                context = applicationContext,
                taskId = task.id,
                title = "⏰ Deadline sắp đến: ${task.title}",
                timeLeft = timeLeft
            )
        }

        sent.edit().putStringSet("keys", sentKeys).apply()
        return Result.success()
    }

    private fun formatTimeLeftVietnamese(millis: Long): String {
        val totalMinutes = millis / 1000 / 60
        val hours = totalMinutes / 60
        val minutes = totalMinutes % 60

        return when {
            hours > 0 && minutes > 0 -> "Còn $hours giờ $minutes phút"
            hours > 0 -> "Còn $hours giờ"
            minutes > 0 -> "Còn $minutes phút"
            else -> "Deadline đã đến"
        }
    }

    companion object {
        private const val WORK_NAME = "deadline_check"

        fun enqueue(context: Context) {
            val request = PeriodicWorkRequestBuilder<DeadlineCheckWorker>(
                15, TimeUnit.MINUTES
            ).build()

            WorkManager.getInstance(context).enqueueUniquePeriodicWork(
                WORK_NAME,
                ExistingPeriodicWorkPolicy.KEEP,
                request
            )
        }
    }
}
