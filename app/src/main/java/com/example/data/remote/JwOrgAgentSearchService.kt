package com.example.data.remote

import android.net.Uri
import com.example.data.local.JwArticleCacheEntity
import com.example.i18n.AppLanguage
import com.example.i18n.LanguagePreferences
import com.example.i18n.txt
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.async
import kotlinx.coroutines.awaitAll
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.withContext
import kotlinx.coroutines.withTimeoutOrNull
import okhttp3.OkHttpClient
import okhttp3.Request
import java.net.URI
import java.text.Normalizer
import java.util.concurrent.TimeUnit

enum class JwAgentStudyMode(
    val code: String,
    val labelFr: String,
    val shortLabelFr: String
) {
    BOTH("both", "Culte & Étude", "Les deux"),
    FAMILY_WORSHIP("family", "Culte en famille", "Famille"),
    PERSONAL_STUDY("personal", "Étude individuelle", "Individuelle");

    fun localizedLabel(lang: AppLanguage = LanguagePreferences.currentLanguage): String = when (this) {
        BOTH -> txt("Culte & Étude", "Worship & Study", "Adoración y Estudio", lang)
        FAMILY_WORSHIP -> txt("Culte en famille", "Family Worship", "Adoración en familia", lang)
        PERSONAL_STUDY -> txt("Étude individuelle", "Personal Study", "Estudio personal", lang)
    }

    fun localizedShortLabel(lang: AppLanguage = LanguagePreferences.currentLanguage): String = when (this) {
        BOTH -> txt("Les deux", "Both", "Ambos", lang)
        FAMILY_WORSHIP -> txt("Famille", "Family", "Familia", lang)
        PERSONAL_STUDY -> txt("Individuelle", "Personal", "Personal", lang)
    }
}

data class JwOrgVerifiedSource(
    val title: String,
    val url: String,
    val sectionLabel: String,
    val snippet: String,
    val citedVerses: List<String> = emptyList(),
    val isLiveVerified: Boolean = false,
    val audienceHint: String = "",
    val studyPlanHint: String = "",
    val relevanceScore: Int = 0,
    val estimatedDurationMinutes: Int = 60
)

data class JwOrgSearchReport(
    val queriesExecuted: List<String>,
    val sources: List<JwOrgVerifiedSource>,
    val liveFetchSucceeded: Boolean,
    val offlineCatalogMatchesCount: Int
)

