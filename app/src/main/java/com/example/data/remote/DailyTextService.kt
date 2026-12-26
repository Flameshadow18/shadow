package com.example.data.remote

import android.content.Context
import com.example.i18n.AppLanguage
import com.example.i18n.LanguagePreferences
import com.example.i18n.txt
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import okhttp3.OkHttpClient
import okhttp3.Request
import org.json.JSONArray
import org.json.JSONObject
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Locale
import java.util.concurrent.TimeUnit

data class DailyTextEntry(
    val dateIso: String,
    val dateLabel: String,
    val scripture: String,
    val reference: String,
    val comment: String,
    val sourceUrl: String,
    val isFromOfficialWol: Boolean = false
)

data class DailyTextReflection(
    val keyPhrase: String = "",
    val memoryTip: String = "",
    val morningQuestion: String = "",
    val middayQuestion: String = "",
    val eveningQuestion: String = "",
    val reflectionQuestions: List<String> = emptyList(),
    val practicalAction: String = "",
    val adaptedForProfile: String = "",
    val sourceNote: String = ""
)

enum class DailyTextReflectionAudience(val code: String) {
    AUTO("auto"),
    PERSONAL("personal"),
    COUPLE("couple"),
    WITH_CHILDREN("children");

    fun localizedLabel(lang: AppLanguage = LanguagePreferences.currentLanguage): String = when (this) {
        AUTO -> txt("Mon profil", "My profile", "Mi perfil", lang)
        PERSONAL -> txt("Personnel", "Personal", "Personal", lang)
        COUPLE -> txt("Couple", "Couple", "Pareja", lang)
        WITH_CHILDREN -> txt("Avec enfants", "With children", "Con hijos", lang)
    }
}

