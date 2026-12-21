package com.example.utils

import android.content.Context
import android.net.Uri
import androidx.room.withTransaction
import com.example.data.local.AppDatabase
import com.example.data.local.BibleCalendarNoteEntity
import com.example.data.local.BiblePlanConfig
import com.example.data.local.BiblePlanDuration
import com.example.data.local.BiblePlanOrder
import com.example.data.local.BiblePlanPreferences
import com.example.data.local.BibleReadingEntity
import com.example.data.local.BibleReadingSeedData
import com.example.data.local.CustomStudyThemeEntity
import com.example.data.local.ServiceLogLocalEntity
import com.example.data.local.ServiceMonthlyReportLocalEntity
import com.example.data.local.ServiceReportDraftEntity
import com.example.data.local.StudySessionEntity
import com.example.data.local.ThemeMaterialNoteEntity
import com.example.data.local.ThemeMaterialProgressEntity
import com.example.i18n.AppLanguage
import com.example.i18n.LanguagePreferences
import com.example.i18n.txt
import com.example.ui.theme.AppThemeMode
import com.example.ui.theme.ThemePreferences
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.json.JSONArray
import org.json.JSONObject
import java.io.File
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

data class BackupContentStats(
    val bibleCompletedCount: Int = 0,
    val bibleTotalCount: Int = 0,
    val studyCompletedCount: Int = 0,
    val studyTotalCount: Int = 0,
    val customThemesCount: Int = 0,
    val serviceLogsCount: Int = 0,
    val totalNotesCount: Int = 0
) {
    fun shortSummary(lang: AppLanguage = LanguagePreferences.currentLanguage): String {
        val parts = mutableListOf<String>()
        parts += "${txt("Bible", "Bible", "Biblia", lang)} $bibleCompletedCount/$bibleTotalCount"
        parts += "${txt("Études", "Studies", "Estudios", lang)} $studyCompletedCount/$studyTotalCount"
        if (customThemesCount > 0) parts += txt(
            "$customThemesCount thème(s) ajouté(s)",
            "$customThemesCount added topic(s)",
            "$customThemesCount tema(s) añadido(s)",
            lang
        )
        if (serviceLogsCount > 0) parts += txt(
            "$serviceLogsCount rapport(s)",
            "$serviceLogsCount report(s)",
            "$serviceLogsCount informe(s)",
            lang
        )
        if (totalNotesCount > 0) parts += txt(
            "$totalNotesCount note(s)",
            "$totalNotesCount note(s)",
            "$totalNotesCount nota(s)",
            lang
        )
        return parts.joinToString(" · ")
    }

    fun shortSummaryFr(): String = shortSummary(AppLanguage.FRENCH)
}

data class AppBackupPreview(
    val schemaVersion: Int,
    val label: String,
    val createdAtMillis: Long,
    val formattedDateFr: String,
    val sourceUid: String,
    val biblePlanDurationLabel: String,
    val biblePlanOrderLabel: String,
    val stats: BackupContentStats,
    val biblePlanDurationCode: String = BiblePlanDuration.ONE_YEAR.code,
    val biblePlanOrderCode: String = BiblePlanOrder.CANONICAL.code
) {
    fun formattedDate(lang: AppLanguage = LanguagePreferences.currentLanguage): String =
        AppBackupManager.formatTimestamp(createdAtMillis, lang)

    fun localizedDurationLabel(lang: AppLanguage = LanguagePreferences.currentLanguage): String =
        BiblePlanDuration.fromCode(biblePlanDurationCode).localizedLabel(lang)

    fun localizedOrderLabel(lang: AppLanguage = LanguagePreferences.currentLanguage): String =
        BiblePlanOrder.fromCode(biblePlanOrderCode).localizedLabel(lang)
}

data class LocalBackupSummary(
    val fileName: String,
    val filePath: String,
    val sizeBytes: Long,
    val preview: AppBackupPreview
) {
    fun formattedSize(lang: AppLanguage = LanguagePreferences.currentLanguage): String {
        val kb = (sizeBytes / 1024.0).coerceAtLeast(1.0)
        val unit = when (lang) {
            AppLanguage.FRENCH -> "Ko"
            AppLanguage.ENGLISH, AppLanguage.SPANISH -> "KB"
        }
        return String.format(lang.locale, "%.0f %s", kb, unit)
    }
}

data class BackupRestoreResult(
    val preview: AppBackupPreview,
    val restoredReadings: Int,
    val restoredStudySessions: Int,
    val restoredCustomThemes: Int,
    val restoredServiceLogs: Int,
    val restoredNotes: Int
)

object AppBackupManager {

    private const val BACKUP_FORMAT_MARKER = "culte_etude_backup"
    private const val CURRENT_SCHEMA_VERSION = 1
    private const val BACKUP_DIR_NAME = "app_backups"

