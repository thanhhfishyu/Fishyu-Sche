package com.smartscheduler.notification

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import com.smartscheduler.data.local.AppDatabase
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch

/**
 * Re-schedules all future reminders after a device reboot, because
 * AlarmManager alarms are lost on restart.
 */
class BootReceiver : BroadcastReceiver() {

    override fun onReceive(context: Context, intent: Intent) {
        if (intent.action != Intent.ACTION_BOOT_COMPLETED &&
            intent.action != Intent.ACTION_MY_PACKAGE_REPLACED &&
            intent.action != "android.intent.action.QUICKBOOT_POWERON") return

        val pendingResult = goAsync()

        CoroutineScope(Dispatchers.IO).launch {
            try {
                rescheduleReminders(context)
                com.smartscheduler.alarm.AlarmScheduler.syncBlocks(context)
            } finally {
                pendingResult.finish()
            }
        }
    }

    private suspend fun rescheduleReminders(context: Context) {
        val db = AppDatabase.getInstance(context)
        val now = System.currentTimeMillis()

        val activeReminders = db.reminderDao().getActiveReminders().first()

        activeReminders
            .filter { it.triggerTime > now }
            .forEach { reminder ->
                NotificationHelper.scheduleReminder(
                    context = context,
                    reminderId = reminder.id,
                    title = reminder.title,
                    message = reminder.message,
                    triggerTime = reminder.triggerTime
                )
            }
    }
}
