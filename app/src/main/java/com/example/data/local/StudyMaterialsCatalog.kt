package com.example.data.local

import com.example.i18n.AppDateLocalization
import com.example.i18n.AppLanguage
import com.example.i18n.LanguagePreferences
import com.example.i18n.StudyContentLocalization
import com.example.i18n.txt

data class StudyReferenceBook(
    val code: String,
    val title: String,
    val summary: String,
    val studyTip: String,
    val url: String = ""
) {
    fun localizedTitle(lang: AppLanguage = LanguagePreferences.currentLanguage): String = when (code) {
        "Marche" -> txt(title, "Walk Courageously With God", "Andemos con valentía con Dios", lang)
        "Foi" -> txt(title, "Imitate Their Faith", "Ejemplos de fe", lang)
        "Royaume" -> txt(title, "God's Kingdom Rules!", "¡El Reino de Dios ya está gobernando!", lang)
        "Versets" -> txt(title, "Scriptures for Christian Living", "Textos bíblicos para la vida cristiana", lang)
        "Isaïe I" -> txt(title, "Isaiah's Prophecy—Light for All Mankind I", "Las profecías de Isaías, una luz para toda la humanidad I", lang)
        "Isaïe II" -> txt(title, "Isaiah's Prophecy—Light for All Mankind II", "Las profecías de Isaías, una luz para toda la humanidad II", lang)
        "Daniel" -> txt(title, "Pay Attention to Daniel's Prophecy!", "Prestemos atención a las profecías de Daniel", lang)
        "Recherche de Dieu" -> txt(title, "Mankind's Search for God", "El hombre en busca de Dios", lang)
        "Perspicace" -> txt(title, "Insight on the Scriptures", "Perspicacia para comprender las Escrituras", lang)
        "Index" -> txt(title, "Watch Tower Publications Index", "Índice de las publicaciones Watch Tower", lang)
        else -> title
    }

    fun localizedSummary(lang: AppLanguage = LanguagePreferences.currentLanguage): String = when (code) {
        "Marche" -> txt(summary, "54 Bible character accounts focused on courage.", "54 relatos de personajes bíblicos centrados en el valor.", lang)
        "Foi" -> txt(summary, "23 chapters on 12 Bible characters focused on faith.", "23 capítulos sobre 12 personajes bíblicos centrados en la fe.", lang)
        "Royaume" -> txt(summary, "22 chapters on Kingdom history and organization.", "22 capítulos sobre la historia y organización del Reino.", lang)
        "Versets" -> txt(summary, "Bible verses organized by Christian living topics.", "Textos bíblicos clasificados por temas de la vida cristiana.", lang)
        "Isaïe I" -> txt(summary, "Study of Isaiah ch. 1–39: judgments, Hezekiah's faith, Prince of Peace, Paradise hope.", "Estudio de Isaías cap. 1–39: juicios, fe de Ezequías, Príncipe de Paz y esperanza.", lang)
        "Isaïe II" -> txt(summary, "Study of Isaiah ch. 40–66: comfort, Jehovah's Servant, deliverance, new heavens and earth.", "Estudio de Isaías cap. 40–66: consuelo, Siervo de Jehová, nuevos cielos y tierra.", lang)
        "Daniel" -> txt(summary, "18 chapters covering Daniel 1–12: integrity, image, 4 beasts, 70 weeks, North/South kings.", "18 capítulos sobre Daniel 1–12: integridad, estatua, 4 bestias, 70 semanas y reyes.", lang)
        "Recherche de Dieu" -> txt(summary, "16 chapters comparing world religions, mythologies, traditions, and the true God.", "16 capítulos comparando religiones, mitologías y el regreso al Dios verdadero.", lang)
        "Perspicace" -> txt(summary, "Complete Bible encyclopedia: people, places, customs, weights, history, and doctrines.", "Enciclopedia bíblica completa: personajes, lugares, costumbres, historia y doctrinas.", lang)
        "Index" -> txt(summary, "Subject and Scripture index to locate explanations across publications.", "Índice temático y de textos bíblicos para encontrar explicaciones.", lang)
        else -> summary
    }

    fun localizedStudyTip(lang: AppLanguage = LanguagePreferences.currentLanguage): String = when (code) {
        "Marche" -> txt(studyTip, "Use sections: 'Bible Accounts', 'Think About It', 'Dig Deeper', 'Learn From It', 'Reflect Further'.", "Secciones: textos clave, preguntas de reflexión, profundizar y lecciones.", lang)
        "Foi" -> txt(studyTip, "Follow paragraph questions, Bible meditation, and the review box.", "Seguir las preguntas, la meditación bíblica y el recuadro final.", lang)
        "Royaume" -> txt(studyTip, "Examine Kingdom establishment, legal victories, and congregation unity.", "Observar la instauración del Reino, victorias legales y organización.", lang)
        "Versets" -> txt(studyTip, "Read bold statements, linked verses, then the 'Bible Examples'.", "Leer las frases clave, textos asociados y ejemplos bíblicos.", lang)
        "Isaïe I" -> txt(studyTip, "Read the Isaiah passage first, examine the Assyrian historical context, then modern lessons.", "Leer primero Isaías, analizar el contexto histórico y luego las aplicaciones.", lang)
        "Isaïe II" -> txt(studyTip, "Compare restoration prophecies with their Messianic and spiritual fulfillment.", "Comparar las profecías de restauración con su cumplimiento mesiánico.", lang)
        "Daniel" -> txt(studyTip, "Compare narrative chapters (1–6) and prophetic visions (7–12) with world history.", "Relacionar los capítulos narrativos (1–6) y visiones (7–12) con la historia.", lang)
        "Recherche de Dieu" -> txt(studyTip, "Great for understanding neighbors' beliefs, preparing ministry, and building conviction.", "Ideal para comprender creencias, preparar la predicación y fortalecer la fe.", lang)
        "Perspicace" -> txt(studyTip, "Use alphabetical articles, maps, and scripture references to clarify details.", "Usar los artículos alfabéticos, mapas y referencias bíblicas.", lang)
        "Index" -> txt(studyTip, "Look up by topic (family, qualities, prophecies) or by exact verse.", "Consultar por tema (familia, cualidades, profecías) o por texto bíblico.", lang)
        else -> studyTip
    }

    fun localizedUrl(lang: AppLanguage = LanguagePreferences.currentLanguage): String =
        if (code in setOf("Isaïe I", "Isaïe II", "Daniel", "Recherche de Dieu", "Perspicace", "Index")) {
            JwReferenceBooksCatalog.localizedBookUrl(code, lang)
        } else {
            JwReferenceBooksCatalog.jwSearchUrl(localizedTitle(lang), lang)
        }
}