    private fun backupDirectory(context: Context): File {
        val dir = File(context.applicationContext.filesDir, BACKUP_DIR_NAME)
        if (!dir.exists()) {
            dir.mkdirs()
        }
        return dir
    }

    fun formatTimestamp(
        epochMillis: Long,
        lang: AppLanguage = LanguagePreferences.currentLanguage
    ): String {
        if (epochMillis <= 0L) return txt("Date inconnue", "Unknown date", "Fecha desconocida", lang)
        val pattern = when (lang) {
            AppLanguage.FRENCH -> "dd MMM yyyy 'à' HH:mm"
            AppLanguage.ENGLISH -> "MMM d, yyyy 'at' HH:mm"
            AppLanguage.SPANISH -> "d MMM yyyy 'a las' HH:mm"
        }
        return SimpleDateFormat(pattern, lang.locale).format(Date(epochMillis))
    }

    fun formatTimestampFr(epochMillis: Long): String = formatTimestamp(epochMillis, AppLanguage.FRENCH)

    fun suggestedFileName(label: String = ""): String {
        val datePart = SimpleDateFormat("yyyyMMdd_HHmmss", Locale.US).format(Date())
        val slug = label.trim()
            .lowercase(Locale.ROOT)
            .replace(Regex("[^a-z0-9]+"), "_")
            .trim('_')
            .take(24)
        return if (slug.isNotBlank()) {
            "sauvegarde_culte_etude_${slug}_$datePart.json"
        } else {
            "sauvegarde_culte_etude_$datePart.json"
        }
    }

