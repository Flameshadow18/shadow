package com.example.data.remote

import android.util.Log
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

enum class StoryAgeAudience {
    AUTO,
    TODDLERS_2_4,
    YOUNG_KIDS_5_7,
    OLDER_KIDS_8_11,
    TEENS_12_PLUS,
    FAMILY_STANDARD;

    fun localizedLabel(lang: AppLanguage = LanguagePreferences.currentLanguage): String = when (this) {
        AUTO -> txt("Auto (foyer)", "Auto (household)", "Auto (hogar)", lang)
        TODDLERS_2_4 -> txt("2-4 ans", "Ages 2-4", "2-4 años", lang)
        YOUNG_KIDS_5_7 -> txt("5-7 ans", "Ages 5-7", "5-7 años", lang)
        OLDER_KIDS_8_11 -> txt("8-11 ans", "Ages 8-11", "8-11 años", lang)
        TEENS_12_PLUS -> txt("Ados (12+)", "Teens (12+)", "Jóvenes (12+)", lang)
        FAMILY_STANDARD -> txt("Famille / Adultes", "Family / Adults", "Familia / Adultos", lang)
    }

    fun promptDescription(childrenAges: List<Int>): String = when (this) {
        AUTO -> {
            if (childrenAges.isNotEmpty()) {
                "Child(ren) aged ${childrenAges.joinToString(", ")} years old — tailor vocabulary, sentence length, and emotional tone to these exact ages so it feels warm, vivid, and easy to follow."
            } else {
                "A family reading aloud together (gentle, clear, vivid storytelling suitable for children aged roughly 5 to 9 and enjoyable for parents too)."
            }
        }
        TODDLERS_2_4 -> "Toddlers aged 2 to 4 years old: very simple words, short comforting sentences, gentle imagery, sound/expression cues, calm rhythm, ~2–4 minutes read-aloud."
        YOUNG_KIDS_5_7 -> "Young children aged 5 to 7 years old: clear vivid vocabulary, engaging dialogue, relatable feelings, encouraging tone, ~4–6 minutes read-aloud."
        OLDER_KIDS_8_11 -> "Older children aged 8 to 11 years old: richer storytelling, historical context made simple, thoughtful reflection, respectful suspense without being scary, ~5–8 minutes read-aloud."
        TEENS_12_PLUS -> "Teenagers aged 12+: authentic, relatable storytelling connecting the Bible account to real-life choices, courage, and identity."
        FAMILY_STANDARD -> "Family / adults read-aloud: faithful, warm, vivid narrative close to the Bible text with clear takeaways for daily life."
    }
}

enum class StoryTone {
    BEDTIME_CALM,
    LIVELY_STORYTELLING,
    STANDARD_READING;

    fun localizedLabel(lang: AppLanguage = LanguagePreferences.currentLanguage): String = when (this) {
        BEDTIME_CALM -> txt("Doux (soir)", "Calm (bedtime)", "Suave (noche)", lang)
        LIVELY_STORYTELLING -> txt("Récit vivant", "Lively tale", "Relato vivo", lang)
        STANDARD_READING -> txt("Lecture fidèle", "Faithful read", "Lectura fiel", lang)
    }

    fun promptDescription(): String = when (this) {
        BEDTIME_CALM -> "Calm, soothing, reassuring bedtime tone (gentle pacing, peaceful ending, zero scary descriptions)."
        LIVELY_STORYTELLING -> "Warm, expressive, interactive storytelling tone with natural dialogue and gentle read-aloud moments."
        STANDARD_READING -> "Respectful, clear narrative staying close to the biblical details and chronology."
    }
}

data class BibleStorySuggestion(
    val title: String,
    val bibleReference: String,
    val summary: String,
    val lesson: String,
    val estimatedMinutes: Int,
    val sourceReference: String = ""
)

