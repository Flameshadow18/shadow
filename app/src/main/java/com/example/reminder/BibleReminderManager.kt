package com.example.reminder

import android.app.AlarmManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.os.Build
import java.util.Calendar

class BibleReminderManager(private val context: Context) {

    private val prefs = context.getSharedPreferences("bible_reminder_prefs", Context.MODE_PRIVATE)
    private val alarmManager = context.getSystemService(Context.ALARM_SERVICE) as AlarmManager

    companion object {
        private const val PREF_ENABLED = "reminder_enabled"
        private const val PREF_HOUR = "reminder_hour"
        private const val PREF_MINUTE = "reminder_minute"
        private const val DEFAULT_HOUR = 8
        private const val DEFAULT_MINUTE = 0
    }

    fun isReminderEnabled(): Boolean = prefs.getBoolean(PREF_ENABLED, false)

    fun getReminderHour(): Int = prefs.getInt(PREF_HOUR, DEFAULT_HOUR)

    fun getReminderMinute(): Int = prefs.getInt(PREF_MINUTE, DEFAULT_MINUTE)

    fun scheduleDailyReminder(hour: Int, minute: Int) {
        // Enregistrer les préférences
        prefs.edit()
            .putBoolean(PREF_ENABLED, true)
            .putInt(PREF_HOUR, hour)
            .putInt(PREF_MINUTE, minute)
            .apply()

        val calendar = Calendar.getInstance().apply {
            set(Calendar.HOUR_OF_DAY, hour)
            set(Calendar.MINUTE, minute)
            set(Calendar.SECOND, 0)
            set(Calendar.MILLISECOND, 0)
        }

        // Si l'heure est déjà passée aujourd'hui, programmer pour demain
        if (calendar.timeInMillis <= System.currentTimeMillis()) {
            calendar.add(Calendar.DAY_OF_YEAR, 1)
        }

        val intent = Intent(context, BibleReminderReceiver::class.java).apply {
            action = BibleReminderReceiver.ACTION_DAILY_REMINDER
        }

        val pendingIntent = PendingIntent.getBroadcast(
            context,
            100,
            intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        // Programmation de l'alarme quotidienne avec AlarmManager
        try {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.M) {
                alarmManager.setExactAndAllowWhileIdle(
                    AlarmManager.RTC_WAKEUP,
                    calendar.timeInMillis,
                    pendingIntent
                )
            } else {
                alarmManager.setInexactRepeating(
                    AlarmManager.RTC_WAKEUP,
                    calendar.timeInMillis,
                    AlarmManager.INTERVAL_DAY,
                    pendingIntent
                )
            }
        } catch (e: SecurityException) {
            // Repli vers alarme inexacte si permission SCHEDULE_EXACT_ALARM restreinte
            alarmManager.setInexactRepeating(
                AlarmManager.RTC_WAKEUP,
                calendar.timeInMillis,
                AlarmManager.INTERVAL_DAY,
                pendingIntent
            )
        }
    }

    fun cancelDailyReminder() {
        prefs.edit().putBoolean(PREF_ENABLED, false).apply()

        val intent = Intent(context, BibleReminderReceiver::class.java).apply {
            action = BibleReminderReceiver.ACTION_DAILY_REMINDER
        }

        val pendingIntent = PendingIntent.getBroadcast(
            context,
            100,
            intent,
            PendingIntent.FLAG_NO_CREATE or PendingIntent.FLAG_IMMUTABLE
        )

        if (pendingIntent != null) {
            alarmManager.cancel(pendingIntent)
            pendingIntent.cancel()
        }
    }

    fun sendTestNotificationNow() {
        val intent = Intent(context, BibleReminderReceiver::class.java).apply {
            action = BibleReminderReceiver.ACTION_DAILY_REMINDER
        }
        context.sendBroadcast(intent)
    }
}