    suspend fun buildBackupJson(
        context: Context,
        db: AppDatabase,
        currentUid: String,
        label: String = ""
    ): String = withContext(Dispatchers.IO) {
        val appContext = context.applicationContext
        val lang = LanguagePreferences.getLanguage(appContext)
        val now = System.currentTimeMillis()
        val effectiveLabel = label.trim().ifBlank {
            val formatted = formatTimestamp(now, lang)
            txt(
                "Sauvegarde du $formatted",
                "Backup from $formatted",
                "Copia del $formatted",
                lang
            )
        }

        val bibleReadings = db.bibleReadingDao().getAllReadingsOnce()
        val bibleCalendarNotes = db.bibleCalendarNoteDao().getAllNotesOnce()
        val studySessions = db.studySessionDao().getAllSessionsOnce()
        val customThemes = db.customStudyThemeDao().getAllCustomThemesOnce()
        val themeProgress = db.themeMaterialProgressDao().getAllOnce()
        val themeNotes = db.themeMaterialNoteDao().getAllOnce()
        val serviceLogs = db.serviceReportLocalDao().getAllLocalLogsOnce(currentUid)
        val serviceMonthlyReports = db.serviceReportLocalDao().getAllLocalMonthlyReportsOnce(currentUid)
        val serviceDraft = db.serviceReportLocalDao().getDraftOnce(currentUid)

        val planPrefs = BiblePlanPreferences(appContext)
        val planConfig = planPrefs.loadConfig()
        val isPlanConfigured = planPrefs.isPlanExplicitlyConfigured()
        val completedSlices = planPrefs.loadCompletedSliceKeys()
        val completedChapters = planPrefs.loadCompletedChapterKeys()
        val themeMode = ThemePreferences.getThemeMode(appContext)

        val totalNotes = bibleReadings.count { !it.notes.isNullOrBlank() } +
            bibleCalendarNotes.size +
            studySessions.count { it.notes.isNotBlank() } +
            themeNotes.size

        val root = JSONObject().apply {
            put("format", BACKUP_FORMAT_MARKER)
            put("schemaVersion", CURRENT_SCHEMA_VERSION)
            put("createdAtMillis", now)
            put("label", effectiveLabel)
            put("sourceUid", currentUid)

            put(
                "summary",
                JSONObject().apply {
                    put("bibleCompletedCount", bibleReadings.count { it.isCompleted })
                    put("bibleTotalCount", bibleReadings.size)
                    put("studyCompletedCount", studySessions.count { it.isCompleted })
                    put("studyTotalCount", studySessions.size)
                    put("customThemesCount", customThemes.size)
                    put("serviceLogsCount", serviceLogs.size)
                    put("totalNotesCount", totalNotes)
                }
            )

            put(
                "preferences",
                JSONObject().apply {
                    put("appLanguage", lang.code)
                    put("themeMode", themeMode.code)
                    put("biblePlanDuration", planConfig.duration.code)
                    put("biblePlanOrder", planConfig.order.code)
                    put("biblePlanStartDateMillis", planConfig.startDateMillis)
                    put("biblePlanExplicitlyConfigured", isPlanConfigured)
                    put("bibleCompletedSliceKeys", JSONArray(completedSlices.toList()))
                    put("bibleCompletedChapterKeys", JSONArray(completedChapters.toList()))
                }
            )

            put(
                "bibleReadings",
                JSONArray().apply {
                    bibleReadings.forEach { r ->
                        put(
                            JSONObject().apply {
                                put("id", r.id)
                                put("dayIndex", r.dayIndex)
                                put("sectionId", r.sectionId)
                                put("sectionName", r.sectionName)
                                put("sectionColor", r.sectionColor)
                                put("book", r.book)
                                put("chapters", r.chapters)
                                if (r.marker != null) put("marker", r.marker)
                                put("isCompleted", r.isCompleted)
                                if (r.completedAt != null) put("completedAt", r.completedAt)
                                if (r.notes != null) put("notes", r.notes)
                                if (r.notesUpdatedAt != null) put("notesUpdatedAt", r.notesUpdatedAt)
                            }
                        )
                    }
                }
            )

            put(
                "bibleCalendarNotes",
                JSONArray().apply {
                    bibleCalendarNotes.forEach { n ->
                        put(
                            JSONObject().apply {
                                put("noteKey", n.noteKey)
                                put("targetType", n.targetType)
                                put("dateIso", n.dateIso)
                                put("chapterLabel", n.chapterLabel)
                                put("content", n.content)
                                put("updatedAt", n.updatedAt)
                            }
                        )
                    }
                }
            )

            put(
                "studySessions",
                JSONArray().apply {
                    studySessions.forEach { s ->
                        put(
                            JSONObject().apply {
                                put("id", s.id)
                                put("profileType", s.profileType)
                                put("monthIndex", s.monthIndex)
                                put("year", s.year)
                                put("month", s.month)
                                put("monthName", s.monthName)
                                put("week", s.week)
                                put("mondayDateIso", s.mondayDateIso)
                                put("mondayDateShortFr", s.mondayDateShortFr)
                                put("objective", s.objective)
                                put("theme", s.theme)
                                put("references", s.references)
                                put("chosenArticle", s.chosenArticle)
                                put("notes", s.notes)
                                put("isCompleted", s.isCompleted)
                                put("isCustomTheme", s.isCustomTheme)
                                if (s.jwOrgSuggestedTitle != null) put("jwOrgSuggestedTitle", s.jwOrgSuggestedTitle)
                                if (s.jwOrgSuggestedUrl != null) put("jwOrgSuggestedUrl", s.jwOrgSuggestedUrl)
                                if (s.jwOrgSyncedAt != null) put("jwOrgSyncedAt", s.jwOrgSyncedAt)
                                put("updatedAt", s.updatedAt)
                            }
                        )
                    }
                }
            )

            put(
                "customStudyThemes",
                JSONArray().apply {
                    customThemes.forEach { c ->
                        put(
                            JSONObject().apply {
                                put("id", c.id)
                                put("title", c.title)
                                put("themeCategoryName", c.themeCategoryName)
                                put("sectionLabel", c.sectionLabel)
                                put("groupLabel", c.groupLabel)
                                put("materials", c.materials)
                                put("referencesText", c.referencesText)
                                put("studyPlan", c.studyPlan)
                                put("targetAudience", c.targetAudience)
                                put("sourceUrl", c.sourceUrl)
                                put("extraLinksRaw", c.extraLinksRaw)
                                put("estimatedDurationMinutes", c.estimatedDurationMinutes)
                                put("createdAt", c.createdAt)
                            }
                        )
                    }
                }
            )

            put(
                "themeMaterialProgress",
                JSONArray().apply {
                    themeProgress.forEach { p ->
                        put(
                            JSONObject().apply {
                                put("materialKey", p.materialKey)
                                put("themeId", p.themeId)
                                put("materialIndex", p.materialIndex)
                                put("materialLabel", p.materialLabel)
                                put("isRead", p.isRead)
                                put("readAt", p.readAt)
                            }
                        )
                    }
                }
            )

            put(
                "themeMaterialNotes",
                JSONArray().apply {
                    themeNotes.forEach { n ->
                        put(
                            JSONObject().apply {
                                put("materialKey", n.materialKey)
                                put("themeId", n.themeId)
                                put("themeTitle", n.themeTitle)
                                put("materialIndex", n.materialIndex)
                                put("materialLabel", n.materialLabel)
                                put("noteContent", n.noteContent)
                                put("updatedAt", n.updatedAt)
                            }
                        )
                    }
                }
            )

            put(
                "serviceLogs",
                JSONArray().apply {
                    serviceLogs.forEach { l ->
                        put(
                            JSONObject().apply {
                                put("id", l.id)
                                put("uid", l.uid)
                                put("dateIso", l.dateIso)
                                put("monthKey", l.monthKey)
                                put("yearKey", l.yearKey)
                                put("activityType", l.activityType)
                                put("minutes", l.minutes)
                                put("note", l.note)
                                put("syncState", l.syncState)
                                put("updatedAt", l.updatedAt)
                            }
                        )
                    }
                }
            )

            put(
                "serviceMonthlyReports",
                JSONArray().apply {
                    serviceMonthlyReports.forEach { r ->
                        put(
                            JSONObject().apply {
                                put("reportKey", r.reportKey)
                                put("uid", r.uid)
                                put("monthKey", r.monthKey)
                                put("bibleStudiesCount", r.bibleStudiesCount)
                                put("syncState", r.syncState)
                                put("updatedAt", r.updatedAt)
                            }
                        )
                    }
                }
            )

            if (serviceDraft != null) {
                put(
                    "serviceDraft",
                    JSONObject().apply {
                        put("uid", serviceDraft.uid)
                        put("selectedYear", serviceDraft.selectedYear)
                        put("selectedMonthZero", serviceDraft.selectedMonthZero)
                        put("dateIso", serviceDraft.dateIso)
                        put("activityTypeName", serviceDraft.activityTypeName)
                        put("hours", serviceDraft.hours)
                        put("minutes", serviceDraft.minutes)
                        put("note", serviceDraft.note)
                        put("isComposerOpen", serviceDraft.isComposerOpen)
                        put("hasUserEdits", serviceDraft.hasUserEdits)
                        put("updatedAt", serviceDraft.updatedAt)
                    }
                )
            }
        }
        root.toString(2)
    }

