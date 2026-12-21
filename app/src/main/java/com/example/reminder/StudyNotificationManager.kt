package com.example.reminder

import android.annotation.SuppressLint
import android.app.AlarmManager
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.os.Build
import androidx.core.app.NotificationCompat
import com.example.MainActivity
import com.example.R
import com.example.data.local.AppDatabase
import com.example.data.local.StudyProgramSeedData
import com.example.i18n.AppLanguage
import com.example.i18n.LanguagePreferences
import com.example.i18n.StudyContentLocalization
import com.example.i18n.txt
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import java.util.Calendar
import java.util.Locale

enum class StudyReminderFrequency(
    val code: String,
    val labelFr: String
) {
    DAILY("daily", "Tous les jours"),
    WEEKDAYS("weekdays", "Lun – Ven"),
    CUSTOM("custom", "Jours choisis");

    fun localizedLabel(lang: AppLanguage = LanguagePreferences.currentLanguage): String = when (this) {
        DAILY -> txt(labelFr, "Every day", "Todos los días", lang)
        WEEKDAYS -> txt(labelFr, "Mon – Fri", "Lun – Vie", lang)
        CUSTOM -> txt(labelFr, "Custom days", "Días elegidos", lang)
    }

    companion object {
        fun fromCode(code: String?): StudyReminderFrequency =
            entries.firstOrNull { it.code == code } ?: CUSTOM
    }
}

enum class StudyReminderType(
    val code: String,
    val requestCode: Int,
    val channelId: String,
    val channelName: String,
    val targetTabIndex: Int
) {
    FAMILY_WORSHIP(
        code = "family_worship",
        requestCode = 201,
        channelId = "family_worship_reminders",
        channelName = "Rendez-vous de Culte familial",
        targetTabIndex = 0
    ),
    PERSONAL_STUDY(
        code = "personal_study",
        requestCode = 202,
        channelId = "personal_study_reminders",
        channelName = "Sessions d'Étude individuelle",
        targetTabIndex = 1
    );

    fun localizedChannelName(lang: AppLanguage = LanguagePreferences.currentLanguage): String = when (this) {
        FAMILY_WORSHIP -> txt(
            channelName,
            "Family Worship Reminders",
            "Recordatorios de Adoración en Familia",
            lang
        )
        PERSONAL_STUDY -> txt(
            channelName,
            "Personal Study Sessions",
            "Sesiones de Estudio Personal",
            lang
        )
    }

    companion object {
        fun fromCode(code: String?): StudyReminderType =
            entries.firstOrNull { it.code == code } ?: FAMILY_WORSHIP
    }
}

data class StudyReminderConfig(
    val enabled: Boolean,
    val daysOfWeek: Set<Int>, // Calendar.MONDAY .. Calendar.SUNDAY
    val hour: Int,
    val minute: Int,
    val leadMinutes: Int, // 0, 15, 30, 60
    val frequency: StudyReminderFrequency = StudyReminderFrequency.CUSTOM,
    val dailyDurationMinutes: Int = 20,
    val focusTopic: String = ""
) {
    fun effectiveDays(): Set<Int> = when (frequency) {
        StudyReminderFrequency.DAILY -> StudyNotificationManager.ALL_WEEK_DAYS
        StudyReminderFrequency.WEEKDAYS -> StudyNotificationManager.WORK_WEEK_DAYS
        StudyReminderFrequency.CUSTOM -> daysOfWeek.ifEmpty { setOf(Calendar.SUNDAY) }
    }
}

class StudyNotificationManager(context: Context) {

    private val context = context.applicationContext
    private val prefs by lazy {
        this.context.getSharedPreferences("study_notification_prefs", Context.MODE_PRIVATE)
    }
    private val alarmManager by lazy {
        this.context.getSystemService(Context.ALARM_SERVICE) as AlarmManager
    }

