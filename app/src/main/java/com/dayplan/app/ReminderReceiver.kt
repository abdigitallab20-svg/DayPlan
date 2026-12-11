package com.dayplan.app

import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import androidx.core.app.NotificationCompat

class ReminderReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        val title = intent.getStringExtra(EXTRA_TITLE) ?: "DayPlan reminder"
        val notes = intent.getStringExtra(EXTRA_NOTES).orEmpty()
        val eventId = intent.getLongExtra(EXTRA_EVENT_ID, 0)

        val manager = context.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
        val channel = NotificationChannel(
            CHANNEL_ID,
            "Schedule reminders",
            NotificationManager.IMPORTANCE_HIGH
        )
        manager.createNotificationChannel(channel)

        val launchIntent = Intent(context, MainActivity::class.java)
        val pending = PendingIntent.getActivity(
            context,
            eventId.toInt(),
            launchIntent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )
        val notification = NotificationCompat.Builder(context, CHANNEL_ID)
            .setSmallIcon(android.R.drawable.ic_popup_reminder)
            .setContentTitle(title)
            .setContentText(notes.ifBlank { "Your scheduled event is coming up." })
            .setPriority(NotificationCompat.PRIORITY_HIGH)
            .setContentIntent(pending)
            .setAutoCancel(true)
            .build()
        manager.notify(eventId.toInt(), notification)
    }

    companion object {
        const val CHANNEL_ID = "dayplan_reminders"
        const val EXTRA_EVENT_ID = "event_id"
        const val EXTRA_TITLE = "event_title"
        const val EXTRA_NOTES = "event_notes"
    }
}