    fun parseBackupPreview(jsonText: String): AppBackupPreview? {
        return runCatching {
            val root = JSONObject(jsonText)
            if (root.optString("format") != BACKUP_FORMAT_MARKER) return null
            val schemaVersion = root.optInt("schemaVersion", 1)
            val createdAt = root.optLong("createdAtMillis", 0L)
            val label = root.optString("label").ifBlank {
                txt("Sauvegarde Culte & Étude", "Worship & Study Backup", "Copia Adoración y Estudio")
            }
            val sourceUid = root.optString("sourceUid")
            val prefsObj = root.optJSONObject("preferences")
            val duration = BiblePlanDuration.fromCode(prefsObj?.optString("biblePlanDuration"))
            val order = BiblePlanOrder.fromCode(prefsObj?.optString("biblePlanOrder"))
            val summaryObj = root.optJSONObject("summary")

            val readingsArr = root.optJSONArray("bibleReadings")
            val sessionsArr = root.optJSONArray("studySessions")
            val customArr = root.optJSONArray("customStudyThemes")
            val logsArr = root.optJSONArray("serviceLogs")
            val calNotesArr = root.optJSONArray("bibleCalendarNotes")
            val themeNotesArr = root.optJSONArray("themeMaterialNotes")

            val bibleCompleted = summaryObj?.optInt("bibleCompletedCount", -1)?.takeIf { it >= 0 }
                ?: countJsonWhere(readingsArr) { it.optBoolean("isCompleted", false) }
            val bibleTotal = summaryObj?.optInt("bibleTotalCount", -1)?.takeIf { it >= 0 }
                ?: (readingsArr?.length() ?: 0)
            val studyCompleted = summaryObj?.optInt("studyCompletedCount", -1)?.takeIf { it >= 0 }
                ?: countJsonWhere(sessionsArr) { it.optBoolean("isCompleted", false) }
            val studyTotal = summaryObj?.optInt("studyTotalCount", -1)?.takeIf { it >= 0 }
                ?: (sessionsArr?.length() ?: 0)
            val customCount = summaryObj?.optInt("customThemesCount", -1)?.takeIf { it >= 0 }
                ?: (customArr?.length() ?: 0)
            val logsCount = summaryObj?.optInt("serviceLogsCount", -1)?.takeIf { it >= 0 }
                ?: (logsArr?.length() ?: 0)
            val notesCount = summaryObj?.optInt("totalNotesCount", -1)?.takeIf { it >= 0 }
                ?: (countJsonWhere(readingsArr) { it.optString("notes").isNotBlank() } +
                    (calNotesArr?.length() ?: 0) +
                    countJsonWhere(sessionsArr) { it.optString("notes").isNotBlank() } +
                    (themeNotesArr?.length() ?: 0))

            AppBackupPreview(
                schemaVersion = schemaVersion,
                label = label,
                createdAtMillis = createdAt,
                formattedDateFr = formatTimestamp(createdAt),
                sourceUid = sourceUid,
                biblePlanDurationLabel = duration.localizedLabel(),
                biblePlanOrderLabel = order.localizedLabel(),
                stats = BackupContentStats(
                    bibleCompletedCount = bibleCompleted,
                    bibleTotalCount = bibleTotal,
                    studyCompletedCount = studyCompleted,
                    studyTotalCount = studyTotal,
                    customThemesCount = customCount,
                    serviceLogsCount = logsCount,
                    totalNotesCount = notesCount
                ),
                biblePlanDurationCode = duration.code,
                biblePlanOrderCode = order.code
            )
        }.getOrNull()
    }

    private inline fun countJsonWhere(arr: JSONArray?, predicate: (JSONObject) -> Boolean): Int {
        if (arr == null) return 0
        var count = 0
        for (i in 0 until arr.length()) {
            val obj = arr.optJSONObject(i) ?: continue
            if (predicate(obj)) count++
        }
        return count
    }