enum class StudyCatalogSection(
    val shortLabel: String,
    val fullTitle: String,
    val targetAudienceCode: String
) {
    COUPLE("Couple seul", "1. Culte familial : couple seul", "couple"),
    CHILDREN("Avec enfants", "2. Culte familial avec enfants", "couple_with_children"),
    TEENS("Avec adolescents", "3. Culte familial avec adolescents", "teens_12_plus"),
    PERSONAL("Étude individuelle", "4. Étude individuelle", "personal"),
    DIFFICULTIES("Difficultés", "5. Face à une difficulté", "all"),
    ISAIAH("Isaïe I & II", "6. La prophétie d'Isaïe (Tomes I & II)", "all"),
    DANIEL("Daniel", "7. Prêtons attention à la prophétie de Daniel", "all"),
    RELIGIONS("Recherche de Dieu", "8. L'humanité à la recherche de Dieu", "all"),
    INSIGHT_INDEX("Perspicace & Index", "9. Étude perspicace & Index WOL", "all");

    fun localizedShortLabel(lang: AppLanguage = LanguagePreferences.currentLanguage): String = when (this) {
        COUPLE -> txt(shortLabel, "Couple", "Pareja", lang)
        CHILDREN -> txt(shortLabel, "With Children", "Con niños", lang)
        TEENS -> txt(shortLabel, "With Teens", "Con jóvenes", lang)
        PERSONAL -> txt(shortLabel, "Personal Study", "Estudio personal", lang)
        DIFFICULTIES -> txt(shortLabel, "Challenges", "Dificultades", lang)
        ISAIAH -> txt(shortLabel, "Isaiah I & II", "Isaías I y II", lang)
        DANIEL -> "Daniel"
        RELIGIONS -> txt(shortLabel, "Search for God", "Busca de Dios", lang)
        INSIGHT_INDEX -> txt(shortLabel, "Insight & Index", "Perspicacia e Índice", lang)
    }

    fun localizedFullTitle(lang: AppLanguage = LanguagePreferences.currentLanguage): String = when (this) {
        COUPLE -> txt(fullTitle, "1. Family Worship: Couple", "1. Adoración en familia: pareja", lang)
        CHILDREN -> txt(fullTitle, "2. Family Worship With Children", "2. Adoración en familia con niños", lang)
        TEENS -> txt(fullTitle, "3. Family Worship With Teens", "3. Adoración en familia con jóvenes", lang)
        PERSONAL -> txt(fullTitle, "4. Personal Study", "4. Estudio personal", lang)
        DIFFICULTIES -> txt(fullTitle, "5. Facing a Challenge", "5. Ante una dificultad", lang)
        ISAIAH -> txt(fullTitle, "6. Isaiah's Prophecy (Vols. I & II)", "6. Las profecías de Isaías (Tomos I y II)", lang)
        DANIEL -> txt(fullTitle, "7. Pay Attention to Daniel's Prophecy", "7. Prestemos atención a Daniel", lang)
        RELIGIONS -> txt(fullTitle, "8. Mankind's Search for God", "8. El hombre en busca de Dios", lang)
        INSIGHT_INDEX -> txt(fullTitle, "9. Insight on the Scriptures & WOL Index", "9. Perspicacia e Índice WOL", lang)
    }
}

