package com.smartscheduler

import kotlinx.coroutines.flow.debounce
import kotlinx.coroutines.launch

import android.app.Application
import com.smartscheduler.notification.DeadlineCheckWorker
import com.smartscheduler.notification.NotificationHelper

@OptIn(kotlinx.coroutines.FlowPreview::class)
class SmartSchedulerApp : Application() {

    override fun onCreate() {
        super.onCreate()
        NotificationHelper.createChannels(this)
        DeadlineCheckWorker.enqueue(this)
        com.smartscheduler.alarm.AlarmNotifier.createChannel(this)
        // Lịch hoặc cài đặt báo thức thay đổi thì đặt lại báo thức trước buổi học.
        val prefs = com.smartscheduler.data.preferences.UserPreferences(this)
        kotlinx.coroutines.CoroutineScope(kotlinx.coroutines.SupervisorJob() + kotlinx.coroutines.Dispatchers.IO).launch {
            kotlinx.coroutines.flow.combine(
                com.smartscheduler.data.local.AppDatabase.getInstance(this@SmartSchedulerApp).scheduleDao().getAllBlocks(),
                prefs.classAlarm, prefs.classLead, prefs.notificationsEnabled
            ) { _, _, _, _ -> Unit }
                .debounce(1500)
                .collect { com.smartscheduler.alarm.AlarmScheduler.syncBlocks(this@SmartSchedulerApp) }
        }
    }
}