    companion object {
        const val ACTION_STUDY_REMINDER = "com.example.ACTION_STUDY_SESSION_REMINDER"
        const val EXTRA_REMINDER_TYPE = "extra_study_reminder_type"
        const val EXTRA_TARGET_TAB = "extra_target_tab"
        const val EXTRA_IS_TEST = "extra_study_is_test"
        private const val FAMILY_NOTIF_ID = 2001
        private const val PERSONAL_NOTIF_ID = 2002

        private val _remindersRevision = MutableStateFlow(0L)
        val remindersRevision: StateFlow<Long> = _remindersRevision.asStateFlow()

        val ALL_WEEK_DAYS: Set<Int> = setOf(
            Calendar.MONDAY,
            Calendar.TUESDAY,
            Calendar.WEDNESDAY,
            Calendar.THURSDAY,
            Calendar.FRIDAY,
            Calendar.SATURDAY,
            Calendar.SUNDAY
        )

        val WORK_WEEK_DAYS: Set<Int> = setOf(
            Calendar.MONDAY,
            Calendar.TUESDAY,
            Calendar.WEDNESDAY,
            Calendar.THURSDAY,
            Calendar.FRIDAY
        )
    }

    fun getConfig(type: StudyReminderType): StudyReminderConfig {
        val prefix = type.code
        val defaultFrequency = if (type == StudyReminderType.PERSONAL_STUDY) {
            StudyReminderFrequency.DAILY
        } else {
            StudyReminderFrequency.CUSTOM
        }
        val freqRaw = prefs.getString("${prefix}_freq", null)
        val frequency = if (freqRaw != null) {
            StudyReminderFrequency.fromCode(freqRaw)
        } else {
            defaultFrequency
        }

        val defaultDays = if (type == StudyReminderType.FAMILY_WORSHIP) {
            setOf(Calendar.SUNDAY)
        } else if (frequency == StudyReminderFrequency.DAILY) {
            ALL_WEEK_DAYS
        } else {
            setOf(Calendar.WEDNESDAY, Calendar.SATURDAY)
        }
        val defaultHour = if (type == StudyReminderType.FAMILY_WORSHIP) 19 else 18
        val defaultMinute = if (type == StudyReminderType.FAMILY_WORSHIP) 30 else 0

        val enabled = prefs.getBoolean("${prefix}_enabled", false)
        val daysRaw = prefs.getString("${prefix}_days", null)
        val days = if (daysRaw.isNullOrBlank()) {
            defaultDays
        } else {
            daysRaw.split(",").mapNotNull { it.toIntOrNull() }.toSet().ifEmpty { defaultDays }
        }
        val defaultLead = if (type == StudyReminderType.PERSONAL_STUDY) 0 else 15
        val hour = prefs.getInt("${prefix}_hour", defaultHour)
        val minute = prefs.getInt("${prefix}_minute", defaultMinute)
        val lead = prefs.getInt("${prefix}_lead", defaultLead)
        val durationMin = prefs.getInt("${prefix}_duration_min", 20).coerceIn(5, 180)
        val focusTopic = prefs.getString("${prefix}_focus_topic", "") ?: ""

        return StudyReminderConfig(
            enabled = enabled,
            daysOfWeek = days,
            hour = hour,
            minute = minute,
            leadMinutes = lead,
            frequency = frequency,
            dailyDurationMinutes = durationMin,
            focusTopic = focusTopic
        )
    }

    fun saveAndSchedule(type: StudyReminderType, config: StudyReminderConfig) {
        val prefix = type.code
        val validDays = config.effectiveDays()
        prefs.edit()
            .putBoolean("${prefix}_enabled", config.enabled)
            .putString("${prefix}_days", validDays.joinToString(","))
            .putInt("${prefix}_hour", config.hour.coerceIn(0, 23))
            .putInt("${prefix}_minute", config.minute.coerceIn(0, 59))
            .putInt("${prefix}_lead", config.leadMinutes.coerceAtLeast(0))
            .putString("${prefix}_freq", config.frequency.code)
            .putInt("${prefix}_duration_min", config.dailyDurationMinutes.coerceIn(5, 180))
            .putString("${prefix}_focus_topic", config.focusTopic.trim())
            .apply()

        if (config.enabled) {
            scheduleNextAlarm(type, config.copy(daysOfWeek = validDays))
        } else {
            cancelAlarm(type)
        }
        _remindersRevision.update { it + 1L }
    }

    fun schedulePersonalDailyReminder(
        hour: Int,
        minute: Int,
        leadMinutes: Int = 15,
        durationMinutes: Int = 20,
        focusTopic: String = "",
        frequency: StudyReminderFrequency = StudyReminderFrequency.DAILY,
        daysOfWeek: Set<Int> = ALL_WEEK_DAYS
    ) {
        val cfg = StudyReminderConfig(
            enabled = true,
            daysOfWeek = daysOfWeek,
            hour = hour,
            minute = minute,
            leadMinutes = leadMinutes,
            frequency = frequency,
            dailyDurationMinutes = durationMinutes,
            focusTopic = focusTopic.trim()
        )
        saveAndSchedule(StudyReminderType.PERSONAL_STUDY, cfg)
    }