data class DailyTextProfileContext(
    val audience: DailyTextReflectionAudience = DailyTextReflectionAudience.AUTO,
    val familyType: FamilyType = FamilyType.COUPLE,
    val childrenAges: List<Int> = emptyList(),
    val serviceProfile: ServiceProfile = ServiceProfile.PUBLISHER
) {
    val effectiveFamilyType: FamilyType
        get() = when (audience) {
            DailyTextReflectionAudience.AUTO -> familyType
            DailyTextReflectionAudience.PERSONAL -> FamilyType.SINGLE
            DailyTextReflectionAudience.COUPLE -> FamilyType.COUPLE
            DailyTextReflectionAudience.WITH_CHILDREN ->
                if (familyType == FamilyType.SINGLE_PARENT) FamilyType.SINGLE_PARENT
                else FamilyType.COUPLE_WITH_CHILDREN
        }

    val effectiveChildrenAges: List<Int>
        get() = when (audience) {
            DailyTextReflectionAudience.AUTO -> if (familyType.supportsChildren) childrenAges.sorted() else emptyList()
            DailyTextReflectionAudience.WITH_CHILDREN -> childrenAges.sorted()
            DailyTextReflectionAudience.PERSONAL, DailyTextReflectionAudience.COUPLE -> emptyList()
        }

    fun localizedServiceLabel(lang: AppLanguage): String = when (serviceProfile) {
        ServiceProfile.PUBLISHER -> txt("Proclamateur", "Publisher", "Publicador", lang)
        ServiceProfile.AUX_15 -> txt("Pionnier auxiliaire (15h)", "Auxiliary pioneer (15h)", "Precursor auxiliar (15 h)", lang)
        ServiceProfile.AUX_30 -> txt("Pionnier auxiliaire (30h)", "Auxiliary pioneer (30h)", "Precursor auxiliar (30 h)", lang)
        ServiceProfile.REGULAR_50 -> txt("Pionnier permanent (50h)", "Regular pioneer (50h)", "Precursor regular (50 h)", lang)
        ServiceProfile.SPECIAL_90 -> txt("Pionnier spécial (90h)", "Special pioneer (90h)", "Precursor especial (90 h)", lang)
        ServiceProfile.SPECIAL_100 -> txt("Pionnier spécial (100h)", "Special pioneer (100h)", "Precursor especial (100 h)", lang)
        ServiceProfile.MISSIONARY_90 -> txt("Missionnaire (90h)", "Missionary (90h)", "Misionero (90 h)", lang)
        ServiceProfile.MISSIONARY_100 -> txt("Missionnaire (100h)", "Missionary (100h)", "Misionero (100 h)", lang)
    }

    fun summaryLabel(lang: AppLanguage = LanguagePreferences.currentLanguage): String {
        val base = when (audience) {
            DailyTextReflectionAudience.AUTO -> familyType.localizedLabel(lang)
            DailyTextReflectionAudience.PERSONAL -> txt("Personnel / adulte", "Personal / adult", "Personal / adulto", lang)
            DailyTextReflectionAudience.COUPLE -> txt("Couple", "Couple", "Pareja", lang)
            DailyTextReflectionAudience.WITH_CHILDREN -> txt("Avec enfant(s)", "With child(ren)", "Con hijos", lang)
        }
        val ages = effectiveChildrenAges
        val agesPart = if (ages.isNotEmpty()) {
            val unit = txt("ans", "yrs", "años", lang)
            " (${ages.joinToString(", ")} $unit)"
        } else ""
        val servicePart = if (audience == DailyTextReflectionAudience.WITH_CHILDREN) {
            ""
        } else {
            " · ${localizedServiceLabel(lang)}"
        }
        return "$base$agesPart$servicePart"
    }

    fun cacheSignature(): String {
        val ages = effectiveChildrenAges.joinToString("-")
        return "${audience.code}_${effectiveFamilyType.code}_${serviceProfile.code}_${ages.ifBlank { "none" }}"
    }

    fun buildPromptInstructions(): String {
        val effType = effectiveFamilyType
        val ages = effectiveChildrenAges
        val householdGuidance = when (effType) {
            FamilyType.SINGLE ->
                "Single adult: focus on personal spiritual growth, work/study daily life, faithful friendships, congregation support, and personal peace."
            FamilyType.COUPLE ->
                "Married couple without children: focus on marital unity, tender communication, mutual encouragement, shared worship, and supporting each other in daily decisions."
            FamilyType.COUPLE_WITH_CHILDREN ->
                if (ages.isNotEmpty()) {
                    "Family with children aged ${ages.joinToString(", ")} years old: tailor tone, examples, and questions to these exact ages (toddlers <6: simple visual feelings; kids 6-11: school, kindness, family habits; teens 12+: courage, peers, personal faith) while also encouraging parents."
                } else {
                    "Couple with children: include warm, practical family moments (parents and children together at home or school) alongside adult application."
                }
            FamilyType.SINGLE_PARENT ->
                if (ages.isNotEmpty()) {
                    "Single parent raising children aged ${ages.joinToString(", ")} years old: be especially warm, realistic, and encouraging (balancing responsibilities while relying on Jehovah) with age-appropriate ideas for children aged ${ages.joinToString(", ")}."
                } else {
                    "Single parent with children: keep questions warm, encouraging, realistic for busy family life, and applicable to both parent and children."
                }
        }
        val serviceGuidance = when (serviceProfile) {
            ServiceProfile.PUBLISHER ->
                "Ministry profile: Publisher (balanced pace; natural opportunities to show Christian qualities and share hope in everyday life)."
            ServiceProfile.AUX_15, ServiceProfile.AUX_30 ->
                "Ministry profile: Auxiliary pioneer (${serviceProfile.monthlyGoalHours}h/month goal; joyful zeal, time balance, trusting Jehovah in extra ministry)."
            ServiceProfile.REGULAR_50 ->
                "Ministry profile: Regular pioneer (50h/month; enduring joy, prayerful preparation, shepherding interest, balancing rest and full-time service)."
            ServiceProfile.SPECIAL_90, ServiceProfile.SPECIAL_100,
            ServiceProfile.MISSIONARY_90, ServiceProfile.MISSIONARY_100 ->
                "Ministry profile: Full-time special service (${serviceProfile.labelFr}; deep reliance on Jehovah, adaptability, encouraging others, and perseverance)."
        }
        return buildString {
            appendLine("- Household / audience: $householdGuidance")
            if (audience != DailyTextReflectionAudience.WITH_CHILDREN) {
                appendLine("- $serviceGuidance")
            }
            append("- Adapt the anchor phrase, memorization tip, Morning/Midday/Evening questions, reflection questions, and practical action concretely to this exact profile (do NOT stay generic).")
        }
    }

    companion object {
        fun fromUserProfile(
            profile: UserProfileDoc?,
            fallbackChildrenAges: List<Int> = emptyList(),
            audience: DailyTextReflectionAudience = DailyTextReflectionAudience.AUTO
        ): DailyTextProfileContext {
            val type = FamilyType.fromCode(profile?.familyType ?: FamilyType.COUPLE.code)
            val ages = profile?.childrenAges?.takeIf { it.isNotEmpty() } ?: fallbackChildrenAges
            val service = ServiceProfile.entries.firstOrNull {
                it.code == profile?.serviceProfile
            } ?: ServiceProfile.PUBLISHER
            return DailyTextProfileContext(
                audience = audience,
                familyType = type,
                childrenAges = ages.filter { it in 0..25 }.sorted(),
                serviceProfile = service
            )
        }
    }
}

