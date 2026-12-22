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

enum class FunActivityAudience {
    AUTO,
    TODDLERS,
    CHILDREN,
    TEENS,
    FAMILY,
    ADULTS;

    fun localizedLabel(lang: AppLanguage = LanguagePreferences.currentLanguage): String = when (this) {
        AUTO -> txt("Auto (profil)", "Auto (profile)", "Auto (perfil)", lang)
        TODDLERS -> txt("Tout-petits (3-6)", "Toddlers (3-6)", "Pequeños (3-6)", lang)
        CHILDREN -> txt("Enfants (7-11)", "Children (7-11)", "Niños (7-11)", lang)
        TEENS -> txt("Ados (12+)", "Teens (12+)", "Jóvenes (12+)", lang)
        FAMILY -> txt("Toute la famille", "Whole family", "Toda la familia", lang)
        ADULTS -> txt("Adultes / Solo", "Adults / Solo", "Adultos / Solo", lang)
    }

    fun promptDescription(childrenAges: List<Int>, isFamily: Boolean): String = when (this) {
        AUTO -> {
            if (isFamily && childrenAges.isNotEmpty()) {
                "Family with children aged ${childrenAges.joinToString(", ")} years old — adapt playfully to their exact ages so everyone participates!"
            } else if (isFamily) {
                "Family worship setting — fun, engaging, and interactive for all participants (include at least one kid-friendly adaptation just in case younger ones join)."
            } else {
                "Personal Bible study — creative, hands-on, memorable learning activities (include at least one playful challenge or visual exercise)."
            }
        }
        TODDLERS -> "Young children aged 3 to 6 years old (very simple words, movement, drawing, acting, sounds, short 5-15 min steps)."
        CHILDREN -> "Children aged 7 to 11 years old (interactive games, Bible scavenger hunts, drawing/crafts, fun quizzes, role-play)."
        TEENS -> "Teenagers aged 12+ (engaging challenges, real-life scenarios, creative projects, debate/quiz games, reflection)."
        FAMILY -> "Multi-generational family (adults and children learning together in a joyful, inclusive, collaborative way)."
        ADULTS -> "Adults / solo or couple (creative memory exercises, practical weekly challenges, mind-mapping, interactive Q&A, real-life application)."
    }
}

data class AiFunActivity(
    val title: String,
    val type: String,
    val durationMinutes: Int,
    val ageGroup: String,
    val materials: String,
    val steps: List<String>,
    val spiritualTakeaway: String
) {
    fun formatForSessionNotes(lang: AppLanguage = LanguagePreferences.currentLanguage): String {
        val header = txt(
            "🎯 Activité pratique : $title ($type · ${durationMinutes} min · $ageGroup)",
            "🎯 Practical activity: $title ($type · ${durationMinutes} min · $ageGroup)",
            "🎯 Actividad práctica: $title ($type · ${durationMinutes} min · $ageGroup)",
            lang
        )
        val matLine = if (materials.isNotBlank()) {
            "\n" + txt("Matériel : $materials", "Materials: $materials", "Materiales: $materials", lang)
        } else ""
        val stepsBlock = if (steps.isNotEmpty()) {
            "\n" + steps.mapIndexed { idx, step -> "${idx + 1}. $step" }.joinToString("\n")
        } else ""
        val takeawayLine = if (spiritualTakeaway.isNotBlank()) {
            "\n" + txt(
                "À retenir : $spiritualTakeaway",
                "Takeaway: $spiritualTakeaway",
                "Para recordar: $spiritualTakeaway",
                lang
            )
        } else ""
        return (header + matLine + stepsBlock + takeawayLine).trim()
    }
}

class AiFunActivitiesService {
    companion object {
        private const val TAG = "AiFunActivities"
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

    private val activitiesSchema = Schema.obj(
        properties = mapOf(
            "activities" to Schema.array(
                items = Schema.obj(
                    properties = mapOf(
                        "title" to Schema.string(description = "Catchy, joyful activity title"),
                        "type" to Schema.string(description = "Short activity format e.g. Role-play, Quiz, Drawing, Challenge, Game"),
                        "durationMinutes" to Schema.integer(description = "Suggested duration in minutes (5 to 45)"),
                        "ageGroup" to Schema.string(description = "Recommended age group label"),
                        "materials" to Schema.string(description = "Simple household items needed, or None"),
                        "steps" to Schema.array(
                            items = Schema.string(),
                            description = "3 to 5 clear, actionable step-by-step instructions"
                        ),
                        "spiritualTakeaway" to Schema.string(description = "Warm 1-sentence lesson to remember and apply")
                    ),
                    optionalProperties = listOf("materials")
                ),
                description = "3 to 4 practical, fun Bible-based learning activities"
            )
        )
    )

    private fun buildConfig(level: ThinkingLevel) = generationConfig {
        responseMimeType = "application/json"
        responseSchema = activitiesSchema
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
            Log.w(TAG, "Primary model hit transient error; falling back to $FALLBACK_MODEL", e)
        }
        return withTimeout(FALLBACK_TIMEOUT_MS) { block(fallbackModel) }
    }