class JwOrgAgentSearchService(
    private val providedClient: OkHttpClient? = null,
    private val providedRssService: JwOrgContentService? = null
) {
    private val client: OkHttpClient by lazy {
        providedClient ?: OkHttpClient.Builder()
            .connectTimeout(4, TimeUnit.SECONDS)
            .readTimeout(5, TimeUnit.SECONDS)
            .callTimeout(6, TimeUnit.SECONDS)
            .followRedirects(true)
            .build()
    }

    private val rssService: JwOrgContentService by lazy {
        providedRssService ?: JwOrgContentService(client)
    }

    companion object {
        const val WOL_FR_HOME_URL = "https://wol.jw.org/fr/wol/h/r30/lp-f"
        const val WOL_FR_BASE_URL = "https://wol.jw.org"
        const val MIN_STUDY_DURATION_MINUTES = 60

        fun sectionHubs(lang: AppLanguage = LanguagePreferences.currentLanguage): List<Pair<String, String>> = when (lang) {
            AppLanguage.FRENCH -> listOf(
                "Pour la famille" to "https://www.jw.org/fr/la-bible-et-vous/couples-et-familles/",
                "Enfants" to "https://www.jw.org/fr/la-bible-et-vous/enfants/",
                "Adolescents" to "https://www.jw.org/fr/la-bible-et-vous/adolescents/",
                "Enseignements bibliques" to "https://www.jw.org/fr/la-bible-et-vous/questions-bibliques/",
                "La Tour de Garde" to "https://www.jw.org/fr/bibliotheque/revues/",
                "Cahier Vie et ministère" to "https://www.jw.org/fr/bibliotheque/cahier-vie-et-ministere/",
                "Vidéos" to "https://www.jw.org/fr/bibliotheque/videos/",
                "Accueil WOL (wol.jw.org)" to AppLanguage.FRENCH.wolHomeUrl,
                "Publications WOL (wol.jw.org)" to "https://wol.jw.org/fr/wol/library/r30/lp-f/toutes-les-publications"
            )
            AppLanguage.ENGLISH -> listOf(
                "Marriage & Family" to "https://www.jw.org/en/bible-teachings/family/",
                "Children" to "https://www.jw.org/en/bible-teachings/children/",
                "Teenagers" to "https://www.jw.org/en/bible-teachings/teenagers/",
                "Bible Questions Answered" to "https://www.jw.org/en/bible-teachings/questions/",
                "The Watchtower" to "https://www.jw.org/en/library/magazines/",
                "Life and Ministry Workbook" to "https://www.jw.org/en/library/jw-meeting-workbook/",
                "Videos" to "https://www.jw.org/en/library/videos/",
                "WOL Home (wol.jw.org)" to AppLanguage.ENGLISH.wolHomeUrl,
                "WOL Publications (wol.jw.org)" to "https://wol.jw.org/en/wol/library/r1/lp-e/all-publications"
            )
            AppLanguage.SPANISH -> listOf(
                "Matrimonio y familia" to "https://www.jw.org/es/ense%C3%B1anzas-b%C3%ADblicas/familia/",
                "Niños" to "https://www.jw.org/es/ense%C3%B1anzas-b%C3%ADblicas/ni%C3%B1os/",
                "Jóvenes" to "https://www.jw.org/es/ense%C3%B1anzas-b%C3%ADblicas/j%C3%B3venes/",
                "Preguntas sobre la Biblia" to "https://www.jw.org/es/ense%C3%B1anzas-b%C3%ADblicas/preguntas/",
                "La Atalaya" to "https://www.jw.org/es/biblioteca/revistas/",
                "Guía de actividades" to "https://www.jw.org/es/biblioteca/guia-actividades-reunion-testigos-jehova/",
                "Videos" to "https://www.jw.org/es/biblioteca/videos/",
                "Inicio WOL (wol.jw.org)" to AppLanguage.SPANISH.wolHomeUrl,
                "Publicaciones WOL (wol.jw.org)" to "https://wol.jw.org/es/wol/library/r4/lp-s/todas-las-publicaciones"
            )
        }

        private val BIBLE_REF_REGEX = Regex(
            """\b(?:1|2|3)?\s?(?:Genèse|Genesis|Génesis|Exode|Exodus|Éxodo|Lévitique|Leviticus|Levítico|Nombres|Numbers|Números|Deutéronome|Deuteronomy|Deuteronomio|Josué|Joshua|Juges|Judges|Jueces|Ruth|Rut|Samuel|Rois|Kings|Reyes|Chroniques|Chronicles|Crónicas|Esdras|Ezra|Néhémie|Nehemiah|Nehemías|Esther|Ester|Job|Psaumes?|Psalms?|Salmos?|Proverbes|Proverbs|Proverbios|Ecclésiaste|Ecclesiastes|Eclesiastés|Isaïe|Isaiah|Isaías|Jérémie|Jeremiah|Jeremías|Lamentations|Lamentaciones|Ézéchiel|Ezekiel|Ezequiel|Daniel|Osée|Hosea|Oseas|Joël|Joel|Amos|Amós|Jonas|Jonah|Jonás|Michée|Micah|Miqueas|Habacuc|Habakkuk|Sophonie|Zephaniah|Sofonías|Aggée|Haggai|Hageo|Zacharie|Zechariah|Zacarías|Malachie|Malachi|Malaquías|Matthieu|Matthew|Mateo|Marc|Mark|Marcos|Luc|Luke|Lucas|Jean|John|Juan|Actes|Acts|Hechos|Romains|Romans|Romanos|Corinthiens|Corinthians|Corintios|Galates|Galatians|Gálatas|Éphésiens|Ephesians|Efesios|Philippiens|Philippians|Filipenses|Colossiens|Colossians|Colosenses|Thessaloniciens|Thessalonians|Tesalonicenses|Timothée|Timothy|Timoteo|Tite|Titus|Tito|Philémon|Philemon|Filemón|Hébreux|Hebrews|Hebreos|Jacques|James|Santiago|Pierre|Peter|Pedro|Jude|Judas|Révélation|Revelation|Apocalipsis|Apocalypse|Gn|Gen|Ex|Éx|Ps|Sal|Pr|Prov|Is|Isa|És|Jr|Jer|Dn|Dan|Mt|Mc|Mr|Lc|Lk|Jn|Ac|Hch|Rm|Rom|Co|Cor|Ga|Gal|Ép|Eph|Ef|Ph|Php|Flp|Col|1Tm|2Tm|1Ti|2Ti|Hé|Heb|Jc|Jas|Stg|1P|2P|1Pe|2Pe|1Jn|Ré|Rev|Ap)\s+\d{1,3}(?:[:.,]\s?\d{1,3}(?:[-–]\d{1,3})?)?\b"""
        )

        private val STOP_WORDS = setOf(
            // FR
            "pour", "avec", "dans", "quel", "quels", "quelle", "quelles", "theme", "themes",
            "etude", "etudes", "culte", "familial", "famille", "individuelle", "personnelle",
            "trouve", "trouver", "cherche", "chercher", "donne", "donner", "propose", "proposer",
            "idees", "idee", "sujet", "sujets", "base", "uniquement", "article", "articles",
            "nous", "vous", "notre", "votre", "plus", "moins", "faire", "avoir", "etre", "sont",
            "sans", "chez", "vers", "tout", "tous", "toute", "toutes", "cette", "cet", "ces",
            "des", "les", "une", "sur", "par", "est", "qui", "que", "aux", "comment", "quoi",
            // EN
            "find", "give", "suggest", "provide", "topic", "topics", "theme", "themes",
            "study", "worship", "family", "personal", "individual", "with", "from", "that",
            "this", "these", "those", "about", "what", "which", "your", "our", "their",
            "have", "has", "will", "would", "could", "should", "least", "hour", "hours",
            "ideas", "idea", "article", "articles", "and", "the", "for", "how", "when",
            // ES
            "para", "con", "sobre", "cual", "cuales", "tema", "temas", "estudio", "estudios",
            "adoracion", "familia", "familiar", "personal", "individual", "encuentra", "encontrar",
            "busca", "buscar", "propone", "proponer", "ideas", "idea", "articulo", "articulos",
            "nosotros", "nuestro", "nuestra", "menos", "hora", "horas", "hacer", "tener",
            "todo", "todos", "toda", "todas", "esta", "este", "estas", "estos", "una", "unos",
            "unas", "los", "las", "del", "por", "como", "que"
        )

        fun isStrictlyJwOrgUrl(rawUrl: String): Boolean {
            val trimmed = rawUrl.trim()
            if (trimmed.isEmpty()) return false
            return try {
                val uri = URI(trimmed)
                val scheme = uri.scheme?.lowercase() ?: return false
                if (scheme != "https" && scheme != "http") return false
                val host = uri.host?.lowercase()?.trimEnd('.') ?: return false
                host == "jw.org" || host.endsWith(".jw.org")
            } catch (_: Exception) {
                false
            }
        }

        fun isWolJwOrgUrl(rawUrl: String): Boolean {
            val trimmed = rawUrl.trim()
            if (trimmed.isEmpty()) return false
            return try {
                val uri = URI(trimmed)
                val host = uri.host?.lowercase()?.trimEnd('.') ?: return false
                host == "wol.jw.org" || host.endsWith(".wol.jw.org")
            } catch (_: Exception) {
                false
            }
        }

        fun normalizeText(text: String): String {
            val nfd = Normalizer.normalize(text, Normalizer.Form.NFD)
            return buildString(nfd.length) {
                for (ch in nfd) {
                    if (Character.getType(ch) != Character.NON_SPACING_MARK.toInt()) {
                        append(ch.lowercaseChar())
                    }
                }
            }.trim()
        }

        fun extractMeaningfulTokens(query: String): List<String> {
            return normalizeText(query)
                .split(Regex("[^a-z0-9]+"))
                .filter { it.length >= 3 && it !in STOP_WORDS }
                .distinct()
        }

        fun extractBibleReferences(text: String): List<String> {
            return BIBLE_REF_REGEX.findAll(text)
                .map { it.value.replace(Regex("\\s+"), " ").trim() }
                .distinct()
                .take(6)
                .toList()
        }
    }

    suspend fun searchJwOrgOnly(
        userQuery: String,
        mode: JwAgentStudyMode,
        familySummary: String,
        childrenAges: List<Int>,
        cachedArticles: List<JwArticleCacheEntity>,
        isOnline: Boolean,
        lang: AppLanguage = LanguagePreferences.currentLanguage
    ): JwOrgSearchReport = withContext(Dispatchers.IO) {
        val tokens = extractMeaningfulTokens(userQuery)
        val normalizedQuery = normalizeText(userQuery)
        val queriesExecuted = buildSiteJwQueries(tokens, mode, childrenAges, lang)
        val candidateMap = linkedMapOf<String, JwOrgVerifiedSource>()
        var liveSuccess = false

        // 1. Live retrieval strictly on jw.org and wol.jw.org in selected language
        if (isOnline) {
            val searchTerms = if (tokens.isNotEmpty()) tokens.take(4).joinToString(" ") else {
                when (mode) {
                    JwAgentStudyMode.FAMILY_WORSHIP -> txt("culte familial famille", "family worship", "adoracion en familia", lang)
                    JwAgentStudyMode.PERSONAL_STUDY -> txt("étude individuelle foi prière", "personal study faith prayer", "estudio personal fe oracion", lang)
                    JwAgentStudyMode.BOTH -> txt("culte familial étude biblique", "family worship bible study", "adoracion familia estudio biblico", lang)
                }
            }

            val urlsToFetch = buildList {
                add(txt("Recherche jw.org", "jw.org Search", "Búsqueda jw.org", lang) to JwOrgContentService.buildSearchUrl(searchTerms, lang))
                add(txt("Accueil WOL (wol.jw.org)", "WOL Home (wol.jw.org)", "Inicio WOL (wol.jw.org)", lang) to JwOrgContentService.wolHomeUrl(lang))
                add(txt("Recherche WOL (wol.jw.org)", "WOL Search (wol.jw.org)", "Búsqueda WOL (wol.jw.org)", lang) to JwOrgContentService.buildWolSearchUrl(searchTerms, lang))
                add(txt("Nouveautés jw.org", "jw.org What's New", "Novedades jw.org", lang) to JwOrgContentService.rssWhatsNewUrl(lang))
                selectHubsForMode(mode, normalizedQuery, childrenAges, lang).forEach { add(it) }
            }.distinctBy { it.second }.filter { isStrictlyJwOrgUrl(it.second) }

            val liveBatches = coroutineScope {
                urlsToFetch.map { (sectionLabel, targetUrl) ->
                    async {
                        withTimeoutOrNull(5_500L) {
                            runCatching {
                                val body = executeStrictJwGet(targetUrl, lang) ?: return@runCatching emptyList()
                                if (targetUrl.endsWith(".xml")) {
                                    rssService.parseRssFeed(body, System.currentTimeMillis()).mapNotNull { art ->
                                        if (!isStrictlyJwOrgUrl(art.url)) return@mapNotNull null
                                        JwOrgVerifiedSource(
                                            title = art.title,
                                            url = art.url,
                                            sectionLabel = art.category.ifBlank { sectionLabel },
                                            snippet = art.summary,
                                            citedVerses = extractBibleReferences("${art.title} ${art.summary}"),
                                            isLiveVerified = true,
                                            audienceHint = art.profileHint,
                                            estimatedDurationMinutes = MIN_STUDY_DURATION_MINUTES
                                        )
                                    }
                                } else {
                                    parseJwOrgPageLinks(body, sectionLabel, baseUrl = targetUrl, lang = lang)
                                }
                            }.getOrDefault(emptyList())
                        }.orEmpty()
                    }
                }.awaitAll()
            }

            liveBatches.flatten().forEach { src ->
                if (isStrictlyJwOrgUrl(src.url)) {
                    liveSuccess = true
                    candidateMap.putIfAbsent(src.url, src)
                }
            }
        }

        // 2. Room-cached jw.org & wol.jw.org articles
        cachedArticles.forEach { art ->
            if (isStrictlyJwOrgUrl(art.url)) {
                val defaultArchiveLabel = if (isWolJwOrgUrl(art.url)) {
                    txt("Archive wol.jw.org", "wol.jw.org Archive", "Archivo wol.jw.org", lang)
                } else {
                    txt("Archive jw.org", "jw.org Archive", "Archivo jw.org", lang)
                }
                candidateMap.putIfAbsent(
                    art.url,
                    JwOrgVerifiedSource(
                        title = art.title,
                        url = art.url,
                        sectionLabel = art.category.ifBlank { defaultArchiveLabel },
                        snippet = art.summary,
                        citedVerses = extractBibleReferences("${art.title} ${art.summary}"),
                        isLiveVerified = false,
                        audienceHint = art.profileHint,
                        estimatedDurationMinutes = MIN_STUDY_DURATION_MINUTES
                    )
                )
            }
        }

        // 3. No pre-added catalog themes (live jw.org + cached Room articles only)
        var catalogMatches = 0

        // 4. Score and rank candidates
        val isOpenEndedThemeRequest = tokens.isEmpty() ||
            normalizedQuery.contains("theme") || normalizedQuery.contains("tema") || normalizedQuery.contains("topic") ||
            normalizedQuery.contains("idee") || normalizedQuery.contains("idea") ||
            normalizedQuery.contains("culte") || normalizedQuery.contains("worship") || normalizedQuery.contains("adoracion") ||
            normalizedQuery.contains("etude") || normalizedQuery.contains("study") || normalizedQuery.contains("estudio") ||
            normalizedQuery.contains("famille") || normalizedQuery.contains("family") || normalizedQuery.contains("familia")

        val scored = candidateMap.values.map { src ->
            val score = scoreSource(src, tokens, mode, familySummary, childrenAges, isOpenEndedThemeRequest)
            src.copy(relevanceScore = score)
        }.filter { src ->
            if (tokens.isNotEmpty() && !isOpenEndedThemeRequest) {
                src.relevanceScore >= 10
            } else {
                src.relevanceScore > 0
            }
        }.sortedWith(
            compareByDescending<JwOrgVerifiedSource> { it.relevanceScore }
                .thenByDescending { it.isLiveVerified }
        )

        val topCandidates = if (scored.isEmpty() && tokens.isEmpty()) {
            val defaults = candidateMap.values.toList()
            val wolItems = defaults.filter { isWolJwOrgUrl(it.url) }.take(2)
            val jwItems = defaults.filter { !isWolJwOrgUrl(it.url) }.take(4)
            (jwItems + wolItems).distinctBy { it.url }.take(6)
        } else {
            val baseTop = scored.take(6).toMutableList()
            if (baseTop.none { isWolJwOrgUrl(it.url) }) {
                val bestWol = scored.firstOrNull { isWolJwOrgUrl(it.url) }
                if (bestWol != null && baseTop.isNotEmpty()) {
                    baseTop[baseTop.lastIndex] = bestWol
                }
            }
            baseTop.map {
                it.copy(estimatedDurationMinutes = it.estimatedDurationMinutes.coerceAtLeast(MIN_STUDY_DURATION_MINUTES))
            }
        }

        catalogMatches = topCandidates.count { !it.isLiveVerified }

        // 5. Inspect top live jw.org / wol.jw.org pages directly when online to extract real title, snippet, and verses
        val enrichedTop = if (isOnline && topCandidates.isNotEmpty()) {
            withTimeoutOrNull(4_500L) {
                coroutineScope {
                    topCandidates.mapIndexed { idx, src ->
                        async {
                            if (idx < 3 && isStrictlyJwOrgUrl(src.url)) {
                                enrichFromLivePage(src, lang)
                            } else {
                                src
                            }
                        }
                    }.awaitAll()
                }
            } ?: topCandidates
        } else {
            topCandidates
        }

        JwOrgSearchReport(
            queriesExecuted = queriesExecuted,
            sources = enrichedTop.map {
                it.copy(estimatedDurationMinutes = it.estimatedDurationMinutes.coerceAtLeast(MIN_STUDY_DURATION_MINUTES))
            },
            liveFetchSucceeded = liveSuccess,
            offlineCatalogMatchesCount = catalogMatches
        )
    }

    private fun buildSiteJwQueries(
        tokens: List<String>,
        mode: JwAgentStudyMode,
        childrenAges: List<Int>,
        lang: AppLanguage
    ): List<String> {
        val topic = tokens.take(3).joinToString(" ").trim()
        val langPrefix = lang.code
        val wolHostPath = lang.wolHomeUrl.removePrefix("https://")
        val queries = mutableListOf<String>()
        if (topic.isNotEmpty()) {
            queries += "site:jw.org/$langPrefix $topic"
            queries += "site:wol.jw.org/$langPrefix/wol $topic"
        } else {
            queries += "site:$wolHostPath"
        }
        when (mode) {
            JwAgentStudyMode.FAMILY_WORSHIP -> {
                val ageHint = when {
                    childrenAges.any { it >= 12 } -> txt("adolescents", "teenagers", "jovenes", lang)
                    childrenAges.any { it in 1..11 } -> txt("enfants", "children", "ninos", lang)
                    else -> txt("couple famille", "family", "familia", lang)
                }
                queries += "site:jw.org/$langPrefix/$ageHint ${topic.ifBlank { txt("culte familial", "family worship", "adoracion en familia", lang) }}".trim()
                queries += "site:$wolHostPath ${topic.ifBlank { txt("famille perspicace", "family insight", "familia perspicacia", lang) }}".trim()
            }
            JwAgentStudyMode.PERSONAL_STUDY -> {
                queries += "site:jw.org/$langPrefix ${topic.ifBlank { txt("étude biblique", "bible study", "estudio biblico", lang) }}".trim()
                queries += "site:$wolHostPath ${topic.ifBlank { txt("étude perspicace index", "study insight index", "estudio perspicacia indice", lang) }}".trim()
            }
            JwAgentStudyMode.BOTH -> {
                queries += "site:jw.org/$langPrefix ${topic.ifBlank { txt("culte familial", "family worship", "adoracion en familia", lang) }}".trim()
                queries += "site:$wolHostPath ${topic.ifBlank { txt("étude biblique", "bible study", "estudio biblico", lang) }}".trim()
            }
        }
        return queries.distinct()
    }

    private fun selectHubsForMode(
        mode: JwAgentStudyMode,
        normalizedQuery: String,
        childrenAges: List<Int>,
        lang: AppLanguage
    ): List<Pair<String, String>> {
        val hubsByLang = sectionHubs(lang)
        val hubs = mutableListOf<Pair<String, String>>()
        if (mode == JwAgentStudyMode.FAMILY_WORSHIP || mode == JwAgentStudyMode.BOTH) {
            hubs += hubsByLang[0]
            if (childrenAges.any { it in 1..11 } || normalizedQuery.contains("enfant") ||
                normalizedQuery.contains("child") || normalizedQuery.contains("nino")
            ) {
                hubs += hubsByLang[1]
            }
            if (childrenAges.any { it >= 12 } || normalizedQuery.contains("ado") ||
                normalizedQuery.contains("teen") || normalizedQuery.contains("joven")
            ) {
                hubs += hubsByLang[2]
            }
            hubs += hubsByLang[6]
        }
        if (mode == JwAgentStudyMode.PERSONAL_STUDY || mode == JwAgentStudyMode.BOTH) {
            hubs += hubsByLang[3]
            hubs += hubsByLang[4]
            hubs += hubsByLang[5]
            hubs += hubsByLang[8]
        }
        hubs += hubsByLang[7]
        return hubs.distinctBy { it.second }.take(5)
    }

    private fun scoreSource(
        src: JwOrgVerifiedSource,
        tokens: List<String>,
        mode: JwAgentStudyMode,
        familySummary: String,
        childrenAges: List<Int>,
        isOpenEndedThemeRequest: Boolean
    ): Int {
        val hay = normalizeText("${src.title} ${src.sectionLabel} ${src.snippet} ${src.studyPlanHint}")
        var score = 0
        var matchedTokenCount = 0

        for (token in tokens) {
            if (hay.contains(token)) {
                matchedTokenCount++
                score += if (normalizeText(src.title).contains(token)) 20 else 10
            }
        }

        if (tokens.isNotEmpty() && matchedTokenCount == 0 && !isOpenEndedThemeRequest) {
            return 0
        }

        val aud = src.audienceHint.lowercase()
        val sec = src.sectionLabel.lowercase()
        when (mode) {
            JwAgentStudyMode.FAMILY_WORSHIP -> {
                if (aud.contains("couple") || aud.contains("children") || aud.contains("teen") ||
                    aud == "family" || sec.contains("famille") || sec.contains("family") ||
                    sec.contains("familia") || sec.contains("enfant") || sec.contains("child") ||
                    sec.contains("niñ") || sec.contains("ado") || sec.contains("teen") ||
                    sec.contains("jóven") || sec.contains("vidéo") || sec.contains("video")
                ) {
                    score += 8
                }
                if (childrenAges.any { it in 1..11 } && (aud.contains("children") || sec.contains("enfant") || sec.contains("child") || sec.contains("niñ"))) {
                    score += 10
                }
                if (childrenAges.any { it >= 12 } && (aud.contains("teen") || sec.contains("ado") || sec.contains("teen") || sec.contains("jóven"))) {
                    score += 10
                }
                if (childrenAges.isEmpty() && (familySummary.contains("Couple", ignoreCase = true) || familySummary.contains("Pareja", ignoreCase = true)) && aud == "couple") {
                    score += 8
                }
            }
            JwAgentStudyMode.PERSONAL_STUDY -> {
                if (aud == "personal" || aud == "all" || sec.contains("étude") || sec.contains("study") ||
                    sec.contains("estudio") || sec.contains("prophétie") || sec.contains("prophecy") ||
                    sec.contains("profecía") || sec.contains("perspicace") || sec.contains("insight") ||
                    sec.contains("perspicacia") || sec.contains("wol") || sec.contains("tour de garde") ||
                    sec.contains("watchtower") || sec.contains("atalaya") || sec.contains("enseignements")
                ) {
                    score += 8
                }
            }
            JwAgentStudyMode.BOTH -> {
                score += 4
            }
        }

        if (isWolJwOrgUrl(src.url) && (isOpenEndedThemeRequest || matchedTokenCount > 0)) {
            score += 4
        }

        if (src.isLiveVerified && matchedTokenCount > 0) {
            score += 6
        }
        return score
    }

    private fun executeStrictJwGet(
        url: String,
        lang: AppLanguage = LanguagePreferences.currentLanguage
    ): String? {
        if (!isStrictlyJwOrgUrl(url)) return null
        val acceptLang = when (lang) {
            AppLanguage.FRENCH -> "fr-FR,fr;q=0.9"
            AppLanguage.ENGLISH -> "en-US,en;q=0.9"
            AppLanguage.SPANISH -> "es-ES,es;q=0.9"
        }
        val request = Request.Builder()
            .url(url)
            .header("User-Agent", "Mozilla/5.0 (Android; CulteEtEtude/1.0)")
            .header("Accept", "text/html,application/rss+xml,application/xml;q=0.9")
            .header("Accept-Language", acceptLang)
            .build()

        client.newCall(request).execute().use { response ->
            if (!response.isSuccessful) return null
            val finalUrl = response.request.url.toString()
            if (!isStrictlyJwOrgUrl(finalUrl)) return null
            return response.body?.string()
        }
    }

    internal fun parseJwOrgPageLinks(
        html: String,
        sectionLabel: String,
        baseUrl: String = "https://www.jw.org",
        lang: AppLanguage = LanguagePreferences.currentLanguage
    ): List<JwOrgVerifiedSource> {
        val results = mutableListOf<JwOrgVerifiedSource>()
        val seenUrls = hashSetOf<String>()
        val baseHost = if (isWolJwOrgUrl(baseUrl)) WOL_FR_BASE_URL else "https://www.jw.org"
        val anchorRegex = Regex(
            """<a[^>]+href=["'](https?://(?:www\.|wol\.)?jw\.org/(?:fr|en|es)/[^"'#]+|/(?:fr|en|es)/(?:bibliotheque|library|biblioteca|la-bible-et-vous|bible-teachings|ense[^"'/]+|temoins-de-jehovah|jehovahs-witnesses|testigos-de-jehova)/[^"'#]+|/(?:fr|en|es)/wol/(?:d|library|lv|b|h|pc|dx)/[^"'#]+)["'][^>]*>(.*?)</a>""",
            setOf(RegexOption.IGNORE_CASE, RegexOption.DOT_MATCHES_ALL)
        )
        anchorRegex.findAll(html).forEach { match ->
            val rawHref = match.groupValues[1].trim()
            val fullUrl = when {
                rawHref.startsWith("http", ignoreCase = true) -> rawHref
                rawHref.contains("/wol/", ignoreCase = true) -> "$WOL_FR_BASE_URL$rawHref"
                else -> "$baseHost$rawHref"
            }
            if (!isStrictlyJwOrgUrl(fullUrl) ||
                fullUrl.contains("/mediaitems/") ||
                fullUrl.contains("/recherche/") ||
                fullUrl.contains("/search/") ||
                fullUrl.contains("/busqueda/") ||
                fullUrl.contains("/wol/s/") ||
                fullUrl.contains("/wol/pref/")
            ) {
                return@forEach
            }
            val cleanTitle = cleanHtml(match.groupValues[2])
            if (cleanTitle.length in 10..150 && seenUrls.add(fullUrl)) {
                val isWol = isWolJwOrgUrl(fullUrl)
                results += JwOrgVerifiedSource(
                    title = cleanTitle,
                    url = fullUrl,
                    sectionLabel = sectionLabel,
                    snippet = if (isWol) {
                        txt(
                            "Ressource officielle repérée dans la rubrique $sectionLabel sur wol.jw.org (Bibliothèque en ligne).",
                            "Official resource found in $sectionLabel on wol.jw.org (Watchtower Online Library).",
                            "Recurso oficial encontrado en $sectionLabel en wol.jw.org (Biblioteca en Línea).",
                            lang
                        )
                    } else {
                        txt(
                            "Page officielle repérée dans la rubrique $sectionLabel sur jw.org.",
                            "Official page found in $sectionLabel on jw.org.",
                            "Página oficial encontrada en $sectionLabel en jw.org.",
                            lang
                        )
                    },
                    citedVerses = extractBibleReferences(cleanTitle),
                    isLiveVerified = true,
                    estimatedDurationMinutes = MIN_STUDY_DURATION_MINUTES
                )
            }
        }
        return results.take(25)
    }

    private fun enrichFromLivePage(
        source: JwOrgVerifiedSource,
        lang: AppLanguage = LanguagePreferences.currentLanguage
    ): JwOrgVerifiedSource {
        if (!isStrictlyJwOrgUrl(source.url)) return source
        val html = runCatching { executeStrictJwGet(source.url, lang) }.getOrNull() ?: return source
        val details = parsePageDetails(html)
        val mergedTitle = details.title.ifBlank { source.title }
        val mergedSnippet = details.snippet.ifBlank { source.snippet }
        val mergedVerses = (details.verses + source.citedVerses).distinct().take(6)
        val duration = maxOf(
            source.estimatedDurationMinutes,
            if (mergedVerses.size >= 4 || mergedSnippet.length >= 220) 75 else MIN_STUDY_DURATION_MINUTES,
            MIN_STUDY_DURATION_MINUTES
        )
        return source.copy(
            title = mergedTitle,
            snippet = mergedSnippet,
            citedVerses = mergedVerses,
            isLiveVerified = true,
            estimatedDurationMinutes = duration
        )
    }

    internal data class ParsedPageDetails(
        val title: String,
        val snippet: String,
        val verses: List<String>
    )

    internal fun parsePageDetails(html: String): ParsedPageDetails {
        val h1Regex = Regex("""<h1[^>]*>(.*?)</h1>""", setOf(RegexOption.IGNORE_CASE, RegexOption.DOT_MATCHES_ALL))
        val titleRegex = Regex("""<title[^>]*>(.*?)</title>""", setOf(RegexOption.IGNORE_CASE, RegexOption.DOT_MATCHES_ALL))
        val metaDescRegex = Regex(
            """<meta[^>]+name=["']description["'][^>]+content=["']([^"']+)["']""",
            setOf(RegexOption.IGNORE_CASE)
        )
        val paragraphRegex = Regex("""<p[^>]*>(.*?)</p>""", setOf(RegexOption.IGNORE_CASE, RegexOption.DOT_MATCHES_ALL))

        val h1 = cleanHtml(h1Regex.find(html)?.groupValues?.getOrNull(1).orEmpty())
        val docTitle = cleanHtml(titleRegex.find(html)?.groupValues?.getOrNull(1).orEmpty())
            .removeSuffix("| JW.ORG")
            .removeSuffix("— JW.ORG")
            .removeSuffix("| Bibliothèque en ligne")
            .removeSuffix("— Bibliothèque en ligne Watchtower")
            .removeSuffix("| Watchtower ONLINE LIBRARY")
            .removeSuffix("— Watchtower ONLINE LIBRARY")
            .removeSuffix("| BIBLIOTECA EN LÍNEA Watchtower")
            .removeSuffix("— BIBLIOTECA EN LÍNEA Watchtower")
            .removeSuffix("| WOL")
            .trim()
        val finalTitle = h1.ifBlank { docTitle }

        val metaDesc = cleanHtml(metaDescRegex.find(html)?.groupValues?.getOrNull(1).orEmpty())
        val paragraphs = paragraphRegex.findAll(html)
            .map { cleanHtml(it.groupValues[1]) }
            .filter { it.length > 40 }
            .take(3)
            .toList()
        val combinedBody = paragraphs.joinToString(" ")
        val snippet = listOf(metaDesc, combinedBody)
            .firstOrNull { it.isNotBlank() }
            .orEmpty()
            .take(340)

        val verses = extractBibleReferences("$finalTitle $metaDesc $combinedBody")
        return ParsedPageDetails(
            title = finalTitle,
            snippet = snippet,
            verses = verses
        )
    }

    private fun cleanHtml(raw: String): String {
        return raw
            .replace(Regex("<script[^>]*>.*?</script>", setOf(RegexOption.IGNORE_CASE, RegexOption.DOT_MATCHES_ALL)), " ")
            .replace(Regex("<style[^>]*>.*?</style>", setOf(RegexOption.IGNORE_CASE, RegexOption.DOT_MATCHES_ALL)), " ")
            .replace(Regex("<[^>]+>"), " ")
            .replace("&amp;", "&")
            .replace("&quot;", "\"")
            .replace("&#39;", "'")
            .replace("&rsquo;", "’")
            .replace("&lsquo;", "‘")
            .replace("&nbsp;", " ")
            .replace("&laquo;", "«")
            .replace("&raquo;", "»")
            .replace("&mdash;", "—")
            .replace("&ndash;", "–")
            .replace(Regex("\\s+"), " ")
            .trim()
    }
}