    suspend fun createLocalBackup(
        context: Context,
        db: AppDatabase,
        currentUid: String,
        label: String = ""
    ): LocalBackupSummary = withContext(Dispatchers.IO) {
        val json = buildBackupJson(context, db, currentUid, label)
        val dir = backupDirectory(context)
        val baseFileName = suggestedFileName(label)
        var file = File(dir, baseFileName)
        if (file.exists()) {
            val stem = baseFileName.removeSuffix(".json")
            var suffix = 2
            while (file.exists()) {
                file = File(dir, "${stem}_$suffix.json")
                suffix++
            }
        }
        file.writeText(json, Charsets.UTF_8)
        val preview = parseBackupPreview(json)
            ?: throw IllegalStateException(
                txt(
                    "Impossible de valider l'aperçu de la sauvegarde créée.",
                    "Unable to validate the preview of the created backup.",
                    "No se pudo validar la vista previa de la copia creada."
                )
            )
        LocalBackupSummary(
            fileName = file.name,
            filePath = file.absolutePath,
            sizeBytes = file.length(),
            preview = preview
        )
    }

    suspend fun listLocalBackups(context: Context): List<LocalBackupSummary> = withContext(Dispatchers.IO) {
        val dir = backupDirectory(context)
        val files = dir.listFiles { file ->
            file.isFile && file.name.endsWith(".json", ignoreCase = true)
        } ?: return@withContext emptyList()

        files.mapNotNull { file ->
            val json = runCatching { file.readText(Charsets.UTF_8) }.getOrNull() ?: return@mapNotNull null
            val preview = parseBackupPreview(json) ?: return@mapNotNull null
            LocalBackupSummary(
                fileName = file.name,
                filePath = file.absolutePath,
                sizeBytes = file.length(),
                preview = preview
            )
        }.sortedByDescending { it.preview.createdAtMillis }
    }

    suspend fun readLocalBackupJson(context: Context, fileName: String): String? = withContext(Dispatchers.IO) {
        val file = File(backupDirectory(context), File(fileName).name)
        if (!file.exists() || !file.isFile) return@withContext null
        runCatching { file.readText(Charsets.UTF_8) }.getOrNull()
    }

    suspend fun deleteLocalBackup(context: Context, fileName: String): Boolean = withContext(Dispatchers.IO) {
        val file = File(backupDirectory(context), File(fileName).name)
        if (file.exists()) file.delete() else false
    }

    suspend fun exportBackupToUri(
        context: Context,
        uri: Uri,
        jsonContent: String
    ): Result<Unit> = withContext(Dispatchers.IO) {
        runCatching {
            val os = context.applicationContext.contentResolver.openOutputStream(uri)
                ?: throw IllegalStateException(
                    txt(
                        "Impossible d'ouvrir le fichier de destination.",
                        "Unable to open destination file.",
                        "No se pudo abrir el archivo de destino."
                    )
                )
            os.use { stream ->
                stream.write(jsonContent.toByteArray(Charsets.UTF_8))
                stream.flush()
            }
        }
    }

    suspend fun readBackupFromUri(
        context: Context,
        uri: Uri
    ): Result<String> = withContext(Dispatchers.IO) {
        runCatching {
            val input = context.applicationContext.contentResolver.openInputStream(uri)
                ?: throw IllegalStateException(
                    txt(
                        "Impossible de lire le fichier sélectionné.",
                        "Unable to read selected file.",
                        "No se pudo leer el archivo seleccionado."
                    )
                )
            input.bufferedReader(Charsets.UTF_8).use { it.readText() }
        }
    }

    suspend fun restoreFromLocalBackup(
        context: Context,
        db: AppDatabase,
        currentUid: String,
        fileName: String
    ): Result<BackupRestoreResult> {
        val json = readLocalBackupJson(context, fileName)
            ?: return Result.failure(
                IllegalArgumentException(
                    txt(
                        "Fichier de sauvegarde introuvable.",
                        "Backup file not found.",
                        "Archivo de copia de seguridad no encontrado."
                    )
                )
            )
        return restoreFromJson(context, db, currentUid, json)
    }

