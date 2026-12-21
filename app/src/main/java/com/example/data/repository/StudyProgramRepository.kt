package com.example.data.repository

import android.content.Context
import com.example.data.local.CustomStudyThemeDao
import com.example.data.local.CustomStudyThemeEntity
import com.example.data.local.JwArticleCacheEntity
import com.example.data.local.StudyProgramSeedData
import com.example.data.local.StudySessionDao
import com.example.data.local.StudySessionEntity
import com.example.data.local.StudyThemeCategory
import com.example.data.local.StudyThemeIdea
import com.example.data.local.UserSituationPreferences
import com.example.data.remote.AiGeneratedSessionItem
import com.example.data.remote.FamilySessionDoc
import com.example.data.remote.JwOrgContentService
import com.example.data.remote.PersonalSessionDoc
import com.example.i18n.LanguagePreferences
import com.example.i18n.txt
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Locale
import java.util.TimeZone

data class JwSyncOutcome(
    val syncedFromNetwork: Boolean,
    val cachedArticleCount: Int,
    val lastSyncedAt: Long?,
    val statusMessage: String
)

class StudyProgramRepository(
    private val dao: StudySessionDao,
    private val jwService: JwOrgContentService = JwOrgContentService(),
    private val customThemeDao: CustomStudyThemeDao? = null
) {
    private val seedMutex = Mutex()

    @Volatile
    private var horizonSeededKey: String = ""

    fun getSessions(profileType: String): Flow<List<StudySessionEntity>> {
        return dao.getSessionsByProfile(profileType)
    }

    fun getSessionsWithNotes(profileType: String): Flow<List<StudySessionEntity>> {
        return dao.getSessionsWithNotes(profileType)
    }

    fun getCachedJwArticles(): Flow<List<JwArticleCacheEntity>> {
        return dao.getAllCachedArticles()
    }

    fun getCustomStudyThemes(): Flow<List<CustomStudyThemeEntity>> {
        return customThemeDao?.observeAllCustomThemes() ?: flowOf(emptyList())
    }

    suspend fun saveCustomStudyTheme(
        idea: StudyThemeIdea,
        category: StudyThemeCategory = CustomStudyThemeEntity.inferCategory(idea),
        targetAudience: String = idea.targetAudience
    ): CustomStudyThemeEntity? = withContext(Dispatchers.IO) {
        val targetDao = customThemeDao ?: return@withContext null
        val entity = CustomStudyThemeEntity.fromStudyThemeIdea(
            idea = idea,
            category = category,
            targetAudience = targetAudience
        )
        targetDao.upsertCustomTheme(entity)
        entity
    }

    suspend fun deleteCustomStudyTheme(themeId: String) = withContext(Dispatchers.IO) {
        customThemeDao?.deleteCustomTheme(themeId)
    }

    /**
     * Supprime une seule fois lors de la mise à jour les anciennes séances pré-remplies
     * non personnalisées (pour partir d'un planning vierge ancré sur la semaine de lancement).
     */
    suspend fun cleanLegacyPreseededThemesIfNeeded(context: Context) = withContext(Dispatchers.IO) {
        if (UserSituationPreferences.isLegacyCleanupDone(context)) return@withContext
        val launchMondayIso = UserSituationPreferences.currentWeekMondayIso()
        val existing = dao.getAllSessionsOnce()
        var removedCount = 0
        existing.forEach { session ->
            val isUneditedLegacySeed = !session.isCompleted &&
                !session.isCustomTheme &&
                session.notes.isBlank()
            val isStaleEmptyPastSlot = !session.isCompleted &&
                session.theme.isBlank() &&
                session.notes.isBlank() &&
                session.mondayDateIso.isNotBlank() &&
                session.mondayDateIso < launchMondayIso
            if (isUneditedLegacySeed || isStaleEmptyPastSlot) {
                dao.deleteSessionById(session.id)
                removedCount++
            }
        }
        UserSituationPreferences.markLegacyCleanupDone(context, true)
        if (removedCount > 0) {
            horizonSeededKey = ""
        }
    }

    /**
     * Garantit que la base Room contient des créneaux hebdomadaires vierges à partir de
     * la semaine de lancement jusqu'à au moins 1 an / décembre de l'année suivante.
     */
    suspend fun ensureHorizonSeeded(context: Context? = null) = withContext(Dispatchers.IO) {
        context?.let {
            UserSituationPreferences.ensureLaunchAnchorInitialized(it)
            cleanLegacyPreseededThemesIfNeeded(it)
        }
        val cal = Calendar.getInstance()
        val nextYear = cal.get(Calendar.YEAR) + 1
        val launchMondayIso = UserSituationPreferences.currentWeekMondayIso()
        val expectedKey = "${nextYear}_$launchMondayIso"
        if (horizonSeededKey == expectedKey) return@withContext

        seedMutex.withLock {
            if (horizonSeededKey == expectedKey) return@withLock
            val targetMaxIndex = StudyProgramSeedData.getMonthIndex(nextYear, Calendar.DECEMBER).coerceAtLeast(12)

            listOf(
                StudyProgramSeedData.PROFILE_FAMILY,
                StudyProgramSeedData.PROFILE_PERSONAL
            ).forEach { profile ->
                val currentCount = dao.getSessionCount(profile)
                val currentMax = dao.getMaxMonthIndex(profile)
                if (currentCount == 0 || currentMax == null || currentMax < targetMaxIndex) {
                    val startIdx = if (currentCount == 0 || currentMax == null) 0 else (currentMax + 1)
                    val generated = StudyProgramSeedData.generateSessionsForRange(
                        profileType = profile,
                        startMonthIndex = startIdx,
                        endMonthIndex = targetMaxIndex,
                        minMondayIso = launchMondayIso
                    )
                    if (generated.isNotEmpty()) {
                        dao.insertAllIgnore(generated)
                    }
                }
            }
            horizonSeededKey = expectedKey
        }
    }

    /**
     * Stratégie Offline-First :
     * - Met à jour le cache Room des articles récents jw.org (sans injecter de thèmes non demandés).
     */
    suspend fun syncWithJwOrg(context: Context, force: Boolean = false): JwSyncOutcome = withContext(Dispatchers.IO) {
        ensureHorizonSeeded(context)
        val lang = LanguagePreferences.currentLanguage

        val lastFetch = dao.getLastArticleFetchTime()
        val existingArticles = dao.getAllCachedArticlesOnce()
        val twelveHoursMs = 12 * 60 * 60 * 1000L
        val isCacheFresh = lastFetch != null && (System.currentTimeMillis() - lastFetch) < twelveHoursMs

        if (!JwOrgContentService.isNetworkAvailable(context)) {
            return@withContext JwSyncOutcome(
                syncedFromNetwork = false,
                cachedArticleCount = existingArticles.size,
                lastSyncedAt = lastFetch,
                statusMessage = txt(
                    "Hors connexion • Cache Room actif (${existingArticles.size} articles)",
                    "Offline • Room cache active (${existingArticles.size} articles)",
                    "Sin conexión • Caché Room activo (${existingArticles.size} artículos)",
                    lang
                )
            )
        }

        if (!force && isCacheFresh && existingArticles.isNotEmpty()) {
            return@withContext JwSyncOutcome(
                syncedFromNetwork = false,
                cachedArticleCount = existingArticles.size,
                lastSyncedAt = lastFetch,
                statusMessage = txt(
                    "Cache Room à jour (${existingArticles.size} articles jw.org)",
                    "Room cache up to date (${existingArticles.size} jw.org articles)",
                    "Caché Room al día (${existingArticles.size} artículos de jw.org)",
                    lang
                )
            )
        }

        val result = jwService.fetchLatestJwOrgArticles(lang)
        return@withContext if (result.isSuccess) {
            val fetched = result.getOrDefault(emptyList())
            if (fetched.isNotEmpty()) {
                dao.upsertArticles(fetched)
            }
            val now = System.currentTimeMillis()
            val totalCached = dao.getAllCachedArticlesOnce().size
            JwSyncOutcome(
                syncedFromNetwork = true,
                cachedArticleCount = totalCached,
                lastSyncedAt = now,
                statusMessage = txt(
                    "Synchronisé avec jw.org ($totalCached articles en cache)",
                    "Synced with jw.org ($totalCached cached articles)",
                    "Sincronizado con jw.org ($totalCached artículos en caché)",
                    lang
                )
            )
        } else {
            JwSyncOutcome(
                syncedFromNetwork = false,
                cachedArticleCount = existingArticles.size,
                lastSyncedAt = lastFetch,
                statusMessage = txt(
                    "Réseau jw.org indisponible • Cache local utilisé",
                    "jw.org network unavailable • Local cache used",
                    "Red de jw.org no disponible • Caché local usado",
                    lang
                )
            )
        }
    }

    suspend fun toggleCompleted(session: StudySessionEntity) = withContext(Dispatchers.IO) {
        dao.updateCompletion(
            id = session.id,
            isCompleted = !session.isCompleted,
            updatedAt = System.currentTimeMillis()
        )
    }

    suspend fun updateChosenArticle(sessionId: String, article: String) = withContext(Dispatchers.IO) {
        dao.updateChosenArticle(
            id = sessionId,
            chosenArticle = article,
            updatedAt = System.currentTimeMillis()
        )
    }

    suspend fun updateNotes(sessionId: String, notes: String) = withContext(Dispatchers.IO) {
        dao.updateNotes(
            id = sessionId,
            notes = notes,
            updatedAt = System.currentTimeMillis()
        )
    }

    suspend fun updateTheme(
        sessionId: String,
        newTheme: String,
        newReferences: String,
        isCustom: Boolean = true
    ) = withContext(Dispatchers.IO) {
        dao.updateTheme(
            id = sessionId,
            theme = newTheme.trim().take(200),
            references = newReferences.trim().take(300),
            isCustom = isCustom,
            updatedAt = System.currentTimeMillis()
        )
    }

    suspend fun updateDirectResourceLink(
        sessionId: String,
        title: String,
        url: String
    ) = withContext(Dispatchers.IO) {
        if (url.startsWith("http")) {
            dao.updateJwSuggestion(
                id = sessionId,
                title = title.trim(),
                url = url.trim(),
                syncedAt = System.currentTimeMillis()
            )
        }
    }

    suspend fun applyThemeIdeaToSession(
        sessionId: String,
        idea: StudyThemeIdea
    ): StudySessionEntity? = withContext(Dispatchers.IO) {
        val existing = dao.getSessionById(sessionId) ?: return@withContext null
        val now = System.currentTimeMillis()
        val cleanTitle = idea.title.trim().take(200)
        val cleanRefs = idea.references.trim().take(300)
        val cleanUrl = idea.sourceUrl.trim()
        val nextChosenArticle = if (idea.materials.isNotBlank() && existing.chosenArticle.isBlank()) {
            StudyProgramSeedData.buildCompactChosenArticle(
                title = idea.title,
                materials = idea.materials,
                sourceUrl = cleanUrl,
                maxLength = 400
            )
        } else {
            existing.chosenArticle
        }
        val linksSection = if (idea.extraLinks.isNotEmpty()) {
            "\n\nLiens directs :\n" + idea.extraLinks.joinToString("\n") { "• ${it.label} : ${it.url}" }
        } else if (cleanUrl.isNotBlank()) {
            "\n\nLien direct : $cleanUrl"
        } else {
            ""
        }
        val nextNotes = if (idea.studyPlan.isNotBlank()) {
            val planBlock = "Plan d'étude :\n${idea.studyPlan}$linksSection"
            if (existing.notes.isNotBlank() && existing.notes.contains(idea.studyPlan)) {
                existing.notes.take(4000)
            } else {
                StudyProgramSeedData.buildCompactNotes(
                    existingNotes = existing.notes,
                    planBlock = planBlock,
                    keepExistingNotes = true,
                    maxLength = 4000
                )
            }
        } else if (linksSection.isNotBlank() && (cleanUrl.isBlank() || !existing.notes.contains(cleanUrl))) {
            (existing.notes + linksSection).trim().take(4000)
        } else {
            existing.notes
        }
        val updated = existing.copy(
            theme = cleanTitle,
            references = cleanRefs,
            chosenArticle = nextChosenArticle,
            notes = nextNotes,
            isCustomTheme = true,
            jwOrgSuggestedTitle = if (cleanUrl.startsWith("http")) cleanTitle else existing.jwOrgSuggestedTitle,
            jwOrgSuggestedUrl = if (cleanUrl.startsWith("http")) cleanUrl else existing.jwOrgSuggestedUrl,
            jwOrgSyncedAt = if (cleanUrl.startsWith("http")) now else existing.jwOrgSyncedAt,
            updatedAt = now
        )
        dao.upsertSession(updated)
        updated
    }

    /**
     * Applique un lot de séances générées par l'IA dans les créneaux hebdomadaires
     * à compter de [startMondayIso] (en préservant les séances déjà terminées).
     */
    suspend fun applyGeneratedAiSessions(
        profileType: String,
        items: List<AiGeneratedSessionItem>,
        startMondayIso: String = UserSituationPreferences.currentWeekMondayIso(),
        keepExistingNotes: Boolean = true
    ): List<StudySessionEntity> = withContext(Dispatchers.IO) {
        if (items.isEmpty()) return@withContext emptyList()
        ensureHorizonSeeded()

        val isoFmt = SimpleDateFormat("yyyy-MM-dd", Locale.US).apply {
            timeZone = TimeZone.getTimeZone("UTC")
        }
        val startDate = runCatching { isoFmt.parse(startMondayIso) }.getOrNull()
        val baseCal = Calendar.getInstance(TimeZone.getTimeZone("UTC")).apply {
            if (startDate != null) {
                time = startDate
            } else {
                timeInMillis = UserSituationPreferences.currentWeekMondayMillis()
            }
        }

        val existingByMonday = dao.getSessionsByProfileOnce(profileType)
            .groupBy { it.mondayDateIso }
        val now = System.currentTimeMillis()
        val toUpsert = mutableListOf<StudySessionEntity>()

        items.forEach { item ->
            val targetCal = (baseCal.clone() as Calendar).apply {
                add(Calendar.DAY_OF_YEAR, item.weekOffset * 7)
            }
            val targetMondayIso = isoFmt.format(targetCal.time)
            val yr = targetCal.get(Calendar.YEAR)
            val mo = targetCal.get(Calendar.MONTH)
            val dayNum = targetCal.get(Calendar.DAY_OF_MONTH)
            val monthIdx = StudyProgramSeedData.getMonthIndex(yr, mo).coerceAtLeast(0)
            val weekOfMonth = ((dayNum - 1) / 7 + 1).coerceIn(1, 5)
            val monthLabel = StudyProgramSeedData.getMonthLabel(yr, mo)
            val shortDate = StudyProgramSeedData.formatShortDateFr(mo, dayNum)

            val existing = existingByMonday[targetMondayIso]?.firstOrNull()
            if (existing != null && existing.isCompleted) {
                return@forEach
            }

            val allUrls = (listOf(item.primaryUrl) + item.extraUrls)
                .map { it.trim() }
                .filter { it.startsWith("http") }
                .distinct()
            val primaryUrl = allUrls.firstOrNull().orEmpty()

            val compactArticle = StudyProgramSeedData.buildCompactChosenArticle(
                title = item.theme,
                materials = item.materials,
                sourceUrl = primaryUrl,
                maxLength = 400
            )

            val linksBlock = if (allUrls.isNotEmpty()) {
                "\n\nLiens directs :\n" + allUrls.joinToString("\n") { "• $it" }
            } else {
                ""
            }
            val planBlock = buildString {
                if (item.studyPlan.isNotBlank()) {
                    append("Plan d'étude :\n")
                    append(item.studyPlan.trim())
                }
                if (linksBlock.isNotBlank()) {
                    append(linksBlock)
                }
            }.trim()

            val nextNotes = StudyProgramSeedData.buildCompactNotes(
                existingNotes = existing?.notes.orEmpty(),
                planBlock = planBlock,
                keepExistingNotes = keepExistingNotes,
                maxLength = 4000
            )

            val updatedEntity = if (existing != null) {
                existing.copy(
                    objective = item.category.trim().ifBlank { existing.objective }.take(80),
                    theme = item.theme.trim().take(200),
                    references = item.references.trim().take(300),
                    chosenArticle = compactArticle,
                    notes = nextNotes,
                    isCustomTheme = true,
                    jwOrgSuggestedTitle = item.theme.trim().take(200),
                    jwOrgSuggestedUrl = primaryUrl.ifBlank { null },
                    jwOrgSyncedAt = if (primaryUrl.isNotBlank()) now else null,
                    updatedAt = now
                )
            } else {
                StudySessionEntity(
                    id = "${profileType}_${monthIdx}_${weekOfMonth}",
                    profileType = profileType,
                    monthIndex = monthIdx,
                    year = yr,
                    month = mo,
                    monthName = monthLabel,
                    week = weekOfMonth,
                    mondayDateIso = targetMondayIso,
                    mondayDateShortFr = shortDate,
                    objective = item.category.trim().take(80),
                    theme = item.theme.trim().take(200),
                    references = item.references.trim().take(300),
                    chosenArticle = compactArticle,
                    notes = nextNotes,
                    isCompleted = false,
                    isCustomTheme = true,
                    jwOrgSuggestedTitle = item.theme.trim().take(200),
                    jwOrgSuggestedUrl = primaryUrl.ifBlank { null },
                    jwOrgSyncedAt = if (primaryUrl.isNotBlank()) now else null,
                    updatedAt = now
                )
            }
            toUpsert.add(updatedEntity)
        }

        if (toUpsert.isNotEmpty()) {
            dao.upsertSessions(toUpsert)
        }
        toUpsert
    }

    suspend fun rescheduleSession(
        sessionId: String,
        year: Int,
        monthZeroIndexed: Int,
        dayOfMonth: Int
    ): StudySessionEntity? = withContext(Dispatchers.IO) {
        val existing = dao.getSessionById(sessionId) ?: return@withContext null
        val monthIdx = StudyProgramSeedData.getMonthIndex(year, monthZeroIndexed).coerceIn(0, 600)
        val monthLabel = StudyProgramSeedData.getMonthLabel(year, monthZeroIndexed)
        val weekOfMonth = ((dayOfMonth - 1) / 7 + 1).coerceIn(1, 5)
        val dateIso = String.format(Locale.US, "%04d-%02d-%02d", year, monthZeroIndexed + 1, dayOfMonth)
        val dateShortFr = StudyProgramSeedData.formatShortDateFr(monthZeroIndexed, dayOfMonth)
        val now = System.currentTimeMillis()
        dao.updateScheduledDate(
            id = sessionId,
            monthIndex = monthIdx,
            year = year,
            month = monthZeroIndexed,
            monthName = monthLabel,
            week = weekOfMonth,
            dateIso = dateIso,
            dateShortFr = dateShortFr,
            updatedAt = now
        )
        dao.getSessionById(sessionId)
    }

    suspend fun createCustomSessionOnDate(
        profileType: String,
        year: Int,
        monthZeroIndexed: Int,
        dayOfMonth: Int,
        objective: String,
        theme: String,
        references: String,
        chosenArticle: String = "",
        notes: String = "",
        isCompleted: Boolean = false,
        jwOrgSuggestedTitle: String = "",
        jwOrgSuggestedUrl: String = ""
    ): StudySessionEntity = withContext(Dispatchers.IO) {
        val monthIdx = StudyProgramSeedData.getMonthIndex(year, monthZeroIndexed).coerceIn(0, 600)
        val monthLabel = StudyProgramSeedData.getMonthLabel(year, monthZeroIndexed)
        val weekOfMonth = ((dayOfMonth - 1) / 7 + 1).coerceIn(1, 5)
        val dateIso = String.format(Locale.US, "%04d-%02d-%02d", year, monthZeroIndexed + 1, dayOfMonth)
        val dateShortFr = StudyProgramSeedData.formatShortDateFr(monthZeroIndexed, dayOfMonth)
        val now = System.currentTimeMillis()
        val id = "${profileType}_cal_${dateIso.replace("-", "")}_${now % 1000000}"
        val cleanUrl = jwOrgSuggestedUrl.trim().takeIf { it.startsWith("http") }
        val cleanTitle = jwOrgSuggestedTitle.trim().takeIf { it.isNotBlank() }
        val session = StudySessionEntity(
            id = id,
            profileType = profileType,
            monthIndex = monthIdx,
            year = year,
            month = monthZeroIndexed,
            monthName = monthLabel,
            week = weekOfMonth,
            mondayDateIso = dateIso,
            mondayDateShortFr = dateShortFr,
            objective = objective.trim().ifBlank {
                if (profileType == StudyProgramSeedData.PROFILE_PERSONAL) "Étude individuelle" else "Culte familial"
            }.take(80),
            theme = theme.trim().take(200),
            references = references.trim().take(300),
            chosenArticle = chosenArticle.trim().take(400),
            notes = notes.trim().take(4000),
            isCompleted = isCompleted,
            isCustomTheme = true,
            jwOrgSuggestedTitle = cleanTitle,
            jwOrgSuggestedUrl = cleanUrl,
            jwOrgSyncedAt = if (cleanUrl != null) now else null,
            updatedAt = now
        )
        dao.upsertSession(session)
        session
    }

    suspend fun deleteCustomSession(sessionId: String) = withContext(Dispatchers.IO) {
        dao.deleteSessionById(sessionId)
    }

    suspend fun getSessionById(id: String): StudySessionEntity? = withContext(Dispatchers.IO) {
        dao.getSessionById(id)
    }

    suspend fun resetSessionsForAccountSwitch() = withContext(Dispatchers.IO) {
        horizonSeededKey = ""
        dao.deleteAllSessions()
        ensureHorizonSeeded()
    }

    /**
     * Conservé pour compatibilité : aucun thème pré-ajouté n'est injecté automatiquement
     * lors d'un changement de profil (l'utilisateur génère avec l'IA selon son profil).
     */
    suspend fun adaptFamilySessionsForComposition(
        familyTypeCode: String,
        childrenAges: List<Int>
    ): List<StudySessionEntity> = withContext(Dispatchers.IO) {
        ensureHorizonSeeded()
        emptyList()
    }

    /**
     * Remet à blanc les séances à venir d'un profil (sans supprimer les notes personnelles
     * ni les séances déjà terminées sauf si demandé).
     */
    suspend fun clearProgramThemes(
        profileType: String,
        includeCompleted: Boolean = false,
        keepExistingNotes: Boolean = true,
        minMondayIso: String = UserSituationPreferences.currentWeekMondayIso()
    ): List<StudySessionEntity> = withContext(Dispatchers.IO) {
        ensureHorizonSeeded()
        val allSessions = dao.getSessionsByProfileOnce(profileType)
        val targets = allSessions.filter { session ->
            !session.id.contains("_cal_") &&
                (session.mondayDateIso.isBlank() || session.mondayDateIso >= minMondayIso) &&
                (includeCompleted || !session.isCompleted)
        }
        if (targets.isEmpty()) return@withContext emptyList()

        val now = System.currentTimeMillis()
        val cleared = targets.map { session ->
            val nextNotes = if (keepExistingNotes && !session.notes.trimStart().startsWith("Plan d'étude :")) {
                session.notes
            } else {
                ""
            }
            session.copy(
                objective = "",
                theme = "",
                references = "",
                chosenArticle = "",
                notes = nextNotes,
                isCustomTheme = false,
                jwOrgSuggestedTitle = null,
                jwOrgSuggestedUrl = null,
                jwOrgSyncedAt = null,
                updatedAt = now
            )
        }
        dao.upsertSessions(cleared)
        cleared
    }

    suspend fun mergeRemoteFamilySessions(docs: List<FamilySessionDoc>) = withContext(Dispatchers.IO) {
        if (docs.isEmpty()) return@withContext
        ensureHorizonSeeded()
        val toUpsert = mutableListOf<StudySessionEntity>()
        docs.forEach { doc ->
            val existing = dao.getSessionById(doc.id)
            val remoteMillis = doc.updatedAt?.toDate()?.time ?: 0L
            val (yr, mo) = StudyProgramSeedData.getYearMonthFromIndex(doc.monthIndex)
            val shouldAccept = existing == null ||
                remoteMillis >= existing.updatedAt ||
                (remoteMillis == 0L && (
                    doc.notes != existing.notes ||
                        doc.chosenArticle != existing.chosenArticle ||
                        doc.isCompleted != existing.isCompleted ||
                        doc.theme != existing.theme ||
                        doc.mondayDateIso != existing.mondayDateIso
                    ))
            if (shouldAccept) {
                toUpsert.add(
                    StudySessionEntity(
                        id = doc.id,
                        profileType = StudyProgramSeedData.PROFILE_FAMILY,
                        monthIndex = doc.monthIndex,
                        year = existing?.year ?: yr,
                        month = existing?.month ?: mo,
                        monthName = doc.monthName.ifBlank { existing?.monthName ?: StudyProgramSeedData.getMonthLabel(yr, mo) },
                        week = doc.week,
                        mondayDateIso = doc.mondayDateIso.ifBlank { existing?.mondayDateIso ?: "" },
                        mondayDateShortFr = doc.mondayDateShortFr.ifBlank { existing?.mondayDateShortFr ?: "" },
                        objective = doc.objective,
                        theme = doc.theme,
                        references = doc.references,
                        chosenArticle = doc.chosenArticle,
                        notes = doc.notes,
                        isCompleted = doc.isCompleted,
                        isCustomTheme = doc.isCustomTheme,
                        jwOrgSuggestedTitle = existing?.jwOrgSuggestedTitle,
                        jwOrgSuggestedUrl = existing?.jwOrgSuggestedUrl,
                        jwOrgSyncedAt = existing?.jwOrgSyncedAt,
                        updatedAt = if (remoteMillis > 0L) remoteMillis else System.currentTimeMillis()
                    )
                )
            }
        }
        if (toUpsert.isNotEmpty()) {
            dao.upsertSessions(toUpsert)
        }
    }

    suspend fun mergeRemotePersonalSessions(docs: List<PersonalSessionDoc>) = withContext(Dispatchers.IO) {
        if (docs.isEmpty()) return@withContext
        ensureHorizonSeeded()
        val toUpsert = mutableListOf<StudySessionEntity>()
        docs.forEach { doc ->
            val existing = dao.getSessionById(doc.id)
            val remoteMillis = doc.updatedAt?.toDate()?.time ?: 0L
            val (yr, mo) = StudyProgramSeedData.getYearMonthFromIndex(doc.monthIndex)
            val shouldAccept = existing == null ||
                remoteMillis >= existing.updatedAt ||
                (remoteMillis == 0L && (
                    doc.notes != existing.notes ||
                        doc.chosenArticle != existing.chosenArticle ||
                        doc.isCompleted != existing.isCompleted ||
                        doc.theme != existing.theme ||
                        doc.mondayDateIso != existing.mondayDateIso
                    ))
            if (shouldAccept) {
                toUpsert.add(
                    StudySessionEntity(
                        id = doc.id,
                        profileType = StudyProgramSeedData.PROFILE_PERSONAL,
                        monthIndex = doc.monthIndex,
                        year = existing?.year ?: yr,
                        month = existing?.month ?: mo,
                        monthName = doc.monthName.ifBlank { existing?.monthName ?: StudyProgramSeedData.getMonthLabel(yr, mo) },
                        week = doc.week,
                        mondayDateIso = doc.mondayDateIso.ifBlank { existing?.mondayDateIso ?: "" },
                        mondayDateShortFr = doc.mondayDateShortFr.ifBlank { existing?.mondayDateShortFr ?: "" },
                        objective = doc.objective,
                        theme = doc.theme,
                        references = doc.references,
                        chosenArticle = doc.chosenArticle,
                        notes = doc.notes,
                        isCompleted = doc.isCompleted,
                        isCustomTheme = doc.isCustomTheme,
                        jwOrgSuggestedTitle = existing?.jwOrgSuggestedTitle,
                        jwOrgSuggestedUrl = existing?.jwOrgSuggestedUrl,
                        jwOrgSyncedAt = existing?.jwOrgSyncedAt,
                        updatedAt = if (remoteMillis > 0L) remoteMillis else System.currentTimeMillis()
                    )
                )
            }
        }
        if (toUpsert.isNotEmpty()) {
            dao.upsertSessions(toUpsert)
        }
    }

    /**
     * Copie un thème du Culte familial vers la prochaine séance non terminée de l'Étude individuelle.
     * Retourne true si appliqué à une séance personnelle, false sinon.
     */
    suspend fun copyFamilyThemeToPersonalStudy(
        theme: String,
        references: String,
        weekNumber: Int,
        monthIndex: Int
    ): Boolean = withContext(Dispatchers.IO) {
        val targetId = "${StudyProgramSeedData.PROFILE_PERSONAL}_${monthIndex}_$weekNumber"
        val existing = dao.getSessionById(targetId)
        if (existing != null) {
            dao.updateTheme(
                id = existing.id,
                theme = theme,
                references = references,
                isCustom = true,
                updatedAt = System.currentTimeMillis()
            )
            return@withContext true
        }
        false
    }
}
