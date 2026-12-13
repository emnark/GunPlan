package com.gunplan.app.notifications

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import com.gunplan.app.GunPlanApp

class ReminderReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        val title = intent.getStringExtra(NotificationHelper.EXTRA_TITLE) ?: "GünPlan Hatırlatma"
        val body = intent.getStringExtra(NotificationHelper.EXTRA_BODY) ?: "Planlanmış bir etkinliğin var."
        val channel = intent.getStringExtra(NotificationHelper.EXTRA_CHANNEL) ?: NotificationHelper.CHANNEL_HOURLY
        val notifId = intent.getIntExtra(NotificationHelper.EXTRA_NOTIF_ID, System.currentTimeMillis().toInt())

        NotificationHelper.showNotification(context, notifId, title, body, channel)

        // Reschedule recurring weekly study sessions after firing
        val app = context.applicationContext as? GunPlanApp
        app?.repository?.rescheduleNotifications()
    }
}
