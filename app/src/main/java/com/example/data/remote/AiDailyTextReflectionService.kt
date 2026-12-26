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

class AiDailyTextReflectionService {

    companion object {
        private const val TAG = "AiDailyTextReflection"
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

    private val reflectionSchema = Schema.obj(
        properties = mapOf(
            "keyPhrase" to Schema.string(description = "Short memorable anchor phrase (max 10 words) capturing the core idea of the daily text to repeat during the day"),
            "memoryTip" to Schema.string(description = "Concrete, practical memorization tip (keywords, visual image, rhythm, or association)"),
            "morningQuestion" to Schema.string(description = "Warm morning question to set a positive intention based on the daily text"),
            "middayQuestion" to Schema.string(description = "Quick midday check-in question to recall and apply the verse at work, school, or home"),
            "eveningQuestion" to Schema.string(description = "Gentle evening review question to thank Jehovah and reflect on how the verse helped today"),
            "reflectionQuestions" to Schema.array(
                items = Schema.string(),
                description = "3 to 4 thoughtful reflection questions to internalize and apply the daily text"
            ),
            "practicalAction" to Schema.string(description = "1 small, concrete action tailored to the user's profile to practice this verse today"),
            "adaptedForProfile" to Schema.string(description = "Short label summarizing who these reflections were adapted for"),
            "sourceNote" to Schema.string(description = "Short official source label referencing jw.org, wol.jw.org, and the New World Translation (Study Edition)")
        ),
        optionalProperties = listOf("adaptedForProfile", "sourceNote")
    )

    private fun buildConfig(level: ThinkingLevel) = generationConfig {
        responseMimeType = "application/json"
        responseSchema = reflectionSchema
        maxOutputTokens = 4096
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
        if (e is RequestTimeoutException || e is QuotaExceededException) return true
        if (e is ServerException) {
            val message = e.message.orEmpty().lowercase()
            if ("app check" in message || NON_TRANSIENT_HTTP_STATUS_REGEX.containsMatchIn(message)) {
                return false
            }
            return TRANSIENT_HTTP_STATUS_REGEX.containsMatchIn(message) ||
                TRANSIENT_SERVER_ERROR_PHRASES.any { it in message }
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
            if (!isTransientAiFailure(e)) throw e
            Log.w(TAG, "Primary model hit transient error; falling back", e)
        }
        return withTimeout(FALLBACK_TIMEOUT_MS) { block(fallback) }
    }

    private fun languageName(lang: AppLanguage): String = when (lang) {
        AppLanguage.FRENCH -> "French (Français)"
        AppLanguage.ENGLISH -> "English"
        AppLanguage.SPANISH -> "Spanish (Español)"
    }

    private fun divineName(lang: AppLanguage): String = when (lang) {
        AppLanguage.FRENCH -> "Jéhovah"
        AppLanguage.ENGLISH -> "Jehovah"
        AppLanguage.SPANISH -> "Jehová"
    }

    suspend fun generateReflections(
        entry: DailyTextEntry,
        profileContext: DailyTextProfileContext = DailyTextProfileContext(),
        lang: AppLanguage = LanguagePreferences.currentLanguage
    ): DailyTextReflection {
        val edition = AiBibleStoryService.bibleEditionName(lang)
        val godName = divineName(lang)
        val profileSummary = profileContext.summaryLabel(lang)
        val prompt = """
            You are helping a Jehovah's Witness memorize and meditate on the Daily Text throughout the day.
            Language for ALL fields: ${languageName(lang)}.

            Daily text date: ${entry.dateLabel} (${entry.dateIso})
            Scripture: "${entry.scripture}"
            Reference: ${entry.reference.ifBlank { "Use the matching reference from $edition" }}
            ${if (entry.comment.isNotBlank()) "Commentary:\n${entry.comment.take(1800)}" else ""}

            USER PROFILE ADAPTATION (MANDATORY):
            Profile label: $profileSummary
            ${profileContext.buildPromptInstructions()}

            STRICT SOURCE & TRANSLATION RULES (MANDATORY):
            - Ground ALL reflection ideas strictly in official Jehovah's Witnesses teachings on ${lang.jwBaseUrl}/ and ${lang.wolHomeUrl}.
            - Reference EXCLUSIVELY "$edition" (nwtsty) and always use God's personal name "$godName".
            - Never invent quotes from other Bible translations or non-JW sources.
            - Keep the tone warm, encouraging, practical, and easy to remember during a busy day.

            Return JSON with:
            - keyPhrase: short anchor phrase (max 10 words) easy to recall mentally for this profile
            - memoryTip: concrete memorization trick tailored to this profile
            - morningQuestion: 1 short question for the morning tailored to this profile
            - middayQuestion: 1 short recall question for the middle of the day tailored to this profile
            - eveningQuestion: 1 gentle review question for the evening tailored to this profile
            - reflectionQuestions: 3 to 4 open-ended questions tailored to this profile to apply this verse
            - practicalAction: 1 simple concrete action tailored to this profile to do today
            - adaptedForProfile: "$profileSummary"
            - sourceNote: "jw.org / wol.jw.org · $edition"
        """.trimIndent()

        val jsonText = runWithFallback(primaryModel, fallbackModel) { model ->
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
                    "L'IA n'a renvoyé aucune question de réflexion.",
                    "AI returned an empty reflection response.",
                    "La IA devolvió una respuesta vacía.",
                    lang
                )
            )
        }

        return parseReflectionJson(jsonText, lang, profileSummary)
            ?: throw IllegalStateException(
                txt(
                    "Impossible d'analyser les questions générées.",
                    "Unable to parse generated reflection questions.",
                    "No se pudieron analizar las preguntas generadas.",
                    lang
                )
            )
    }

    internal fun parseReflectionJson(
        jsonText: String,
        lang: AppLanguage = LanguagePreferences.currentLanguage,
        fallbackProfileLabel: String = ""
    ): DailyTextReflection? {
        val root = JSONObject(jsonText)
        val questionsArr = root.optJSONArray("reflectionQuestions")
        val questions = mutableListOf<String>()
        if (questionsArr != null) {
            for (i in 0 until questionsArr.length()) {
                val q = questionsArr.optString(i, "").trim()
                if (q.isNotBlank()) questions += q
            }
        }
        val keyPhrase = root.optString("keyPhrase", "").trim()
        val morning = root.optString("morningQuestion", "").trim()
        val midday = root.optString("middayQuestion", "").trim()
        val evening = root.optString("eveningQuestion", "").trim()

        if (keyPhrase.isBlank() && questions.isEmpty() && morning.isBlank()) {
            return null
        }

        return DailyTextReflection(
            keyPhrase = keyPhrase.take(180),
            memoryTip = root.optString("memoryTip", "").trim().take(360),
            morningQuestion = morning.take(260),
            middayQuestion = midday.take(260),
            eveningQuestion = evening.take(260),
            reflectionQuestions = questions.take(5),
            practicalAction = root.optString("practicalAction", "").trim().take(260),
            adaptedForProfile = root.optString("adaptedForProfile", fallbackProfileLabel).trim().take(120),
            sourceNote = root.optString(
                "sourceNote",
                "jw.org / wol.jw.org · ${AiBibleStoryService.bibleEditionName(lang)}"
            ).trim().take(180)
        )
    }
}
