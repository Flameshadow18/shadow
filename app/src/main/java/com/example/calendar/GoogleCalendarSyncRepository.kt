package com.example.calendar

import android.content.Context
import com.example.data.local.StudySessionEntity
import com.example.i18n.AppLanguage
import com.example.i18n.BibleLocalization
import com.example.i18n.StudyContentLocalization
import com.example.i18n.txt
import com.example.reminder.BibleReminderManager
import com.example.reminder.StudyNotificationManager
import com.example.reminder.StudyReminderType
import com.example.ui.bible.BibleReadingItem
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.security.MessageDigest
import java.util.Calendar
import java.util.Locale
import java.util.TimeZone

data class SyncedGoogleCalendarEvent(
    val id: String,
    val title: String,
    val description: String,
    val location: String,
    val dateIso: String,
    val timeRangeLabel: String,
    val isAllDay: Boolean,
    val htmlLink: String
)

data class GoogleCalendarScheduleConfig(
    val familyHour: Int = 19,
    val familyMinute: Int = 30,
    val familyDurationMin: Int = 60,
    val personalHour: Int = 18,
    val personalMinute: Int = 0,
    val personalDurationMin: Int = 30,
    val bibleHour: Int = 8,
    val bibleMinute: Int = 0,
    val bibleDurationMin: Int = 20
)

data class GoogleCalendarSyncResult(
    val externalEventsByDate: Map<String, List<SyncedGoogleCalendarEvent>>,
    val createdCount: Int,
    val updatedCount: Int,
    val unchangedCount: Int,
    val externalCount: Int,
    val syncedAtMillis: Long
)