enum class StudyThemeCategory(
    val labelFr: String,
    val subtitleFr: String
) {
    PROPHETIES(
        "Prophéties",
        "Isaïe I & II, Daniel et promesses du Royaume"
    ),
    ETUDE_DE_DIEU(
        "Étude de Dieu",
        "Connaître Jéhovah, ses qualités, sa parole et la foi"
    ),
    RECHERCHE_DE_VERITE(
        "Recherche de vérité",
        "Histoire des religions, Étude perspicace, Index WOL et défense de la foi"
    ),
    VIE_DE_FAMILLE(
        "Vie de famille & Couple",
        "Couple, éducation des enfants, adolescents et vie du foyer"
    ),
    VIE_CHRETIENNE_ET_EPREUVES(
        "Vie chrétienne & Épreuves",
        "Courage, conduite chrétienne et persévérance dans l'épreuve"
    );

    fun localizedLabel(lang: AppLanguage = LanguagePreferences.currentLanguage): String = when (this) {
        PROPHETIES -> txt(labelFr, "Prophecies", "Profecías", lang)
        ETUDE_DE_DIEU -> txt(labelFr, "Study of God", "Estudio de Dios", lang)
        RECHERCHE_DE_VERITE -> txt(labelFr, "Search for Truth", "Búsqueda de la verdad", lang)
        VIE_DE_FAMILLE -> txt(labelFr, "Family & Couple", "Familia y Pareja", lang)
        VIE_CHRETIENNE_ET_EPREUVES -> txt(labelFr, "Christian Living & Trials", "Vida cristiana y Pruebas", lang)
    }

    fun localizedSubtitle(lang: AppLanguage = LanguagePreferences.currentLanguage): String = when (this) {
        PROPHETIES -> txt(subtitleFr, "Isaiah I & II, Daniel, and Kingdom promises", "Isaías I y II, Daniel y promesas del Reino", lang)
        ETUDE_DE_DIEU -> txt(subtitleFr, "Knowing Jehovah, his qualities, his Word, and faith", "Conocer a Jehová, sus cualidades, su Palabra y la fe", lang)
        RECHERCHE_DE_VERITE -> txt(subtitleFr, "History of religions, Insight, WOL Index, and defending faith", "Historia religiosa, Perspicacia, Índice WOL y defensa de la fe", lang)
        VIE_DE_FAMILLE -> txt(subtitleFr, "Marriage, raising children, teens, and home life", "Matrimonio, crianza, jóvenes y vida en el hogar", lang)
        VIE_CHRETIENNE_ET_EPREUVES -> txt(subtitleFr, "Courage, Christian conduct, and perseverance in trials", "Valor, conducta cristiana y aguante ante pruebas", lang)
    }
}

