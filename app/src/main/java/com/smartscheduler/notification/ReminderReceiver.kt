package com.smartscheduler.notification

import com.smartscheduler.data.local.AppDatabase
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent

/**
 * Fired by AlarmManager when a scheduled reminder is due.
 * Extracts the reminder payload and delegates to [NotificationHelper].
 */
class ReminderReceiver : BroadcastReceiver() {

    override fun onReceive(context: Context, intent: Intent) {
        val reminderId = intent.getLongExtra("reminder_id", -1L)
        val title = intent.getStringExtra("title") ?: return
        val message = intent.getStringExtra("message") ?: return

        if (reminderId == -1L) return

        NotificationHelper.showReminderNotification(
            context = context,
            reminderId = reminderId,
            title = title,
            message = message
        )
        // Nhắc nhở một lần: đã kêu thì chuyển sang "đã xong" để danh sách không còn hiện là đang chờ.
        val pending = goAsync()
        CoroutineScope(Dispatchers.IO).launch {
            try {
                AppDatabase.getInstance(context).reminderDao().deactivateReminder(reminderId)
            } finally {
                pending.finish()
            }
        }
    }
}
