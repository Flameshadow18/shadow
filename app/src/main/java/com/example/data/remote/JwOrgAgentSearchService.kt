package com.example.data.remote

import android.net.Uri
import com.example.data.local.JwArticleCacheEntity
import com.example.data.local.StudyCatalogSection
import com.example.data.local.StudyMaterialsCatalog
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
    PERSONAL_STUDY("personal", "Étude individuelle", "Individuelle")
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

        private val SECTION_HUBS: List<Pair<String, String>> = listOf(
            "Pour la famille" to "https://www.jw.org/fr/la-bible-et-vous/couples-et-familles/",
            "Enfants" to "https://www.jw.org/fr/la-bible-et-vous/enfants/",
            "Adolescents" to "https://www.jw.org/fr/la-bible-et-vous/adolescents/",
            "Enseignements bibliques" to "https://www.jw.org/fr/la-bible-et-vous/questions-bibliques/",
            "La Tour de Garde" to "https://www.jw.org/fr/bibliotheque/revues/",
            "Cahier Vie et ministère" to "https://www.jw.org/fr/bibliotheque/cahier-vie-et-ministere/",
            "Vidéos" to "https://www.jw.org/fr/bibliotheque/videos/",
            "Accueil WOL (wol.jw.org)" to WOL_FR_HOME_URL,
            "Publications WOL (wol.jw.org)" to "https://wol.jw.org/fr/wol/library/r30/lp-f/toutes-les-publications"
        )

        private val BIBLE_REF_REGEX = Regex(
            """\b(?:1|2|3)?\s?(?:Genèse|Exode|Lévitique|Nombres|Deutéronome|Josué|Juges|Ruth|Samuel|Rois|Chroniques|Esdras|Néhémie|Esther|Job|Psaumes?|Proverbes|Ecclésiaste|Isaïe|Jérémie|Lamentations|Ézéchiel|Daniel|Osée|Joël|Amos|Jonas|Michée|Habacuc|Sophonie|Aggée|Zacharie|Malachie|Matthieu|Marc|Luc|Jean|Actes|Romains|Corinthiens|Galates|Éphésiens|Philippiens|Colossiens|Thessaloniciens|Timothée|Tite|Philémon|Hébreux|Jacques|Pierre|Jude|Révélation|Apocalypse|Gn|Ex|Ps|Pr|Is|Jr|Dn|Mt|Mc|Lc|Jn|Ac|Rm|Co|Ga|Ép|Ph|Col|1Tm|2Tm|Hé|Jc|1P|2P|1Jn|Ré)\s+\d{1,3}(?:[:.,]\s?\d{1,3}(?:[-–]\d{1,3})?)?\b"""
        )

        private val STOP_WORDS = setOf(
            "pour", "avec", "dans", "quel", "quels", "quelle", "quelles", "theme", "themes",
            "etude", "etudes", "culte", "familial", "famille", "individuelle", "personnelle",
            "trouve", "trouver", "cherche", "chercher", "donne", "donner", "propose", "proposer",
            "idees", "idee", "sujet", "sujets", "base", "uniquement", "article", "articles",
            "nous", "vous", "notre", "votre", "plus", "moins", "faire", "avoir", "etre", "sont",
            "sans", "chez", "vers", "tout", "tous", "toute", "toutes", "cette", "cet", "ces",
            "des", "les", "une", "sur", "par", "est", "qui", "que", "aux", "comment", "quoi"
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
        isOnline: Boolean
    ): JwOrgSearchReport = withContext(Dispatchers.IO) {
        val tokens = extractMeaningfulTokens(userQuery)
        val normalizedQuery = normalizeText(userQuery)
        val queriesExecuted = buildSiteJwQueries(tokens, mode, childrenAges)
        val candidateMap = linkedMapOf<String, JwOrgVerifiedSource>()
        var liveSuccess = false

        // 1. Live retrieval strictly on jw.org and wol.jw.org/fr/wol/h/r30/lp-f when online
        if (isOnline) {
            val searchTerms = if (tokens.isNotEmpty()) tokens.take(4).joinToString(" ") else {
                when (mode) {
                    JwAgentStudyMode.FAMILY_WORSHIP -> "culte familial famille"
                    JwAgentStudyMode.PERSONAL_STUDY -> "étude individuelle foi prière"
                    JwAgentStudyMode.BOTH -> "culte familial étude biblique"
                }
            }

            val urlsToFetch = buildList {
                add("Recherche jw.org" to "https://www.jw.org/fr/recherche/?q=${Uri.encode(searchTerms)}")
                add("Accueil WOL (wol.jw.org)" to WOL_FR_HOME_URL)
                add("Recherche WOL (wol.jw.org)" to JwOrgContentService.buildWolSearchUrl(searchTerms))
                add("Nouveautés jw.org" to JwOrgContentService.JW_FR_RSS_WHATS_NEW)
                selectHubsForMode(mode, normalizedQuery, childrenAges).forEach { add(it) }
            }.distinctBy { it.second }.filter { isStrictlyJwOrgUrl(it.second) }

            val liveBatches = coroutineScope {
                urlsToFetch.map { (sectionLabel, targetUrl) ->
                    async {
                        withTimeoutOrNull(5_500L) {
                            runCatching {
                                val body = executeStrictJwGet(targetUrl) ?: return@runCatching emptyList()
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
                                    parseJwOrgPageLinks(body, sectionLabel, baseUrl = targetUrl)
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
                val defaultArchiveLabel = if (isWolJwOrgUrl(art.url)) "Archive wol.jw.org" else "Archive jw.org"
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

        // 3. Verified jw.org / wol.jw.org entries from the app's StudyMaterialsCatalog
        var catalogMatches = 0
        StudyMaterialsCatalog.ALL_ENTRIES.forEach { entry ->
            val resolvedLinks = entry.resolveClickableMaterials()
            val primaryUrl = entry.sourceUrl.ifBlank {
                resolvedLinks.firstOrNull()?.url.orEmpty()
            }
            if (isStrictlyJwOrgUrl(primaryUrl)) {
                val sectionLabel = when (entry.section) {
                    StudyCatalogSection.COUPLE -> "Pour la famille (Couple)"
                    StudyCatalogSection.CHILDREN -> "Enfants"
                    StudyCatalogSection.TEENS -> "Adolescents"
                    StudyCatalogSection.PERSONAL -> "Enseignements & Étude"
                    StudyCatalogSection.DIFFICULTIES -> "Vie chrétienne & Épreuves"
                    StudyCatalogSection.ISAIAH -> "La prophétie d'Isaïe"
                    StudyCatalogSection.DANIEL -> "La prophétie de Daniel"
                    StudyCatalogSection.RELIGIONS -> "Recherche de Dieu"
                    StudyCatalogSection.INSIGHT_INDEX -> "Étude perspicace & Index WOL"
                }
                val wolLinkHint = resolvedLinks.firstOrNull { isWolJwOrgUrl(it.url) }?.url
                val basePlan = entry.studyPlan.ifBlank { "" }
                val enrichedPlan = buildString {
                    if (basePlan.isNotBlank()) append(basePlan).append(" ")
                    append("Approfondissement (≥ 60 min) via ")
                    append(wolLinkHint ?: WOL_FR_HOME_URL)
                }.trim()
                val source = JwOrgVerifiedSource(
                    title = entry.title,
                    url = primaryUrl,
                    sectionLabel = sectionLabel,
                    snippet = "${entry.groupLabel} — Matières : ${entry.materials}",
                    citedVerses = extractBibleReferences("${entry.materials} ${entry.studyPlan}"),
                    isLiveVerified = false,
                    audienceHint = entry.targetAudience,
                    studyPlanHint = enrichedPlan,
                    estimatedDurationMinutes = if (entry.extraLinks.size >= 4) 75 else MIN_STUDY_DURATION_MINUTES
                )
                candidateMap.putIfAbsent(primaryUrl, source)
            }
        }

        // 4. Score and rank candidates
        val isOpenEndedThemeRequest = tokens.isEmpty() || normalizedQuery.contains("theme") ||
            normalizedQuery.contains("idee") || normalizedQuery.contains("culte") ||
            normalizedQuery.contains("etude") || normalizedQuery.contains("famille")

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
            // Default curated variety across jw.org & wol.jw.org
            val defaults = candidateMap.values.toList()
            val wolItems = defaults.filter { isWolJwOrgUrl(it.url) }.take(2)
            val jwItems = defaults.filter { !isWolJwOrgUrl(it.url) }.take(4)
            (jwItems + wolItems).distinctBy { it.url }.take(6)
        } else {
            val baseTop = scored.take(6).toMutableList()
            // Garantir la présence d'au moins 1 source wol.jw.org pertinente si disponible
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
                                enrichFromLivePage(src)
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
        childrenAges: List<Int>
    ): List<String> {
        val topic = tokens.take(3).joinToString(" ").trim()
        val queries = mutableListOf<String>()
        if (topic.isNotEmpty()) {
            queries += "site:jw.org/fr $topic"
            queries += "site:wol.jw.org/fr/wol $topic"
        } else {
            queries += "site:wol.jw.org/fr/wol/h/r30/lp-f"
        }
        when (mode) {
            JwAgentStudyMode.FAMILY_WORSHIP -> {
                val ageHint = when {
                    childrenAges.any { it >= 12 } -> "adolescents"
                    childrenAges.any { it in 1..11 } -> "enfants"
                    else -> "couple famille"
                }
                queries += "site:jw.org/fr/la-bible-et-vous/$ageHint ${topic.ifBlank { "culte familial" }}".trim()
                queries += "site:wol.jw.org/fr/wol/h/r30/lp-f ${topic.ifBlank { "famille perspicace" }}".trim()
            }
            JwAgentStudyMode.PERSONAL_STUDY -> {
                queries += "site:jw.org/fr/la-bible-et-vous/questions-bibliques ${topic.ifBlank { "étude biblique" }}".trim()
                queries += "site:wol.jw.org/fr/wol/h/r30/lp-f ${topic.ifBlank { "étude perspicace index" }}".trim()
            }
            JwAgentStudyMode.BOTH -> {
                queries += "site:jw.org/fr/la-bible-et-vous/couples-et-familles ${topic.ifBlank { "culte familial" }}".trim()
                queries += "site:wol.jw.org/fr/wol/h/r30/lp-f ${topic.ifBlank { "étude biblique" }}".trim()
            }
        }
        return queries.distinct()
    }

    private fun selectHubsForMode(
        mode: JwAgentStudyMode,
        normalizedQuery: String,
        childrenAges: List<Int>
    ): List<Pair<String, String>> {
        val hubs = mutableListOf<Pair<String, String>>()
        if (mode == JwAgentStudyMode.FAMILY_WORSHIP || mode == JwAgentStudyMode.BOTH) {
            hubs += SECTION_HUBS[0] // Pour la famille
            if (childrenAges.any { it in 1..11 } || normalizedQuery.contains("enfant")) {
                hubs += SECTION_HUBS[1] // Enfants
            }
            if (childrenAges.any { it >= 12 } || normalizedQuery.contains("ado")) {
                hubs += SECTION_HUBS[2] // Adolescents
            }
            hubs += SECTION_HUBS[6] // Vidéos
        }
        if (mode == JwAgentStudyMode.PERSONAL_STUDY || mode == JwAgentStudyMode.BOTH) {
            hubs += SECTION_HUBS[3] // Enseignements bibliques
            hubs += SECTION_HUBS[4] // La Tour de Garde
            hubs += SECTION_HUBS[5] // Cahier Vie et ministère
            hubs += SECTION_HUBS[8] // Publications WOL
        }
        hubs += SECTION_HUBS[7] // Accueil WOL (wol.jw.org/fr/wol/h/r30/lp-f)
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

        // Strict check for specific topic searches: require at least one keyword hit
        if (tokens.isNotEmpty() && matchedTokenCount == 0 && !isOpenEndedThemeRequest) {
            return 0
        }

        // Audience & mode alignment
        val aud = src.audienceHint.lowercase()
        val sec = src.sectionLabel.lowercase()
        when (mode) {
            JwAgentStudyMode.FAMILY_WORSHIP -> {
                if (aud.contains("couple") || aud.contains("children") || aud.contains("teen") ||
                    aud == "family" || sec.contains("famille") || sec.contains("enfant") || sec.contains("ado") || sec.contains("vidéo")
                ) {
                    score += 8
                }
                if (childrenAges.any { it in 1..11 } && (aud.contains("children") || sec.contains("enfant"))) {
                    score += 10
                }
                if (childrenAges.any { it >= 12 } && (aud.contains("teen") || sec.contains("ado"))) {
                    score += 10
                }
                if (childrenAges.isEmpty() && familySummary.contains("Couple", ignoreCase = true) && aud == "couple") {
                    score += 8
                }
            }
            JwAgentStudyMode.PERSONAL_STUDY -> {
                if (aud == "personal" || aud == "all" || sec.contains("étude") || sec.contains("prophétie") ||
                    sec.contains("perspicace") || sec.contains("wol") || sec.contains("tour de garde") || sec.contains("enseignements")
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

    private fun executeStrictJwGet(url: String): String? {
        if (!isStrictlyJwOrgUrl(url)) return null
        val request = Request.Builder()
            .url(url)
            .header("User-Agent", "Mozilla/5.0 (Android; CulteEtEtude/1.0)")
            .header("Accept", "text/html,application/rss+xml,application/xml;q=0.9")
            .header("Accept-Language", "fr-FR,fr;q=0.9")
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
        baseUrl: String = "https://www.jw.org"
    ): List<JwOrgVerifiedSource> {
        val results = mutableListOf<JwOrgVerifiedSource>()
        val seenUrls = hashSetOf<String>()
        val baseHost = if (isWolJwOrgUrl(baseUrl)) WOL_FR_BASE_URL else "https://www.jw.org"
        val anchorRegex = Regex(
            """<a[^>]+href=["'](https?://(?:www\.|wol\.)?jw\.org/fr/[^"'#]+|/fr/(?:bibliotheque|la-bible-et-vous|temoins-de-jehovah)/[^"'#]+|/fr/wol/(?:d|library|lv|b|h|pc|dx)/[^"'#]+)["'][^>]*>(.*?)</a>""",
            setOf(RegexOption.IGNORE_CASE, RegexOption.DOT_MATCHES_ALL)
        )
        anchorRegex.findAll(html).forEach { match ->
            val rawHref = match.groupValues[1].trim()
            val fullUrl = when {
                rawHref.startsWith("http", ignoreCase = true) -> rawHref
                rawHref.startsWith("/fr/wol/", ignoreCase = true) -> "$WOL_FR_BASE_URL$rawHref"
                else -> "$baseHost$rawHref"
            }
            if (!isStrictlyJwOrgUrl(fullUrl) ||
                fullUrl.contains("/mediaitems/") ||
                fullUrl.contains("/recherche/") ||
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
                        "Ressource officielle repérée dans la rubrique $sectionLabel sur wol.jw.org (Bibliothèque en ligne)."
                    } else {
                        "Page officielle repérée dans la rubrique $sectionLabel sur jw.org."
                    },
                    citedVerses = extractBibleReferences(cleanTitle),
                    isLiveVerified = true,
                    estimatedDurationMinutes = MIN_STUDY_DURATION_MINUTES
                )
            }
        }
        return results.take(25)
    }

    private fun enrichFromLivePage(source: JwOrgVerifiedSource): JwOrgVerifiedSource {
        if (!isStrictlyJwOrgUrl(source.url)) return source
        val html = runCatching { executeStrictJwGet(source.url) }.getOrNull() ?: return source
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