data class AdaptedBibleStory(
    val title: String,
    val bibleReference: String,
    val ageLabel: String,
    val readAloudMinutes: Int,
    val paragraphs: List<String>,
    val parentTip: String,
    val discussionQuestions: List<String>,
    val spiritualLesson: String,
    val closingThought: String,
    val sourceReference: String = ""
) {
    fun fullNarrationText(lang: AppLanguage = LanguagePreferences.currentLanguage): String {
        return buildString {
            append(title)
            if (bibleReference.isNotBlank()) {
                append(". ").append(bibleReference)
            }
            append(".\n\n")
            paragraphs.forEach { p ->
                append(p).append("\n\n")
            }
            if (spiritualLesson.isNotBlank()) {
                append(
                    txt("À retenir : ", "Takeaway: ", "Para recordar: ", lang)
                ).append(spiritualLesson).append("\n\n")
            }
            if (closingThought.isNotBlank()) {
                append(closingThought)
            }
        }.trim()
    }

    fun formatForNotes(lang: AppLanguage = LanguagePreferences.currentLanguage): String {
        val header = txt(
            "📖 Histoire biblique : $title ($bibleReference · $ageLabel)",
            "📖 Bible story: $title ($bibleReference · $ageLabel)",
            "📖 Historia bíblica: $title ($bibleReference · $ageLabel)",
            lang
        )
        val sourceLine = if (sourceReference.isNotBlank()) {
            "\n" + txt(
                "Source (jw.org / wol.jw.org · TMN étude) : $sourceReference",
                "Source (jw.org / wol.jw.org · NWT Study) : $sourceReference",
                "Fuente (jw.org / wol.jw.org · TNM estudio) : $sourceReference",
                lang
            )
        } else ""
        val lessonLine = if (spiritualLesson.isNotBlank()) {
            "\n" + txt("Leçon : $spiritualLesson", "Lesson: $spiritualLesson", "Lección: $spiritualLesson", lang)
        } else ""
        val questionsBlock = if (discussionQuestions.isNotEmpty()) {
            "\n" + txt("Questions :", "Questions:", "Preguntas:", lang) +
                "\n" + discussionQuestions.mapIndexed { idx, q -> "${idx + 1}. $q" }.joinToString("\n")
        } else ""
        val closingLine = if (closingThought.isNotBlank()) {
            "\n" + closingThought
        } else ""
        return (header + sourceLine + lessonLine + questionsBlock + closingLine).trim()
    }
}

class AiBibleStoryService {
    companion object {
        private const val TAG = "AiBibleStory"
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

        fun bibleEditionName(lang: AppLanguage = LanguagePreferences.currentLanguage): String = when (lang) {
            AppLanguage.FRENCH -> "La Bible. Traduction du monde nouveau (édition d’étude)"
            AppLanguage.ENGLISH -> "New World Translation of the Holy Scriptures (Study Edition)"
            AppLanguage.SPANISH -> "La Biblia. Traducción del Nuevo Mundo (edición de estudio)"
        }
    }

    private val suggestionsSchema = Schema.obj(
        properties = mapOf(
            "stories" to Schema.array(
                items = Schema.obj(
                    properties = mapOf(
                        "title" to Schema.string(description = "Warm, engaging Bible story title based on jw.org / wol.jw.org publications"),
                        "bibleReference" to Schema.string(description = "Accurate book and chapter/verse reference from the New World Translation (Study Edition)"),
                        "summary" to Schema.string(description = "2-sentence teaser summary of the story"),
                        "lesson" to Schema.string(description = "Short encouraging spiritual lesson aligned with jw.org teachings"),
                        "estimatedMinutes" to Schema.integer(description = "Estimated read-aloud duration in minutes (2 to 15)"),
                        "sourceReference" to Schema.string(description = "Official Jehovah's Witnesses publication or section on jw.org / wol.jw.org (e.g., Recueil d'histoires bibliques, lfb, nwtsty)")
                    ),
                    optionalProperties = listOf("sourceReference")
                ),
                description = "4 faithful Bible stories strictly grounded in jw.org, wol.jw.org, and the New World Translation (Study Edition)"
            )
        )
    )