data class DailyTextCheckIns(
    val morning: Boolean = false,
    val midday: Boolean = false,
    val evening: Boolean = false
) {
    val completedCount: Int
        get() = (if (morning) 1 else 0) + (if (midday) 1 else 0) + (if (evening) 1 else 0)
}

enum class ScriptureMaskMode {
    FULL,
    ALTERNATE,
    INITIALS,
    HIDDEN;

    fun localizedLabel(lang: AppLanguage = LanguagePreferences.currentLanguage): String = when (this) {
        FULL -> txt("Complet", "Full", "Completo", lang)
        ALTERNATE -> txt("1 mot / 2", "Every 2nd", "1 de 2", lang)
        INITIALS -> txt("Initiales", "Initials", "Iniciales", lang)
        HIDDEN -> txt("Caché", "Hidden", "Oculto", lang)
    }
}

object DailyTextMaskHelper {
    private val TOKEN_REGEX = Regex("([\\p{L}\\p{N}’'\\-]+)|([^\\p{L}\\p{N}’'\\-]+)")

    fun maskScriptureText(text: String, mode: ScriptureMaskMode): String {
        if (text.isBlank() || mode == ScriptureMaskMode.FULL) return text
        if (mode == ScriptureMaskMode.HIDDEN) {
            return text.replace(Regex("[\\p{L}\\p{N}]"), "•")
        }
        var wordIndex = 0
        return TOKEN_REGEX.replace(text) { match ->
            val word = match.groupValues[1]
            if (word.isEmpty()) {
                match.value
            } else {
                val shouldMask = when (mode) {
                    ScriptureMaskMode.ALTERNATE -> wordIndex % 2 == 1
                    ScriptureMaskMode.INITIALS -> true
                    else -> false
                }
                wordIndex++
                if (!shouldMask) {
                    word
                } else if (mode == ScriptureMaskMode.INITIALS) {
                    if (word.length <= 1) word else word.first() + "_".repeat((word.length - 1).coerceAtMost(5))
                } else {
                    "_".repeat(word.length.coerceIn(2, 7))
                }
            }
        }
    }
}

