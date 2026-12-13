package com.example.data.repository

import android.content.Context
import android.util.Log
import com.example.R
import com.example.data.local.ServiceLogLocalEntity
import com.example.data.local.ServiceMonthlyReportLocalEntity
import com.example.data.local.ServiceReportDraftEntity
import com.example.data.local.ServiceReportLocalDao
import com.example.data.local.ServiceSyncState
import com.example.data.remote.OperationType
import com.example.data.remote.ServiceLogDoc
import com.example.data.remote.ServiceMonthlyReportDoc
import com.example.data.remote.handleFirestoreError
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.firestore.DocumentSnapshot
import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.FirebaseFirestoreException
import com.google.firebase.firestore.snapshots
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.NonCancellable
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.onStart
import kotlinx.coroutines.tasks.await
import kotlinx.coroutines.withContext
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import java.util.UUID

class ServiceReportRepository(
    private val db: FirebaseFirestore? = null,
    private val auth: FirebaseAuth? = null,
    private val localDao: ServiceReportLocalDao? = null
) {
    constructor(context: Context) : this(
        db = FirebaseFirestore.getInstance(
            context.applicationContext.getString(R.string.firestore_database_id)
        ),
        auth = FirebaseAuth.getInstance(),
        localDao = null
    )

    private fun resolveUserId(uidOverride: String? = null): String {
        auth?.currentUser?.uid?.let { return it }
        if (!uidOverride.isNullOrBlank() && (db == null || localDao != null)) {
            return uidOverride
        }
        throw IllegalStateException("Utilisateur non authentifié.")
    }

    private fun todayIsoDate(): String = SimpleDateFormat("yyyy-MM-dd", Locale.US).format(Date())

    // --- Auto-sauvegarde des brouillons dans Room ---

    fun observeDraft(uid: String): Flow<ServiceReportDraftEntity?> {
        return localDao?.observeDraft(uid) ?: flowOf(null)
    }

    suspend fun getDraftOnce(uid: String): ServiceReportDraftEntity? = withContext(Dispatchers.IO) {
        localDao?.getDraftOnce(uid)
    }

    suspend fun saveDraft(draft: ServiceReportDraftEntity) = withContext(NonCancellable + Dispatchers.IO) {
        localDao?.upsertDraft(draft)
    }

    suspend fun clearDraft(uid: String) = withContext(NonCancellable + Dispatchers.IO) {
        localDao?.deleteDraft(uid)
    }

    fun observePendingSyncCount(uid: String): Flow<Int> {
        val dao = localDao ?: return flowOf(0)
        return combine(
            dao.observePendingLogsCount(uid),
            dao.observePendingMonthlyReportsCount(uid)
        ) { logsCount, reportsCount ->
            logsCount + reportsCount
        }
    }

    // --- Entrées d'heures de prédication (Offline-first Room + Synchro Firestore) ---

    fun observeServiceLogs(uid: String): Flow<List<ServiceLogDoc>> {
        val dao = localDao
        val firestore = db
        if (dao == null) {
            val remoteDb = requireNotNull(firestore) { "FirebaseFirestore requis sans DAO local." }
            val path = "users/$uid/service_logs"
            return remoteDb.collection("users").document(uid).collection("service_logs")
                .snapshots()
                .map { snapshot ->
                    snapshot.toObjects(
                        ServiceLogDoc::class.java,
                        DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
                    ).sortedByDescending { it.dateIso }
                }
                .catch { error ->
                    val firestoreError = generateSequence(error) { it.cause }
                        .filterIsInstance<FirebaseFirestoreException>()
                        .firstOrNull()
                    if (firestoreError == null && error is CancellationException) throw error
                    val toLog = firestoreError ?: (error as? Exception)
                    if (toLog != null && auth?.currentUser?.uid == uid) {
                        handleFirestoreError(toLog, OperationType.LIST, path)
                        Log.w("ServiceReportRepo", "Error observing service logs", toLog)
                    }
                    throw error
                }
        }

        val remoteSyncFlow: Flow<Unit> = if (firestore != null) {
            firestore.collection("users").document(uid).collection("service_logs")
                .snapshots()
                .map { snapshot ->
                    val remoteLogs = snapshot.toObjects(
                        ServiceLogDoc::class.java,
                        DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
                    )
                    reconcileRemoteLogsToLocal(dao, uid, remoteLogs)
                }
                .catch { error ->
                    if (error is CancellationException) throw error
                    Log.w("ServiceReportRepo", "Lecture Firestore service_logs en pause, repli sur Room", error)
                    emit(Unit)
                }
                .onStart { emit(Unit) }
        } else {
            flowOf(Unit)
        }

        return combine(dao.observeLocalLogs(uid), remoteSyncFlow) { localLogs, _ ->
            localLogs.map { it.toDoc() }
        }
    }

    fun observeMonthlyReports(uid: String): Flow<List<ServiceMonthlyReportDoc>> {
        val dao = localDao
        val firestore = db
        if (dao == null) {
            val remoteDb = requireNotNull(firestore) { "FirebaseFirestore requis sans DAO local." }
            val path = "users/$uid/service_monthly_reports"
            return remoteDb.collection("users").document(uid).collection("service_monthly_reports")
                .snapshots()
                .map { snapshot ->
                    snapshot.toObjects(
                        ServiceMonthlyReportDoc::class.java,
                        DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
                    )
                }
                .catch { error ->
                    val firestoreError = generateSequence(error) { it.cause }
                        .filterIsInstance<FirebaseFirestoreException>()
                        .firstOrNull()
                    if (firestoreError == null && error is CancellationException) throw error
                    val toLog = firestoreError ?: (error as? Exception)
                    if (toLog != null && auth?.currentUser?.uid == uid) {
                        handleFirestoreError(toLog, OperationType.LIST, path)
                        Log.w("ServiceReportRepo", "Error observing monthly service reports", toLog)
                    }
                    throw error
                }
        }

        val remoteSyncFlow: Flow<Unit> = if (firestore != null) {
            firestore.collection("users").document(uid).collection("service_monthly_reports")
                .snapshots()
                .map { snapshot ->
                    val remoteReports = snapshot.toObjects(
                        ServiceMonthlyReportDoc::class.java,
                        DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
                    )
                    reconcileRemoteMonthlyReportsToLocal(dao, uid, remoteReports)
                }
                .catch { error ->
                    if (error is CancellationException) throw error
                    Log.w("ServiceReportRepo", "Lecture Firestore rapports mensuels en pause, repli sur Room", error)
                    emit(Unit)
                }
                .onStart { emit(Unit) }
        } else {
            flowOf(Unit)
        }

        return combine(dao.observeLocalMonthlyReports(uid), remoteSyncFlow) { localReports, _ ->
            localReports.map { it.toDoc() }
        }
    }

    suspend fun setMonthlyBibleStudiesCount(
        monthKey: String,
        count: Int,
        uidOverride: String? = null
    ): Result<Unit> {
        val uid = resolveUserId(uidOverride)
        require(monthKey.matches(Regex("\\d{4}-\\d{2}"))) { "monthKey invalide: $monthKey" }
        val safeCount = count.coerceIn(0, 200)
        val reportKey = ServiceMonthlyReportLocalEntity.keyFor(uid, monthKey)
        val now = System.currentTimeMillis()

        // 1. Sauvegarde immédiate dans Room avant l'envoi cloud
        localDao?.let { dao ->
            withContext(NonCancellable + Dispatchers.IO) {
                dao.upsertMonthlyReport(
                    ServiceMonthlyReportLocalEntity(
                        reportKey = reportKey,
                        uid = uid,
                        monthKey = monthKey,
                        bibleStudiesCount = safeCount,
                        syncState = if (db != null) ServiceSyncState.PENDING_UPLOAD else ServiceSyncState.SYNCED,
                        updatedAt = now
                    )
                )
            }
        }

        val remoteDb = db ?: return Result.success(Unit)
        if (auth?.currentUser?.uid != uid) {
            // Utilisateur pas encore ré-authentifié : la donnée reste en sécurité dans Room
            return Result.success(Unit)
        }

        val docRef = remoteDb.collection("users").document(uid)
            .collection("service_monthly_reports").document(monthKey)

        return try {
            val snap = docRef.get().await()
            if (snap.exists()) {
                docRef.update(
                    mapOf(
                        "bibleStudiesCount" to safeCount,
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                ).await()
            } else {
                docRef.set(
                    mapOf(
                        "userId" to uid,
                        "monthKey" to monthKey,
                        "bibleStudiesCount" to safeCount,
                        "createdAt" to FieldValue.serverTimestamp(),
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                ).await()
            }
            localDao?.markMonthlyReportSynced(reportKey, System.currentTimeMillis())
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, docRef.path)
            if (localDao != null) {
                Result.success(Unit)
            } else {
                Result.failure(e)
            }
        }
    }

    suspend fun addServiceLog(
        dateIso: String,
        activityType: String,
        minutes: Int,
        note: String,
        uidOverride: String? = null
    ): Result<String> {
        val uid = resolveUserId(uidOverride)
        val safeDate = if (dateIso.length == 10) dateIso else todayIsoDate()
        val monthKey = safeDate.substring(0, 7)
        val yearKey = safeDate.substring(0, 4)
        val safeMinutes = minutes.coerceIn(1, 1440)
        val safeNote = note.trim().take(500)
        val now = System.currentTimeMillis()

        val remoteDb = db
        val docRef = remoteDb?.collection("users")?.document(uid)?.collection("service_logs")?.document()
        val docId = docRef?.id ?: UUID.randomUUID().toString()

        // 1. Persistance immédiate dans Room + suppression du brouillon (protégé contre toute interruption)
        localDao?.let { dao ->
            withContext(NonCancellable + Dispatchers.IO) {
                dao.upsertLog(
                    ServiceLogLocalEntity(
                        id = docId,
                        uid = uid,
                        dateIso = safeDate,
                        monthKey = monthKey,
                        yearKey = yearKey,
                        activityType = activityType,
                        minutes = safeMinutes,
                        note = safeNote,
                        syncState = if (remoteDb != null) ServiceSyncState.PENDING_UPLOAD else ServiceSyncState.SYNCED,
                        updatedAt = now
                    )
                )
                dao.deleteDraft(uid)
            }
        }

        if (docRef == null) {
            return Result.success(docId)
        }
        if (auth?.currentUser?.uid != uid) {
            return Result.success(docId)
        }

        val payload = mapOf(
            "userId" to uid,
            "dateIso" to safeDate,
            "monthKey" to monthKey,
            "yearKey" to yearKey,
            "activityType" to activityType,
            "minutes" to safeMinutes,
            "note" to safeNote,
            "createdAt" to FieldValue.serverTimestamp(),
            "updatedAt" to FieldValue.serverTimestamp()
        )

        return try {
            docRef.set(payload).await()
            localDao?.markLogSynced(docId, System.currentTimeMillis())
            Result.success(docId)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, docRef.path)
            if (localDao != null) {
                // Sauvegardé dans Room en attente de synchro cloud
                Result.success(docId)
            } else {
                Result.failure(e)
            }
        }
    }

    suspend fun deleteServiceLog(
        logId: String,
        uidOverride: String? = null
    ): Result<Unit> {
        val uid = resolveUserId(uidOverride)

        localDao?.let { dao ->
            withContext(NonCancellable + Dispatchers.IO) {
                if (db != null) {
                    dao.markLogPendingDelete(logId, System.currentTimeMillis())
                } else {
                    dao.deleteLogById(logId)
                }
            }
        }

        val remoteDb = db ?: return Result.success(Unit)
        if (auth?.currentUser?.uid != uid) {
            return Result.success(Unit)
        }

        val docRef = remoteDb.collection("users").document(uid).collection("service_logs").document(logId)
        return try {
            docRef.delete().await()
            localDao?.deleteLogById(logId)
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, docRef.path)
            if (localDao != null) {
                Result.success(Unit)
            } else {
                Result.failure(e)
            }
        }
    }

    /**
     * Envoie vers Firestore les saisies sauvegardées localement dans Room lors d'une coupure réseau
     * ou d'une interruption de l'application.
     */
    suspend fun syncPendingChanges(uid: String) = withContext(Dispatchers.IO) {
        val dao = localDao ?: return@withContext
        val remoteDb = db ?: return@withContext
        if (auth?.currentUser?.uid != uid) return@withContext

        val pendingUploads = dao.getPendingUploadLogs(uid)
        pendingUploads.forEach { entity ->
            try {
                val docRef = remoteDb.collection("users").document(uid)
                    .collection("service_logs").document(entity.id)
                docRef.set(
                    mapOf(
                        "userId" to uid,
                        "dateIso" to entity.dateIso,
                        "monthKey" to entity.monthKey,
                        "yearKey" to entity.yearKey,
                        "activityType" to entity.activityType,
                        "minutes" to entity.minutes,
                        "note" to entity.note,
                        "createdAt" to FieldValue.serverTimestamp(),
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                ).await()
                dao.markLogSynced(entity.id, System.currentTimeMillis())
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                Log.w("ServiceReportRepo", "Échec synchro log en attente ${entity.id}", e)
            }
        }

        val pendingDeletes = dao.getPendingDeleteLogs(uid)
        pendingDeletes.forEach { entity ->
            try {
                remoteDb.collection("users").document(uid)
                    .collection("service_logs").document(entity.id)
                    .delete().await()
                dao.deleteLogById(entity.id)
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                Log.w("ServiceReportRepo", "Échec suppression log en attente ${entity.id}", e)
            }
        }

        val pendingReports = dao.getPendingMonthlyReports(uid)
        pendingReports.forEach { report ->
            try {
                val docRef = remoteDb.collection("users").document(uid)
                    .collection("service_monthly_reports").document(report.monthKey)
                val snap = docRef.get().await()
                if (snap.exists()) {
                    docRef.update(
                        mapOf(
                            "bibleStudiesCount" to report.bibleStudiesCount,
                            "updatedAt" to FieldValue.serverTimestamp()
                        )
                    ).await()
                } else {
                    docRef.set(
                        mapOf(
                            "userId" to uid,
                            "monthKey" to report.monthKey,
                            "bibleStudiesCount" to report.bibleStudiesCount,
                            "createdAt" to FieldValue.serverTimestamp(),
                            "updatedAt" to FieldValue.serverTimestamp()
                        )
                    ).await()
                }
                dao.markMonthlyReportSynced(report.reportKey, System.currentTimeMillis())
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                Log.w("ServiceReportRepo", "Échec synchro rapport mensuel ${report.monthKey}", e)
            }
        }
    }

    private suspend fun reconcileRemoteLogsToLocal(
        dao: ServiceReportLocalDao,
        uid: String,
        remoteLogs: List<ServiceLogDoc>
    ) = withContext(Dispatchers.IO) {
        val existingLocal = dao.getAllLocalLogsOnce(uid)
        val pendingIds = existingLocal
            .filter { it.syncState != ServiceSyncState.SYNCED }
            .map { it.id }
            .toSet()

        val remoteIds = remoteLogs.map { it.id }.toSet()
        val staleSyncedIds = existingLocal
            .filter { it.syncState == ServiceSyncState.SYNCED && it.id !in remoteIds }
            .map { it.id }

        val upserts = remoteLogs
            .filter { it.id.isNotBlank() && it.id !in pendingIds }
            .map { doc ->
                val safeDate = doc.dateIso.ifBlank { todayIsoDate() }
                ServiceLogLocalEntity(
                    id = doc.id,
                    uid = uid,
                    dateIso = safeDate,
                    monthKey = doc.monthKey.ifBlank { safeDate.take(7) },
                    yearKey = doc.yearKey.ifBlank { safeDate.take(4) },
                    activityType = doc.activityType,
                    minutes = doc.minutes,
                    note = doc.note,
                    syncState = ServiceSyncState.SYNCED,
                    updatedAt = doc.updatedAt?.toDate()?.time ?: System.currentTimeMillis()
                )
            }

        if (upserts.isNotEmpty()) {
            dao.upsertLogs(upserts)
        }
        if (staleSyncedIds.isNotEmpty()) {
            dao.deleteLogsByIds(staleSyncedIds)
        }
    }

    private suspend fun reconcileRemoteMonthlyReportsToLocal(
        dao: ServiceReportLocalDao,
        uid: String,
        remoteReports: List<ServiceMonthlyReportDoc>
    ) = withContext(Dispatchers.IO) {
        val existingLocal = dao.getAllLocalMonthlyReportsOnce(uid)
        val pendingKeys = existingLocal
            .filter { it.syncState != ServiceSyncState.SYNCED }
            .map { it.reportKey }
            .toSet()

        val upserts = remoteReports.mapNotNull { doc ->
            val monthKey = doc.monthKey.ifBlank { doc.id }
            if (monthKey.isBlank()) return@mapNotNull null
            val key = ServiceMonthlyReportLocalEntity.keyFor(uid, monthKey)
            if (key in pendingKeys) return@mapNotNull null
            ServiceMonthlyReportLocalEntity(
                reportKey = key,
                uid = uid,
                monthKey = monthKey,
                bibleStudiesCount = doc.bibleStudiesCount,
                syncState = ServiceSyncState.SYNCED,
                updatedAt = doc.updatedAt?.toDate()?.time ?: System.currentTimeMillis()
            )
        }
        if (upserts.isNotEmpty()) {
            dao.upsertMonthlyReports(upserts)
        }
    }

    private fun ServiceLogLocalEntity.toDoc(): ServiceLogDoc = ServiceLogDoc(
        id = id,
        userId = uid,
        dateIso = dateIso,
        monthKey = monthKey,
        yearKey = yearKey,
        activityType = activityType,
        minutes = minutes,
        note = note
    )

    private fun ServiceMonthlyReportLocalEntity.toDoc(): ServiceMonthlyReportDoc = ServiceMonthlyReportDoc(
        id = monthKey,
        userId = uid,
        monthKey = monthKey,
        bibleStudiesCount = bibleStudiesCount
    )
}