    private val adaptedStorySchema = Schema.obj(
        properties = mapOf(
            "title" to Schema.string(description = "Story title suitable for reading aloud"),
            "bibleReference" to Schema.string(description = "Accurate Bible reference from the New World Translation (Study Edition)"),
            "ageLabel" to Schema.string(description = "Short target age label"),
            "readAloudMinutes" to Schema.integer(description = "Estimated read-aloud duration in minutes (2 to 15)"),
            "paragraphs" to Schema.array(
                items = Schema.string(),
                description = "5 to 8 warm, well-paced read-aloud story paragraphs"
            ),
            "parentTip" to Schema.string(description = "Helpful 1-sentence tip for reading this story expressively with a child"),
            "discussionQuestions" to Schema.array(
                items = Schema.string(),
                description = "2 to 3 gentle, age-appropriate questions to talk about after reading"
            ),
            "spiritualLesson" to Schema.string(description = "Warm 1-sentence takeaway emphasizing Jehovah's love, wisdom, or kindness"),
            "closingThought" to Schema.string(description = "Gentle 1-sentence closing thought or short prayer prompt"),
            "sourceReference" to Schema.string(description = "Official Jehovah's Witnesses publication or NWT Study Edition note on jw.org / wol.jw.org")
        ),
        optionalProperties = listOf("parentTip", "closingThought", "sourceReference")
    )

    private fun buildSuggestionsConfig(level: ThinkingLevel) = generationConfig {
        responseMimeType = "application/json"
        responseSchema = suggestionsSchema
        maxOutputTokens = 4096
        thinkingConfig = thinkingConfig {
            thinkingLevel = level
        }
    }

    private fun buildAdaptedStoryConfig(level: ThinkingLevel) = generationConfig {
        responseMimeType = "application/json"
        responseSchema = adaptedStorySchema
        maxOutputTokens = 6144
        thinkingConfig = thinkingConfig {
            thinkingLevel = level
        }
    }

    private val primarySuggestionsModel by lazy {
        Firebase.ai.generativeModel(
            modelName = PRIMARY_MODEL,
            generationConfig = buildSuggestionsConfig(ThinkingLevel.LOW)
        )
    }

    private val fallbackSuggestionsModel by lazy {
        Firebase.ai.generativeModel(
            modelName = FALLBACK_MODEL,
            generationConfig = buildSuggestionsConfig(ThinkingLevel.MINIMAL)
        )
    }

    private val primaryStoryModel by lazy {
        Firebase.ai.generativeModel(
            modelName = PRIMARY_MODEL,
            generationConfig = buildAdaptedStoryConfig(ThinkingLevel.LOW)
        )
    }

    private val fallbackStoryModel by lazy {
        Firebase.ai.generativeModel(
            modelName = FALLBACK_MODEL,
            generationConfig = buildAdaptedStoryConfig(ThinkingLevel.MINIMAL)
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
        primary: GenerativeModel,
        fallback: GenerativeModel,
        block: suspend (GenerativeModel) -> T
    ): T {
        try {
            return withTimeout(PRIMARY_TIMEOUT_MS) { block(primary) }
        } catch (e: TimeoutCancellationException) {
            currentCoroutineContext().ensureActive()
            Log.w(TAG, "Primary model timed out after ${PRIMARY_TIMEOUT_MS}ms; falling back", e)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            if (!isTransientAiFailure(e)) {
                throw e
            }
            Log.w(TAG, "Primary model hit transient error; falling back to $FALLBACK_MODEL", e)
        }
        return withTimeout(FALLBACK_TIMEOUT_MS) { block(fallback) }
    }

    private fun languageName(lang: AppLanguage): String = when (lang) {
        AppLanguage.FRENCH -> "French"
        AppLanguage.ENGLISH -> "English"
        AppLanguage.SPANISH -> "Spanish"
    }

    private fun divineName(lang: AppLanguage): String = when (lang) {
        AppLanguage.FRENCH -> "Jéhovah"
        AppLanguage.ENGLISH -> "Jehovah"
        AppLanguage.SPANISH -> "Jehová"
    }

    suspend fun suggestStories(
        passageOrTheme: String,
        audience: StoryAgeAudience,
        childrenAges: List<Int>,
        lang: AppLanguage = LanguagePreferences.currentLanguage
    ): List<BibleStorySuggestion> {
        val cleanHint = passageOrTheme.trim()
        val edition = bibleEditionName(lang)
        val godName = divineName(lang)
        val prompt = """
            You are helping a parent or reader among Jehovah's Witnesses choose faithful, heartwarming Bible stories to read aloud.
            Language for ALL fields: ${languageName(lang)}.
            Target audience: ${audience.promptDescription(childrenAges)}
            ${if (cleanHint.isNotBlank()) "User request (Bible passage, character, or theme): \"$cleanHint\"" else "User left the topic open — propose 4 varied, beloved Bible stories from both the Hebrew-Aramaic Scriptures and Christian Greek Scriptures (courage, kindness, trust in $godName, Jesus' love)."}

            STRICT SOURCE & TRANSLATION RULES (MANDATORY):
            - Base ALL stories, details, names, and spiritual lessons EXCLUSIVELY on official Jehovah's Witnesses publications available on ${lang.jwBaseUrl}/ and ${lang.wolHomeUrl} (e.g., "Écoute le Grand Enseignant" / "Les leçons que je tire de la Bible", "Recueil d'histoires bibliques", Watchtower / Awake articles, and study notes on WOL).
            - Use EXCLUSIVELY the Bible translation "$edition" (nwtsty) for all Bible references, names, and terminology. Always use God's personal name "$godName".
            - NEVER cite or follow any other Bible translation or external non-JW religious source/commentary.
            - Never invent fabricated URLs. In `sourceReference`, cite the exact known publication or Bible edition name (for example: "$edition" or the matching official JW publication title).

            Propose exactly 4 authentic Bible stories directly grounded in "$edition" and jw.org / wol.jw.org publications.
            Make the titles warm and inviting, keep summaries concise (1-2 gentle sentences), and keep conflict respectful and age-appropriate.
        """.trimIndent()

        val jsonText = runWithFallback(primarySuggestionsModel, fallbackSuggestionsModel) { model ->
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
                    "L'IA n'a proposé aucune histoire pour le moment.",
                    "AI returned no story suggestions.",
                    "La IA no devolvió sugerencias de historias.",
                    lang
                )
            )
        }

