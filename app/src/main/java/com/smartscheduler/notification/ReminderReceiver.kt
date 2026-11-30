package com.smartscheduler.notification

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import com.smartscheduler.alarm.AlarmNotifier
import com.smartscheduler.alarm.AlarmScheduler
import com.smartscheduler.data.local.AppDatabase
import com.smartscheduler.data.preferences.UserPreferences
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch

/**
 * AlarmManager gọi tới đây khi tới giờ: nhắc nhở, báo trước buổi học, hoặc báo thức thử.
 * Kêu chuông báo thức (hoặc thông báo thường nếu bạn tắt kiểu báo thức trong Cài đặt).
 */
class ReminderReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        val kind = intent.getStringExtra(AlarmScheduler.EXTRA_KIND) ?: AlarmScheduler.KIND_REMINDER
        val id = intent.getLongExtra(AlarmScheduler.EXTRA_ID, -1L)
        val title = intent.getStringExtra(AlarmScheduler.EXTRA_TITLE) ?: return
        val message = intent.getStringExtra(AlarmScheduler.EXTRA_MESSAGE).orEmpty()

        val pending = goAsync()
        CoroutineScope(Dispatchers.IO).launch {
            try {
                val prefs = UserPreferences(context)
                if (kind == AlarmScheduler.KIND_TEST || prefs.alarmStyle.first()) {
                    AlarmNotifier.ring(context, kind, id, title, message)
                } else {
                    NotificationHelper.showReminderNotification(context, id, title, message)
                }
                when (kind) {
                    // Nhắc nhở một lần: đã kêu thì chuyển sang "đã xong".
                    AlarmScheduler.KIND_REMINDER -> if (id >= 0) AppDatabase.getInstance(context).reminderDao().deactivateReminder(id)
                    // Buổi trong lịch: đặt báo thức cho tuần sau.
                    AlarmScheduler.KIND_BLOCK -> AlarmScheduler.syncBlocks(context)
                }
            } finally {
                pending.finish()
            }
        }
    }
}
