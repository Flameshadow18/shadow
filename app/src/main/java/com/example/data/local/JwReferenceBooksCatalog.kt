package com.example.data.local

import android.net.Uri
import com.example.i18n.AppLanguage
import com.example.i18n.LanguagePreferences
import com.example.i18n.txt

/**
 * Outils et URL de base officiels jw.org et wol.jw.org (aucune thématique pré-programmée).
 */
object JwReferenceBooksCatalog {

    const val URL_ISAIAH_I =
        "https://www.jw.org/fr/biblioth%C3%A8que/livres/La-proph%C3%A9tie-dIsa%C3%AFe-lumi%C3%A8re-pour-tous-les-humains-I/"
    const val URL_ISAIAH_II =
        "https://www.jw.org/fr/biblioth%C3%A8que/livres/La-proph%C3%A9tie-dIsa%C3%AFe-lumi%C3%A8re-pour-tous-les-humains-II/"
    const val URL_DANIEL =
        "https://www.jw.org/fr/biblioth%C3%A8que/livres/Pr%C3%AAtons-attention-%C3%A0-la-proph%C3%A9tie-de-Daniel/"
    const val URL_MANKIND_SEARCH =
        "https://www.jw.org/fr/biblioth%C3%A8que/livres/Lhumanit%C3%A9-%C3%A0-la-recherche-de-Dieu/"
    const val URL_INSIGHT =
        "https://wol.jw.org/fr/wol/library/r30/lp-f/toutes-les-publications/%C3%A9tude-perspicace"
    const val URL_INDEX =
        "https://wol.jw.org/fr/wol/library/r30/lp-f/toutes-les-publications/index"

    fun wolSearchUrl(
        query: String,
        lang: AppLanguage = LanguagePreferences.currentLanguage
    ): String = "${lang.wolSearchBase}?q=${Uri.encode(query.trim())}"

    fun jwSearchUrl(
        query: String,
        lang: AppLanguage = LanguagePreferences.currentLanguage
    ): String = "${lang.jwSearchBase}?q=${Uri.encode(query.trim())}"

    fun wolHomeUrl(lang: AppLanguage = LanguagePreferences.currentLanguage): String = lang.wolHomeUrl

    fun jwBaseUrl(lang: AppLanguage = LanguagePreferences.currentLanguage): String = lang.jwBaseUrl

    fun localizedBookUrl(code: String, lang: AppLanguage = LanguagePreferences.currentLanguage): String {
        if (lang == AppLanguage.FRENCH) {
            return when (code) {
                "Isaïe I" -> URL_ISAIAH_I
                "Isaïe II" -> URL_ISAIAH_II
                "Daniel" -> URL_DANIEL
                "Recherche de Dieu" -> URL_MANKIND_SEARCH
                "Perspicace" -> URL_INSIGHT
                "Index" -> URL_INDEX
                else -> jwSearchUrl(code, lang)
            }
        }
        return when (code) {
            "Isaïe I" -> jwSearchUrl(txt("La prophétie d'Isaïe I", "Isaiah's Prophecy Light for All Mankind I", "Las profecías de Isaías I", lang), lang)
            "Isaïe II" -> jwSearchUrl(txt("La prophétie d'Isaïe II", "Isaiah's Prophecy Light for All Mankind II", "Las profecías de Isaías II", lang), lang)
            "Daniel" -> jwSearchUrl(txt("Prêtons attention à la prophétie de Daniel", "Pay Attention to Daniel's Prophecy", "Prestemos atención a las profecías de Daniel", lang), lang)
            "Recherche de Dieu" -> jwSearchUrl(txt("L'humanité à la recherche de Dieu", "Mankind's Search for God", "El hombre en busca de Dios", lang), lang)
            "Perspicace" -> when (lang) {
                AppLanguage.ENGLISH -> "https://wol.jw.org/en/wol/library/r1/lp-e/all-publications/insight"
                AppLanguage.SPANISH -> "https://wol.jw.org/es/wol/library/r4/lp-s/todas-las-publicaciones/perspicacia"
                AppLanguage.FRENCH -> URL_INSIGHT
            }
            "Index" -> when (lang) {
                AppLanguage.ENGLISH -> "https://wol.jw.org/en/wol/library/r1/lp-e/all-publications/indexes"
                AppLanguage.SPANISH -> "https://wol.jw.org/es/wol/library/r4/lp-s/todas-las-publicaciones/%C3%ADndices"
                AppLanguage.FRENCH -> URL_INDEX
            }
            else -> jwSearchUrl(code, lang)
        }
    }

    val EXTRA_REFERENCE_BOOKS: List<StudyReferenceBook> = listOf(
        StudyReferenceBook(
            code = "Perspicace",
            title = "Étude perspicace des Écritures",
            summary = "Encyclopédie biblique complète accessible en ligne sur wol.jw.org.",
            studyTip = "Rechercher un personnage, un lieu ou une notion doctrinale.",
            url = URL_INSIGHT
        ),
        StudyReferenceBook(
            code = "Index",
            title = "Index des publications des Témoins de Jéhovah",
            summary = "Index par sujets et versets bibliques sur wol.jw.org.",
            studyTip = "Rechercher par thème ou par verset.",
            url = URL_INDEX
        )
    )

    // Aucune thématique pré-ajoutée : les thèmes proviennent de l'outil IA ou de la saisie de l'utilisateur
    val ISAIAH_ENTRIES: List<StudyMaterialEntry> = emptyList()
    val DANIEL_ENTRIES: List<StudyMaterialEntry> = emptyList()
    val RELIGIONS_ENTRIES: List<StudyMaterialEntry> = emptyList()
    val INSIGHT_INDEX_ENTRIES: List<StudyMaterialEntry> = emptyList()
    val ALL_ENTRIES: List<StudyMaterialEntry> = emptyList()
}