    suspend fun restoreFromJson(
        context: Context,
        db: AppDatabase,
        currentUid: String,
        jsonText: String
    ): Result<BackupRestoreResult> = withContext(Dispatchers.IO) {
        runCatching {
            val preview = parseBackupPreview(jsonText)
                ?: throw IllegalArgumentException(
                    txt(
                        "Ce fichier n'est pas une sauvegarde valide de Culte & Étude.",
                        "This file is not a valid Worship & Study backup.",
                        "Este archivo no es una copia válida de Adoración y Estudio."
                    )
                )
            val root = JSONObject(jsonText)

            val restoredReadings = parseBibleReadings(root.optJSONArray("bibleReadings"))
            val restoredCalendarNotes = parseCalendarNotes(root.optJSONArray("bibleCalendarNotes"))
            val restoredSessions = parseStudySessions(root.optJSONArray("studySessions"))
            val restoredCustomThemes = parseCustomThemes(root.optJSONArray("customStudyThemes"))
            val restoredThemeProgress = parseThemeProgress(root.optJSONArray("themeMaterialProgress"))
            val restoredThemeNotes = parseThemeNotes(root.optJSONArray("themeMaterialNotes"))
            val restoredServiceLogs = parseServiceLogs(root.optJSONArray("serviceLogs"), currentUid)
            val restoredMonthlyReports = parseMonthlyReports(root.optJSONArray("serviceMonthlyReports"), currentUid)
            val restoredDraft = root.optJSONObject("serviceDraft")?.let { parseServiceDraft(it, currentUid) }

            db.withTransaction {
                // 1. Plan de lecture biblique
                val readingDao = db.bibleReadingDao()
                if (restoredReadings.isNotEmpty()) {
                    readingDao.clearAll()
                    readingDao.upsertAll(restoredReadings)
                } else if (readingDao.getReadingCount() == 0) {
                    readingDao.insertAll(BibleReadingSeedData.initialReadings)
                }

                // 2. Notes du calendrier biblique
                val calNoteDao = db.bibleCalendarNoteDao()
                calNoteDao.clearAll()
                if (restoredCalendarNotes.isNotEmpty()) {
                    calNoteDao.upsertAll(restoredCalendarNotes)
                }

                // 3. Programmes Culte familial & Étude individuelle
                val studyDao = db.studySessionDao()
                if (restoredSessions.isNotEmpty()) {
                    studyDao.deleteAllSessions()
                    studyDao.upsertSessions(restoredSessions)
                }

                // 4. Thèmes ajoutés par l'utilisateur / agent
                val customDao = db.customStudyThemeDao()
                customDao.clearAll()
                if (restoredCustomThemes.isNotEmpty()) {
                    customDao.upsertAll(restoredCustomThemes)
                }

                // 5. Progression & notes dans Thèmes & Matières
                val progressDao = db.themeMaterialProgressDao()
                progressDao.clearAll()
                if (restoredThemeProgress.isNotEmpty()) {
                    progressDao.upsertAll(restoredThemeProgress)
                }

                val themeNoteDao = db.themeMaterialNoteDao()
                themeNoteDao.clearAll()
                if (restoredThemeNotes.isNotEmpty()) {
                    themeNoteDao.upsertAll(restoredThemeNotes)
                }

                // 6. Rapports de service & brouillon
                val serviceDao = db.serviceReportLocalDao()
                serviceDao.deleteAllLogsForUser(currentUid)
                if (restoredServiceLogs.isNotEmpty()) {
                    serviceDao.upsertLogs(restoredServiceLogs)
                }
                serviceDao.deleteAllMonthlyReportsForUser(currentUid)
                if (restoredMonthlyReports.isNotEmpty()) {
                    serviceDao.upsertMonthlyReports(restoredMonthlyReports)
                }
                if (restoredDraft != null) {
                    serviceDao.upsertDraft(restoredDraft)
                } else {
                    serviceDao.deleteDraft(currentUid)
                }
            }

            // 7. Préférences (Thème visuel & Configuration du plan biblique)
            val appContext = context.applicationContext
            root.optJSONObject("preferences")?.let { prefsObj ->
                if (prefsObj.has("appLanguage")) {
                    LanguagePreferences.setLanguage(
                        appContext,
                        AppLanguage.fromCode(prefsObj.optString("appLanguage"))
                    )
                }
                val mode = AppThemeMode.fromCode(prefsObj.optString("themeMode"))
                ThemePreferences.setThemeMode(appContext, mode)

                val planPrefs = BiblePlanPreferences(appContext)
                val duration = BiblePlanDuration.fromCode(prefsObj.optString("biblePlanDuration"))
                val order = BiblePlanOrder.fromCode(prefsObj.optString("biblePlanOrder"))
                val startMillis = prefsObj.optLong(
                    "biblePlanStartDateMillis",
                    BiblePlanConfig.defaultStartDateMillis()
                ).takeIf { it > 0L } ?: BiblePlanConfig.defaultStartDateMillis()

                planPrefs.saveConfig(
                    BiblePlanConfig(
                        duration = duration,
                        order = order,
                        startDateMillis = startMillis
                    )
                )
                planPrefs.markPlanExplicitlyConfigured(
                    prefsObj.optBoolean("biblePlanExplicitlyConfigured", false)
                )
                planPrefs.saveCompletedSliceKeys(parseStringSet(prefsObj.optJSONArray("bibleCompletedSliceKeys")))
                planPrefs.saveCompletedChapterKeys(parseStringSet(prefsObj.optJSONArray("bibleCompletedChapterKeys")))
            }

            val totalRestoredNotes = restoredReadings.count { !it.notes.isNullOrBlank() } +
                restoredCalendarNotes.size +
                restoredSessions.count { it.notes.isNotBlank() } +
                restoredThemeNotes.size

            BackupRestoreResult(
                preview = preview,
                restoredReadings = restoredReadings.size,
                restoredStudySessions = restoredSessions.size,
                restoredCustomThemes = restoredCustomThemes.size,
                restoredServiceLogs = restoredServiceLogs.size,
                restoredNotes = totalRestoredNotes
            )
        }
    }

