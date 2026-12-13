package com.gunplan.app

import android.app.Application
import com.gunplan.app.data.AppRepository
import com.gunplan.app.notifications.NotificationHelper

class GunPlanApp : Application() {
    lateinit var repository: AppRepository
        private set

    override fun onCreate() {
        super.onCreate()
        NotificationHelper.createChannels(this)
        repository = AppRepository(this)
        repository.rescheduleNotifications()
    }
}
