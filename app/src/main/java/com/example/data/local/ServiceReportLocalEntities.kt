package com.example.data.local

import androidx.room.Entity
import androidx.room.Index
import androidx.room.PrimaryKey

object ServiceSyncState {
    const val PENDING_UPLOAD = "PENDING_UPLOAD"
    const val SYNCED = "SYNCED"
    const val PENDING_DELETE = "PENDING_DELETE"
}

/**
 * Brouillon auto-sauvegardé dans Room pour toute saisie en cours d'un rapport de prédication.
 * Garantit aucune perte de données lors d'une interruption accidentelle (crash, fermeture, rotation, appel).
 */
@Entity(tableName = "service_report_drafts")
data class ServiceReportDraftEntity(
    @PrimaryKey val uid: String,
    val selectedYear: Int,
    val selectedMonthZero: Int,
    val dateIso: String,
    val activityTypeName: String,
    val hours: Int,
    val minutes: Int,
    val note: String,
    val isComposerOpen: Boolean,
    val hasUserEdits: Boolean,
    val updatedAt: Long = System.currentTimeMillis()
)

/**
 * Sauvegarde locale Room des entrées d'heures validées (cache hors ligne + file d'attente de synchro).
 */
@Entity(
    tableName = "service_logs_local",
    indices = [
        Index(value = ["uid"]),
        Index(value = ["monthKey"])
    ]
)
data class ServiceLogLocalEntity(
    @PrimaryKey val id: String,
    val uid: String,
    val dateIso: String,
    val monthKey: String,
    val yearKey: String,
    val activityType: String,
    val minutes: Int,
    val note: String,
    val syncState: String = ServiceSyncState.PENDING_UPLOAD,
    val updatedAt: Long = System.currentTimeMillis()
)

/**
 * Sauvegarde locale Room du rapport mensuel (nombre de cours bibliques donnés pendant le mois).
 */
@Entity(
    tableName = "service_monthly_reports_local",
    indices = [
        Index(value = ["uid"]),
        Index(value = ["monthKey"])
    ]
)
data class ServiceMonthlyReportLocalEntity(
    @PrimaryKey val reportKey: String,
    val uid: String,
    val monthKey: String,
    val bibleStudiesCount: Int,
    val syncState: String = ServiceSyncState.PENDING_UPLOAD,
    val updatedAt: Long = System.currentTimeMillis()
) {
    companion object {
        fun keyFor(uid: String, monthKey: String): String = "${uid}_$monthKey"
    }
}