        val parsed = parseSuggestionsJson(jsonText)
        if (parsed.isEmpty()) {
            throw IllegalStateException(
                txt(
                    "Impossible d'analyser les histoires proposées.",
                    "Unable to parse suggested stories.",
                    "No se pudieron analizar las historias sugeridas.",
                    lang
                )
            )
        }
        return parsed
    }

    suspend fun adaptStoryForReading(
        title: String,
        bibleReference: String,
        audience: StoryAgeAudience,
        tone: StoryTone,
        childrenAges: List<Int>,
        extraInstruction: String = "",
        simplifiedForDyslexia: Boolean = false,
        lang: AppLanguage = LanguagePreferences.currentLanguage
    ): AdaptedBibleStory {
        val cleanExtra = extraInstruction.trim()
        val dyslexiaBlock = if (simplifiedForDyslexia) {
            """
            - DYSLEXIA-FRIENDLY SIMPLIFIED VERSION (CRITICAL):
              * Use very short, clear sentences (maximum 8 to 12 words per sentence).
              * Prefer everyday, concrete, easy-to-decode words; avoid rare, abstract, or long compound words.
              * Keep each paragraph short (2 to 3 short sentences max) so the page stays airy and calm.
              * Use simple active voice (subject + verb + object) and avoid tricky double negatives or nested clauses.
            """.trimIndent()
        } else ""
        val edition = bibleEditionName(lang)
        val godName = divineName(lang)
        val prompt = """
            You are a warm, faithful storyteller writing a Bible story strictly aligned with official Jehovah's Witnesses publications, meant to be read aloud.
            Language for ALL fields: ${languageName(lang)}.
            Story title / topic: "$title"
            Bible reference: ${bibleReference.ifBlank { "Use the matching authentic Bible passage from $edition" }}
            Target audience: ${audience.promptDescription(childrenAges)}
            Reading tone: ${tone.promptDescription()}
            ${if (cleanExtra.isNotBlank()) "Additional parent request: \"$cleanExtra\"" else ""}

            STRICT SOURCE & TRANSLATION RULES (MANDATORY):
            - Base ALL facts, explanations, chronology, and spiritual lessons EXCLUSIVELY on official Jehovah's Witnesses publications available on ${lang.jwBaseUrl}/ and ${lang.wolHomeUrl}.
            - Use EXCLUSIVELY the Bible translation "$edition" (nwtsty) for all Scripture citations, wording, and book names. Always use God's personal name "$godName".
            - NEVER reference or borrow wording/teachings from other Bible translations or non-JW religious sources.
            - In `sourceReference`, indicate the exact official source (e.g., "$edition" and, if known with certainty, the matching official JW publication title). Never fabricate unverified URLs.

            Guidelines:
            - Stay completely faithful to the biblical facts, names, and spiritual lesson (do not invent miraculous events not in Scripture).
            - Write 5 to 8 pleasant, easy-to-read-aloud paragraphs with gentle pacing and natural rhythm.
            - Never include harsh or frightening violence when adapting for children; express challenges softly and reassuringly.
            $dyslexiaBlock
            - Provide 1 short practical storytelling tip for the parent (voice, pause, gesture).
            - Provide 2 to 3 gentle, open-ended discussion questions tailored to the child's age.
            - End with a warm 1-sentence spiritual lesson and a gentle 1-sentence closing thought or short prayer prompt.
        """.trimIndent()

        val jsonText = runWithFallback(primaryStoryModel, fallbackStoryModel) { model ->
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
                    "L'IA n'a renvoyé aucun récit.",
                    "AI returned an empty story.",
                    "La IA devolvió una historia vacía.",
                    lang
                )
            )
        }

        return parseAdaptedStoryJson(jsonText, fallbackTitle = title, fallbackRef = bibleReference, lang = lang)
            ?: throw IllegalStateException(
                txt(
                    "Impossible d'analyser le récit généré.",
                    "Unable to parse the generated story.",
                    "No se pudo analizar la historia generada.",
                    lang
                )
            )
    }

    internal fun parseSuggestionsJson(jsonText: String): List<BibleStorySuggestion> {
        val root = JSONObject(jsonText)
        val arr = root.optJSONArray("stories") ?: return emptyList()
        val results = mutableListOf<BibleStorySuggestion>()
        for (i in 0 until arr.length()) {
            val obj = arr.optJSONObject(i) ?: continue
            val title = obj.optString("title", "").trim()
            if (title.isBlank()) continue
            val ref = obj.optString("bibleReference", "").trim()
            val summary = obj.optString("summary", "").trim()
            val lesson = obj.optString("lesson", "").trim()
            val minutes = obj.optInt("estimatedMinutes", 5).coerceIn(2, 15)
            results += BibleStorySuggestion(
                title = title.take(120),
                bibleReference = ref.take(80),
                summary = summary.take(360),
                lesson = lesson.take(220),
                estimatedMinutes = minutes,
                sourceReference = obj.optString("sourceReference", "").trim().take(160)
            )
        }
        return results
    }

    internal fun parseAdaptedStoryJson(
        jsonText: String,
        fallbackTitle: String,
        fallbackRef: String,
        lang: AppLanguage = LanguagePreferences.currentLanguage
    ): AdaptedBibleStory? {
        val root = JSONObject(jsonText)
        val paragraphsArr = root.optJSONArray("paragraphs") ?: return null
        val paragraphs = mutableListOf<String>()
        for (i in 0 until paragraphsArr.length()) {
            val p = paragraphsArr.optString(i, "").trim()
            if (p.isNotBlank()) paragraphs += p
        }
        if (paragraphs.isEmpty()) return null

        val questionsArr = root.optJSONArray("discussionQuestions")
        val questions = mutableListOf<String>()
        if (questionsArr != null) {
            for (i in 0 until questionsArr.length()) {
                val q = questionsArr.optString(i, "").trim()
                if (q.isNotBlank()) questions += q
            }
        }

        val title = root.optString("title", "").trim().ifBlank { fallbackTitle.trim() }
        val ref = root.optString("bibleReference", "").trim().ifBlank { fallbackRef.trim() }
        val ageLabel = root.optString("ageLabel", "").trim()
            .ifBlank { txt("Enfants & famille", "Kids & family", "Niños y familia", lang) }
        val minutes = root.optInt("readAloudMinutes", 5).coerceIn(2, 15)

        return AdaptedBibleStory(
            title = title.take(140),
            bibleReference = ref.take(80),
            ageLabel = ageLabel.take(50),
            readAloudMinutes = minutes,
            paragraphs = paragraphs.take(12),
            parentTip = root.optString("parentTip", "").trim().take(280),
            discussionQuestions = questions.take(5),
            spiritualLesson = root.optString("spiritualLesson", "").trim().take(320),
            closingThought = root.optString("closingThought", "").trim().take(280),
            sourceReference = root.optString("sourceReference", "").trim().take(160)
        )
    }
}