class DailyTextService(
    private val providedClient: OkHttpClient? = null
) {
    private val client: OkHttpClient by lazy {
        providedClient ?: OkHttpClient.Builder()
            .connectTimeout(12, TimeUnit.SECONDS)
            .readTimeout(15, TimeUnit.SECONDS)
            .followRedirects(true)
            .build()
    }

    companion object {
        fun todayIso(): String {
            return SimpleDateFormat("yyyy-MM-dd", Locale.US).format(Calendar.getInstance().time)
        }

        fun shiftDateIso(dateIso: String, deltaDays: Int): String {
            val sdf = SimpleDateFormat("yyyy-MM-dd", Locale.US)
            val parsed = runCatching { sdf.parse(dateIso) }.getOrNull() ?: Calendar.getInstance().time
            val cal = Calendar.getInstance().apply {
                time = parsed
                add(Calendar.DAY_OF_YEAR, deltaDays)
            }
            return sdf.format(cal.time)
        }

        fun buildWolDailyTextUrl(
            dateIso: String = todayIso(),
            lang: AppLanguage = LanguagePreferences.currentLanguage
        ): String {
            val parts = dateIso.trim().split("-")
            val y = parts.getOrNull(0)?.toIntOrNull()
            val m = parts.getOrNull(1)?.toIntOrNull()
            val d = parts.getOrNull(2)?.toIntOrNull()
            if (y == null || m == null || d == null) {
                return lang.wolHomeUrl
            }
            return when (lang) {
                AppLanguage.FRENCH -> "https://wol.jw.org/fr/wol/dt/r30/lp-f/$y/$m/$d"
                AppLanguage.ENGLISH -> "https://wol.jw.org/en/wol/dt/r1/lp-e/$y/$m/$d"
                AppLanguage.SPANISH -> "https://wol.jw.org/es/wol/dt/r4/lp-s/$y/$m/$d"
            }
        }

        /**
         * Parse le HTML officiel de wol.jw.org (page texte du jour) pour extraire la date,
         * le verset thème, la référence biblique et le commentaire.
         */
        internal fun parseDailyTextHtml(
            html: String,
            dateIso: String,
            sourceUrl: String
        ): DailyTextEntry? {
            if (html.isBlank()) return null

            val dateHeaderRegex = Regex(
                """<header[^>]*>.*?<h2[^>]*>(.*?)</h2>.*?</header>""",
                setOf(RegexOption.IGNORE_CASE, RegexOption.DOT_MATCHES_ALL)
            )
            val h2FallbackRegex = Regex(
                """<h2[^>]*>(.*?)</h2>""",
                setOf(RegexOption.IGNORE_CASE, RegexOption.DOT_MATCHES_ALL)
            )
            val themeScrpRegex = Regex(
                """<p[^>]*class=["'][^"']*themeScrp[^"']*["'][^>]*>(.*?)</p>""",
                setOf(RegexOption.IGNORE_CASE, RegexOption.DOT_MATCHES_ALL)
            )
            val bodyTxtRegex = Regex(
                """<div[^>]*class=["'][^"']*bodyTxt[^"']*["'][^>]*>(.*?)</div>""",
                setOf(RegexOption.IGNORE_CASE, RegexOption.DOT_MATCHES_ALL)
            )
            val paragraphRegex = Regex(
                """<p[^>]*>(.*?)</p>""",
                setOf(RegexOption.IGNORE_CASE, RegexOption.DOT_MATCHES_ALL)
            )

            val rawTheme = themeScrpRegex.find(html)?.groupValues?.getOrNull(1) ?: return null
            val cleanTheme = cleanHtml(rawTheme)
            if (cleanTheme.length < 8) return null

            val (scripture, reference) = splitScriptureAndReference(cleanTheme)

            val rawDate = dateHeaderRegex.find(html)?.groupValues?.getOrNull(1)
                ?: h2FallbackRegex.find(html)?.groupValues?.getOrNull(1)
                ?: dateIso
            val dateLabel = cleanHtml(rawDate).ifBlank { dateIso }

            val bodyBlock = bodyTxtRegex.find(html)?.groupValues?.getOrNull(1).orEmpty()
            val commentParagraphs = paragraphRegex.findAll(bodyBlock)
                .map { cleanHtml(it.groupValues[1]) }
                .filter { it.isNotBlank() && it != cleanTheme }
                .toList()
            val comment = commentParagraphs.joinToString("\n\n").trim()

            return DailyTextEntry(
                dateIso = dateIso,
                dateLabel = dateLabel,
                scripture = scripture.ifBlank { cleanTheme },
                reference = reference,
                comment = comment,
                sourceUrl = sourceUrl,
                isFromOfficialWol = true
            )
        }

        internal fun splitScriptureAndReference(fullThemeLine: String): Pair<String, String> {
            val trimmed = fullThemeLine.trim()
            val parenMatch = Regex("""^(.*)\(([^()]{2,45})\)[.,;:\s]*$""").find(trimmed)
            return if (parenMatch != null) {
                val verse = parenMatch.groupValues[1].trim().trimEnd('.').trim()
                val ref = parenMatch.groupValues[2].trim()
                (if (verse.isNotBlank()) verse else trimmed) to ref
            } else {
                trimmed to ""
            }
        }

        private fun cleanHtml(raw: String): String {
            return raw
                .replace(Regex("<script[^>]*>.*?</script>", setOf(RegexOption.IGNORE_CASE, RegexOption.DOT_MATCHES_ALL)), " ")
                .replace(Regex("<style[^>]*>.*?</style>", setOf(RegexOption.IGNORE_CASE, RegexOption.DOT_MATCHES_ALL)), " ")
                .replace(Regex("<br\\s*/?>", RegexOption.IGNORE_CASE), "\n")
                .replace(Regex("<[^>]+>"), " ")
                .replace("&amp;", "&")
                .replace("&quot;", "\"")
                .replace("&#39;", "'")
                .replace("&#x27;", "'")
                .replace("&rsquo;", "’")
                .replace("&lsquo;", "‘")
                .replace("&ldquo;", "“")
                .replace("&rdquo;", "”")
                .replace("&laquo;", "«")
                .replace("&raquo;", "»")
                .replace("&nbsp;", " ")
                .replace("&#160;", " ")
                .replace(Regex("&#(\\d+);")) { m ->
                    m.groupValues[1].toIntOrNull()?.toChar()?.toString().orEmpty()
                }
                .replace(Regex("[ \\t]+"), " ")
                .replace(Regex("\\s+([.,;:!?])"), "$1")
                .replace(Regex("\\n{3,}"), "\n\n")
                .trim()
        }
    }

    suspend fun fetchDailyText(
        dateIso: String = todayIso(),
        lang: AppLanguage = LanguagePreferences.currentLanguage
    ): Result<DailyTextEntry> = withContext(Dispatchers.IO) {
        val primaryUrl = buildWolDailyTextUrl(dateIso, lang)
        val candidates = listOf(primaryUrl, lang.wolHomeUrl).distinct()

        for (url in candidates) {
            runCatching {
                val html = executeGet(url, lang)
                if (!html.isNullOrBlank()) {
                    val parsed = parseDailyTextHtml(html, dateIso, url)
                    if (parsed != null) {
                        return@withContext Result.success(parsed)
                    }
                }
            }
        }

        Result.failure(
            IllegalStateException(
                txt(
                    "Impossible de charger le texte du jour depuis wol.jw.org pour le moment. Vous pouvez l’ouvrir sur wol.jw.org ou le coller ci-dessous.",
                    "Unable to load the daily text from wol.jw.org right now. You can open wol.jw.org or paste it below.",
                    "No se pudo cargar el texto diario desde wol.jw.org ahora. Puedes abrir wol.jw.org o pegarlo abajo.",
                    lang
                )
            )
        )
    }

    private fun executeGet(url: String, lang: AppLanguage): String? {
        val acceptLang = when (lang) {
            AppLanguage.FRENCH -> "fr-FR,fr;q=0.9"
            AppLanguage.ENGLISH -> "en-US,en;q=0.9"
            AppLanguage.SPANISH -> "es-ES,es;q=0.9"
        }
        val request = Request.Builder()
            .url(url)
            .header("User-Agent", "Mozilla/5.0 (Android; CulteEtEtude/1.0) AppleWebKit/537.36")
            .header("Accept", "text/html,application/xhtml+xml;q=0.9")
            .header("Accept-Language", acceptLang)
            .build()

        client.newCall(request).execute().use { response ->
            if (!response.isSuccessful) return null
            return response.body?.string()
        }
    }
}