    fun getPersonalDailySummaryFr(lang: AppLanguage = LanguagePreferences.getLanguage(context)): String {
        val cfg = getConfig(StudyReminderType.PERSONAL_STUDY)
        if (!cfg.enabled) {
            return txt(
                "Définissez un rappel quotidien pour votre étude personnelle",
                "Set a daily reminder for your personal study",
                "Configura un recordatorio diario para tu estudio personal",
                lang
            )
        }
        val timeStr = BibleReminderManager.formatTime(cfg.hour, cfg.minute, lang)
        val freqStr = when (cfg.frequency) {
            StudyReminderFrequency.DAILY -> StudyReminderFrequency.DAILY.localizedLabel(lang)
            StudyReminderFrequency.WEEKDAYS -> StudyReminderFrequency.WEEKDAYS.localizedLabel(lang)
            StudyReminderFrequency.CUSTOM -> txt(
                "${cfg.effectiveDays().size} j/sem.",
                "${cfg.effectiveDays().size} d/wk",
                "${cfg.effectiveDays().size} d/sem.",
                lang
            )
        }
        val leadStr = if (cfg.leadMinutes > 0) {
            txt(
                " · ${cfg.leadMinutes} min avant",
                " · ${cfg.leadMinutes} min before",
                " · ${cfg.leadMinutes} min antes",
                lang
            )
        } else {
            ""
        }
        val topicStr = if (cfg.focusTopic.isNotBlank()) " · ${cfg.focusTopic}" else ""
        return when (lang) {
            AppLanguage.FRENCH -> "$freqStr à $timeStr (${cfg.dailyDurationMinutes} min)$leadStr$topicStr"
            AppLanguage.ENGLISH -> "$freqStr at $timeStr (${cfg.dailyDurationMinutes} min)$leadStr$topicStr"
            AppLanguage.SPANISH -> "$freqStr a las $timeStr (${cfg.dailyDurationMinutes} min)$leadStr$topicStr"
        }
    }

    fun computeNextTriggerMillis(
        config: StudyReminderConfig,
        nowMillis: Long = System.currentTimeMillis()
    ): Long {
        val validDays = config.effectiveDays()
        val baseNow = Calendar.getInstance().apply { timeInMillis = nowMillis }

        var bestMillis = Long.MAX_VALUE
        for (dayOffset in 0..7) {
            val candidate = (baseNow.clone() as Calendar).apply {
                add(Calendar.DAY_OF_YEAR, dayOffset)
                set(Calendar.HOUR_OF_DAY, config.hour)
                set(Calendar.MINUTE, config.minute)
                set(Calendar.SECOND, 0)
                set(Calendar.MILLISECOND, 0)
            }
            val sessionDow = candidate.get(Calendar.DAY_OF_WEEK)
            if (validDays.contains(sessionDow)) {
                candidate.add(Calendar.MINUTE, -config.leadMinutes)
                if (candidate.timeInMillis > nowMillis + 1_000L && candidate.timeInMillis < bestMillis) {
                    bestMillis = candidate.timeInMillis
                }
            }
        }
        if (bestMillis == Long.MAX_VALUE) {
            val fallback = (baseNow.clone() as Calendar).apply {
                add(Calendar.DAY_OF_YEAR, 1)
                set(Calendar.HOUR_OF_DAY, config.hour)
                set(Calendar.MINUTE, config.minute)
                set(Calendar.SECOND, 0)
                set(Calendar.MILLISECOND, 0)
            }
            return fallback.timeInMillis
        }
        return bestMillis
    }

