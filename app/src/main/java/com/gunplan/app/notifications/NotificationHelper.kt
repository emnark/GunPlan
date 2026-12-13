package com.gunplan.app.notifications

import android.Manifest
import android.app.AlarmManager
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Build
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationManagerCompat
import androidx.core.content.ContextCompat
import com.gunplan.app.MainActivity
import com.gunplan.app.R
import com.gunplan.app.data.AppData
import com.gunplan.app.ui.util.DateTimeUtils
import java.time.LocalDateTime

object NotificationHelper {

    const val CHANNEL_HOURLY = "gunplan_hourly_tasks"
    const val CHANNEL_EVENTS = "gunplan_important_events"
    const val CHANNEL_STUDY = "gunplan_study_schedule"

    const val EXTRA_TITLE = "extra_title"
    const val EXTRA_BODY = "extra_body"
    const val EXTRA_CHANNEL = "extra_channel"
    const val EXTRA_NOTIF_ID = "extra_notif_id"

    private const val PREFS_NAME = "gunplan_alarms"
    private const val KEY_ACTIVE_IDS = "active_alarm_ids"

    fun createChannels(context: Context) {
        val manager = context.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager

        val hourly = NotificationChannel(
            CHANNEL_HOURLY,
            "Saatlik Görev Hatırlatıcıları",
            NotificationManager.IMPORTANCE_HIGH
        ).apply {
            description = "Günlük saatlik program görevleri için hatırlatma bildirimleri"
            enableVibration(true)
        }

        val events = NotificationChannel(
            CHANNEL_EVENTS,
            "Önemli Gün Hatırlatıcıları",
            NotificationManager.IMPORTANCE_HIGH
        ).apply {
            description = "Yaklaşan önemli günler ve etkinlikler için geri sayım bildirimleri"
            enableVibration(true)
        }

        val study = NotificationChannel(
            CHANNEL_STUDY,
            "Ders Çalışma Programı",
            NotificationManager.IMPORTANCE_HIGH
        ).apply {
            description = "Haftalık ders çalışma oturumu hatırlatmaları"
            enableVibration(true)
        }

        manager.createNotificationChannels(listOf(hourly, events, study))
    }