data class StudyMaterialEntry(
    val id: String,
    val section: StudyCatalogSection,
    val groupLabel: String,
    val bookTags: List<String>,
    val title: String,
    val materials: String,
    val studyPlan: String,
    val targetAudience: String = section.targetAudienceCode,
    val sourceUrl: String = "",
    val extraLinks: List<StudyResourceLink> = emptyList(),
    val explicitCategory: StudyThemeCategory? = null,
    val isUserAdded: Boolean = false
) {
    fun resolveThemeCategory(): StudyThemeCategory = explicitCategory ?: when (section) {
        StudyCatalogSection.ISAIAH,
        StudyCatalogSection.DANIEL -> StudyThemeCategory.PROPHETIES
        StudyCatalogSection.RELIGIONS -> StudyThemeCategory.RECHERCHE_DE_VERITE
        StudyCatalogSection.INSIGHT_INDEX -> when (id) {
            "tool_ins_1", "tool_ins_4" -> StudyThemeCategory.ETUDE_DE_DIEU
            else -> StudyThemeCategory.RECHERCHE_DE_VERITE
        }
        StudyCatalogSection.COUPLE,
        StudyCatalogSection.CHILDREN,
        StudyCatalogSection.TEENS -> StudyThemeCategory.VIE_DE_FAMILLE
        StudyCatalogSection.DIFFICULTIES -> StudyThemeCategory.VIE_CHRETIENNE_ET_EPREUVES
        StudyCatalogSection.PERSONAL -> when (id) {
            "pers_royaume_7" -> StudyThemeCategory.PROPHETIES
            "pers_royaume_1", "pers_royaume_5", "pers_croise_1" -> StudyThemeCategory.RECHERCHE_DE_VERITE
            "pers_foi_1", "pers_foi_2", "pers_foi_3", "pers_foi_4",
            "pers_foi_5", "pers_foi_6", "pers_foi_7", "pers_foi_8",
            "pers_versets_1", "pers_marche_4", "pers_marche_8" -> StudyThemeCategory.ETUDE_DE_DIEU
            else -> StudyThemeCategory.VIE_CHRETIENNE_ET_EPREUVES
        }
    }

    fun localizedTitle(lang: AppLanguage = LanguagePreferences.currentLanguage): String =
        StudyContentLocalization.translateTheme(title, lang)

    fun localizedGroupLabel(lang: AppLanguage = LanguagePreferences.currentLanguage): String =
        StudyContentLocalization.translateGroupLabel(groupLabel, lang)

    fun localizedMaterials(lang: AppLanguage = LanguagePreferences.currentLanguage): String =
        StudyContentLocalization.translateMaterials(materials, lang)

    fun localizedStudyPlan(lang: AppLanguage = LanguagePreferences.currentLanguage): String =
        StudyContentLocalization.translateStudyPlan(studyPlan, lang)

    fun localizedSourceUrl(lang: AppLanguage = LanguagePreferences.currentLanguage): String =
        AppDateLocalization.localizeUrl(sourceUrl, lang)

    fun resolveClickableMaterials(lang: AppLanguage = LanguagePreferences.currentLanguage): List<StudyResourceLink> {
        if (extraLinks.isNotEmpty()) {
            return extraLinks.map {
                StudyResourceLink(
                    label = StudyContentLocalization.translateMaterials(it.label, lang),
                    url = AppDateLocalization.localizeUrl(it.url, lang)
                )
            }
        }
        val links = linkedMapOf<String, StudyResourceLink>()
        if (sourceUrl.isNotBlank()) {
            val locUrl = AppDateLocalization.localizeUrl(sourceUrl, lang)
            links[locUrl] = StudyResourceLink(
                txt("Ouvrir la publication source", "Open source publication", "Abrir publicación fuente", lang),
                locUrl
            )
        }
        val parts = splitMaterialItems(materials)
        parts.forEach { rawItem ->
            val cleaned = rawItem.trim()
            if (cleaned.isNotBlank()) {
                val locLabel = StudyContentLocalization.translateMaterials(cleaned, lang)
                val url = buildMaterialUrl(locLabel, bookTags, lang)
                links.putIfAbsent(url, StudyResourceLink(locLabel, url))
            }
        }
        if (links.isEmpty() && title.isNotBlank()) {
            val locTitle = localizedTitle(lang)
            val fallbackUrl = JwReferenceBooksCatalog.jwSearchUrl(locTitle, lang)
            links[fallbackUrl] = StudyResourceLink(locTitle, fallbackUrl)
        }
        return links.values.toList()
    }

    fun toStudyThemeIdea(lang: AppLanguage = LanguagePreferences.currentLanguage): StudyThemeIdea {
        val categoryLabel = if (groupLabel.isNotBlank()) {
            "${section.shortLabel} · $groupLabel"
        } else {
            section.shortLabel
        }
        val resolvedLinks = resolveClickableMaterials(lang)
        val resolvedSource = AppDateLocalization.localizeUrl(sourceUrl, lang)
            .ifBlank { resolvedLinks.firstOrNull()?.url.orEmpty() }
        return StudyThemeIdea(
            title = title,
            references = materials,
            category = categoryLabel,
            materials = materials,
            studyPlan = studyPlan,
            bookSource = bookTags.joinToString(", "),
            targetAudience = targetAudience,
            sourceUrl = resolvedSource,
            extraLinks = resolvedLinks
        )
    }

    companion object {
        private fun splitMaterialItems(raw: String): List<String> {
            val result = mutableListOf<String>()
            val current = StringBuilder()
            var inQuotes = false
            var parenDepth = 0
            for (ch in raw) {
                when (ch) {
                    '«' -> {
                        inQuotes = true
                        current.append(ch)
                    }
                    '»' -> {
                        inQuotes = false
                        current.append(ch)
                    }
                    '(' -> {
                        parenDepth++
                        current.append(ch)
                    }
                    ')' -> {
                        if (parenDepth > 0) parenDepth--
                        current.append(ch)
                    }
                    ';' -> {
                        if (!inQuotes && parenDepth == 0) {
                            result.add(current.toString())
                            current.clear()
                        } else {
                            current.append(ch)
                        }
                    }
                    else -> current.append(ch)
                }
            }
            if (current.isNotBlank()) {
                result.add(current.toString())
            }
            return result
        }

        private fun buildMaterialUrl(
            item: String,
            bookTags: List<String>,
            lang: AppLanguage = LanguagePreferences.currentLanguage
        ): String {
            val bookPrefix = when {
                item.contains("Marche", ignoreCase = true) || item.contains("Walk", ignoreCase = true) || item.contains("Anda", ignoreCase = true) ->
                    txt("Marche courageusement avec Dieu ", "Walk Courageously With God ", "Andemos con valentía con Dios ", lang)
                item.contains("Foi", ignoreCase = true) || item.contains("Faith", ignoreCase = true) || item.contains("Ejemplos de fe", ignoreCase = true) ->
                    txt("Imitez leur foi ", "Imitate Their Faith ", "Ejemplos de fe ", lang)
                item.contains("Royaume", ignoreCase = true) || item.contains("Kingdom", ignoreCase = true) || item.contains("Reino", ignoreCase = true) ->
                    txt("Le Royaume de Dieu en action ", "God's Kingdom Rules ", "El Reino de Dios ya está gobernando ", lang)
                item.contains("Versets", ignoreCase = true) || item.contains("Scriptures", ignoreCase = true) || item.contains("Textos", ignoreCase = true) ->
                    txt("Versets pour la vie chrétienne ", "Scriptures for Christian Living ", "Textos bíblicos para la vida cristiana ", lang)
                item.contains("Perspicace", ignoreCase = true) || item.contains("Insight", ignoreCase = true) || item.contains("Perspicacia", ignoreCase = true) ->
                    txt("Étude perspicace ", "Insight on the Scriptures ", "Perspicacia ", lang)
                item.contains("Index", ignoreCase = true) || item.contains("Índice", ignoreCase = true) ->
                    txt("Index des publications ", "Watch Tower Publications Index ", "Índice de publicaciones ", lang)
                bookTags.isNotEmpty() -> "${StudyContentLocalization.translateBookTag(bookTags.first(), lang)} "
                else -> ""
            }
            val cleanedQuery = item
                .replace(Regex("\\([^)]*\\)"), " ")
                .replace("«", " ")
                .replace("»", " ")
                .replace(Regex("\\s+"), " ")
                .trim()
            val fullQuery = if (cleanedQuery.startsWith(bookPrefix.trim(), ignoreCase = true)) {
                cleanedQuery
            } else {
                "$bookPrefix$cleanedQuery".trim()
            }
            return if (
                item.contains("Perspicace", ignoreCase = true) ||
                item.contains("Insight", ignoreCase = true) ||
                item.contains("Perspicacia", ignoreCase = true) ||
                item.contains("Index", ignoreCase = true) ||
                item.contains("Índice", ignoreCase = true)
            ) {
                JwReferenceBooksCatalog.wolSearchUrl(fullQuery, lang)
            } else {
                JwReferenceBooksCatalog.jwSearchUrl(fullQuery, lang)
            }
        }
    }
}

