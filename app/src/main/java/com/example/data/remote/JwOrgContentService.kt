package com.example.data.remote

import android.content.Context
import android.net.ConnectivityManager
import android.net.NetworkCapabilities
import android.net.Uri
import android.util.Xml
import com.example.data.local.JwArticleCacheEntity
import com.example.i18n.AppLanguage
import com.example.i18n.LanguagePreferences
import com.example.i18n.txt
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import okhttp3.OkHttpClient
import okhttp3.Request
import org.xmlpull.v1.XmlPullParser
import java.io.StringReader
import java.util.concurrent.TimeUnit

class JwOrgContentService(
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
        const val JW_FR_RSS_WHATS_NEW = "https://www.jw.org/fr/nouveautes/rss/WhatsNewWebArticles/feed.xml"
        const val JW_FR_LIBRARY_URL = "https://www.jw.org/fr/bibliotheque/"
        const val JW_FR_HOME_URL = "https://www.jw.org/fr/"
        const val WOL_FR_HOME_URL = "https://wol.jw.org/fr/wol/h/r30/lp-f"
        const val WOL_FR_BASE_URL = "https://wol.jw.org"

        fun rssWhatsNewUrl(lang: AppLanguage = LanguagePreferences.currentLanguage): String = when (lang) {
            AppLanguage.FRENCH -> JW_FR_RSS_WHATS_NEW
            AppLanguage.ENGLISH -> "https://www.jw.org/en/whats-new/rss/WhatsNewWebArticles/feed.xml"
            AppLanguage.SPANISH -> "https://www.jw.org/es/novedades/rss/WhatsNewWebArticles/feed.xml"
        }

        fun libraryUrl(lang: AppLanguage = LanguagePreferences.currentLanguage): String = when (lang) {
            AppLanguage.FRENCH -> JW_FR_LIBRARY_URL
            AppLanguage.ENGLISH -> "https://www.jw.org/en/library/"
            AppLanguage.SPANISH -> "https://www.jw.org/es/biblioteca/"
        }

        fun homeUrl(lang: AppLanguage = LanguagePreferences.currentLanguage): String = "${lang.jwBaseUrl}/"

        fun wolHomeUrl(lang: AppLanguage = LanguagePreferences.currentLanguage): String = lang.wolHomeUrl

        fun buildSearchUrl(
            query: String,
            lang: AppLanguage = LanguagePreferences.currentLanguage
        ): String {
            return "${lang.jwSearchBase}?q=${Uri.encode(query.trim())}"
        }

        fun buildWolSearchUrl(
            query: String,
            lang: AppLanguage = LanguagePreferences.currentLanguage
        ): String {
            return "${lang.wolSearchBase}?q=${Uri.encode(query.trim())}"
        }

        fun signLanguageUrl(lang: AppLanguage = LanguagePreferences.currentLanguage): String = when (lang) {
            AppLanguage.FRENCH -> "https://www.jw.org/fsl/"
            AppLanguage.ENGLISH -> buildSearchUrl("sign language Bible stories", lang)
            AppLanguage.SPANISH -> buildSearchUrl("lengua de señas historias bíblicas", lang)
        }

        fun isNetworkAvailable(context: Context): Boolean {
            return try {
                val cm = context.getSystemService(Context.CONNECTIVITY_SERVICE) as? ConnectivityManager
                    ?: return false
                val network = cm.activeNetwork ?: return false
                val caps = cm.getNetworkCapabilities(network) ?: return false
                caps.hasCapability(NetworkCapabilities.NET_CAPABILITY_INTERNET)
            } catch (_: Exception) {
                false
            }
        }
    }

    /**
     * Récupère et analyse les flux RSS et pages publiques de jw.org et wol.jw.org
     * dans la langue sélectionnée pour alimenter le cache local Room.
     */
    suspend fun fetchLatestJwOrgArticles(
        lang: AppLanguage = LanguagePreferences.currentLanguage
    ): Result<List<JwArticleCacheEntity>> = withContext(Dispatchers.IO) {
        val collected = linkedMapOf<String, JwArticleCacheEntity>()
        val now = System.currentTimeMillis()

        // 1. Flux RSS officiel des nouveautés jw.org
        runCatching {
            val rssXml = executeGet(rssWhatsNewUrl(lang), lang)
            if (!rssXml.isNullOrBlank()) {
                parseRssFeed(rssXml, now).forEach { article ->
                    collected[article.url] = article
                }
            }
        }

        // 2. Analyse des pages jw.org et wol.jw.org pour compléter
        if (collected.size < 10) {
            runCatching {
                val jwHtml = executeGet(libraryUrl(lang), lang) ?: executeGet(homeUrl(lang), lang)
                if (!jwHtml.isNullOrBlank()) {
                    parseJwOrgHtmlLinks(jwHtml, now, baseUrl = "https://www.jw.org", lang = lang).forEach { article ->
                        collected.putIfAbsent(article.url, article)
                    }
                }
            }
            runCatching {
                val wolHtml = executeGet(wolHomeUrl(lang), lang)
                if (!wolHtml.isNullOrBlank()) {
                    parseJwOrgHtmlLinks(wolHtml, now, baseUrl = WOL_FR_BASE_URL, lang = lang).forEach { article ->
                        collected.putIfAbsent(article.url, article)
                    }
                }
            }
        }

        if (collected.isNotEmpty()) {
            Result.success(collected.values.toList())
        } else {
            Result.failure(
                IllegalStateException(
                    txt(
                        "Impossible de récupérer les flux jw.org / wol.jw.org pour le moment.",
                        "Unable to fetch jw.org / wol.jw.org feeds right now.",
                        "No se pueden obtener los feeds de jw.org / wol.jw.org en este momento.",
                        lang
                    )
                )
            )
        }
    }

    private fun executeGet(url: String, lang: AppLanguage = LanguagePreferences.currentLanguage): String? {
        val acceptLang = when (lang) {
            AppLanguage.FRENCH -> "fr-FR,fr;q=0.9"
            AppLanguage.ENGLISH -> "en-US,en;q=0.9"
            AppLanguage.SPANISH -> "es-ES,es;q=0.9"
        }
        val request = Request.Builder()
            .url(url)
            .header("User-Agent", "Mozilla/5.0 (Android; CulteEtEtude/1.0) AppleWebKit/537.36")
            .header("Accept", "application/rss+xml, application/xml, text/html;q=0.9")
            .header("Accept-Language", acceptLang)
            .build()

        client.newCall(request).execute().use { response ->
            if (!response.isSuccessful) return null
            return response.body?.string()
        }
    }

    internal fun parseRssFeed(xmlContent: String, timestamp: Long): List<JwArticleCacheEntity> {
        val articles = mutableListOf<JwArticleCacheEntity>()
        try {
            val parser = Xml.newPullParser()
            parser.setFeature(XmlPullParser.FEATURE_PROCESS_NAMESPACES, false)
            parser.setInput(StringReader(xmlContent))

            var eventType = parser.eventType
            var insideItem = false
            var title = ""
            var link = ""
            var description = ""
            var pubDate = ""
            var category = ""

            while (eventType != XmlPullParser.END_DOCUMENT) {
                when (eventType) {
                    XmlPullParser.START_TAG -> {
                        when (parser.name?.lowercase()) {
                            "item", "entry" -> {
                                insideItem = true
                                title = ""
                                link = ""
                                description = ""
                                pubDate = ""
                                category = ""
                            }
                            "title" -> if (insideItem) title = safeNextText(parser)
                            "link" -> if (insideItem) {
                                val href = parser.getAttributeValue(null, "href")
                                link = if (!href.isNullOrBlank()) href else safeNextText(parser)
                            }
                            "description", "summary" -> if (insideItem) description = cleanHtmlText(safeNextText(parser))
                            "pubdate", "updated", "published" -> if (insideItem) pubDate = safeNextText(parser)
                            "category" -> if (insideItem) category = safeNextText(parser)
                        }
                    }
                    XmlPullParser.END_TAG -> {
                        if ((parser.name?.lowercase() == "item" || parser.name?.lowercase() == "entry") && insideItem) {
                            insideItem = false
                            val cleanTitle = cleanHtmlText(title)
                            val cleanLink = link.trim()
                            if (cleanTitle.isNotBlank() && cleanLink.startsWith("http")) {
                                val inferredCategory = category.ifBlank { inferCategory(cleanTitle, description) }
                                articles.add(
                                    JwArticleCacheEntity(
                                        url = cleanLink,
                                        title = cleanTitle,
                                        category = inferredCategory,
                                        summary = description.take(220),
                                        publishedDate = pubDate.take(32),
                                        profileHint = inferProfileHint(cleanTitle, inferredCategory),
                                        fetchedAt = timestamp
                                    )
                                )
                            }
                        }
                    }
                }
                eventType = parser.next()
            }
        } catch (_: Exception) {
            // Fallback regex si le XML contient des balises non standard
            return parseRssWithRegexFallback(xmlContent, timestamp)
        }
        return articles
    }

    private fun safeNextText(parser: XmlPullParser): String {
        return try {
            if (parser.next() == XmlPullParser.TEXT) {
                parser.text ?: ""
            } else {
                ""
            }
        } catch (_: Exception) {
            ""
        }
    }

    private fun parseRssWithRegexFallback(xmlContent: String, timestamp: Long): List<JwArticleCacheEntity> {
        val result = mutableListOf<JwArticleCacheEntity>()
        val itemRegex = Regex("<item>(.*?)</item>", setOf(RegexOption.DOT_MATCHES_ALL, RegexOption.IGNORE_CASE))
        val titleRegex = Regex("<title>(?:<!\\[CDATA\\[)?(.*?)(?:\\]\\]>)?</title>", setOf(RegexOption.DOT_MATCHES_ALL, RegexOption.IGNORE_CASE))
        val linkRegex = Regex("<link>(.*?)</link>", setOf(RegexOption.DOT_MATCHES_ALL, RegexOption.IGNORE_CASE))
        val descRegex = Regex("<description>(?:<!\\[CDATA\\[)?(.*?)(?:\\]\\]>)?</description>", setOf(RegexOption.DOT_MATCHES_ALL, RegexOption.IGNORE_CASE))

        itemRegex.findAll(xmlContent).forEach { match ->
            val block = match.groupValues[1]
            val title = cleanHtmlText(titleRegex.find(block)?.groupValues?.getOrNull(1) ?: "")
            val link = (linkRegex.find(block)?.groupValues?.getOrNull(1) ?: "").trim()
            val desc = cleanHtmlText(descRegex.find(block)?.groupValues?.getOrNull(1) ?: "")
            if (title.isNotBlank() && link.startsWith("http")) {
                val cat = inferCategory(title, desc)
                result.add(
                    JwArticleCacheEntity(
                        url = link,
                        title = title,
                        category = cat,
                        summary = desc.take(220),
                        publishedDate = "",
                        profileHint = inferProfileHint(title, cat),
                        fetchedAt = timestamp
                    )
                )
            }
        }
        return result
    }

    internal fun parseJwOrgHtmlLinks(
        html: String,
        timestamp: Long,
        baseUrl: String = "https://www.jw.org",
        lang: AppLanguage = LanguagePreferences.currentLanguage
    ): List<JwArticleCacheEntity> {
        val result = mutableListOf<JwArticleCacheEntity>()
        val langCode = lang.code
        val anchorRegex = Regex(
            """<a[^>]+href=["'](/$langCode/(?:bibliotheque|la-bible-et-vous|temoins-de-jehovah|library|bible-teachings|jehovahs-witnesses|biblioteca|ensenanzas-biblicas|testigos-de-jehova)/[^"'#]+|/$langCode/wol/(?:d|library|lv|b|h|pc|dx)/[^"'#]+|https?://(?:www\.|wol\.)?jw\.org/$langCode/[^"'#]+)["'][^>]*>(.*?)</a>""",
            setOf(RegexOption.IGNORE_CASE, RegexOption.DOT_MATCHES_ALL)
        )
        anchorRegex.findAll(html).take(30).forEach { m ->
            val path = m.groupValues[1].trim()
            val rawText = cleanHtmlText(m.groupValues[2])
            if (rawText.length in 10..140 && !path.contains("/mediaitems/")) {
                val fullUrl = when {
                    path.startsWith("http", ignoreCase = true) -> path
                    path.startsWith("/$langCode/wol/", ignoreCase = true) -> "$WOL_FR_BASE_URL$path"
                    else -> "${baseUrl.trimEnd('/')}$path"
                }
                val isWol = fullUrl.contains("wol.jw.org", ignoreCase = true)
                val cat = inferCategory(rawText, path)
                result.add(
                    JwArticleCacheEntity(
                        url = fullUrl,
                        title = rawText,
                        category = if (isWol && cat == "Article jw.org") "Bibliothèque WOL (wol.jw.org)" else cat,
                        summary = if (isWol) {
                            txt("Ressource officielle wol.jw.org", "Official wol.jw.org resource", "Recurso oficial wol.jw.org", lang)
                        } else {
                            txt("Ressource officielle jw.org", "Official jw.org resource", "Recurso oficial jw.org", lang)
                        },
                        publishedDate = "",
                        profileHint = inferProfileHint(rawText, cat),
                        fetchedAt = timestamp
                    )
                )
            }
        }
        return result
    }

    private fun cleanHtmlText(raw: String): String {
        return raw
            .replace(Regex("<[^>]+>"), " ")
            .replace("&amp;", "&")
            .replace("&quot;", "\"")
            .replace("&#39;", "'")
            .replace("&rsquo;", "’")
            .replace("&nbsp;", " ")
            .replace("&laquo;", "«")
            .replace("&raquo;", "»")
            .replace(Regex("\\s+"), " ")
            .trim()
    }

    private fun inferCategory(title: String, context: String): String {
        val combined = "$title $context".lowercase()
        return when {
            combined.contains("couple") || combined.contains("mariage") || combined.contains("famille") || combined.contains("enfant") -> "Vie de couple & famille"
            combined.contains("jéhovah") || combined.contains("dieu") || combined.contains("prière") -> "Connaître Jéhovah"
            combined.contains("amour") || combined.contains("patience") || combined.contains("foi") || combined.contains("courage") || combined.contains("joie") -> "Qualité chrétienne"
            combined.contains("bible") || combined.contains("prophétie") || combined.contains("jésus") -> "Connaissances bibliques"
            else -> "Article jw.org"
        }
    }

    private fun inferProfileHint(title: String, category: String): String {
        val combined = "$title $category".lowercase()
        return when {
            combined.contains("couple") || combined.contains("mariage") || combined.contains("famille") -> "family"
            combined.contains("personnel") || combined.contains("prière") || combined.contains("méditer") -> "personal"
            else -> "both"
        }
    }
}
