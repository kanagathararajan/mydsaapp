package com.example.notifications

import android.app.NotificationManager
import android.app.PendingIntent
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import androidx.core.app.NotificationCompat
import com.example.MainActivity
import com.example.R

class ReminderReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        ReminderScheduler.ensureChannel(context)
        val reminderId = intent.getStringExtra(ReminderScheduler.EXTRA_REMINDER_ID) ?: "dsa_default"
        val label = intent.getStringExtra(ReminderScheduler.EXTRA_LABEL) ?: "DSA Journey"
        val message = intent.getStringExtra(ReminderScheduler.EXTRA_MESSAGE)
            ?: "Time for your steady DSA practice step."
        val hour = intent.getIntExtra(ReminderScheduler.EXTRA_HOUR, 12)
        val minute = intent.getIntExtra(ReminderScheduler.EXTRA_MINUTE, 0)

        val openIntent = Intent(context, MainActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP
        }
        val openPi = PendingIntent.getActivity(
            context,
            reminderId.hashCode(),
            openIntent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        val notification = NotificationCompat.Builder(context, ReminderScheduler.CHANNEL_ID)
            .setSmallIcon(R.mipmap.ic_launcher)
            .setContentTitle(label)
            .setContentText(message)
            .setStyle(NotificationCompat.BigTextStyle().bigText(message))
            .setPriority(NotificationCompat.PRIORITY_HIGH)
            .setAutoCancel(true)
            .setContentIntent(openPi)
            .build()

        val manager = context.getSystemService(NotificationManager::class.java)
        manager?.notify(reminderId.hashCode(), notification)

        // Schedule next day's Asia/Kolkata occurrence automatically
        ReminderScheduler.scheduleSingle(
            context = context,
            reminderId = reminderId,
            label = label,
            message = message,
            hour = hour,
            minute = minute,
            overrideTriggerEpochMs = null
        )
    }
}