class DailyTextPreferences(context: Context) {
    private val prefs = context.applicationContext.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)

    companion object {
        private const val PREFS_NAME = "daily_text_prefs_v1"
    }

    private fun entryKey(dateIso: String, lang: AppLanguage) = "entry_${lang.code}_$dateIso"
    private fun reflectionKey(dateIso: String, lang: AppLanguage, profileSignature: String = "default") =
        "reflection_${lang.code}_${dateIso}_$profileSignature"
    private fun legacyReflectionKey(dateIso: String, lang: AppLanguage) = "reflection_${lang.code}_$dateIso"
    private fun noteKey(dateIso: String) = "note_$dateIso"
    private fun checkKey(dateIso: String) = "check_$dateIso"

    fun saveEntry(entry: DailyTextEntry, lang: AppLanguage) {
        val json = JSONObject().apply {
            put("dateIso", entry.dateIso)
            put("dateLabel", entry.dateLabel)
            put("scripture", entry.scripture)
            put("reference", entry.reference)
            put("comment", entry.comment)
            put("sourceUrl", entry.sourceUrl)
            put("isFromOfficialWol", entry.isFromOfficialWol)
        }
        prefs.edit().putString(entryKey(entry.dateIso, lang), json.toString()).apply()
    }

    fun loadEntry(dateIso: String, lang: AppLanguage): DailyTextEntry? {
        val raw = prefs.getString(entryKey(dateIso, lang), null) ?: return null
        return runCatching {
            val obj = JSONObject(raw)
            DailyTextEntry(
                dateIso = obj.optString("dateIso", dateIso),
                dateLabel = obj.optString("dateLabel", dateIso),
                scripture = obj.optString("scripture", ""),
                reference = obj.optString("reference", ""),
                comment = obj.optString("comment", ""),
                sourceUrl = obj.optString("sourceUrl", DailyTextService.buildWolDailyTextUrl(dateIso, lang)),
                isFromOfficialWol = obj.optBoolean("isFromOfficialWol", false)
            ).takeIf { it.scripture.isNotBlank() }
        }.getOrNull()
    }

    fun saveReflection(
        dateIso: String,
        lang: AppLanguage,
        reflection: DailyTextReflection,
        profileSignature: String = "default"
    ) {
        val json = JSONObject().apply {
            put("keyPhrase", reflection.keyPhrase)
            put("memoryTip", reflection.memoryTip)
            put("morningQuestion", reflection.morningQuestion)
            put("middayQuestion", reflection.middayQuestion)
            put("eveningQuestion", reflection.eveningQuestion)
            put("reflectionQuestions", JSONArray(reflection.reflectionQuestions))
            put("practicalAction", reflection.practicalAction)
            put("adaptedForProfile", reflection.adaptedForProfile)
            put("sourceNote", reflection.sourceNote)
        }
        prefs.edit().putString(reflectionKey(dateIso, lang, profileSignature), json.toString()).apply()
    }

    fun loadReflection(
        dateIso: String,
        lang: AppLanguage,
        profileSignature: String = "default"
    ): DailyTextReflection? {
        val raw = prefs.getString(reflectionKey(dateIso, lang, profileSignature), null)
            ?: if (profileSignature == "default") prefs.getString(legacyReflectionKey(dateIso, lang), null) else null
            ?: return null
        return runCatching {
            val obj = JSONObject(raw)
            val arr = obj.optJSONArray("reflectionQuestions")
            val questions = if (arr != null) {
                (0 until arr.length()).mapNotNull { arr.optString(it).trim().takeIf(String::isNotBlank) }
            } else emptyList()
            DailyTextReflection(
                keyPhrase = obj.optString("keyPhrase", ""),
                memoryTip = obj.optString("memoryTip", ""),
                morningQuestion = obj.optString("morningQuestion", ""),
                middayQuestion = obj.optString("middayQuestion", ""),
                eveningQuestion = obj.optString("eveningQuestion", ""),
                reflectionQuestions = questions,
                practicalAction = obj.optString("practicalAction", ""),
                adaptedForProfile = obj.optString("adaptedForProfile", ""),
                sourceNote = obj.optString("sourceNote", "")
            )
        }.getOrNull()
    }

    fun saveNote(dateIso: String, note: String) {
        prefs.edit().putString(noteKey(dateIso), note).apply()
    }

    fun loadNote(dateIso: String): String = prefs.getString(noteKey(dateIso), "").orEmpty()

    fun saveCheckIns(dateIso: String, checkIns: DailyTextCheckIns) {
        val json = JSONObject().apply {
            put("morning", checkIns.morning)
            put("midday", checkIns.midday)
            put("evening", checkIns.evening)
        }
        prefs.edit().putString(checkKey(dateIso), json.toString()).apply()
    }

    fun loadCheckIns(dateIso: String): DailyTextCheckIns {
        val raw = prefs.getString(checkKey(dateIso), null) ?: return DailyTextCheckIns()
        return runCatching {
            val obj = JSONObject(raw)
            DailyTextCheckIns(
                morning = obj.optBoolean("morning", false),
                midday = obj.optBoolean("midday", false),
                evening = obj.optBoolean("evening", false)
            )
        }.getOrDefault(DailyTextCheckIns())
    }
}