    fun hasNotificationPermission(context: Context): Boolean {
        return if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            ContextCompat.checkSelfPermission(
                context,
                Manifest.permission.POST_NOTIFICATIONS
            ) == PackageManager.PERMISSION_GRANTED
        } else {
            true
        }
    }

    fun rescheduleAll(context: Context, data: AppData) {
        createChannels(context)
        val alarmManager = context.getSystemService(Context.ALARM_SERVICE) as AlarmManager
        val prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)

        // Cancel previously scheduled alarms
        val previousIds = prefs.getStringSet(KEY_ACTIVE_IDS, emptySet()) ?: emptySet()
        previousIds.forEach { idStr ->
            idStr.toIntOrNull()?.let { reqCode ->
                val intent = Intent(context, ReminderReceiver::class.java)
                val pi = PendingIntent.getBroadcast(
                    context,
                    reqCode,
                    intent,
                    PendingIntent.FLAG_NO_CREATE or PendingIntent.FLAG_IMMUTABLE
                )
                if (pi != null) {
                    alarmManager.cancel(pi)
                    pi.cancel()
                }
            }
        }

        val nowMillis = System.currentTimeMillis()
        val newIds = mutableSetOf<String>()

        // 1. Hourly tasks
        data.hourlyTasks
            .filter { it.reminderEnabled && !it.isCompleted }
            .forEach { task ->
                val eventMillis = DateTimeUtils.toEpochMillis(task.dateIso, task.startMinute)
                val triggerMillis = eventMillis - task.reminderMinutesBefore * 60_000L
                if (triggerMillis > nowMillis + 5_000L) {
                    val reqCode = ("H_" + task.id).hashCode()
                    val timeRange = "${DateTimeUtils.formatMinute(task.startMinute)} - ${DateTimeUtils.formatMinute(task.endMinute)}"
                    val leadText = if (task.reminderMinutesBefore == 0) "Şimdi başlıyor" else "${task.reminderMinutesBefore} dk sonra başlıyor"
                    scheduleSingle(
                        context = context,
                        alarmManager = alarmManager,
                        requestCode = reqCode,
                        triggerAtMillis = triggerMillis,
                        title = "${task.category.label}: ${task.title}",
                        body = "$leadText ($timeRange)",
                        channelId = CHANNEL_HOURLY
                    )
                    newIds.add(reqCode.toString())
                }
            }

        // 2. Important events
        data.importantEvents
            .filter { it.reminderEnabled && !it.isDone }
            .forEach { event ->
                val eventMillis = DateTimeUtils.toEpochMillis(event.dateIso, event.timeMinute)
                val triggerMillis = eventMillis - event.reminderHoursBefore * 3_600_000L
                if (triggerMillis > nowMillis + 5_000L) {
                    val reqCode = ("E_" + event.id).hashCode()
                    val leadText = when (event.reminderHoursBefore) {
                        0 -> "Etkinlik zamanı geldi!"
                        1 -> "1 saat kaldı"
                        24 -> "Yarın saat ${DateTimeUtils.formatMinute(event.timeMinute)}"
                        else -> "${event.reminderHoursBefore / 24} gün kaldı"
                    }
                    scheduleSingle(
                        context = context,
                        alarmManager = alarmManager,
                        requestCode = reqCode,
                        triggerAtMillis = triggerMillis,
                        title = "Önemli Gün: ${event.title}",
                        body = "${event.priority.label} öncelik • $leadText",
                        channelId = CHANNEL_EVENTS
                    )
                    newIds.add(reqCode.toString())
                }
            }

        // 3. Weekly study blocks (schedule next upcoming occurrence)
        val nowLdt = LocalDateTime.now()
        data.studyBlocks
            .filter { it.reminderEnabled }
            .forEach { block ->
                val nextStart = DateTimeUtils.nextOccurrenceMillis(block.dayOfWeek, block.startMinute, nowLdt)
                val triggerMillis = nextStart - block.reminderMinutesBefore * 60_000L
                if (triggerMillis > nowMillis + 5_000L) {
                    val reqCode = ("S_" + block.id).hashCode()
                    val timeRange = "${DateTimeUtils.formatMinute(block.startMinute)} - ${DateTimeUtils.formatMinute(block.endMinute)}"
                    val topicPart = if (block.topic.isNotBlank()) " • ${block.topic}" else ""
                    scheduleSingle(
                        context = context,
                        alarmManager = alarmManager,
                        requestCode = reqCode,
                        triggerAtMillis = triggerMillis,
                        title = "Ders Zamanı: ${block.subject}",
                        body = "$timeRange$topicPart",
                        channelId = CHANNEL_STUDY
                    )
                    newIds.add(reqCode.toString())
                }
            }

        prefs.edit().putStringSet(KEY_ACTIVE_IDS, newIds).apply()
    }

    private fun scheduleSingle(
        context: Context,
        alarmManager: AlarmManager,
        requestCode: Int,
        triggerAtMillis: Long,
        title: String,
        body: String,
        channelId: String
    ) {
        val intent = Intent(context, ReminderReceiver::class.java).apply {
            putExtra(EXTRA_TITLE, title)
            putExtra(EXTRA_BODY, body)
            putExtra(EXTRA_CHANNEL, channelId)
            putExtra(EXTRA_NOTIF_ID, requestCode)
        }
        val pi = PendingIntent.getBroadcast(
            context,
            requestCode,
            intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        try {
            val canExact = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                alarmManager.canScheduleExactAlarms()
            } else {
                true
            }
            if (canExact) {
                alarmManager.setExactAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, triggerAtMillis, pi)
            } else {
                alarmManager.setAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, triggerAtMillis, pi)
            }
        } catch (_: SecurityException) {
            alarmManager.setAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, triggerAtMillis, pi)
        }
    }

    fun showNotification(
        context: Context,
        notificationId: Int,
        title: String,
        body: String,
        channelId: String
    ) {
        createChannels(context)
        if (!hasNotificationPermission(context)) return

        val openIntent = Intent(context, MainActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP
        }
        val contentPi = PendingIntent.getActivity(
            context,
            notificationId,
            openIntent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        val notification = NotificationCompat.Builder(context, channelId)
            .setSmallIcon(R.drawable.ic_notification)
            .setContentTitle(title)
            .setContentText(body)
            .setStyle(NotificationCompat.BigTextStyle().bigText(body))
            .setPriority(NotificationCompat.PRIORITY_HIGH)
            .setAutoCancel(true)
            .setContentIntent(contentPi)
            .build()

        try {
            NotificationManagerCompat.from(context).notify(notificationId, notification)
        } catch (_: SecurityException) {
            // Permission revoked at runtime
        }
    }

    fun sendTestNotification(context: Context): Boolean {
        if (!hasNotificationPermission(context)) return false
        showNotification(
            context = context,
            notificationId = 999901,
            title = "GünPlan Bildirim Testi",
            body = "Harika! Hatırlatma bildirimlerin sorunsuz çalışıyor.",
            channelId = CHANNEL_HOURLY
        )
        return true
    }
}
