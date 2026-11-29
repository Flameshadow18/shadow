package com.example.data.local

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import kotlinx.coroutines.flow.Flow

@Dao
interface ServiceReportLocalDao {

    // --- Brouillon en cours de saisie ---

    @Query("SELECT * FROM service_report_drafts WHERE uid = :uid LIMIT 1")
    fun observeDraft(uid: String): Flow<ServiceReportDraftEntity?>

    @Query("SELECT * FROM service_report_drafts WHERE uid = :uid LIMIT 1")
    suspend fun getDraftOnce(uid: String): ServiceReportDraftEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertDraft(draft: ServiceReportDraftEntity)

    @Query("DELETE FROM service_report_drafts WHERE uid = :uid")
    suspend fun deleteDraft(uid: String)

    // --- Entrées d'heures de prédication sauvegardées localement ---

    @Query(
        "SELECT * FROM service_logs_local " +
            "WHERE uid = :uid AND syncState != '${ServiceSyncState.PENDING_DELETE}' " +
            "ORDER BY dateIso DESC, updatedAt DESC"
    )
    fun observeLocalLogs(uid: String): Flow<List<ServiceLogLocalEntity>>

    @Query("SELECT * FROM service_logs_local WHERE uid = :uid")
    suspend fun getAllLocalLogsOnce(uid: String): List<ServiceLogLocalEntity>

    @Query("SELECT * FROM service_logs_local WHERE uid = :uid AND syncState = '${ServiceSyncState.PENDING_UPLOAD}'")
    suspend fun getPendingUploadLogs(uid: String): List<ServiceLogLocalEntity>

    @Query("SELECT * FROM service_logs_local WHERE uid = :uid AND syncState = '${ServiceSyncState.PENDING_DELETE}'")
    suspend fun getPendingDeleteLogs(uid: String): List<ServiceLogLocalEntity>

    @Query(
        "SELECT COUNT(*) FROM service_logs_local " +
            "WHERE uid = :uid AND syncState != '${ServiceSyncState.SYNCED}'"
    )
    fun observePendingLogsCount(uid: String): Flow<Int>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertLog(log: ServiceLogLocalEntity)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertLogs(logs: List<ServiceLogLocalEntity>)

    @Query(
        "UPDATE service_logs_local SET syncState = '${ServiceSyncState.SYNCED}', updatedAt = :updatedAt WHERE id = :id"
    )
    suspend fun markLogSynced(id: String, updatedAt: Long = System.currentTimeMillis())

    @Query(
        "UPDATE service_logs_local SET syncState = '${ServiceSyncState.PENDING_DELETE}', updatedAt = :updatedAt WHERE id = :id"
    )
    suspend fun markLogPendingDelete(id: String, updatedAt: Long = System.currentTimeMillis())

    @Query("DELETE FROM service_logs_local WHERE id = :id")
    suspend fun deleteLogById(id: String)

    @Query("DELETE FROM service_logs_local WHERE id IN (:ids)")
    suspend fun deleteLogsByIds(ids: List<String>)

    // --- Rapports mensuels (cours bibliques) sauvegardés localement ---

    @Query("SELECT * FROM service_monthly_reports_local WHERE uid = :uid")
    fun observeLocalMonthlyReports(uid: String): Flow<List<ServiceMonthlyReportLocalEntity>>

    @Query("SELECT * FROM service_monthly_reports_local WHERE uid = :uid")
    suspend fun getAllLocalMonthlyReportsOnce(uid: String): List<ServiceMonthlyReportLocalEntity>

    @Query(
        "SELECT * FROM service_monthly_reports_local " +
            "WHERE uid = :uid AND syncState = '${ServiceSyncState.PENDING_UPLOAD}'"
    )
    suspend fun getPendingMonthlyReports(uid: String): List<ServiceMonthlyReportLocalEntity>

    @Query(
        "SELECT COUNT(*) FROM service_monthly_reports_local " +
            "WHERE uid = :uid AND syncState != '${ServiceSyncState.SYNCED}'"
    )
    fun observePendingMonthlyReportsCount(uid: String): Flow<Int>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertMonthlyReport(report: ServiceMonthlyReportLocalEntity)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertMonthlyReports(reports: List<ServiceMonthlyReportLocalEntity>)

    @Query(
        "UPDATE service_monthly_reports_local SET syncState = '${ServiceSyncState.SYNCED}', updatedAt = :updatedAt WHERE reportKey = :reportKey"
    )
    suspend fun markMonthlyReportSynced(reportKey: String, updatedAt: Long = System.currentTimeMillis())

    @Query("DELETE FROM service_logs_local WHERE uid = :uid")
    suspend fun deleteAllLogsForUser(uid: String)

    @Query("DELETE FROM service_monthly_reports_local WHERE uid = :uid")
    suspend fun deleteAllMonthlyReportsForUser(uid: String)
}
