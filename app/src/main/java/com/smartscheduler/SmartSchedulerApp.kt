package com.smartscheduler

import android.app.Application
import com.smartscheduler.notification.DeadlineCheckWorker
import com.smartscheduler.notification.NotificationHelper

class SmartSchedulerApp : Application() {

    override fun onCreate() {
        super.onCreate()
        NotificationHelper.createChannels(this)
        DeadlineCheckWorker.enqueue(this)
    }
}