class GoogleCalendarSyncRepository(
    private val api: GoogleCalendarApiService = GoogleCalendarApiFactory.create()
) {
    companion object {
        const val EXT_SOURCE_KEY = "culteEtudeSource"
        const val EXT_SOURCE_VALUE = "culte_etude"
        const val EXT_ITEM_KEY = "culteEtudeKey"
        const val EXT_HASH_KEY = "culteEtudeHash"
        private const val MAX_PUSH_PER_SYNC = 90

        fun loadScheduleConfig(context: Context): GoogleCalendarScheduleConfig {
            val studyMgr = StudyNotificationManager(context)
            val famCfg = studyMgr.getConfig(StudyReminderType.FAMILY_WORSHIP)
            val persCfg = studyMgr.getConfig(StudyReminderType.PERSONAL_STUDY)
            val bibleMgr = BibleReminderManager(context)
            return GoogleCalendarScheduleConfig(
                familyHour = famCfg.hour,
                familyMinute = famCfg.minute,
                familyDurationMin = famCfg.dailyDurationMinutes.coerceAtLeast(60),
                personalHour = persCfg.hour,
                personalMinute = persCfg.minute,
                personalDurationMin = persCfg.dailyDurationMinutes.coerceAtLeast(20),
                bibleHour = bibleMgr.getReminderHour(),
                bibleMinute = bibleMgr.getReminderMinute(),
                bibleDurationMin = 20
            )
        }

        fun formatRfc3339Local(
            year: Int,
            monthZeroIndexed: Int,
            dayOfMonth: Int,
            hour: Int,
            minute: Int,
            second: Int = 0,
            tz: TimeZone = TimeZone.getDefault()
        ): String {
            val cal = Calendar.getInstance(tz, Locale.US).apply {
                set(Calendar.YEAR, year)
                set(Calendar.MONTH, monthZeroIndexed)
                set(Calendar.DAY_OF_MONTH, dayOfMonth)
                set(Calendar.HOUR_OF_DAY, hour)
                set(Calendar.MINUTE, minute)
                set(Calendar.SECOND, second)
                set(Calendar.MILLISECOND, 0)
            }
            return formatRfc3339FromCalendar(cal, tz)
        }

        fun formatRfc3339FromCalendar(cal: Calendar, tz: TimeZone = cal.timeZone): String {
            val offsetMillis = tz.getOffset(cal.timeInMillis)
            val offsetSuffix = if (offsetMillis == 0) {
                "Z"
            } else {
                val sign = if (offsetMillis >= 0) "+" else "-"
                val totalMin = kotlin.math.abs(offsetMillis) / 60_000
                val offH = totalMin / 60
                val offM = totalMin % 60
                String.format(Locale.US, "%s%02d:%02d", sign, offH, offM)
            }
            return String.format(
                Locale.US,
                "%04d-%02d-%02dT%02d:%02d:%02d%s",
                cal.get(Calendar.YEAR),
                cal.get(Calendar.MONTH) + 1,
                cal.get(Calendar.DAY_OF_MONTH),
                cal.get(Calendar.HOUR_OF_DAY),
                cal.get(Calendar.MINUTE),
                cal.get(Calendar.SECOND),
                offsetSuffix
            )
        }

        fun parseIsoDateParts(isoDate: String): Triple<Int, Int, Int>? {
            val match = Regex("^(\\d{4})-(\\d{2})-(\\d{2})$").find(isoDate.trim()) ?: return null
            val y = match.groupValues[1].toIntOrNull() ?: return null
            val m = match.groupValues[2].toIntOrNull()?.minus(1) ?: return null
            val d = match.groupValues[3].toIntOrNull() ?: return null
            if (m !in 0..11 || d !in 1..31) return null
            return Triple(y, m, d)
        }

        fun parseRfc3339Millis(raw: String?): Long? {
            if (raw.isNullOrBlank()) return null
            val match = Regex(
                "^(\\d{4})-(\\d{2})-(\\d{2})T(\\d{2}):(\\d{2}):(\\d{2})(?:\\.\\d+)?(Z|[+-]\\d{2}:\\d{2})$"
            ).find(raw.trim()) ?: return null
            val y = match.groupValues[1].toIntOrNull() ?: return null
            val m = (match.groupValues[2].toIntOrNull() ?: return null) - 1
            val d = match.groupValues[3].toIntOrNull() ?: return null
            val h = match.groupValues[4].toIntOrNull() ?: return null
            val min = match.groupValues[5].toIntOrNull() ?: return null
            val sec = match.groupValues[6].toIntOrNull() ?: return null
            val tzToken = match.groupValues[7]
            val parsedTz = if (tzToken == "Z") {
                TimeZone.getTimeZone("UTC")
            } else {
                TimeZone.getTimeZone("GMT$tzToken")
            }
            return Calendar.getInstance(parsedTz, Locale.US).apply {
                set(Calendar.YEAR, y)
                set(Calendar.MONTH, m)
                set(Calendar.DAY_OF_MONTH, d)
                set(Calendar.HOUR_OF_DAY, h)
                set(Calendar.MINUTE, min)
                set(Calendar.SECOND, sec)
                set(Calendar.MILLISECOND, 0)
            }.timeInMillis
        }

        fun formatIsoDate(cal: Calendar): String = String.format(
            Locale.US,
            "%04d-%02d-%02d",
            cal.get(Calendar.YEAR),
            cal.get(Calendar.MONTH) + 1,
            cal.get(Calendar.DAY_OF_MONTH)
        )

        fun computeSha256Short(input: String): String {
            val digest = MessageDigest.getInstance("SHA-256")
                .digest(input.toByteArray(Charsets.UTF_8))
            return digest.take(16).joinToString("") { "%02x".format(it) }
        }
    }

    internal data class DesiredCalendarEvent(
        val key: String,
        val payloadHash: String,
        val request: GoogleCalendarEventWriteRequest
    )

    suspend fun syncWithGoogleCalendar(
        accessToken: String,
        displayYear: Int,
        displayMonthZero: Int,
        syncConfig: GoogleCalendarSyncConfig,
        scheduleConfig: GoogleCalendarScheduleConfig,
        familySessions: List<StudySessionEntity>,
        personalSessions: List<StudySessionEntity>,
        bibleReadings: List<BibleReadingItem>,
        lang: AppLanguage,
        pushChanges: Boolean = true,
        tz: TimeZone = TimeZone.getDefault(),
        nowMillis: Long = System.currentTimeMillis()
    ): GoogleCalendarSyncResult = withContext(Dispatchers.IO) {
        val bearer = "Bearer $accessToken"
        val (windowStartCal, windowEndCal) = computeWindowBounds(
            displayYear = displayYear,
            displayMonthZero = displayMonthZero,
            nowMillis = nowMillis,
            tz = tz
        )
        val windowStartIso = formatIsoDate(windowStartCal)
        val windowEndIso = formatIsoDate(windowEndCal)
        val timeMin = formatRfc3339FromCalendar(windowStartCal, tz)
        val timeMax = formatRfc3339FromCalendar(windowEndCal, tz)

        val remoteEvents = fetchAllPrimaryEvents(
            bearer = bearer,
            timeMin = timeMin,
            timeMax = timeMax
        )

        val managedByKey = mutableMapOf<String, GoogleCalendarEventDto>()
        val externalParsed = mutableListOf<SyncedGoogleCalendarEvent>()

        remoteEvents.forEach { dto ->
            if (dto.status == "cancelled") return@forEach
            val priv = dto.extendedProperties?.privateProps.orEmpty()
            if (priv[EXT_SOURCE_KEY] == EXT_SOURCE_VALUE) {
                val k = priv[EXT_ITEM_KEY]
                if (!k.isNullOrBlank()) {
                    managedByKey[k] = dto
                }
            } else {
                parseExternalEvent(dto, lang, tz)?.let { externalParsed.add(it) }
            }
        }

        var createdCount = 0
        var updatedCount = 0
        var unchangedCount = 0

        if (pushChanges) {
            val desiredEvents = buildDesiredEvents(
                windowStartIso = windowStartIso,
                windowEndIso = windowEndIso,
                syncConfig = syncConfig,
                scheduleConfig = scheduleConfig,
                familySessions = familySessions,
                personalSessions = personalSessions,
                bibleReadings = bibleReadings,
                lang = lang,
                tz = tz
            ).take(MAX_PUSH_PER_SYNC)

            for (desired in desiredEvents) {
                val existing = managedByKey[desired.key]
                if (existing == null || existing.id.isNullOrBlank()) {
                    api.insertEvent(bearer, desired.request)
                    createdCount++
                } else {
                    val existingHash = existing.extendedProperties?.privateProps?.get(EXT_HASH_KEY)
                    if (existingHash != desired.payloadHash) {
                        api.patchEvent(bearer, existing.id, desired.request)
                        updatedCount++
                    } else {
                        unchangedCount++
                    }
                }
            }
        }

        val groupedExternal = externalParsed
            .distinctBy { "${it.id}_${it.dateIso}_${it.timeRangeLabel}" }
            .groupBy { it.dateIso }
            .mapValues { (_, list) ->
                list.sortedWith(compareBy<SyncedGoogleCalendarEvent> { !it.isAllDay }.thenBy { it.timeRangeLabel })
            }

        GoogleCalendarSyncResult(
            externalEventsByDate = groupedExternal,
            createdCount = createdCount,
            updatedCount = updatedCount,
            unchangedCount = unchangedCount,
            externalCount = externalParsed.size,
            syncedAtMillis = System.currentTimeMillis()
        )
    }

    private suspend fun fetchAllPrimaryEvents(
        bearer: String,
        timeMin: String,
        timeMax: String
    ): List<GoogleCalendarEventDto> {
        val collected = mutableListOf<GoogleCalendarEventDto>()
        var pageToken: String? = null
        var page = 0
        do {
            val resp = api.listPrimaryEvents(
                authorization = bearer,
                timeMin = timeMin,
                timeMax = timeMax,
                pageToken = pageToken
            )
            collected.addAll(resp.items)
            pageToken = resp.nextPageToken
            page++
        } while (!pageToken.isNullOrBlank() && page < 4)
        return collected
    }

    internal fun computeWindowBounds(
        displayYear: Int,
        displayMonthZero: Int,
        nowMillis: Long,
        tz: TimeZone
    ): Pair<Calendar, Calendar> {
        val monthStart = Calendar.getInstance(tz, Locale.US).apply {
            set(Calendar.YEAR, displayYear)
            set(Calendar.MONTH, displayMonthZero)
            set(Calendar.DAY_OF_MONTH, 1)
            set(Calendar.HOUR_OF_DAY, 0)
            set(Calendar.MINUTE, 0)
            set(Calendar.SECOND, 0)
            set(Calendar.MILLISECOND, 0)
            add(Calendar.DAY_OF_YEAR, -7)
        }
        val monthEnd = Calendar.getInstance(tz, Locale.US).apply {
            set(Calendar.YEAR, displayYear)
            set(Calendar.MONTH, displayMonthZero)
            set(Calendar.DAY_OF_MONTH, 1)
            set(Calendar.HOUR_OF_DAY, 23)
            set(Calendar.MINUTE, 59)
            set(Calendar.SECOND, 59)
            set(Calendar.MILLISECOND, 0)
            add(Calendar.MONTH, 1)
            add(Calendar.DAY_OF_YEAR, 7)
        }

        val rollingStart = Calendar.getInstance(tz, Locale.US).apply {
            timeInMillis = nowMillis
            set(Calendar.HOUR_OF_DAY, 0)
            set(Calendar.MINUTE, 0)
            set(Calendar.SECOND, 0)
            set(Calendar.MILLISECOND, 0)
            add(Calendar.DAY_OF_YEAR, -7)
        }
        val rollingEnd = Calendar.getInstance(tz, Locale.US).apply {
            timeInMillis = nowMillis
            set(Calendar.HOUR_OF_DAY, 23)
            set(Calendar.MINUTE, 59)
            set(Calendar.SECOND, 59)
            set(Calendar.MILLISECOND, 0)
            add(Calendar.DAY_OF_YEAR, 45)
        }

        val effectiveStart = if (monthStart.timeInMillis < rollingStart.timeInMillis) monthStart else rollingStart
        val effectiveEnd = if (monthEnd.timeInMillis > rollingEnd.timeInMillis) monthEnd else rollingEnd
        return effectiveStart to effectiveEnd
    }

    internal fun buildDesiredEvents(
        windowStartIso: String,
        windowEndIso: String,
        syncConfig: GoogleCalendarSyncConfig,
        scheduleConfig: GoogleCalendarScheduleConfig,
        familySessions: List<StudySessionEntity>,
        personalSessions: List<StudySessionEntity>,
        bibleReadings: List<BibleReadingItem>,
        lang: AppLanguage,
        tz: TimeZone
    ): List<DesiredCalendarEvent> {
        val result = mutableListOf<DesiredCalendarEvent>()

        if (syncConfig.syncFamilyWorship) {
            familySessions
                .filter { it.mondayDateIso in windowStartIso..windowEndIso }
                .forEach { session ->
                    buildSessionEvent(
                        key = "fam_${session.id}",
                        session = session,
                        isFamily = true,
                        hour = scheduleConfig.familyHour,
                        minute = scheduleConfig.familyMinute,
                        durationMin = scheduleConfig.familyDurationMin,
                        colorId = "10",
                        lang = lang,
                        tz = tz
                    )?.let(result::add)
                }
        }

        if (syncConfig.syncPersonalStudy) {
            personalSessions
                .filter { it.mondayDateIso in windowStartIso..windowEndIso }
                .forEach { session ->
                    buildSessionEvent(
                        key = "pers_${session.id}",
                        session = session,
                        isFamily = false,
                        hour = scheduleConfig.personalHour,
                        minute = scheduleConfig.personalMinute,
                        durationMin = scheduleConfig.personalDurationMin,
                        colorId = "9",
                        lang = lang,
                        tz = tz
                    )?.let(result::add)
                }
        }

        if (syncConfig.syncBibleReading) {
            bibleReadings
                .filter { it.scheduledDateIso in windowStartIso..windowEndIso }
                .forEach { item ->
                    buildBibleReadingEvent(
                        item = item,
                        hour = scheduleConfig.bibleHour,
                        minute = scheduleConfig.bibleMinute,
                        durationMin = scheduleConfig.bibleDurationMin,
                        lang = lang,
                        tz = tz
                    )?.let(result::add)
                }
        }

        return result
    }

    private fun buildSessionEvent(
        key: String,
        session: StudySessionEntity,
        isFamily: Boolean,
        hour: Int,
        minute: Int,
        durationMin: Int,
        colorId: String,
        lang: AppLanguage,
        tz: TimeZone
    ): DesiredCalendarEvent? {
        val (y, mZero, d) = parseIsoDateParts(session.mondayDateIso) ?: return null
        val locTheme = StudyContentLocalization.translateTheme(session.theme, lang)
        val locObjective = StudyContentLocalization.translateObjective(session.objective, lang)
        val locRefs = StudyContentLocalization.translateReferences(session.references, lang)
        val typeLabel = if (isFamily) {
            txt("Culte familial", "Family Worship", "Adoración en familia", lang)
        } else {
            txt("Étude perso", "Personal Study", "Estudio personal", lang)
        }
        val checkPrefix = if (session.isCompleted) "✓ " else ""
        val summary = "$checkPrefix$typeLabel : $locTheme".take(220)

        val description = buildString {
            appendLine("${txt("Objectif", "Goal", "Meta", lang)} : $locObjective")
            if (locRefs.isNotBlank()) {
                appendLine("${txt("Références", "References", "Referencias", lang)} : $locRefs")
            }
            if (session.chosenArticle.isNotBlank()) {
                appendLine("${txt("Article / support", "Article / material", "Artículo / material", lang)} : ${session.chosenArticle}")
            }
            if (session.notes.isNotBlank()) {
                appendLine()
                appendLine("${txt("Notes", "Notes", "Notas", lang)} : ${session.notes}")
            }
        }.trim().take(2000)

        return createTimedEvent(
            key = key,
            summary = summary,
            description = description,
            year = y,
            monthZeroIndexed = mZero,
            dayOfMonth = d,
            hour = hour,
            minute = minute,
            durationMin = durationMin,
            colorId = colorId,
            tz = tz
        )
    }

    private fun buildBibleReadingEvent(
        item: BibleReadingItem,
        hour: Int,
        minute: Int,
        durationMin: Int,
        lang: AppLanguage,
        tz: TimeZone
    ): DesiredCalendarEvent? {
        val (y, mZero, d) = parseIsoDateParts(item.scheduledDateIso) ?: return null
        val checkPrefix = if (item.isCompletedForPlan) "✓ " else ""
        val label = txt("Lecture biblique", "Bible Reading", "Lectura bíblica", lang)
        val summary = "$checkPrefix$label : ${item.displayBook} ${item.displayChapters}".take(220)
        val sectionLoc = BibleLocalization.translateSection(item.entity.sectionName, lang)
        val description = buildString {
            appendLine("${txt("Section", "Section", "Sección", lang)} : $sectionLoc")
            appendLine("${txt("Lecture", "Reading", "Lectura", lang)} #${item.planPosition}")
            if (!item.entity.notes.isNullOrBlank()) {
                appendLine()
                appendLine("${txt("Notes", "Notes", "Notas", lang)} : ${item.entity.notes}")
            }
        }.trim().take(1500)

        return createTimedEvent(
            key = "bible_${item.portionKey}",
            summary = summary,
            description = description,
            year = y,
            monthZeroIndexed = mZero,
            dayOfMonth = d,
            hour = hour,
            minute = minute,
            durationMin = durationMin,
            colorId = "5",
            tz = tz
        )
    }

    private fun createTimedEvent(
        key: String,
        summary: String,
        description: String,
        year: Int,
        monthZeroIndexed: Int,
        dayOfMonth: Int,
        hour: Int,
        minute: Int,
        durationMin: Int,
        colorId: String,
        tz: TimeZone
    ): DesiredCalendarEvent {
        val startCal = Calendar.getInstance(tz, Locale.US).apply {
            set(Calendar.YEAR, year)
            set(Calendar.MONTH, monthZeroIndexed)
            set(Calendar.DAY_OF_MONTH, dayOfMonth)
            set(Calendar.HOUR_OF_DAY, hour.coerceIn(0, 23))
            set(Calendar.MINUTE, minute.coerceIn(0, 59))
            set(Calendar.SECOND, 0)
            set(Calendar.MILLISECOND, 0)
        }
        val endCal = (startCal.clone() as Calendar).apply {
            add(Calendar.MINUTE, durationMin.coerceIn(10, 240))
        }
        val startIso = formatRfc3339FromCalendar(startCal, tz)
        val endIso = formatRfc3339FromCalendar(endCal, tz)
        val tzId = tz.id
        val hash = computeSha256Short("$key|$summary|$description|$startIso|$endIso|$colorId")

        val request = GoogleCalendarEventWriteRequest(
            summary = summary,
            description = description.ifBlank { null },
            start = GoogleCalendarDateTimeDto(dateTime = startIso, timeZone = tzId),
            end = GoogleCalendarDateTimeDto(dateTime = endIso, timeZone = tzId),
            extendedProperties = GoogleCalendarExtendedPropertiesDto(
                privateProps = mapOf(
                    EXT_SOURCE_KEY to EXT_SOURCE_VALUE,
                    EXT_ITEM_KEY to key,
                    EXT_HASH_KEY to hash
                )
            ),
            colorId = colorId
        )
        return DesiredCalendarEvent(
            key = key,
            payloadHash = hash,
            request = request
        )
    }

    internal fun parseExternalEvent(
        dto: GoogleCalendarEventDto,
        lang: AppLanguage,
        tz: TimeZone
    ): SyncedGoogleCalendarEvent? {
        val startDto = dto.start ?: return null
        val title = dto.summary?.trim()?.takeIf { it.isNotBlank() }
            ?: txt("(Événement sans titre)", "(Untitled event)", "(Evento sin título)", lang)

        val dateOnly = startDto.date?.trim()
        if (!dateOnly.isNullOrBlank() && dateOnly.length >= 10) {
            val dateIso = dateOnly.take(10)
            return SyncedGoogleCalendarEvent(
                id = dto.id ?: "$title-$dateIso",
                title = title,
                description = dto.description.orEmpty().trim(),
                location = dto.location.orEmpty().trim(),
                dateIso = dateIso,
                timeRangeLabel = txt("Journée entière", "All day", "Todo el día", lang),
                isAllDay = true,
                htmlLink = dto.htmlLink.orEmpty()
            )
        }

        val startMillis = parseRfc3339Millis(startDto.dateTime) ?: return null
        val endMillis = parseRfc3339Millis(dto.end?.dateTime)
        val startLocal = Calendar.getInstance(tz, Locale.US).apply { timeInMillis = startMillis }
        val dateIso = formatIsoDate(startLocal)
        val startLabel = formatHourMin(startLocal, lang)
        val timeRangeLabel = if (endMillis != null && endMillis > startMillis) {
            val endLocal = Calendar.getInstance(tz, Locale.US).apply { timeInMillis = endMillis }
            "$startLabel – ${formatHourMin(endLocal, lang)}"
        } else {
            startLabel
        }
        return SyncedGoogleCalendarEvent(
            id = dto.id ?: "$title-$dateIso-$startLabel",
            title = title,
            description = dto.description.orEmpty().trim(),
            location = dto.location.orEmpty().trim(),
            dateIso = dateIso,
            timeRangeLabel = timeRangeLabel,
            isAllDay = false,
            htmlLink = dto.htmlLink.orEmpty()
        )
    }

    private fun formatHourMin(cal: Calendar, lang: AppLanguage): String = when (lang) {
        AppLanguage.FRENCH -> String.format(
            Locale.US,
            "%02dh%02d",
            cal.get(Calendar.HOUR_OF_DAY),
            cal.get(Calendar.MINUTE)
        )
        AppLanguage.ENGLISH, AppLanguage.SPANISH -> String.format(
            Locale.US,
            "%02d:%02d",
            cal.get(Calendar.HOUR_OF_DAY),
            cal.get(Calendar.MINUTE)
        )
    }
}