    private fun parseStringSet(arr: JSONArray?): Set<String> {
        if (arr == null) return emptySet()
        val result = linkedSetOf<String>()
        for (i in 0 until arr.length()) {
            val s = arr.optString(i).trim()
            if (s.isNotEmpty()) result += s
        }
        return result
    }

    private fun parseBibleReadings(arr: JSONArray?): List<BibleReadingEntity> {
        if (arr == null) return emptyList()
        val list = ArrayList<BibleReadingEntity>(arr.length())
        for (i in 0 until arr.length()) {
            val o = arr.optJSONObject(i) ?: continue
            list += BibleReadingEntity(
                id = o.optInt("id"),
                dayIndex = o.optInt("dayIndex"),
                sectionId = o.optInt("sectionId"),
                sectionName = o.optString("sectionName"),
                sectionColor = o.optString("sectionColor"),
                book = o.optString("book"),
                chapters = o.optString("chapters"),
                marker = if (o.has("marker") && !o.isNull("marker")) o.optString("marker") else null,
                isCompleted = o.optBoolean("isCompleted", false),
                completedAt = if (o.has("completedAt") && !o.isNull("completedAt")) o.optLong("completedAt") else null,
                notes = if (o.has("notes") && !o.isNull("notes")) o.optString("notes") else null,
                notesUpdatedAt = if (o.has("notesUpdatedAt") && !o.isNull("notesUpdatedAt")) o.optLong("notesUpdatedAt") else null
            )
        }
        return list
    }

    private fun parseCalendarNotes(arr: JSONArray?): List<BibleCalendarNoteEntity> {
        if (arr == null) return emptyList()
        val list = ArrayList<BibleCalendarNoteEntity>(arr.length())
        for (i in 0 until arr.length()) {
            val o = arr.optJSONObject(i) ?: continue
            val noteKey = o.optString("noteKey")
            if (noteKey.isBlank()) continue
            list += BibleCalendarNoteEntity(
                noteKey = noteKey,
                targetType = o.optString("targetType"),
                dateIso = o.optString("dateIso"),
                chapterLabel = o.optString("chapterLabel"),
                content = o.optString("content"),
                updatedAt = o.optLong("updatedAt", System.currentTimeMillis())
            )
        }
        return list
    }

    private fun parseStudySessions(arr: JSONArray?): List<StudySessionEntity> {
        if (arr == null) return emptyList()
        val list = ArrayList<StudySessionEntity>(arr.length())
        for (i in 0 until arr.length()) {
            val o = arr.optJSONObject(i) ?: continue
            val id = o.optString("id")
            if (id.isBlank()) continue
            list += StudySessionEntity(
                id = id,
                profileType = o.optString("profileType"),
                monthIndex = o.optInt("monthIndex"),
                year = o.optInt("year"),
                month = o.optInt("month"),
                monthName = o.optString("monthName"),
                week = o.optInt("week"),
                mondayDateIso = o.optString("mondayDateIso"),
                mondayDateShortFr = o.optString("mondayDateShortFr"),
                objective = o.optString("objective"),
                theme = o.optString("theme"),
                references = o.optString("references"),
                chosenArticle = o.optString("chosenArticle"),
                notes = o.optString("notes"),
                isCompleted = o.optBoolean("isCompleted", false),
                isCustomTheme = o.optBoolean("isCustomTheme", false),
                jwOrgSuggestedTitle = if (o.has("jwOrgSuggestedTitle") && !o.isNull("jwOrgSuggestedTitle")) o.optString("jwOrgSuggestedTitle") else null,
                jwOrgSuggestedUrl = if (o.has("jwOrgSuggestedUrl") && !o.isNull("jwOrgSuggestedUrl")) o.optString("jwOrgSuggestedUrl") else null,
                jwOrgSyncedAt = if (o.has("jwOrgSyncedAt") && !o.isNull("jwOrgSyncedAt")) o.optLong("jwOrgSyncedAt") else null,
                updatedAt = o.optLong("updatedAt", System.currentTimeMillis())
            )
        }
        return list
    }

