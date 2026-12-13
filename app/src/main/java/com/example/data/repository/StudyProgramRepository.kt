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
import com.example.data.remote.FamilySessionDoc
import com.example.data.remote.JwOrgContentService
import com.example.data.remote.PersonalSessionDoc
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext
import java.util.Calendar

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
    private var horizonSeededForYear: Int = -1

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
     * Garantit que la base Room contient le programme complet jusqu'à décembre de l'année civile suivante
     * (mise à jour automatique année après année, même 100% hors connexion).
     */
    suspend fun ensureHorizonSeeded() = withContext(Dispatchers.IO) {
        val cal = Calendar.getInstance()
        val nextYear = cal.get(Calendar.YEAR) + 1
        if (horizonSeededForYear == nextYear) return@withContext

        seedMutex.withLock {
            if (horizonSeededForYear == nextYear) return@withLock
            val targetMaxIndex = StudyProgramSeedData.getMonthIndex(nextYear, Calendar.DECEMBER).coerceAtLeast(25)

            listOf(
                StudyProgramSeedData.PROFILE_FAMILY,
                StudyProgramSeedData.PROFILE_PERSONAL
            ).forEach { profile ->
                val currentMax = dao.getMaxMonthIndex(profile)
                if (currentMax == null || currentMax < targetMaxIndex) {
                    val startIdx = if (currentMax == null) 0 else (currentMax + 1)
                    val generated = StudyProgramSeedData.generateSessionsForRange(
                        profileType = profile,
                        startMonthIndex = startIdx,
                        endMonthIndex = targetMaxIndex
                    )
                    if (generated.isNotEmpty()) {
                        dao.insertAllIgnore(generated)
                    }
                }
            }
            horizonSeededForYear = nextYear
        }
    }

    /**
     * Stratégie Offline-First :
     * - Lit immédiatement le cache Room.
     * - Si connecté et (force = true ou cache > 12h), récupère les articles officiels de jw.org,
     *   les met en cache dans Room et suggère des articles pertinents aux prochaines séances non personnalisées.
     */
    suspend fun syncWithJwOrg(context: Context, force: Boolean = false): JwSyncOutcome = withContext(Dispatchers.IO) {
        ensureHorizonSeeded()

        val lastFetch = dao.getLastArticleFetchTime()
        val existingArticles = dao.getAllCachedArticlesOnce()
        val twelveHoursMs = 12 * 60 * 60 * 1000L
        val isCacheFresh = lastFetch != null && (System.currentTimeMillis() - lastFetch) < twelveHoursMs

        if (!JwOrgContentService.isNetworkAvailable(context)) {
            return@withContext JwSyncOutcome(
                syncedFromNetwork = false,
                cachedArticleCount = existingArticles.size,
                lastSyncedAt = lastFetch,
                statusMessage = "Hors connexion • Cache Room actif (${existingArticles.size} articles)"
            )
        }

        if (!force && isCacheFresh && existingArticles.isNotEmpty()) {
            return@withContext JwSyncOutcome(
                syncedFromNetwork = false,
                cachedArticleCount = existingArticles.size,
                lastSyncedAt = lastFetch,
                statusMessage = "Cache Room à jour (${existingArticles.size} articles jw.org)"
            )
        }

        val result = jwService.fetchLatestJwOrgArticles()
        return@withContext if (result.isSuccess) {
            val fetched = result.getOrDefault(emptyList())
            if (fetched.isNotEmpty()) {
                dao.upsertArticles(fetched)
                attachSuggestionsToUpcomingSessions(fetched)
            }
            val now = System.currentTimeMillis()
            val totalCached = dao.getAllCachedArticlesOnce().size
            JwSyncOutcome(
                syncedFromNetwork = true,
                cachedArticleCount = totalCached,
                lastSyncedAt = now,
                statusMessage = "Synchronisé avec jw.org ($totalCached articles en cache)"
            )
        } else {
            JwSyncOutcome(
                syncedFromNetwork = false,
                cachedArticleCount = existingArticles.size,
                lastSyncedAt = lastFetch,
                statusMessage = "Réseau jw.org indisponible • Cache local utilisé"
            )
        }
    }

    private suspend fun attachSuggestionsToUpcomingSessions(articles: List<JwArticleCacheEntity>) {
        if (articles.isEmpty()) return
        val now = System.currentTimeMillis()

        listOf(
            StudyProgramSeedData.PROFILE_FAMILY,
            StudyProgramSeedData.PROFILE_PERSONAL
        ).forEach { profile ->
            val upcoming = dao.getUpcomingUnsuggestedSessions(profile, limit = 8)
            val matchingPool = articles.filter { it.profileHint == profile || it.profileHint == "both" }
                .ifEmpty { articles }

            upcoming.forEachIndexed { idx, session ->
                val bestMatch = matchingPool.firstOrNull { art ->
                    val keywords = session.theme.split(" ").filter { it.length >= 5 }
                    keywords.any { kw -> art.title.contains(kw, ignoreCase = true) }
                } ?: matchingPool[idx % matchingPool.size]

                dao.updateJwSuggestion(
                    id = session.id,
                    title = bestMatch.title,
                    url = bestMatch.url,
                    syncedAt = now
                )
            }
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
        val dateIso = String.format(java.util.Locale.US, "%04d-%02d-%02d", year, monthZeroIndexed + 1, dayOfMonth)
        val dateShortFr = formatShortDateFr(monthZeroIndexed, dayOfMonth)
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
        val dateIso = String.format(java.util.Locale.US, "%04d-%02d-%02d", year, monthZeroIndexed + 1, dayOfMonth)
        val dateShortFr = formatShortDateFr(monthZeroIndexed, dayOfMonth)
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

    private fun formatShortDateFr(monthZeroIndexed: Int, dayOfMonth: Int): String {
        val monthsShort = listOf(
            "janv.", "févr.", "mars", "avr.", "mai", "juin",
            "juil.", "août", "sept.", "oct.", "nov.", "déc."
        )
        val label = monthsShort.getOrElse(monthZeroIndexed) { "" }
        return "$dayOfMonth $label"
    }

    suspend fun getSessionById(id: String): StudySessionEntity? = withContext(Dispatchers.IO) {
        dao.getSessionById(id)
    }

    suspend fun resetSessionsForAccountSwitch() = withContext(Dispatchers.IO) {
        dao.deleteAllSessions()
        ensureHorizonSeeded()
    }

    /**
     * Adapte le programme du Culte familial (semaine 3 non personnalisée) selon la composition
     * de la famille (célibataire, couple seul, enfants <6, 6-11, 12+).
     * Retourne les séances modifiées pour synchronisation éventuelle.
     */
    suspend fun adaptFamilySessionsForComposition(
        familyTypeCode: String,
        childrenAges: List<Int>
    ): List<StudySessionEntity> = withContext(Dispatchers.IO) {
        ensureHorizonSeeded()
        val current = dao.getSessionsByProfileOnce(StudyProgramSeedData.PROFILE_FAMILY)
        val modified = mutableListOf<StudySessionEntity>()
        val now = System.currentTimeMillis()
        current.forEach { session ->
            if (!session.isCustomTheme && session.week == 3) {
                val adapted = StudyProgramSeedData.getAdaptedFamilySessionContent(
                    monthIndex = session.monthIndex,
                    week = session.week,
                    month = session.month,
                    familyTypeCode = familyTypeCode,
                    childrenAges = childrenAges
                )
                if (adapted.theme != session.theme || adapted.references != session.references || adapted.objective != session.objective) {
                    val updated = session.copy(
                        objective = adapted.objective,
                        theme = adapted.theme,
                        references = adapted.references,
                        updatedAt = now
                    )
                    modified.add(updated)
                }
            }
        }
        if (modified.isNotEmpty()) {
            dao.upsertSessions(modified)
        }
        modified
    }

    /**
     * Réinitialise les thèmes du programme vers leur contenu d'origine (adapté au foyer pour la semaine 3).
     * Retourne la liste des séances modifiées pour synchronisation éventuelle.
     */
    suspend fun resetProgramThemesToInitial(
        profileType: String,
        familyTypeCode: String = "couple",
        childrenAges: List<Int> = emptyList(),
        includePastAndCompleted: Boolean = false,
        keepExistingNotes: Boolean = true,
        currentMonthIndex: Int = StudyProgramSeedData.getMonthIndex(
            Calendar.getInstance().get(Calendar.YEAR),
            Calendar.getInstance().get(Calendar.MONTH)
        ).coerceAtLeast(0)
    ): List<StudySessionEntity> = withContext(Dispatchers.IO) {
        ensureHorizonSeeded()
        val allSessions = dao.getSessionsByProfileOnce(profileType)
        val initialSeedMap = StudyProgramSeedData.generateSessionsForRange(
            profileType = profileType,
            startMonthIndex = 0,
            endMonthIndex = (allSessions.maxOfOrNull { it.monthIndex } ?: 25).coerceAtLeast(25)
        ).associateBy { it.id }

        val targets = allSessions.filter { session ->
            !session.id.contains("_cal_") &&
                (includePastAndCompleted || (!session.isCompleted && session.monthIndex >= currentMonthIndex))
        }.ifEmpty {
            allSessions.filter { !it.id.contains("_cal_") && !it.isCompleted }
        }

        val now = System.currentTimeMillis()
        val updated = mutableListOf<StudySessionEntity>()
        targets.forEach { session ->
            val baseSeed = initialSeedMap[session.id] ?: return@forEach
            val restoredContent = if (profileType == StudyProgramSeedData.PROFILE_FAMILY && session.week == 3) {
                val adapted = StudyProgramSeedData.getAdaptedFamilySessionContent(
                    monthIndex = session.monthIndex,
                    week = session.week,
                    month = session.month,
                    familyTypeCode = familyTypeCode,
                    childrenAges = childrenAges
                )
                Triple(adapted.objective, adapted.theme, adapted.references)
            } else {
                Triple(baseSeed.objective, baseSeed.theme, baseSeed.references)
            }
            val nextNotes = if (keepExistingNotes && !session.notes.trimStart().startsWith("Plan d'étude :")) {
                session.notes
            } else {
                ""
            }
            updated.add(
                session.copy(
                    objective = restoredContent.first,
                    theme = restoredContent.second,
                    references = restoredContent.third,
                    chosenArticle = "",
                    notes = nextNotes,
                    isCustomTheme = false,
                    jwOrgSuggestedTitle = null,
                    jwOrgSuggestedUrl = null,
                    jwOrgSyncedAt = null,
                    updatedAt = now
                )
            )
        }
        if (updated.isNotEmpty()) {
            dao.upsertSessions(updated)
        }
        updated
    }

    /**
     * Charge une sélection de nouveaux thèmes variés (1h+ d'étude, plans ①②③ et liens directs)
     * garantis différents de ceux programmés initialement ainsi que des thèmes actuellement affichés.
     */
    suspend fun loadNewDifferentThemes(
        profileType: String,
        familyTypeCode: String = "couple",
        childrenAges: List<Int> = emptyList(),
        source: com.example.data.local.StudyThemePoolSource = com.example.data.local.StudyThemePoolSource.ALL_VARIED,
        rotationSeed: Int = 1,
        includePastAndCompleted: Boolean = false,
        keepExistingNotes: Boolean = true,
        currentMonthIndex: Int = StudyProgramSeedData.getMonthIndex(
            Calendar.getInstance().get(Calendar.YEAR),
            Calendar.getInstance().get(Calendar.MONTH)
        ).coerceAtLeast(0)
    ): List<StudySessionEntity> = withContext(Dispatchers.IO) {
        ensureHorizonSeeded()
        val allSessions = dao.getSessionsByProfileOnce(profileType)
        val targets = allSessions.filter { session ->
            !session.id.contains("_cal_") &&
                (includePastAndCompleted || (!session.isCompleted && session.monthIndex >= currentMonthIndex))
        }.ifEmpty {
            allSessions.filter { !it.id.contains("_cal_") && !it.isCompleted }
        }
        if (targets.isEmpty()) return@withContext emptyList()

        val customEntries = customThemeDao?.getAllCustomThemesOnce()
            ?.map { it.toStudyMaterialEntry() }
            ?: emptyList()
        val cachedArticles = dao.getAllCachedArticlesOnce()
        val excludedCurrent = targets.map { it.theme.trim().lowercase() }.toSet()

        val candidates = StudyProgramSeedData.buildFreshDifferentThemeCandidates(
            profileType = profileType,
            familyTypeCode = familyTypeCode,
            childrenAges = childrenAges,
            source = source,
            rotationSeed = rotationSeed,
            customEntries = customEntries,
            cachedArticles = cachedArticles,
            excludedTitlesNormalized = excludedCurrent
        )
        if (candidates.isEmpty()) return@withContext emptyList()

        val now = System.currentTimeMillis()
        val updated = targets.mapIndexed { idx, session ->
            val idea = candidates[idx % candidates.size]
            val articleText = StudyProgramSeedData.buildCompactChosenArticle(
                title = idea.title,
                materials = idea.materials,
                sourceUrl = idea.sourceUrl,
                maxLength = 400
            )
            val linksSection = if (idea.extraLinks.isNotEmpty()) {
                "\n\nLiens directs :\n" + idea.extraLinks.joinToString("\n") { "• ${it.label} : ${it.url}" }
            } else if (idea.sourceUrl.isNotBlank()) {
                "\n\nLien direct : ${idea.sourceUrl}"
            } else {
                ""
            }
            val planBlock = buildString {
                if (idea.studyPlan.isNotBlank()) {
                    append("Plan d'étude :\n")
                    append(idea.studyPlan)
                }
                if (linksSection.isNotBlank()) {
                    append(linksSection)
                }
            }.trim()

            val nextNotes = StudyProgramSeedData.buildCompactNotes(
                existingNotes = session.notes,
                planBlock = planBlock,
                keepExistingNotes = keepExistingNotes,
                maxLength = 4000
            )

            session.copy(
                objective = idea.category.trim().ifBlank { session.objective }.take(80),
                theme = idea.title.trim().take(200),
                references = idea.references.trim().take(300),
                chosenArticle = articleText,
                notes = nextNotes,
                isCustomTheme = true,
                jwOrgSuggestedTitle = idea.title.trim().take(200),
                jwOrgSuggestedUrl = idea.sourceUrl.trim().takeIf { it.startsWith("http") },
                jwOrgSyncedAt = if (idea.sourceUrl.trim().startsWith("http")) now else null,
                updatedAt = now
            )
        }
        dao.upsertSessions(updated)
        updated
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
