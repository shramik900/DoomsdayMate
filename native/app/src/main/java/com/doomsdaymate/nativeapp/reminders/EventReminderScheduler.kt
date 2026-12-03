package com.doomsdaymate.nativeapp.reminders

import android.app.AlarmManager
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.os.Build
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationManagerCompat
import androidx.core.app.ActivityCompat
import android.Manifest
import android.content.pm.PackageManager
import android.widget.Toast
import java.text.DateFormat
import java.util.Date

object EventReminderScheduler {
    private const val CHANNEL_ID = "event_reminders"
    private const val PREFS = "doomsdaymate_local"

    fun schedule(context: Context, eventId: String, title: String, delayMinutes: Int): Long {
        val safeDelay = delayMinutes.coerceIn(1, 10080)
        val triggerAt = System.currentTimeMillis() + safeDelay * 60_000L
        val alarm = context.getSystemService(Context.ALARM_SERVICE) as AlarmManager
        alarm.setAndAllowWhileIdle(
            AlarmManager.RTC_WAKEUP,
            triggerAt,
            pendingIntent(context, eventId, title)
        )
        context.getSharedPreferences(PREFS, Context.MODE_PRIVATE).edit()
            .putLong("event_reminder_at_$eventId", triggerAt)
            .putString("event_reminder_title_$eventId", title)
            .apply()
        ensureChannel(context)
        if (Build.VERSION.SDK_INT >= 33 &&
            ActivityCompat.checkSelfPermission(context, Manifest.permission.POST_NOTIFICATIONS) != PackageManager.PERMISSION_GRANTED &&
            context is android.app.Activity
        ) {
            ActivityCompat.requestPermissions(context, arrayOf(Manifest.permission.POST_NOTIFICATIONS), 7301)
        } else if (!NotificationManagerCompat.from(context).areNotificationsEnabled()) {
            Toast.makeText(context, "Разреши уведомления DoomsdayMate в настройках Android", Toast.LENGTH_LONG).show()
        }
        return triggerAt
    }

    fun cancel(context: Context, eventId: String) {
        val prefs = context.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
        val title = prefs.getString("event_reminder_title_$eventId", eventId) ?: eventId
        val alarm = context.getSystemService(Context.ALARM_SERVICE) as AlarmManager
        alarm.cancel(pendingIntent(context, eventId, title))
        prefs.edit().remove("event_reminder_at_$eventId").remove("event_reminder_title_$eventId").apply()
        NotificationManagerCompat.from(context).cancel(eventId.hashCode())
    }

    fun formattedTime(timestamp: Long): String =
        DateFormat.getDateTimeInstance(DateFormat.SHORT, DateFormat.SHORT).format(Date(timestamp))

    private fun pendingIntent(context: Context, eventId: String, title: String): PendingIntent {
        val intent = Intent(context, EventReminderReceiver::class.java).apply {
            action = "com.doomsdaymate.EVENT_REMINDER.$eventId"
            putExtra("event_id", eventId)
            putExtra("event_title", title)
        }
        return PendingIntent.getBroadcast(
            context, eventId.hashCode(), intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )
    }

    private fun ensureChannel(context: Context) {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val manager = context.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
            manager.createNotificationChannel(
                NotificationChannel(CHANNEL_ID, "Напоминания об ивентах", NotificationManager.IMPORTANCE_DEFAULT)
            )
        }
    }

    internal fun showReminder(context: Context, eventId: String, title: String) {
        ensureChannel(context)
        if (Build.VERSION.SDK_INT >= 33 &&
            ActivityCompat.checkSelfPermission(context, Manifest.permission.POST_NOTIFICATIONS) != PackageManager.PERMISSION_GRANTED
        ) return
        val notification = NotificationCompat.Builder(context, CHANNEL_ID)
            .setSmallIcon(android.R.drawable.ic_dialog_info)
            .setContentTitle("Пора проверить ивент: $title")
            .setContentText("Открой DoomsdayMate и проверь этапы и доступные награды.")
            .setPriority(NotificationCompat.PRIORITY_DEFAULT)
            .setAutoCancel(true)
            .build()
        NotificationManagerCompat.from(context).notify(eventId.hashCode(), notification)
        context.getSharedPreferences(PREFS, Context.MODE_PRIVATE).edit()
            .remove("event_reminder_at_$eventId")
            .remove("event_reminder_title_$eventId")
            .apply()
    }
}

class EventReminderReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        val eventId = intent.getStringExtra("event_id") ?: return
        val title = intent.getStringExtra("event_title") ?: "Игровое событие"
        EventReminderScheduler.showReminder(context, eventId, title)
    }
}
