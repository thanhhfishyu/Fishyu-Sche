package com.smartscheduler.notification

import android.app.AlarmManager
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.os.Build
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationManagerCompat
import com.smartscheduler.R

object NotificationHelper {

    const val CHANNEL_DEADLINES = "deadlines"
    const val CHANNEL_REMINDERS = "reminders"

    private const val EXTRA_REMINDER_ID = "reminder_id"
    private const val EXTRA_TITLE = "title"
    private const val EXTRA_MESSAGE = "message"
    // Deadline và nhắc nhở dùng hai bảng khác nhau nên id có thể trùng; tách dải id để thông báo không đè nhau.
    private const val DEADLINE_ID_OFFSET = 1_000_000

    /**
     * Creates both notification channels. Safe to call repeatedly —
     * the system ignores a channel whose id already exists.
     */
    fun createChannels(context: Context) {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val deadlineChannel = NotificationChannel(
                CHANNEL_DEADLINES,
                "Deadlines",
                NotificationManager.IMPORTANCE_HIGH
            ).apply {
                description = "Thông báo khi deadline sắp đến"
            }

            val reminderChannel = NotificationChannel(
                CHANNEL_REMINDERS,
                "Reminders",
                NotificationManager.IMPORTANCE_DEFAULT
            ).apply {
                description = "Nhắc nhở theo lịch"
            }

            val manager = context.getSystemService(NotificationManager::class.java)
            manager?.createNotificationChannels(listOf(deadlineChannel, reminderChannel))
        }
    }

    /**
     * Shows a high-priority notification for an approaching deadline.
     */
    fun showDeadlineNotification(
        context: Context,
        taskId: Long,
        title: String,
        timeLeft: String
    ) {
        val notification = NotificationCompat.Builder(context, CHANNEL_DEADLINES)
            .setSmallIcon(R.drawable.ic_alert)
            .setContentTitle(title)
            .setContentText(timeLeft)
            .setPriority(NotificationCompat.PRIORITY_HIGH)
            .setAutoCancel(true)
            .setContentIntent(openAppIntent(context, DEADLINE_ID_OFFSET + taskId.toInt()))
            .build()

        try {
            NotificationManagerCompat.from(context)
                .notify(DEADLINE_ID_OFFSET + taskId.toInt(), notification)
        } catch (_: SecurityException) {
            // Missing POST_NOTIFICATIONS permission on API 33+
        }
    }

    /**
     * Shows a default-priority reminder notification.
     */
    fun showReminderNotification(
        context: Context,
        reminderId: Long,
        title: String,
        message: String
    ) {
        val notification = NotificationCompat.Builder(context, CHANNEL_REMINDERS)
            .setSmallIcon(R.drawable.ic_reminder)
            .setContentTitle(title)
            .setContentText(message)
            .setPriority(NotificationCompat.PRIORITY_DEFAULT)
            .setAutoCancel(true)
            .setContentIntent(openAppIntent(context, reminderId.toInt()))
            .build()

        try {
            NotificationManagerCompat.from(context)
                .notify(reminderId.toInt(), notification)
        } catch (_: SecurityException) {
            // Missing POST_NOTIFICATIONS permission on API 33+
        }
    }

    /**
     * Schedules an exact alarm that fires [ReminderReceiver] at [triggerTime].
     * Falls back to an inexact alarm when the caller lacks
     * SCHEDULE_EXACT_ALARM permission (API 31+).
     */
    fun scheduleReminder(
        context: Context,
        reminderId: Long,
        title: String,
        message: String,
        triggerTime: Long
    ) {
        val alarmManager = context.getSystemService(Context.ALARM_SERVICE) as AlarmManager
        val pendingIntent = buildReminderPendingIntent(context, reminderId, title, message)

        try {
            alarmManager.setExactAndAllowWhileIdle(
                AlarmManager.RTC_WAKEUP,
                triggerTime,
                pendingIntent
            )
        } catch (_: SecurityException) {
            // Exact alarm permission denied — fall back to inexact.
            alarmManager.set(
                AlarmManager.RTC_WAKEUP,
                triggerTime,
                pendingIntent
            )
        }
    }

    /**
     * Cancels a previously scheduled reminder alarm.
     */
    fun cancelReminder(context: Context, reminderId: Long) {
        val alarmManager = context.getSystemService(Context.ALARM_SERVICE) as AlarmManager
        val pendingIntent = buildReminderPendingIntent(
            context,
            reminderId,
            title = "",
            message = ""
        )
        alarmManager.cancel(pendingIntent)
    }

    // ── Private helpers ──────────────────────────────────────────────

    private fun openAppIntent(context: Context, requestCode: Int): PendingIntent {
        val intent = Intent(context, com.smartscheduler.MainActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP
        }
        return PendingIntent.getActivity(
            context, requestCode, intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )
    }

    private fun buildReminderPendingIntent(
        context: Context,
        reminderId: Long,
        title: String,
        message: String
    ): PendingIntent {
        val intent = Intent(context, ReminderReceiver::class.java).apply {
            putExtra(EXTRA_REMINDER_ID, reminderId)
            putExtra(EXTRA_TITLE, title)
            putExtra(EXTRA_MESSAGE, message)
        }

        val flags = PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE

        return PendingIntent.getBroadcast(
            context,
            reminderId.toInt(),
            intent,
            flags
        )
    }
}
