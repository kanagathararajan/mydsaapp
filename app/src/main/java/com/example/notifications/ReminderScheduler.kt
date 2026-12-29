package com.example.notifications

import android.app.AlarmManager
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.os.Build
import android.util.Log
import com.example.data.DateUtils
import com.example.data.ReminderItem
import org.json.JSONArray
import org.json.JSONObject
import java.util.Calendar
import java.util.TimeZone

object ReminderScheduler {
    const val CHANNEL_ID = "dsa_journey_reminders"
    const val EXTRA_REMINDER_ID = "extra_reminder_id"
    const val EXTRA_LABEL = "extra_label"
    const val EXTRA_MESSAGE = "extra_message"
    const val EXTRA_HOUR = "extra_hour"
    const val EXTRA_MINUTE = "extra_minute"

    private const val PREFS_NAME = "dsa_reminder_cache"
    private const val KEY_REMINDERS = "reminders_json"
    private const val TAG = "ReminderScheduler"

    fun ensureChannel(context: Context) {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val manager = context.getSystemService(NotificationManager::class.java) ?: return
            val channel = NotificationChannel(
                CHANNEL_ID,
                "DSA Study Reminders",
                NotificationManager.IMPORTANCE_HIGH
            ).apply {
                description = "Daily Asia/Kolkata reminders for DSA practice, internship, revision, and progress logs."
                enableVibration(true)
            }
            manager.createNotificationChannel(channel)
        }
    }

    fun syncReminders(context: Context, reminders: List<ReminderItem>) {
        ensureChannel(context)
        val arr = JSONArray()
        reminders.forEach { item ->
            arr.put(
                JSONObject().apply {
                    put("id", item.id)
                    put("label", item.label)
                    put("message", item.message)
                    put("hour", item.hour.toInt())
                    put("minute", item.minute.toInt())
                    put("enabled", item.enabled)
                    put("snoozedUntil", item.snoozedUntilEpochMs)
                }
            )
            if (item.enabled) {
                scheduleSingle(
                    context = context,
                    reminderId = item.id,
                    label = item.label,
                    message = item.message,
                    hour = item.hour.toInt(),
                    minute = item.minute.toInt(),
                    overrideTriggerEpochMs = item.snoozedUntilEpochMs.takeIf { it > System.currentTimeMillis() }
                )
            } else {
                cancelSingle(context, item.id)
            }
        }
        context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
            .edit()
            .putString(KEY_REMINDERS, arr.toString())
            .apply()
    }

    fun rescheduleFromCache(context: Context) {
        val raw = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
            .getString(KEY_REMINDERS, null) ?: return
        try {
            val arr = JSONArray(raw)
            for (i in 0 until arr.length()) {
                val obj = arr.getJSONObject(i)
                if (obj.optBoolean("enabled", false)) {
                    val snoozed = obj.optLong("snoozedUntil", 0L)
                    scheduleSingle(
                        context = context,
                        reminderId = obj.getString("id"),
                        label = obj.getString("label"),
                        message = obj.getString("message"),
                        hour = obj.getInt("hour"),
                        minute = obj.getInt("minute"),
                        overrideTriggerEpochMs = snoozed.takeIf { it > System.currentTimeMillis() }
                    )
                }
            }
        } catch (e: Exception) {
            Log.w(TAG, "Failed to reschedule cached reminders", e)
        }
    }

    fun scheduleSingle(
        context: Context,
        reminderId: String,
        label: String,
        message: String,
        hour: Int,
        minute: Int,
        overrideTriggerEpochMs: Long? = null
    ) {
        ensureChannel(context)
        val alarmManager = context.getSystemService(AlarmManager::class.java) ?: return
        val tz = TimeZone.getTimeZone(DateUtils.DEFAULT_TIMEZONE)
        val triggerAtMillis = overrideTriggerEpochMs ?: run {
            val now = Calendar.getInstance(tz)
            val target = Calendar.getInstance(tz).apply {
                set(Calendar.HOUR_OF_DAY, hour.coerceIn(0, 23))
                set(Calendar.MINUTE, minute.coerceIn(0, 59))
                set(Calendar.SECOND, 0)
                set(Calendar.MILLISECOND, 0)
                if (timeInMillis <= now.timeInMillis + 1000L) {
                    add(Calendar.DAY_OF_YEAR, 1)
                }
            }
            target.timeInMillis
        }

        val intent = Intent(context, ReminderReceiver::class.java).apply {
            putExtra(EXTRA_REMINDER_ID, reminderId)
            putExtra(EXTRA_LABEL, label)
            putExtra(EXTRA_MESSAGE, message)
            putExtra(EXTRA_HOUR, hour)
            putExtra(EXTRA_MINUTE, minute)
        }
        val pi = PendingIntent.getBroadcast(
            context,
            reminderId.hashCode(),
            intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )
        try {
            alarmManager.setAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, triggerAtMillis, pi)
        } catch (e: SecurityException) {
            Log.w(TAG, "Unable to schedule alarm for $reminderId", e)
        }
    }

    fun cancelSingle(context: Context, reminderId: String) {
        val alarmManager = context.getSystemService(AlarmManager::class.java) ?: return
        val intent = Intent(context, ReminderReceiver::class.java)
        val pi = PendingIntent.getBroadcast(
            context,
            reminderId.hashCode(),
            intent,
            PendingIntent.FLAG_NO_CREATE or PendingIntent.FLAG_IMMUTABLE
        )
        if (pi != null) {
            alarmManager.cancel(pi)
            pi.cancel()
        }
    }
}
