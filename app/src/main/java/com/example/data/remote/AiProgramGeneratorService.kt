package com.example.data.remote

import android.util.Log
import com.example.data.local.JwArticleCacheEntity
import com.example.data.local.JwReferenceBooksCatalog
import com.example.data.local.StudyProgramSeedData
import com.example.data.local.UserSituationConfig
import com.example.data.local.UserSituationPreferences
import com.example.i18n.AppDateLocalization
import com.example.i18n.AppLanguage
import com.example.i18n.LanguagePreferences
import com.example.i18n.txt
import com.google.firebase.Firebase
import com.google.firebase.ai.GenerativeModel
import com.google.firebase.ai.ai
import com.google.firebase.ai.type.QuotaExceededException
import com.google.firebase.ai.type.RequestTimeoutException
import com.google.firebase.ai.type.Schema
import com.google.firebase.ai.type.ServerException
import com.google.firebase.ai.type.ThinkingLevel
import com.google.firebase.ai.type.generationConfig
import com.google.firebase.ai.type.thinkingConfig
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.TimeoutCancellationException
import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.withTimeout
import org.json.JSONObject

enum class AiProgramScope(val weeksCount: Int) {
    WEEK(1),
    MONTH(4),
    THREE_MONTHS(13),
    SIX_MONTHS(26),
    YEAR(52);

    fun localizedLabel(lang: AppLanguage = LanguagePreferences.currentLanguage): String = when (this) {
        WEEK -> txt("1 semaine", "1 week", "1 semana", lang)
        MONTH -> txt("1 mois (4 sem.)", "1 month (4 wks)", "1 mes (4 sem.)", lang)
        THREE_MONTHS -> txt("3 mois (13 sem.)", "3 months (13 wks)", "3 meses (13 sem.)", lang)
        SIX_MONTHS -> txt("6 mois (26 sem.)", "6 months (26 wks)", "6 meses (26 sem.)", lang)
        YEAR -> txt("1 an (52 sem.)", "1 year (52 wks)", "1 año (52 sem.)", lang)
    }

    fun localizedShortLabel(lang: AppLanguage = LanguagePreferences.currentLanguage): String = when (this) {
        WEEK -> txt("1 semaine", "1 week", "1 semana", lang)
        MONTH -> txt("1 mois", "1 month", "1 mes", lang)
        THREE_MONTHS -> txt("3 mois", "3 months", "3 meses", lang)
        SIX_MONTHS -> txt("6 mois", "6 months", "6 meses", lang)
        YEAR -> txt("1 an", "1 year", "1 año", lang)
    }
}

data class AiGeneratedSessionItem(
    val weekOffset: Int,
    val category: String,
    val theme: String,
    val references: String,
    val materials: String,
    val studyPlan: String,
    val primaryUrl: String,
    val extraUrls: List<String> = emptyList()
)