    @SuppressLint("MissingPermission")
    fun scheduleNextAlarm(type: StudyReminderType, config: StudyReminderConfig = getConfig(type)) {
        if (!config.enabled) {
            cancelAlarm(type)
            return
        }
        val triggerAt = computeNextTriggerMillis(config)
        val intent = Intent(context, BibleReminderReceiver::class.java).apply {
            action = ACTION_STUDY_REMINDER
            putExtra(EXTRA_REMINDER_TYPE, type.code)
        }
        val pendingIntent = PendingIntent.getBroadcast(
            context,
            type.requestCode,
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
                alarmManager.setExactAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, triggerAt, pendingIntent)
            } else if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.M) {
                alarmManager.setAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, triggerAt, pendingIntent)
            } else {
                alarmManager.set(AlarmManager.RTC_WAKEUP, triggerAt, pendingIntent)
            }
        } catch (_: SecurityException) {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.M) {
                alarmManager.setAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, triggerAt, pendingIntent)
            } else {
                alarmManager.set(AlarmManager.RTC_WAKEUP, triggerAt, pendingIntent)
            }
        }
    }

    fun cancelAlarm(type: StudyReminderType) {
        val intent = Intent(context, BibleReminderReceiver::class.java).apply {
            action = ACTION_STUDY_REMINDER
            putExtra(EXTRA_REMINDER_TYPE, type.code)
        }
        val pendingIntent = PendingIntent.getBroadcast(
            context,
            type.requestCode,
            intent,
            PendingIntent.FLAG_NO_CREATE or PendingIntent.FLAG_IMMUTABLE
        )
        if (pendingIntent != null) {
            alarmManager.cancel(pendingIntent)
            pendingIntent.cancel()
        }
    }

    fun rescheduleAllEnabledOnBoot() {
        StudyReminderType.entries.forEach { type ->
            val cfg = getConfig(type)
            if (cfg.enabled) {
                scheduleNextAlarm(type, cfg)
            }
        }
    }

    fun sendTestNotificationNow(type: StudyReminderType) {
        val intent = Intent(context, BibleReminderReceiver::class.java).apply {
            action = ACTION_STUDY_REMINDER
            putExtra(EXTRA_REMINDER_TYPE, type.code)
            putExtra(EXTRA_IS_TEST, true)
        }
        context.sendBroadcast(intent)
    }

    fun dispatchNotification(
        type: StudyReminderType,
        onFinished: () -> Unit = {}
    ) {
        val lang = LanguagePreferences.getLanguage(context)
        val notificationManager =
            context.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager

        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val channel = NotificationChannel(
                type.channelId,
                type.localizedChannelName(lang),
                NotificationManager.IMPORTANCE_HIGH
            ).apply {
                description = if (type == StudyReminderType.FAMILY_WORSHIP) {
                    txt(
                        "Rappels locaux pour vos rendez-vous de Culte familial",
                        "Local reminders for your Family Worship sessions",
                        "Recordatorios locales para tus sesiones de Adoración en Familia",
                        lang
                    )
                } else {
                    txt(
                        "Rappels locaux pour vos sessions d'Étude biblique individuelle",
                        "Local reminders for your Personal Bible Study sessions",
                        "Recordatorios locales para tus sesiones de Estudio Personal",
                        lang
                    )
                }
                enableVibration(true)
            }
            notificationManager.createNotificationChannel(channel)
        }

        val scope = CoroutineScope(Dispatchers.IO)
        scope.launch {
            try {
                val cfg = getConfig(type)
                val profileKey = if (type == StudyReminderType.FAMILY_WORSHIP) {
                    StudyProgramSeedData.PROFILE_FAMILY
                } else {
                    StudyProgramSeedData.PROFILE_PERSONAL
                }

                val defaultTitle = if (type == StudyReminderType.FAMILY_WORSHIP) {
                    txt(
                        "Rendez-vous Culte familial",
                        "Family Worship Reminder",
                        "Cita de Adoración en Familia",
                        lang
                    )
                } else if (cfg.frequency != StudyReminderFrequency.CUSTOM) {
                    txt(
                        "Étude personnelle quotidienne (${cfg.dailyDurationMinutes} min)",
                        "Daily Personal Study (${cfg.dailyDurationMinutes} min)",
                        "Estudio personal diario (${cfg.dailyDurationMinutes} min)",
                        lang
                    )
                } else {
                    txt(
                        "Session d'Étude biblique (${cfg.dailyDurationMinutes} min)",
                        "Bible Study Session (${cfg.dailyDurationMinutes} min)",
                        "Sesión de Estudio Bíblico (${cfg.dailyDurationMinutes} min)",
                        lang
                    )
                }

                var bodyText = if (type == StudyReminderType.FAMILY_WORSHIP) {
                    txt(
                        "C'est bientôt l'heure de votre Culte familial ! Préparez votre séance ensemble.",
                        "It's almost time for Family Worship! Get ready to study together.",
                        "¡Ya casi es hora de tu Adoración en Familia! Preparen la sesión juntos.",
                        lang
                    )
                } else {
                    buildString {
                        append(
                            txt(
                                "Prenez ${cfg.dailyDurationMinutes} min pour votre étude biblique individuelle.",
                                "Take ${cfg.dailyDurationMinutes} min for your personal Bible study.",
                                "Dedica ${cfg.dailyDurationMinutes} min a tu estudio bíblico personal.",
                                lang
                            )
                        )
                        if (cfg.focusTopic.isNotBlank()) {
                            append(
                                txt(
                                    " Objectif : ${cfg.focusTopic}.",
                                    " Goal: ${cfg.focusTopic}.",
                                    " Meta: ${cfg.focusTopic}.",
                                    lang
                                )
                            )
                        }
                    }
                }

                try {
                    val db = AppDatabase.getDatabase(context, scope)
                    val sessions = db.studySessionDao().getSessionsByProfile(profileKey).first()
                    val nextSession = sessions.firstOrNull { !it.isCompleted }
                    val timeStr = BibleReminderManager.formatTime(cfg.hour, cfg.minute, lang)
                    val leadNotice = if (cfg.leadMinutes > 0) {
                        txt(" (prévu à $timeStr)", " (scheduled at $timeStr)", " (previsto a las $timeStr)", lang)
                    } else {
                        ""
                    }
                    if (type == StudyReminderType.PERSONAL_STUDY) {
                        val parts = mutableListOf<String>()
                        if (cfg.focusTopic.isNotBlank()) {
                            parts.add(
                                txt(
                                    "Objectif$leadNotice : ${cfg.focusTopic}",
                                    "Goal$leadNotice: ${cfg.focusTopic}",
                                    "Meta$leadNotice: ${cfg.focusTopic}",
                                    lang
                                )
                            )
                        }
                        if (nextSession != null) {
                            val localizedTheme = StudyContentLocalization.translateTheme(nextSession.theme, lang)
                            val localizedRefs = StudyContentLocalization.translateReferences(nextSession.references, lang)
                            val refPart = if (localizedRefs.isNotBlank()) " — $localizedRefs" else ""
                            parts.add(
                                txt(
                                    "Thème : $localizedTheme$refPart",
                                    "Theme: $localizedTheme$refPart",
                                    "Tema: $localizedTheme$refPart",
                                    lang
                                )
                            )
                        }
                        if (parts.isNotEmpty()) {
                            bodyText = parts.joinToString(" · ")
                        }
                    } else if (nextSession != null) {
                        val localizedTheme = StudyContentLocalization.translateTheme(nextSession.theme, lang)
                        val localizedRefs = StudyContentLocalization.translateReferences(nextSession.references, lang)
                        val refPart = if (localizedRefs.isNotBlank()) " — $localizedRefs" else ""
                        bodyText = txt(
                            "Thème$leadNotice : $localizedTheme$refPart",
                            "Theme$leadNotice: $localizedTheme$refPart",
                            "Tema$leadNotice: $localizedTheme$refPart",
                            lang
                        )
                    }
                } catch (_: Exception) {
                    // Conserve le texte par défaut
                }

                val openIntent = Intent(context, MainActivity::class.java).apply {
                    flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP
                    putExtra(EXTRA_TARGET_TAB, type.targetTabIndex)
                }
                val contentPendingIntent = PendingIntent.getActivity(
                    context,
                    type.requestCode,
                    openIntent,
                    PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
                )

                val notification = NotificationCompat.Builder(context, type.channelId)
                    .setSmallIcon(R.mipmap.ic_launcher)
                    .setContentTitle(defaultTitle)
                    .setContentText(bodyText)
                    .setStyle(NotificationCompat.BigTextStyle().bigText(bodyText))
                    .setCategory(NotificationCompat.CATEGORY_REMINDER)
                    .setVisibility(NotificationCompat.VISIBILITY_PRIVATE)
                    .setPriority(NotificationCompat.PRIORITY_HIGH)
                    .setContentIntent(contentPendingIntent)
                    .setAutoCancel(true)
                    .build()

                val notifId = if (type == StudyReminderType.FAMILY_WORSHIP) FAMILY_NOTIF_ID else PERSONAL_NOTIF_ID
                runCatching {
                    notificationManager.notify(notifId, notification)
                }
            } finally {
                onFinished()
            }
        }
    }
}
