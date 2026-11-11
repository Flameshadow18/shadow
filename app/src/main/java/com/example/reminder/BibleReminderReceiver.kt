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
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch

class BibleReminderReceiver : BroadcastReceiver() {

    companion object {
        const val ACTION_DAILY_REMINDER = "com.example.ACTION_BIBLE_DAILY_REMINDER"
        const val CHANNEL_ID = "bible_reading_reminders"
        const val CHANNEL_NAME = "Rappels de lecture de la Bible"
        const val NOTIFICATION_ID = 1001
    }

    override fun onReceive(context: Context, intent: Intent?) {
        val action = intent?.action

        if (action == Intent.ACTION_BOOT_COMPLETED) {
            // Après redémarrage du téléphone, reprogrammer le rappel si activé
            val manager = BibleReminderManager(context)
            if (manager.isReminderEnabled()) {
                manager.scheduleDailyReminder(manager.getReminderHour(), manager.getReminderMinute())
            }
            return
        }

        if (action == ACTION_DAILY_REMINDER) {
            // Afficher la notification avec le prochain chapitre de la base Room
            showNotification(context)

            // Reprogrammer pour le jour suivant
            val manager = BibleReminderManager(context)
            if (manager.isReminderEnabled()) {
                manager.scheduleDailyReminder(manager.getReminderHour(), manager.getReminderMinute())
            }
        }
    }

    private fun showNotification(context: Context) {
        val notificationManager = context.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager

        // Création du canal de notification (Android 8+)
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val channel = NotificationChannel(
                CHANNEL_ID,
                CHANNEL_NAME,
                NotificationManager.IMPORTANCE_DEFAULT
            ).apply {
                description = "Notifications quotidiennes pour votre plan de lecture de la Bible"
                enableVibration(true)
            }
            notificationManager.createNotificationChannel(channel)
        }

        // Lancement en tâche asynchrone pour interroger la base Room
        val scope = CoroutineScope(Dispatchers.IO)
        scope.launch {
            var readingText = "Votre chapitre biblique du jour vous attend. Prenez quelques minutes pour méditer !"

            try {
                val db = AppDatabase.getDatabase(context, scope)
                val all = db.bibleReadingDao().getAllReadings().first()
                val nextUnread = all.firstOrNull { !it.isCompleted }
                if (nextUnread != null) {
                    readingText = "Lecture du jour : ${nextUnread.book} ${nextUnread.chapters} (${nextUnread.sectionName})"
                }
            } catch (e: Exception) {
                // Utiliser le texte par défaut
            }

            val openAppIntent = Intent(context, MainActivity::class.java).apply {
                flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP
            }

            val pendingIntent = PendingIntent.getActivity(
                context,
                0,
                openAppIntent,
                PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
            )

            val notification = NotificationCompat.Builder(context, CHANNEL_ID)
                .setSmallIcon(R.mipmap.ic_launcher)
                .setContentTitle("Lecture biblique quotidienne 📖")
                .setContentText(readingText)
                .setStyle(NotificationCompat.BigTextStyle().bigText(readingText))
                .setPriority(NotificationCompat.PRIORITY_DEFAULT)
                .setContentIntent(pendingIntent)
                .setAutoCancel(true)
                .build()

            notificationManager.notify(NOTIFICATION_ID, notification)
        }
    }
}