object StudyMaterialsCatalog {

    const val METHOD_OVERVIEW =
        "Plan type de chaque thème : ① Lire → ② Examiner → ③ Appliquer. " +
            "Pour les récits de Marche, utilisez les rubriques du chapitre : « Références bibliques » et « Question de réflexion » (lecture), « Pour aller plus loin » (questions), « Tire des leçons » et « Élargis ta réflexion » (application et lien avec Jéhovah). " +
            "Pour Versets, lisez les phrases en gras, les versets associés, puis les « précédents bibliques ». " +
            "Pour Isaïe I & II, Daniel, Recherche de Dieu, Étude perspicace et l'Index WOL, accédez directement aux publications via les liens intégrés."

    fun methodOverview(lang: AppLanguage = LanguagePreferences.currentLanguage): String = when (lang) {
        AppLanguage.FRENCH -> METHOD_OVERVIEW
        AppLanguage.ENGLISH ->
            "Standard plan for every topic: ① Read → ② Examine → ③ Apply. " +
                "For Walk accounts, use the chapter sections: 'Bible Accounts' and 'Think About It' (reading), 'Dig Deeper' (questions), 'Learn From It' and 'Reflect Further' (application and drawing closer to Jehovah). " +
                "For Scriptures, read bold phrases, linked verses, and 'Bible Examples'. " +
                "For Isaiah I & II, Daniel, Mankind's Search, Insight, and WOL Index, open publications directly via the links."
        AppLanguage.SPANISH ->
            "Plan tipo para cada tema: ① Leer → ② Examinar → ③ Aplicar. " +
                "Para los relatos de Anda, usa las secciones del capítulo: textos bíblicos y preguntas de reflexión, profundizar y lecciones prácticas. " +
                "Para Textos bíblicos, lee las frases en negrita, los textos asociados y los ejemplos bíblicos. " +
                "Para Isaías I y II, Daniel, El hombre en busca de Dios, Perspicacia e Índice WOL, abre las publicaciones directamente."
    }