class AiProgramGeneratorService(
    private val jwSearchService: JwOrgAgentSearchService = JwOrgAgentSearchService()
) {
    companion object {
        private const val TAG = "AiProgramGenerator"
        private const val PRIMARY_MODEL = "gemini-4-hydrogen"
        private const val FALLBACK_MODEL = "gemini-3.5-flash-lite"
        private const val PRIMARY_TIMEOUT_MS = 25_000L
        private const val FALLBACK_TIMEOUT_MS = 35_000L

        private val TRANSIENT_HTTP_STATUS_REGEX = Regex("\\b(?:429|503|504)\\b")
        private val NON_TRANSIENT_HTTP_STATUS_REGEX = Regex("\\b(?:400|401|403)\\b")
        private val TRANSIENT_SERVER_ERROR_PHRASES = listOf(
            "unavailable",
            "overloaded",
            "high demand",
            "resource exhausted",
            "resource_exhausted",
            "quota",
            "rate limit",
            "too many requests",
            "deadline exceeded"
        )
    }

    private val sessionSchema = Schema.obj(
        properties = mapOf(
            "sessions" to Schema.array(
                items = Schema.obj(
                    properties = mapOf(
                        "weekOffset" to Schema.integer(description = "0-based week index relative to requested start week"),
                        "category" to Schema.string(description = "Short topic category label"),
                        "theme" to Schema.string(description = "Clear spiritual study topic title"),
                        "references" to Schema.string(description = "Bible scripture references e.g. Ps 25:14; Mat 6:33"),
                        "materials" to Schema.string(description = "Suggested jw.org / WOL study articles or Bible books"),
                        "studyPlan" to Schema.string(description = "Structured 3-step timed study plan totaling the configured session duration"),
                        "primaryUrl" to Schema.string(description = "Valid https://www.jw.org or https://wol.jw.org link"),
                        "extraUrls" to Schema.array(
                            items = Schema.string(),
                            description = "1 to 2 additional relevant https://www.jw.org or https://wol.jw.org URLs"
                        )
                    ),
                    optionalProperties = listOf("extraUrls")
                ),
                description = "List of weekly study sessions"
            )
        )
    )

    private fun buildConfig(level: ThinkingLevel) = generationConfig {
        responseMimeType = "application/json"
        responseSchema = sessionSchema
        maxOutputTokens = 8192
        thinkingConfig = thinkingConfig {
            thinkingLevel = level
        }
    }

    private val primaryModel by lazy {
        Firebase.ai.generativeModel(
            modelName = PRIMARY_MODEL,
            generationConfig = buildConfig(ThinkingLevel.LOW)
        )
    }

    private val fallbackModel by lazy {
        Firebase.ai.generativeModel(
            modelName = FALLBACK_MODEL,
            generationConfig = buildConfig(ThinkingLevel.MINIMAL)
        )
    }

    private fun isTransientAiFailure(e: Exception): Boolean {
        if (e is RequestTimeoutException || e is QuotaExceededException) {
            return true
        }
        if (e is ServerException) {
            val message = e.message.orEmpty().lowercase()
            if ("app check" in message || NON_TRANSIENT_HTTP_STATUS_REGEX.containsMatchIn(message)) {
                return false
            }
            return TRANSIENT_HTTP_STATUS_REGEX.containsMatchIn(message) ||
                TRANSIENT_SERVER_ERROR_PHRASES.any { phrase -> phrase in message }
        }
        return false
    }

    private suspend fun <T> runWithFallback(
        block: suspend (GenerativeModel) -> T
    ): T {
        try {
            return withTimeout(PRIMARY_TIMEOUT_MS) { block(primaryModel) }
        } catch (e: TimeoutCancellationException) {
            currentCoroutineContext().ensureActive()
            Log.w(TAG, "Primary model timed out after ${PRIMARY_TIMEOUT_MS}ms; falling back", e)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            if (!isTransientAiFailure(e)) {
                throw e
            }
            Log.w(TAG, "Primary model transient error; falling back to $FALLBACK_MODEL", e)
        }
        return withTimeout(FALLBACK_TIMEOUT_MS) { block(fallbackModel) }
    }

    suspend fun generateProgramBatches(
        profileType: String,
        scope: AiProgramScope,
        specificNeeds: String,
        familyType: FamilyType,
        childrenAges: List<Int>,
        situationConfig: UserSituationConfig,
        cachedArticles: List<JwArticleCacheEntity>,
        isOnline: Boolean,
        lang: AppLanguage = LanguagePreferences.currentLanguage,
        onBatchCompleted: suspend (batchIndex: Int, totalBatches: Int, items: List<AiGeneratedSessionItem>) -> Unit
    ): List<AiGeneratedSessionItem> {
        val searchMode = if (profileType == StudyProgramSeedData.PROFILE_FAMILY) {
            JwAgentStudyMode.FAMILY_WORSHIP
        } else {
            JwAgentStudyMode.PERSONAL_STUDY
        }
        val focusNote = if (profileType == StudyProgramSeedData.PROFILE_FAMILY) {
            situationConfig.familyFocusTopics
        } else {
            situationConfig.personalFocusTopics
        }
        val combinedQuery = listOf(specificNeeds.trim(), focusNote.trim())
            .filter { it.isNotBlank() }
            .joinToString(" ")

        val verifiedSources = runCatching {
            jwSearchService.searchJwOrgOnly(
                userQuery = combinedQuery,
                mode = searchMode,
                familySummary = familyType.localizedLabel(lang),
                childrenAges = childrenAges,
                cachedArticles = cachedArticles,
                isOnline = isOnline,
                lang = lang
            ).sources
        }.getOrDefault(emptyList())

        val batchSpecs: List<Pair<Int, Int>> = when (scope) {
            AiProgramScope.WEEK -> listOf(0 to 1)
            AiProgramScope.MONTH -> listOf(0 to 4)
            AiProgramScope.THREE_MONTHS -> listOf(0 to 13)
            AiProgramScope.SIX_MONTHS -> listOf(
                0 to 13,
                13 to 13
            )
            AiProgramScope.YEAR -> listOf(
                0 to 13,
                13 to 13,
                26 to 13,
                39 to 13
            )
        }

        val allItems = mutableListOf<AiGeneratedSessionItem>()
        val usedThemes = mutableListOf<String>()
        val totalBatches = batchSpecs.size

        batchSpecs.forEachIndexed { idx, (startOffset, count) ->
            val prompt = buildPrompt(
                profileType = profileType,
                startOffset = startOffset,
                count = count,
                totalWeeks = scope.weeksCount,
                specificNeeds = specificNeeds.trim(),
                familyType = familyType,
                childrenAges = childrenAges,
                situationConfig = situationConfig,
                verifiedSources = verifiedSources,
                alreadyUsedThemes = usedThemes.takeLast(24),
                lang = lang
            )

            val jsonText = runWithFallback { model ->
                val buffer = StringBuilder()
                model.generateContentStream(prompt).collect { chunk ->
                    val delta = chunk.text
                    if (!delta.isNullOrEmpty()) {
                        buffer.append(delta)
                    }
                }
                buffer.toString()
            }

            if (jsonText.isBlank()) {
                throw IllegalStateException(
                    txt(
                        "Le modèle IA n'a renvoyé aucun programme.",
                        "AI model returned an empty schedule.",
                        "El modelo de IA devolvió una respuesta vacía.",
                        lang
                    )
                )
            }

            val parsedBatch = parseJsonResponse(
                jsonText = jsonText,
                expectedStartOffset = startOffset,
                expectedCount = count,
                verifiedSources = verifiedSources,
                lang = lang
            )

            if (parsedBatch.isEmpty()) {
                throw IllegalStateException(
                    txt(
                        "Impossible de lire les séances générées par l'IA.",
                        "Unable to parse AI-generated sessions.",
                        "No se pudieron analizar las sesiones generadas por IA.",
                        lang
                    )
                )
            }

            allItems.addAll(parsedBatch)
            usedThemes.addAll(parsedBatch.map { it.theme })
            onBatchCompleted(idx + 1, totalBatches, parsedBatch)
        }

        return allItems
    }

    private fun buildPrompt(
        profileType: String,
        startOffset: Int,
        count: Int,
        totalWeeks: Int,
        specificNeeds: String,
        familyType: FamilyType,
        childrenAges: List<Int>,
        situationConfig: UserSituationConfig,
        verifiedSources: List<JwOrgVerifiedSource>,
        alreadyUsedThemes: List<String>,
        lang: AppLanguage
    ): String {
        val isFamily = profileType == StudyProgramSeedData.PROFILE_FAMILY
        val duration = if (isFamily) situationConfig.familySessionDurationMinutes else situationConfig.personalSessionDurationMinutes
        val configuredFocus = if (isFamily) situationConfig.familyFocusTopics else situationConfig.personalFocusTopics
        val langName = when (lang) {
            AppLanguage.FRENCH -> "French"
            AppLanguage.ENGLISH -> "English"
            AppLanguage.SPANISH -> "Spanish"
        }
        val dayName = UserSituationPreferences.localizedDayOfWeekLabel(situationConfig.familyWorshipDayOfWeek, lang)
        val householdDesc = if (isFamily) {
            val agesStr = if (childrenAges.isEmpty()) "none" else childrenAges.joinToString(", ") { "$it y/o" }
            "Family setup: ${familyType.localizedLabel(lang)}; children ages: $agesStr; preferred day: $dayName; duration: $duration min."
        } else {
            "Personal Bible study profile; target duration: $duration min per week."
        }
        val referencesBlock = if (verifiedSources.isNotEmpty()) {
            verifiedSources.take(10).joinToString("\n") { "- ${it.title} | ${it.url}" }
        } else {
            "- jw.org Home (${lang.wolHomeUrl})"
        }
        val avoidBlock = if (alreadyUsedThemes.isNotEmpty()) {
            "Avoid repeating these earlier topics: ${alreadyUsedThemes.joinToString("; ")}."
        } else {
            ""
        }

        val edition = AiBibleStoryService.bibleEditionName(lang)
        return """
            You are designing a genuine Christian Bible study program strictly anchored in official Jehovah's Witnesses publications on ${lang.jwBaseUrl}/ and ${lang.wolHomeUrl}.
            Use EXCLUSIVELY the Bible translation "$edition" (nwtsty) for all Scripture citations, wording, and book names. Never cite other Bible translations or external non-JW sources.
            Language for ALL text fields (category, theme, references, materials, studyPlan): $langName.
            Program mode: ${if (isFamily) "Family Worship" else "Personal Study"}.
            $householdDesc
            User's profile notes/priorities: ${configuredFocus.ifBlank { "Balanced spiritual growth (knowing Jehovah, Christian qualities, Bible accounts, practical living, ministry)." }}
            Specific request / themes / needs for this generation: ${specificNeeds.ifBlank { "Create a rich, varied, encouraging progression adapted to their situation." }}
            Generate exactly $count weekly sessions with `weekOffset` sequentially from $startOffset to ${startOffset + count - 1} (part of a $totalWeeks-week plan).
            $avoidBlock

            Verified reference hubs & articles (prefer real paths from here or construct exact jw.org / wol.jw.org links in ${lang.code}):
            $referencesBlock

            Requirements for EACH session object in `sessions`:
            1. `weekOffset`: integer ($startOffset .. ${startOffset + count - 1}).
            2. `category`: short category label (2-4 words in $langName).
            3. `theme`: clear, inspiring topic title (in $langName).
            4. `references`: 2 to 4 relevant Bible scripture citations from "$edition" (nwtsty).
            5. `materials`: concise study references (articles, Bible accounts, videos, or publications on jw.org / WOL).
            6. `studyPlan`: structured 3-step plan labeled ①, ②, ③ totaling ~$duration min (e.g., ① Read (15m) -> ② Discuss/Examine (25m) -> ③ Practical fun activity & Apply/Pray (20m)). In step ③ include a concrete, joyful hands-on activity to learn while having fun${if (isFamily && childrenAges.isNotEmpty()) ", specially adapted for children aged ${childrenAges.joinToString(", ")} y/o" else if (isFamily) ", adaptable for children if present" else ""}.
            7. `primaryUrl`: MUST be an https:// URL on jw.org or wol.jw.org in language `${lang.code}` (for example `${JwReferenceBooksCatalog.jwSearchUrl("...", lang)}` or a verified article URL above).
            8. `extraUrls`: 1 optional complementary https://www.jw.org or https://wol.jw.org URL.
        """.trimIndent()
    }

    internal fun parseJsonResponse(
        jsonText: String,
        expectedStartOffset: Int,
        expectedCount: Int,
        verifiedSources: List<JwOrgVerifiedSource>,
        lang: AppLanguage
    ): List<AiGeneratedSessionItem> {
        val root = JSONObject(jsonText)
        val arr = root.optJSONArray("sessions") ?: return emptyList()
        val results = mutableListOf<AiGeneratedSessionItem>()

        for (i in 0 until arr.length()) {
            val obj = arr.optJSONObject(i) ?: continue
            val theme = obj.optString("theme", "").trim()
            if (theme.isBlank()) continue

            val rawOffset = obj.optInt("weekOffset", expectedStartOffset + i)
            val normalizedOffset = if (rawOffset in expectedStartOffset until (expectedStartOffset + expectedCount)) {
                rawOffset
            } else {
                expectedStartOffset + i
            }

            val category = obj.optString("category", "").trim()
                .ifBlank { txt("Étude biblique", "Bible Study", "Estudio bíblico", lang) }
            val references = obj.optString("references", "").trim()
            val materials = obj.optString("materials", "").trim().ifBlank { theme }
            val studyPlan = obj.optString("studyPlan", "").trim()

            val candidatePrimary = obj.optString("primaryUrl", "").trim()
            val validPrimary = sanitizeJwUrl(candidatePrimary, theme, verifiedSources, lang)

            val extraArr = obj.optJSONArray("extraUrls")
            val validExtras = mutableListOf<String>()
            if (extraArr != null) {
                for (j in 0 until extraArr.length()) {
                    val rawExtra = extraArr.optString(j, "").trim()
                    if (JwOrgAgentSearchService.isStrictlyJwOrgUrl(rawExtra) && rawExtra != validPrimary) {
                        validExtras += AppDateLocalization.localizeUrl(rawExtra, lang)
                    }
                }
            }
            val wolSearchFallback = JwReferenceBooksCatalog.wolSearchUrl(theme, lang)
            if (validExtras.isEmpty() && wolSearchFallback != validPrimary) {
                validExtras += wolSearchFallback
            }

            results += AiGeneratedSessionItem(
                weekOffset = normalizedOffset,
                category = category.take(80),
                theme = theme.take(200),
                references = references.take(300),
                materials = materials.take(240),
                studyPlan = studyPlan.take(2400),
                primaryUrl = validPrimary,
                extraUrls = validExtras.distinct().take(2)
            )
        }
        return results
            .distinctBy { it.weekOffset }
            .sortedBy { it.weekOffset }
    }

    private fun sanitizeJwUrl(
        rawUrl: String,
        theme: String,
        verifiedSources: List<JwOrgVerifiedSource>,
        lang: AppLanguage
    ): String {
        if (JwOrgAgentSearchService.isStrictlyJwOrgUrl(rawUrl)) {
            return AppDateLocalization.localizeUrl(rawUrl, lang)
        }
        val matched = verifiedSources.firstOrNull { src ->
            JwOrgAgentSearchService.isStrictlyJwOrgUrl(src.url) &&
                src.title.split(" ").any { word -> word.length >= 5 && theme.contains(word, ignoreCase = true) }
        }
        if (matched != null) {
            return AppDateLocalization.localizeUrl(matched.url, lang)
        }
        return JwReferenceBooksCatalog.jwSearchUrl(theme, lang)
    }
}
