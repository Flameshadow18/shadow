package com.example.reminder

import android.annotation.SuppressLint
import android.app.AlarmManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.os.Build
import java.util.Calendar
import java.util.Locale
import com.example.i18n.AppLanguage
import com.example.i18n.LanguagePreferences

class BibleReminderManager(context: Context) {

    private val context = context.applicationContext
    private val prefs by lazy {
        this.context.getSharedPreferences("bible_reminder_prefs", Context.MODE_PRIVATE)
    }
    private val alarmManager by lazy {
        this.context.getSystemService(Context.ALARM_SERVICE) as AlarmManager
    }

    companion object {
        private const val PREF_ENABLED = "reminder_enabled"
        private const val PREF_HOUR = "reminder_hour"
        private const val PREF_MINUTE = "reminder_minute"
        private const val PREF_REMIND_1H = "reminder_1h_before"
        private const val PREF_REMIND_30M = "reminder_30m_before"
        private const val PREF_REMIND_AT_TIME = "reminder_at_time"

        private const val DEFAULT_HOUR = 8
        private const val DEFAULT_MINUTE = 0

        const val LEAD_1_HOUR = 60
        const val LEAD_30_MIN = 30
        const val LEAD_AT_TIME = 0

        const val EXTRA_LEAD_MINUTES = "extra_bible_lead_minutes"
        const val EXTRA_IS_TEST = "extra_bible_is_test"

        private const val REQUEST_CODE_LEGACY_AT_TIME = 100
        private const val REQUEST_CODE_1H_BEFORE = 101
        private const val REQUEST_CODE_30M_BEFORE = 102

        fun shiftHourMinute(hour: Int, minute: Int, deltaMinutes: Int): Pair<Int, Int> {
            val total = (((hour * 60 + minute + deltaMinutes) % 1440) + 1440) % 1440
            return (total / 60) to (total % 60)
        }

        fun formatTimeFr(hour: Int, minute: Int): String =
            formatTime(hour, minute, LanguagePreferences.currentLanguage)

        fun formatTime(hour: Int, minute: Int, lang: AppLanguage = LanguagePreferences.currentLanguage): String =
            when (lang) {
                AppLanguage.FRENCH -> String.format(Locale.US, "%02dh%02d", hour.coerceIn(0, 23), minute.coerceIn(0, 59))
                AppLanguage.ENGLISH, AppLanguage.SPANISH -> String.format(Locale.US, "%02d:%02d", hour.coerceIn(0, 23), minute.coerceIn(0, 59))
            }
    }

    fun isReminderEnabled(): Boolean = prefs.getBoolean(PREF_ENABLED, false)

    fun getReminderHour(): Int = prefs.getInt(PREF_HOUR, DEFAULT_HOUR)

    fun getReminderMinute(): Int = prefs.getInt(PREF_MINUTE, DEFAULT_MINUTE)

    fun isRemind1HourBeforeEnabled(): Boolean = prefs.getBoolean(PREF_REMIND_1H, true)

    fun isRemind30MinBeforeEnabled(): Boolean = prefs.getBoolean(PREF_REMIND_30M, true)

    fun isRemindAtExactTimeEnabled(): Boolean = prefs.getBoolean(PREF_REMIND_AT_TIME, true)

    fun computeNextTriggerMillis(
        hour: Int,
        minute: Int,
        leadMinutes: Int,
        nowMillis: Long = System.currentTimeMillis()
    ): Long {
        val calendar = Calendar.getInstance().apply {
            timeInMillis = nowMillis
            set(Calendar.HOUR_OF_DAY, hour.coerceIn(0, 23))
            set(Calendar.MINUTE, minute.coerceIn(0, 59))
            set(Calendar.SECOND, 0)
            set(Calendar.MILLISECOND, 0)
            add(Calendar.MINUTE, -leadMinutes.coerceAtLeast(0))
        }
        while (calendar.timeInMillis <= nowMillis) {
            calendar.add(Calendar.DAY_OF_YEAR, 1)
        }
        return calendar.timeInMillis
    }

    fun scheduleDailyReminder(hour: Int, minute: Int) {
        scheduleDailyReminders(
            hour = hour,
            minute = minute,
            remind1HourBefore = true,
            remind30MinBefore = true,
            remindAtExactTime = true
        )
    }