    val REFERENCE_BOOKS: List<StudyReferenceBook> = emptyList()

    private val COUPLE_ENTRIES: List<StudyMaterialEntry> = emptyList()
    private val CHILDREN_ENTRIES: List<StudyMaterialEntry> = emptyList()
    private val TEENS_ENTRIES: List<StudyMaterialEntry> = emptyList()
    private val PERSONAL_ENTRIES: List<StudyMaterialEntry> = emptyList()
    private val DIFFICULTY_ENTRIES: List<StudyMaterialEntry> = emptyList()

    val EXTRACTED_LINK_ENTRY_IDS: Set<String> = emptySet()

    fun isFromProvidedLinks(entry: StudyMaterialEntry): Boolean = entry.isUserAdded

    val ALL_ENTRIES: List<StudyMaterialEntry> = emptyList()

    fun entriesBySection(section: StudyCatalogSection): List<StudyMaterialEntry> =
        ALL_ENTRIES.filter { it.section == section }

    fun entriesByThemeCategory(
        category: StudyThemeCategory,
        onlyFromProvidedLinks: Boolean = false
    ): List<StudyMaterialEntry> = ALL_ENTRIES.filter { entry ->
        entry.resolveThemeCategory() == category &&
            (!onlyFromProvidedLinks || isFromProvidedLinks(entry))
    }

    data class ThemeCompletionStats(
        val totalMaterials: Int,
        val readMaterials: Int
    ) {
        val progressFraction: Float
            get() = if (totalMaterials <= 0) 0f else (readMaterials.toFloat() / totalMaterials.toFloat()).coerceIn(0f, 1f)

        val progressPercent: Int
            get() = (progressFraction * 100f).toInt()

        val isCompleted: Boolean
            get() = totalMaterials > 0 && readMaterials >= totalMaterials
    }

    fun materialProgressKey(entryId: String, materialIndex: Int): String =
        "${entryId}__mat_${materialIndex}"

    fun computeThemeCompletion(
        entry: StudyMaterialEntry,
        readMaterialKeys: Set<String>
    ): ThemeCompletionStats {
        val links = entry.resolveClickableMaterials()
        val readCount = links.indices.count { idx ->
            readMaterialKeys.contains(materialProgressKey(entry.id, idx))
        }
        return ThemeCompletionStats(
            totalMaterials = links.size,
            readMaterials = readCount
        )
    }