    suspend fun suggestActivities(
        theme: String,
        references: String,
        contextNotes: String,
        audience: FunActivityAudience,
        childrenAges: List<Int>,
        isFamily: Boolean,
        extraPreference: String,
        lang: AppLanguage = LanguagePreferences.currentLanguage
    ): List<AiFunActivity> {
        val langName = when (lang) {
            AppLanguage.FRENCH -> "French"
            AppLanguage.ENGLISH -> "English"
            AppLanguage.SPANISH -> "Spanish"
        }
        val edition = AiBibleStoryService.bibleEditionName(lang)
        val godName = when (lang) {
            AppLanguage.FRENCH -> "Jéhovah"
            AppLanguage.ENGLISH -> "Jehovah"
            AppLanguage.SPANISH -> "Jehová"
        }
        val prompt = """
            You are helping a Jehovah's Witness family or individual make their Bible study joyful, memorable, and practical.
            Language for ALL fields: $langName.
            Study topic: "$theme"
            Bible references: ${references.ifBlank { "General Bible principles matching the topic from $edition" }}
            ${if (contextNotes.isNotBlank()) "Existing study notes/outline: ${contextNotes.take(400)}" else ""}
            Target audience: ${audience.promptDescription(childrenAges, isFamily)}
            ${if (extraPreference.isNotBlank()) "User preference/constraint: $extraPreference" else ""}

            STRICT SOURCE & TRANSLATION RULES (MANDATORY):
            - Base ALL activities, examples, and spiritual lessons EXCLUSIVELY on official Jehovah's Witnesses publications available on ${lang.jwBaseUrl}/ and ${lang.wolHomeUrl}.
            - Use EXCLUSIVELY the Bible translation "$edition" (nwtsty) for all Scripture citations and wording. Always use God's personal name "$godName".
            - NEVER reference other Bible translations or external non-JW religious sources.

            Suggest exactly 4 varied, practical, fun learning activities ("apprendre en s'amusant") directly tied to this topic.
            Mix formats creatively (for example: role-play/skit, interactive quiz or guessing game, drawing/craft/timeline, real-life family or weekly challenge, Bible treasure hunt).
            Keep activities respectful, encouraging, warm, easy to do at home with minimal materials, and clearly suitable for the target audience (clearly adaptable for children when relevant).
            Every activity must include 3 to 5 concise, actionable steps and a clear 1-sentence spiritual takeaway.
        """.trimIndent()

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
                    "L'IA n'a renvoyé aucune activité.",
                    "AI returned no activities.",
                    "La IA no devolvió ninguna actividad.",
                    lang
                )
            )
        }

        val parsed = parseJsonResponse(jsonText, lang)
        if (parsed.isEmpty()) {
            throw IllegalStateException(
                txt(
                    "Impossible d'analyser les activités proposées.",
                    "Unable to parse suggested activities.",
                    "No se pudieron analizar las actividades sugeridas.",
                    lang
                )
            )
        }
        return parsed
    }

    internal fun parseJsonResponse(
        jsonText: String,
        lang: AppLanguage = LanguagePreferences.currentLanguage
    ): List<AiFunActivity> {
        val root = JSONObject(jsonText)
        val arr = root.optJSONArray("activities") ?: return emptyList()
        val results = mutableListOf<AiFunActivity>()

        for (i in 0 until arr.length()) {
            val obj = arr.optJSONObject(i) ?: continue
            val title = obj.optString("title", "").trim()
            if (title.isBlank()) continue

            val type = obj.optString("type", "").trim()
                .ifBlank { txt("Activité pratique", "Hands-on activity", "Actividad práctica", lang) }
            val duration = obj.optInt("durationMinutes", 15).coerceIn(5, 60)
            val ageGroup = obj.optString("ageGroup", "").trim()
                .ifBlank { txt("Tous âges", "All ages", "Todas las edades", lang) }
            val materials = obj.optString("materials", "").trim()
            val takeaway = obj.optString("spiritualTakeaway", "").trim()

            val stepsArr = obj.optJSONArray("steps")
            val steps = mutableListOf<String>()
            if (stepsArr != null) {
                for (j in 0 until stepsArr.length()) {
                    val step = stepsArr.optString(j, "").trim()
                    if (step.isNotBlank()) steps += step
                }
            }

            results += AiFunActivity(
                title = title.take(120),
                type = type.take(40),
                durationMinutes = duration,
                ageGroup = ageGroup.take(40),
                materials = materials.take(180),
                steps = steps.take(6),
                spiritualTakeaway = takeaway.take(300)
            )
        }
        return results
    }
}