    private fun parseCustomThemes(arr: JSONArray?): List<CustomStudyThemeEntity> {
        if (arr == null) return emptyList()
        val list = ArrayList<CustomStudyThemeEntity>(arr.length())
        for (i in 0 until arr.length()) {
            val o = arr.optJSONObject(i) ?: continue
            val id = o.optString("id")
            if (id.isBlank()) continue
            list += CustomStudyThemeEntity(
                id = id,
                title = o.optString("title"),
                themeCategoryName = o.optString("themeCategoryName"),
                sectionLabel = o.optString("sectionLabel"),
                groupLabel = o.optString("groupLabel"),
                materials = o.optString("materials"),
                referencesText = o.optString("referencesText"),
                studyPlan = o.optString("studyPlan"),
                targetAudience = o.optString("targetAudience", "all"),
                sourceUrl = o.optString("sourceUrl"),
                extraLinksRaw = o.optString("extraLinksRaw"),
                estimatedDurationMinutes = o.optInt("estimatedDurationMinutes", 60),
                createdAt = o.optLong("createdAt", System.currentTimeMillis())
            )
        }
        return list
    }

    private fun parseThemeProgress(arr: JSONArray?): List<ThemeMaterialProgressEntity> {
        if (arr == null) return emptyList()
        val list = ArrayList<ThemeMaterialProgressEntity>(arr.length())
        for (i in 0 until arr.length()) {
            val o = arr.optJSONObject(i) ?: continue
            val key = o.optString("materialKey")
            if (key.isBlank()) continue
            list += ThemeMaterialProgressEntity(
                materialKey = key,
                themeId = o.optString("themeId"),
                materialIndex = o.optInt("materialIndex"),
                materialLabel = o.optString("materialLabel"),
                isRead = o.optBoolean("isRead", false),
                readAt = o.optLong("readAt", System.currentTimeMillis())
            )
        }
        return list
    }

    private fun parseThemeNotes(arr: JSONArray?): List<ThemeMaterialNoteEntity> {
        if (arr == null) return emptyList()
        val list = ArrayList<ThemeMaterialNoteEntity>(arr.length())
        for (i in 0 until arr.length()) {
            val o = arr.optJSONObject(i) ?: continue
            val key = o.optString("materialKey")
            if (key.isBlank()) continue
            list += ThemeMaterialNoteEntity(
                materialKey = key,
                themeId = o.optString("themeId"),
                themeTitle = o.optString("themeTitle"),
                materialIndex = o.optInt("materialIndex"),
                materialLabel = o.optString("materialLabel"),
                noteContent = o.optString("noteContent"),
                updatedAt = o.optLong("updatedAt", System.currentTimeMillis())
            )
        }
        return list
    }

    private fun parseServiceLogs(arr: JSONArray?, targetUid: String): List<ServiceLogLocalEntity> {
        if (arr == null) return emptyList()
        val list = ArrayList<ServiceLogLocalEntity>(arr.length())
        for (i in 0 until arr.length()) {
            val o = arr.optJSONObject(i) ?: continue
            val id = o.optString("id")
            if (id.isBlank()) continue
            list += ServiceLogLocalEntity(
                id = id,
                uid = targetUid,
                dateIso = o.optString("dateIso"),
                monthKey = o.optString("monthKey"),
                yearKey = o.optString("yearKey"),
                activityType = o.optString("activityType"),
                minutes = o.optInt("minutes"),
                note = o.optString("note"),
                syncState = o.optString("syncState", com.example.data.local.ServiceSyncState.PENDING_UPLOAD),
                updatedAt = o.optLong("updatedAt", System.currentTimeMillis())
            )
        }
        return list
    }

    private fun parseMonthlyReports(arr: JSONArray?, targetUid: String): List<ServiceMonthlyReportLocalEntity> {
        if (arr == null) return emptyList()
        val list = ArrayList<ServiceMonthlyReportLocalEntity>(arr.length())
        for (i in 0 until arr.length()) {
            val o = arr.optJSONObject(i) ?: continue
            val monthKey = o.optString("monthKey")
            if (monthKey.isBlank()) continue
            list += ServiceMonthlyReportLocalEntity(
                reportKey = ServiceMonthlyReportLocalEntity.keyFor(targetUid, monthKey),
                uid = targetUid,
                monthKey = monthKey,
                bibleStudiesCount = o.optInt("bibleStudiesCount"),
                syncState = o.optString("syncState", com.example.data.local.ServiceSyncState.PENDING_UPLOAD),
                updatedAt = o.optLong("updatedAt", System.currentTimeMillis())
            )
        }
        return list
    }

    private fun parseServiceDraft(o: JSONObject, targetUid: String): ServiceReportDraftEntity {
        return ServiceReportDraftEntity(
            uid = targetUid,
            selectedYear = o.optInt("selectedYear"),
            selectedMonthZero = o.optInt("selectedMonthZero"),
            dateIso = o.optString("dateIso"),
            activityTypeName = o.optString("activityTypeName"),
            hours = o.optInt("hours"),
            minutes = o.optInt("minutes"),
            note = o.optString("note"),
            isComposerOpen = o.optBoolean("isComposerOpen", false),
            hasUserEdits = o.optBoolean("hasUserEdits", false),
            updatedAt = o.optLong("updatedAt", System.currentTimeMillis())
        )
    }
}
