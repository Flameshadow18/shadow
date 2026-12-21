package com.example.utils

import com.example.data.local.JwReferenceBooksCatalog
import com.example.data.local.StudyResourceLink
import com.example.data.local.StudySessionEntity
import com.example.i18n.AppDateLocalization
import com.example.i18n.AppLanguage
import com.example.i18n.LanguagePreferences
import com.example.i18n.StudyContentLocalization
import com.example.i18n.txt

/**
 * Extrait et normalise tous les liens cliquables (jw.org / wol.jw.org / HTTPS)
 * associés à une séance générée ou saisie manuellement par l'utilisateur.
 */
object SessionLinksHelper {

    private val URL_REGEX = Regex("https?://[^\\s\\)\\]>\"']+")

    fun extractAllUrls(text: String?): List<String> {
        if (text.isNullOrBlank()) return emptyList()
        return URL_REGEX.findAll(text)
            .map { it.value.trimEnd('.', ',', ';', ':', '!', '?') }
            .filter { it.startsWith("http://") || it.startsWith("https://") }
            .distinct()
            .toList()
    }

    fun extractFirstUrl(text: String?): String? = extractAllUrls(text).firstOrNull()

    fun resolveSessionLinks(
        session: StudySessionEntity,
        lang: AppLanguage = LanguagePreferences.currentLanguage
    ): List<StudyResourceLink> = resolveSessionLinks(
        themeTitle = session.theme,
        chosenArticle = session.chosenArticle,
        notes = session.notes,
        references = session.references,
        jwSuggestedUrl = session.jwOrgSuggestedUrl,
        lang = lang
    )

    fun resolveSessionLinks(
        themeTitle: String,
        chosenArticle: String = "",
        notes: String = "",
        references: String = "",
        jwSuggestedUrl: String? = null,
        lang: AppLanguage = LanguagePreferences.currentLanguage
    ): List<StudyResourceLink> {
        val links = linkedMapOf<String, StudyResourceLink>()

        fun addLink(rawUrl: String, label: String) {
            val trimmed = rawUrl.trim()
            if (!trimmed.startsWith("http://") && !trimmed.startsWith("https://")) return
            val locUrl = AppDateLocalization.localizeUrl(trimmed, lang)
            links.putIfAbsent(locUrl, StudyResourceLink(label = label, url = locUrl))
        }

        if (!jwSuggestedUrl.isNullOrBlank()) {
            val primaryLabel = when {
                jwSuggestedUrl.contains("wol.jw.org", ignoreCase = true) ->
                    txt("Ouvrir sur wol.jw.org", "Open on wol.jw.org", "Abrir en wol.jw.org", lang)
                jwSuggestedUrl.contains("jw.org", ignoreCase = true) ->
                    txt("Ouvrir sur jw.org", "Open on jw.org", "Abrir en jw.org", lang)
                else -> txt("Lien principal", "Primary link", "Enlace principal", lang)
            }
            addLink(jwSuggestedUrl, primaryLabel)
        }

        extractAllUrls(chosenArticle).forEachIndexed { idx, url ->
            val label = buildLabelForUrl(url, idx, prefix = txt("Source", "Source", "Fuente", lang), lang = lang)
            addLink(url, label)
        }

        extractAllUrls(notes).forEachIndexed { idx, url ->
            val label = buildLabelForUrl(url, idx, prefix = txt("Ressource", "Resource", "Recurso", lang), lang = lang)
            addLink(url, label)
        }

        extractAllUrls(references).forEachIndexed { idx, url ->
            val label = buildLabelForUrl(url, idx, prefix = txt("Référence", "Reference", "Referencia", lang), lang = lang)
            addLink(url, label)
        }

        return links.values.toList()
    }

    /**
     * Si aucun lien explicite n'est enregistré dans la séance, propose un lien de recherche directe
     * basé sur le thème de l'utilisateur afin que chaque programme généré ou saisi reste exploitable in-app.
     */
    fun fallbackSearchLinkForTheme(
        themeTitle: String,
        references: String = "",
        lang: AppLanguage = LanguagePreferences.currentLanguage
    ): StudyResourceLink? {
        val cleanTheme = StudyContentLocalization.translateTheme(themeTitle, lang).trim()
        if (cleanTheme.isBlank()) return null
        val query = listOf(cleanTheme, references.take(40)).filter { it.isNotBlank() }.joinToString(" ")
        return StudyResourceLink(
            label = txt("Rechercher sur jw.org", "Search on jw.org", "Buscar en jw.org", lang),
            url = JwReferenceBooksCatalog.jwSearchUrl(query, lang)
        )
    }

    private fun buildLabelForUrl(
        url: String,
        index: Int,
        prefix: String,
        lang: AppLanguage
    ): String {
        val suffix = if (index > 0) " #${index + 1}" else ""
        return when {
            url.contains("wol.jw.org", ignoreCase = true) ->
                txt("WOL — $prefix$suffix", "WOL — $prefix$suffix", "WOL — $prefix$suffix", lang)
            url.contains("jw.org", ignoreCase = true) ->
                txt("jw.org — $prefix$suffix", "jw.org — $prefix$suffix", "jw.org — $prefix$suffix", lang)
            else -> "$prefix$suffix"
        }
    }
}
