package com.example.reminder

import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.os.Build
import androidx.core.app.NotificationCompat
import com.example.MainActivity
import com.example.R
import com.example.data.local.AppDatabase
import com.example.data.local.BiblePlanEngine
import com.example.data.local.BiblePlanPreferences
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch
import java.util.Calendar
import java.util.concurrent.TimeUnit

class BibleReminderReceiver : BroadcastReceiver() {

    companion object {
        const val ACTION_DAILY_REMINDER = "com.example.ACTION_BIBLE_DAILY_REMINDER"
        const val CHANNEL_ID = "bible_reading_reminders"
        const val CHANNEL_NAME = "Rappels de lecture de la Bible"
        const val NOTIFICATION_ID = 1001
        private const val NOTIFICATION_ID_1H_BEFORE = 1001
        private const val NOTIFICATION_ID_30M_BEFORE = 1002
        private const val NOTIFICATION_ID_AT_TIME = 1000
    }

    override fun onReceive(context: Context, intent: Intent?) {
        val action = intent?.action

        if (action == Intent.ACTION_BOOT_COMPLETED) {
            // Après redémarrage du téléphone, reprogrammer tous les rappels activés
            val bibleManager = BibleReminderManager(context)
            bibleManager.rescheduleEnabledReminders()
            StudyNotificationManager(context).rescheduleAllEnabledOnBoot()
            return
        }

        if (action == ACTION_DAILY_REMINDER) {
            val leadMinutes = intent.getIntExtra(
                BibleReminderManager.EXTRA_LEAD_MINUTES,
                BibleReminderManager.LEAD_AT_TIME
            )
            val isTest = intent.getBooleanExtra(BibleReminderManager.EXTRA_IS_TEST, false)

            if (!isTest) {
                val bibleManager = BibleReminderManager(context)
                bibleManager.rescheduleEnabledReminders()
            }
            val pendingResult = runCatching { goAsync() }.getOrNull()
            showBibleNotification(context, leadMinutes) {
                runCatching { pendingResult?.finish() }
            }
            return
        }

        if (action == StudyNotificationManager.ACTION_STUDY_REMINDER) {
            val typeCode = intent.getStringExtra(StudyNotificationManager.EXTRA_REMINDER_TYPE)
            val type = StudyReminderType.fromCode(typeCode)
            val isTest = intent.getBooleanExtra(StudyNotificationManager.EXTRA_IS_TEST, false)
            val studyManager = StudyNotificationManager(context)
            if (!isTest && studyManager.getConfig(type).enabled) {
                studyManager.scheduleNextAlarm(type)
            }
            val pendingResult = runCatching { goAsync() }.getOrNull()
            studyManager.dispatchNotification(type) {
                runCatching { pendingResult?.finish() }
            }
        }
    }

    private fun showBibleNotification(
        context: Context,
        leadMinutes: Int,
        onFinished: () -> Unit = {}
    ) {
        val notificationManager = context.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager

        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val channel = NotificationChannel(
                CHANNEL_ID,
                CHANNEL_NAME,
                NotificationManager.IMPORTANCE_HIGH
            ).apply {
                description = "Notifications 1 h et 30 min avant l'heure choisie pour votre lecture de la Bible"
                enableVibration(true)
            }
            notificationManager.createNotificationChannel(channel)
        }

        val bibleManager = BibleReminderManager(context)
        val targetHour = bibleManager.getReminderHour()
        val targetMinute = bibleManager.getReminderMinute()
        val targetTimeFr = BibleReminderManager.formatTimeFr(targetHour, targetMinute)

        val scope = CoroutineScope(Dispatchers.IO)
        scope.launch {
            try {
                var portionRef = "Votre portion biblique du jour vous attend"
                var planDesc = "Lecture quotidienne"

                try {
                    val db = AppDatabase.getDatabase(context, scope)
                    val all = db.bibleReadingDao().getAllReadings().first()
                    val planPrefs = BiblePlanPreferences(context)
                    val planConfig = planPrefs.loadConfig()
                    val sliceKeys = planPrefs.loadCompletedSliceKeys()
                    val scheduled = BiblePlanEngine.scheduleReadings(all, planConfig)

                    // Calculer le décalage du jour par rapport à la date de départ du plan
                    val todayCal = Calendar.getInstance().apply {
                        set(Calendar.HOUR_OF_DAY, 0)
                        set(Calendar.MINUTE, 0)
                        set(Calendar.SECOND, 0)
                        set(Calendar.MILLISECOND, 0)
                    }
                    val startCal = Calendar.getInstance().apply {
                        timeInMillis = planConfig.startDateMillis
                        set(Calendar.HOUR_OF_DAY, 0)
                        set(Calendar.MINUTE, 0)
                        set(Calendar.SECOND, 0)
                        set(Calendar.MILLISECOND, 0)
                    }
                    val todayDayOffset = TimeUnit.MILLISECONDS.toDays(
                        todayCal.timeInMillis - startCal.timeInMillis
                    ).toInt().coerceAtLeast(0)

                    val todayUnread = scheduled.firstOrNull { s ->
                        val done = s.entity.isCompleted ||
                            (s.totalPartsForEntity > 1 && sliceKeys.contains(s.portionKey))
                        s.dayOffset == todayDayOffset && !done
                    }
                    val nextUnread = todayUnread ?: scheduled.firstOrNull { s ->
                        val done = s.entity.isCompleted ||
                            (s.totalPartsForEntity > 1 && sliceKeys.contains(s.portionKey))
                        !done
                    }
                    if (nextUnread != null) {
                        portionRef = "${nextUnread.displayBook} ${nextUnread.displayChapters}"
                        planDesc = "${planConfig.duration.shortLabelFr} · ${planConfig.order.labelFr}"
                    }
                } catch (_: Exception) {
                    // Utiliser le texte par défaut
                }

                val (title, body, notifId) = when (leadMinutes) {
                    BibleReminderManager.LEAD_1_HOUR -> Triple(
                        "Lecture biblique dans 1 h ($targetTimeFr)",
                        "Préparez votre moment de lecture ($planDesc) : $portionRef",
                        NOTIFICATION_ID_1H_BEFORE
                    )
                    BibleReminderManager.LEAD_30_MIN -> Triple(
                        "Lecture biblique dans 30 min ($targetTimeFr)",
                        "Votre lecture du jour approche ($planDesc) : $portionRef",
                        NOTIFICATION_ID_30M_BEFORE
                    )
                    else -> Triple(
                        "Lecture biblique du jour ($targetTimeFr)",
                        "$planDesc : $portionRef",
                        NOTIFICATION_ID_AT_TIME
                    )
                }

                val openAppIntent = Intent(context, MainActivity::class.java).apply {
                    flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP
                    putExtra(StudyNotificationManager.EXTRA_TARGET_TAB, 3)
                }

                val pendingIntent = PendingIntent.getActivity(
                    context,
                    100 + leadMinutes,
                    openAppIntent,
                    PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
                )

                val notification = NotificationCompat.Builder(context, CHANNEL_ID)
                    .setSmallIcon(R.mipmap.ic_launcher)
                    .setContentTitle(title)
                    .setContentText(body)
                    .setStyle(NotificationCompat.BigTextStyle().bigText(body))
                    .setPriority(NotificationCompat.PRIORITY_HIGH)
                    .setContentIntent(pendingIntent)
                    .setAutoCancel(true)
                    .build()

                runCatching {
                    notificationManager.notify(notifId, notification)
                }
            } finally {
                onFinished()
            }
        }
    }
}