    fun computeGlobalCompletion(
        entries: List<StudyMaterialEntry>,
        readMaterialKeys: Set<String>
    ): ThemeCompletionStats {
        var total = 0
        var read = 0
        entries.forEach { entry ->
            val stats = computeThemeCompletion(entry, readMaterialKeys)
            total += stats.totalMaterials
            read += stats.readMaterials
        }
        return ThemeCompletionStats(totalMaterials = total, readMaterials = read)
    }

    private fun normalizeSearchText(text: String): String {
        val nfd = java.text.Normalizer.normalize(text, java.text.Normalizer.Form.NFD)
        return buildString(nfd.length) {
            for (ch in nfd) {
                if (Character.getType(ch) != Character.NON_SPACING_MARK.toInt()) {
                    append(ch.lowercaseChar())
                }
            }
        }.trim()
    }

    fun filterEntries(
        section: StudyCatalogSection? = null,
        themeCategory: StudyThemeCategory? = null,
        bookCode: String? = null,
        onlyFromProvidedLinks: Boolean = false,
        onlyUnread: Boolean = false,
        readMaterialKeys: Set<String> = emptySet(),
        query: String = "",
        entries: List<StudyMaterialEntry> = ALL_ENTRIES
    ): List<StudyMaterialEntry> {
        val normalizedTokens = normalizeSearchText(query)
            .split(Regex("\\s+"))
            .filter { it.isNotBlank() }

        return entries.filter { entry ->
            val matchesSection = section == null || entry.section == section
            val matchesCategory = themeCategory == null || entry.resolveThemeCategory() == themeCategory
            val matchesBook = bookCode.isNullOrBlank() || entry.bookTags.contains(bookCode)
            val matchesSource = !onlyFromProvidedLinks || isFromProvidedLinks(entry)
            val matchesUnread = !onlyUnread || !computeThemeCompletion(entry, readMaterialKeys).isCompleted

            val matchesQuery = if (normalizedTokens.isEmpty()) {
                true
            } else {
                val searchable = normalizeSearchText(
                    buildString {
                        append(entry.title).append(' ')
                        append(entry.localizedTitle()).append(' ')
                        append(entry.materials).append(' ')
                        append(entry.localizedMaterials()).append(' ')
                        append(entry.studyPlan).append(' ')
                        append(entry.localizedStudyPlan()).append(' ')
                        append(entry.groupLabel).append(' ')
                        append(entry.localizedGroupLabel()).append(' ')
                        append(entry.resolveThemeCategory().labelFr).append(' ')
                        append(entry.resolveThemeCategory().localizedLabel()).append(' ')
                        append(entry.bookTags.joinToString(" ")).append(' ')
                        append(entry.resolveClickableMaterials().joinToString(" ") { it.label })
                    }
                )
                normalizedTokens.all { token -> searchable.contains(token) }
            }

            matchesSection && matchesCategory && matchesBook && matchesSource && matchesUnread && matchesQuery
        }
    }

    private val URL_REGEX = Regex("https?://[^\\s)]+")

    fun extractFirstHttpUrl(text: String?): String? {
        if (text.isNullOrBlank()) return null
        return URL_REGEX.find(text)?.value
    }

    private val ENTRY_BY_TITLE_LOWER: Map<String, StudyMaterialEntry> by lazy {
        ALL_ENTRIES.associateBy { it.title.trim().lowercase() }
    }

    private val SECTION_COUNTS: Map<StudyCatalogSection, Int> by lazy {
        ALL_ENTRIES.groupingBy { it.section }.eachCount()
    }

    fun countBySection(section: StudyCatalogSection): Int = SECTION_COUNTS[section] ?: 0

    fun warmUp() {
        ALL_ENTRIES.size
        ENTRY_BY_TITLE_LOWER.size
        SECTION_COUNTS.size
    }

    fun findResourceLinksForSession(
        themeTitle: String,
        chosenArticle: String = "",
        notes: String = "",
        jwSuggestedUrl: String? = null,
        lang: AppLanguage = LanguagePreferences.currentLanguage
    ): List<StudyResourceLink> = com.example.utils.SessionLinksHelper.resolveSessionLinks(
        themeTitle = themeTitle,
        chosenArticle = chosenArticle,
        notes = notes,
        jwSuggestedUrl = jwSuggestedUrl,
        lang = lang
    )
}