    fun scheduleDailyReminders(
        hour: Int,
        minute: Int,
        remind1HourBefore: Boolean = true,
        remind30MinBefore: Boolean = true,
        remindAtExactTime: Boolean = true
    ) {
        val safeHour = hour.coerceIn(0, 23)
        val safeMinute = minute.coerceIn(0, 59)
        val enableAtLeastOne = remind1HourBefore || remind30MinBefore || remindAtExactTime

        prefs.edit()
            .putBoolean(PREF_ENABLED, enableAtLeastOne)
            .putInt(PREF_HOUR, safeHour)
            .putInt(PREF_MINUTE, safeMinute)
            .putBoolean(PREF_REMIND_1H, remind1HourBefore)
            .putBoolean(PREF_REMIND_30M, remind30MinBefore)
            .putBoolean(PREF_REMIND_AT_TIME, remindAtExactTime)
            .apply()

        if (remindAtExactTime) {
            scheduleSingleAlarm(
                requestCode = REQUEST_CODE_LEGACY_AT_TIME,
                triggerAtMillis = computeNextTriggerMillis(safeHour, safeMinute, LEAD_AT_TIME),
                leadMinutes = LEAD_AT_TIME
            )
        } else {
            cancelSingleAlarm(REQUEST_CODE_LEGACY_AT_TIME, LEAD_AT_TIME)
        }

        if (remind1HourBefore) {
            scheduleSingleAlarm(
                requestCode = REQUEST_CODE_1H_BEFORE,
                triggerAtMillis = computeNextTriggerMillis(safeHour, safeMinute, LEAD_1_HOUR),
                leadMinutes = LEAD_1_HOUR
            )
        } else {
            cancelSingleAlarm(REQUEST_CODE_1H_BEFORE, LEAD_1_HOUR)
        }

        if (remind30MinBefore) {
            scheduleSingleAlarm(
                requestCode = REQUEST_CODE_30M_BEFORE,
                triggerAtMillis = computeNextTriggerMillis(safeHour, safeMinute, LEAD_30_MIN),
                leadMinutes = LEAD_30_MIN
            )
        } else {
            cancelSingleAlarm(REQUEST_CODE_30M_BEFORE, LEAD_30_MIN)
        }
    }

    fun rescheduleEnabledReminders() {
        if (!isReminderEnabled()) return
        scheduleDailyReminders(
            hour = getReminderHour(),
            minute = getReminderMinute(),
            remind1HourBefore = isRemind1HourBeforeEnabled(),
            remind30MinBefore = isRemind30MinBeforeEnabled(),
            remindAtExactTime = isRemindAtExactTimeEnabled()
        )
    }

    @SuppressLint("MissingPermission")
    private fun scheduleSingleAlarm(
        requestCode: Int,
        triggerAtMillis: Long,
        leadMinutes: Int
    ) {
        val intent = Intent(context, BibleReminderReceiver::class.java).apply {
            action = BibleReminderReceiver.ACTION_DAILY_REMINDER
            putExtra(EXTRA_LEAD_MINUTES, leadMinutes)
        }
        val pendingIntent = PendingIntent.getBroadcast(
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
            if (canExact && Build.VERSION.SDK_INT >= Build.VERSION_CODES.M) {
                alarmManager.setExactAndAllowWhileIdle(
                    AlarmManager.RTC_WAKEUP,
                    triggerAtMillis,
                    pendingIntent
                )
            } else if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.M) {
                alarmManager.setAndAllowWhileIdle(
                    AlarmManager.RTC_WAKEUP,
                    triggerAtMillis,
                    pendingIntent
                )
            } else {
                alarmManager.set(
                    AlarmManager.RTC_WAKEUP,
                    triggerAtMillis,
                    pendingIntent
                )
            }
        } catch (_: SecurityException) {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.M) {
                alarmManager.setAndAllowWhileIdle(
                    AlarmManager.RTC_WAKEUP,
                    triggerAtMillis,
                    pendingIntent
                )
            } else {
                alarmManager.set(
                    AlarmManager.RTC_WAKEUP,
                    triggerAtMillis,
                    pendingIntent
                )
            }
        }
    }

    private fun cancelSingleAlarm(requestCode: Int, leadMinutes: Int) {
        val intent = Intent(context, BibleReminderReceiver::class.java).apply {
            action = BibleReminderReceiver.ACTION_DAILY_REMINDER
            putExtra(EXTRA_LEAD_MINUTES, leadMinutes)
        }
        val pendingIntent = PendingIntent.getBroadcast(
            context,
            requestCode,
            intent,
            PendingIntent.FLAG_NO_CREATE or PendingIntent.FLAG_IMMUTABLE
        )
        if (pendingIntent != null) {
            alarmManager.cancel(pendingIntent)
            pendingIntent.cancel()
        }
    }

    fun cancelDailyReminder() {
        prefs.edit().putBoolean(PREF_ENABLED, false).apply()
        cancelSingleAlarm(REQUEST_CODE_LEGACY_AT_TIME, LEAD_AT_TIME)
        cancelSingleAlarm(REQUEST_CODE_1H_BEFORE, LEAD_1_HOUR)
        cancelSingleAlarm(REQUEST_CODE_30M_BEFORE, LEAD_30_MIN)
    }

    fun sendTestNotificationNow(leadMinutes: Int = LEAD_30_MIN) {
        val intent = Intent(context, BibleReminderReceiver::class.java).apply {
            action = BibleReminderReceiver.ACTION_DAILY_REMINDER
            putExtra(EXTRA_LEAD_MINUTES, leadMinutes)
            putExtra(EXTRA_IS_TEST, true)
        }
        context.sendBroadcast(intent)
    }
}
