package com.example.data.local

data class StudyReferenceBook(
    val code: String,
    val title: String,
    val summary: String,
    val studyTip: String,
    val url: String = ""
)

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
    INSIGHT_INDEX("Perspicace & Index", "9. Étude perspicace & Index WOL", "all")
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
    )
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

    fun resolveClickableMaterials(): List<StudyResourceLink> {
        if (extraLinks.isNotEmpty()) return extraLinks
        val links = linkedMapOf<String, StudyResourceLink>()
        if (sourceUrl.isNotBlank()) {
            links[sourceUrl] = StudyResourceLink("Ouvrir la publication source", sourceUrl)
        }
        val parts = splitMaterialItems(materials)
        parts.forEach { rawItem ->
            val cleaned = rawItem.trim()
            if (cleaned.isNotBlank()) {
                val url = buildMaterialUrl(cleaned, bookTags)
                links.putIfAbsent(url, StudyResourceLink(cleaned, url))
            }
        }
        if (links.isEmpty() && title.isNotBlank()) {
            val fallbackUrl = JwReferenceBooksCatalog.jwSearchUrl(title)
            links[fallbackUrl] = StudyResourceLink(title, fallbackUrl)
        }
        return links.values.toList()
    }

    fun toStudyThemeIdea(): StudyThemeIdea {
        val categoryLabel = if (groupLabel.isNotBlank()) {
            "${section.shortLabel} · $groupLabel"
        } else {
            section.shortLabel
        }
        val resolvedLinks = resolveClickableMaterials()
        val resolvedSource = sourceUrl.ifBlank { resolvedLinks.firstOrNull()?.url.orEmpty() }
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

        private fun buildMaterialUrl(item: String, bookTags: List<String>): String {
            val bookPrefix = when {
                item.contains("Marche", ignoreCase = true) -> "Marche courageusement avec Dieu "
                item.contains("Foi", ignoreCase = true) -> "Imitez leur foi "
                item.contains("Royaume", ignoreCase = true) -> "Le Royaume de Dieu en action "
                item.contains("Versets", ignoreCase = true) -> "Versets pour la vie chrétienne "
                item.contains("Perspicace", ignoreCase = true) -> "Étude perspicace "
                item.contains("Index", ignoreCase = true) -> "Index des publications "
                bookTags.isNotEmpty() -> "${bookTags.first()} "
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
            return if (item.contains("Perspicace", ignoreCase = true) || item.contains("Index", ignoreCase = true)) {
                JwReferenceBooksCatalog.wolSearchUrl(fullQuery)
            } else {
                JwReferenceBooksCatalog.jwSearchUrl(fullQuery)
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

    val REFERENCE_BOOKS: List<StudyReferenceBook> = listOf(
        StudyReferenceBook(
            code = "Marche",
            title = "Marche courageusement avec Dieu",
            summary = "54 récits de personnages bibliques, centrés sur le courage.",
            studyTip = "Rubriques : « Références bibliques », « Question de réflexion », « Pour aller plus loin », « Tire des leçons », « Élargis ta réflexion ».",
            url = JwReferenceBooksCatalog.jwSearchUrl("Marche courageusement avec Dieu")
        ),
        StudyReferenceBook(
            code = "Foi",
            title = "Imitez leur foi",
            summary = "23 chapitres sur 12 personnages bibliques, centrés sur la foi.",
            studyTip = "Suivre les questions de paragraphes, la méditation biblique et l'encadré final.",
            url = JwReferenceBooksCatalog.jwSearchUrl("Imitez leur foi")
        ),
        StudyReferenceBook(
            code = "Royaume",
            title = "Le Royaume de Dieu en action !",
            summary = "22 chapitres sur l'histoire et l'organisation du Royaume.",
            studyTip = "Observer la mise en place du Royaume, les victoires juridiques et l'organisation.",
            url = JwReferenceBooksCatalog.jwSearchUrl("Le Royaume de Dieu en action")
        ),
        StudyReferenceBook(
            code = "Versets",
            title = "Versets pour la vie chrétienne",
            summary = "Versets bibliques classés par thème de vie chrétienne.",
            studyTip = "Lire les phrases en gras, les versets associés, puis les « précédents bibliques ».",
            url = JwReferenceBooksCatalog.jwSearchUrl("Versets pour la vie chrétienne")
        )
    ) + JwReferenceBooksCatalog.EXTRA_REFERENCE_BOOKS

    // 1. Culte familial : couple seul (13 thèmes)
    private val COUPLE_ENTRIES = listOf(
        StudyMaterialEntry(
            id = "couple_1",
            section = StudyCatalogSection.COUPLE,
            groupLabel = "Vie spirituelle à deux",
            bookTags = listOf("Marche", "Versets"),
            title = "Marcher ensemble avec Dieu",
            materials = "Marche ch. 1, Hénoch (p. 16) ; Versets « Mariage ; couple » (p. 76)",
            studyPlan = "① Lire Gn 5:21-24 ; Hé 11:5. ② Examiner : comment Hénoch s'est-il distingué de son entourage ? Parcourir « Pour aller plus loin » du chapitre. ③ Appliquer : fixer un objectif spirituel commun, puis prier à ce sujet."
        ),
        StudyMaterialEntry(
            id = "couple_2",
            section = StudyCatalogSection.COUPLE,
            groupLabel = "Prière",
            bookTags = listOf("Versets", "Foi"),
            title = "Prier ensemble",
            materials = "Versets « Prière » (p. 109) ; Foi ch. 6, Hanna (p. 51)",
            studyPlan = "① Lire 1S 1:9-20 ; Ph 4:6, 7. ② Examiner : comment Hanna s'est-elle confiée à Dieu ? Lire les versets du thème « Prière ». ③ Appliquer : prier à voix haute à tour de rôle, en remerciant pour 3 choses concernant l'autre."
        ),
        StudyMaterialEntry(
            id = "couple_3",
            section = StudyCatalogSection.COUPLE,
            groupLabel = "Soutien mutuel",
            bookTags = listOf("Foi", "Marche"),
            title = "Loyauté et soutien mutuel",
            materials = "Foi ch. 4, Ruth (p. 33) ; Marche ch. 15, Noémi et Ruth (p. 74) ; ch. 16, Barak et Déborah (p. 78)",
            studyPlan = "① Lire Rt 1:1-18 ; Jg 4:1-16. ② Examiner : qu'ont fait Ruth, puis Déborah, pour soutenir quelqu'un dans l'épreuve ? ③ Appliquer : décider d'une façon concrète de soutenir l'autre dans un moment difficile."
        ),
        StudyMaterialEntry(
            id = "couple_4",
            section = StudyCatalogSection.COUPLE,
            groupLabel = "Mariage",
            bookTags = listOf("Foi", "Versets"),
            title = "Rôle de l'épouse et du mari",
            materials = "Foi ch. 5, Ruth (p. 42) ; Versets « Maris » (p. 81), « Épouses ; femmes » (p. 55)",
            studyPlan = "① Lire Rt 3:11 ; Ép 5:33. ② Examiner les versets des thèmes « Maris » et « Épouses ». ③ Appliquer : chacun écrit une qualité admirée chez l'autre et la lit à voix haute."
        ),
        StudyMaterialEntry(
            id = "couple_5",
            section = StudyCatalogSection.COUPLE,
            groupLabel = "Communication",
            bookTags = listOf("Marche", "Foi", "Versets"),
            title = "Prudence et tact en cas de désaccord",
            materials = "Marche ch. 24, Abigaïl (p. 114) ; Foi ch. 9 (p. 76) ; Versets « Règlement des désaccords » (p. 115), « Disputes ; querelles » (p. 45)",
            studyPlan = "① Lire 1S 25:1-35 ; Pr 15:1. ② Examiner : comment Abigaïl a-t-elle apaisé le conflit ? ③ Appliquer : repérer un sujet de friction et convenir d'une façon plus calme d'en parler."
        ),
        StudyMaterialEntry(
            id = "couple_6",
            section = StudyCatalogSection.COUPLE,
            groupLabel = "Qualités",
            bookTags = listOf("Versets", "Foi"),
            title = "Pardonner",
            materials = "Versets « Pardon » (p. 93) ; Foi ch. 23, Pierre (p. 196)",
            studyPlan = "① Lire Mt 18:21, 22 ; Col 3:13. ② Examiner : qu'a appris Pierre du Maître sur le pardon ? ③ Appliquer : choisir une irritation récurrente et décider de l'« oublier »."
        ),
        StudyMaterialEntry(
            id = "couple_7",
            section = StudyCatalogSection.COUPLE,
            groupLabel = "Protection du foyer",
            bookTags = listOf("Marche", "Foi", "Versets"),
            title = "Protéger la famille spirituellement",
            materials = "Marche ch. 7, Jacob (p. 40) ; Foi ch. 19, Joseph (p. 162) ; Versets « Père » (p. 100)",
            studyPlan = "① Lire Gn 27:41-45 ; Mt 1:18-25. ② Examiner : comment Jacob, puis Joseph, ont-ils protégé les leurs ? ③ Appliquer : dresser la liste des routines spirituelles de la famille et de celles à renforcer."
        ),
        StudyMaterialEntry(
            id = "couple_8",
            section = StudyCatalogSection.COUPLE,
            groupLabel = "Décisions",
            bookTags = listOf("Marche", "Versets"),
            title = "Prendre des décisions ensemble",
            materials = "Marche ch. 42, Marie (p. 192) ; ch. 43, Joseph (p. 196) ; Versets « Décisions » (p. 38)",
            studyPlan = "① Lire Lc 1:26-38 ; Mt 1:18-25 ; Pr 15:22. ② Examiner : sur quoi Marie et Joseph ont-ils fondé leurs décisions ? ③ Appliquer : choisir une décision à venir, prier, puis chercher des principes bibliques."
        ),
        StudyMaterialEntry(
            id = "couple_9",
            section = StudyCatalogSection.COUPLE,
            groupLabel = "Fidélité",
            bookTags = listOf("Marche", "Versets"),
            title = "Une vie de couple irréprochable",
            materials = "Marche ch. 41, Zacharie et Élisabeth (p. 188) ; Versets « Fidélité » (p. 60), « Intégrité » (p. 66)",
            studyPlan = "① Lire Lc 1:5-25. ② Examiner : que signifie être « juste » devant Dieu ? Qu'est-ce qui a aidé ce couple à tenir ? ③ Appliquer : citer une habitude qui nous aide à rester fidèles ensemble."
        ),
        StudyMaterialEntry(
            id = "couple_10",
            section = StudyCatalogSection.COUPLE,
            groupLabel = "Fidélité",
            bookTags = listOf("Marche", "Versets"),
            title = "Protéger le mariage de la tentation",
            materials = "Marche ch. 8, Joseph (p. 44) ; Versets « Actes sexuels immoraux » (p. 10), « Pornographie » (p. 102)",
            studyPlan = "① Lire Gn 39:1-12. ② Examiner : comment Joseph a-t-il réagi à la tentation, et pourquoi ? ③ Appliquer : parler franchement des garde-fous en place (fréquentations, écrans)."
        ),
        StudyMaterialEntry(
            id = "couple_11",
            section = StudyCatalogSection.COUPLE,
            groupLabel = "Vie pratique",
            bookTags = listOf("Versets"),
            title = "Argent, contentement, travail",
            materials = "Versets « Argent » (p. 15), « Contentement » (p. 34), « Matérialisme » (p. 81), « Travail » (p. 121)",
            studyPlan = "① Lire Hé 13:5. ② Examiner : lire les versets des quatre thèmes et noter les principes. ③ Appliquer : faire le point sur nos priorités et décider d'un changement simple."
        ),
        StudyMaterialEntry(
            id = "couple_12",
            section = StudyCatalogSection.COUPLE,
            groupLabel = "Épreuves",
            bookTags = listOf("Versets", "Foi"),
            title = "Épreuves, deuil, vieillissement",
            materials = "Versets « Inquiétude » (p. 65), « Deuil » (p. 42), « Réconfort ; consolation » (p. 113), « Vieillesse » (p. 123) ; Foi ch. 12, Élie (p. 99)",
            studyPlan = "① Lire 1R 19:1-18 ; Ec 4:9, 10. ② Examiner : comment Jéhovah a-t-il consolé Élie ? ③ Appliquer : prévoir qui appeler et quels versets relire si l'un de nous traverse une épreuve."
        ),
        StudyMaterialEntry(
            id = "couple_13",
            section = StudyCatalogSection.COUPLE,
            groupLabel = "Ministère",
            bookTags = listOf("Royaume", "Versets"),
            title = "Servir ensemble",
            materials = "Royaume ch. 6 (p. 60) ; Versets « Prédication de la bonne nouvelle » (p. 106)",
            studyPlan = "① Lire Royaume ch. 6 (p. 60). ② Examiner : qu'est-ce qui poussait ces prédicateurs à s'offrir volontairement ? ③ Appliquer : se fixer un but de ministère à deux (une nouvelle approche, une personne à revisiter)."
        )
    )

    // 2. Culte familial avec enfants (19 thèmes : Courage, Foi des jeunes, Qualités, Royaume)
    private val CHILDREN_ENTRIES = listOf(
        // Courage (6)
        StudyMaterialEntry(
            id = "child_courage_1",
            section = StudyCatalogSection.CHILDREN,
            groupLabel = "Courage",
            bookTags = listOf("Marche"),
            title = "Hénoch, l'ami de Dieu",
            materials = "Marche ch. 1 (p. 16)",
            studyPlan = "① Raconter Gn 5:21-24 en quelques phrases. ② Demander : en quoi Hénoch était-il différent de ses contemporains ? ③ Appliquer : citer une situation où l'on peut être « différent » pour plaire à Jéhovah."
        ),
        StudyMaterialEntry(
            id = "child_courage_2",
            section = StudyCatalogSection.CHILDREN,
            groupLabel = "Courage",
            bookTags = listOf("Marche", "Foi"),
            title = "Noé, celui qui a obéi",
            materials = "Marche ch. 2 (p. 20) ; Foi ch. 2 (p. 17)",
            studyPlan = "① Lire Gn 6:22 et Hé 11:7. ② Demander : qu'est-ce qui a été difficile pour Noé pendant ces années ? ③ Activité : dessiner l'arche et lister ce que Noé a fait sans se décourager."
        ),
        StudyMaterialEntry(
            id = "child_courage_3",
            section = StudyCatalogSection.CHILDREN,
            groupLabel = "Courage",
            bookTags = listOf("Marche"),
            title = "David et le géant",
            materials = "Marche ch. 23 (p. 110)",
            studyPlan = "① Lire 1S 17:32-50 à tour de rôle. ② Demander : sur qui David comptait-il ? ③ Activité : nommer nos « géants » (peur, moqueries) et prier pour recevoir du courage."
        ),
        StudyMaterialEntry(
            id = "child_courage_4",
            section = StudyCatalogSection.CHILDREN,
            groupLabel = "Courage",
            bookTags = listOf("Marche"),
            title = "Daniel dit non",
            materials = "Marche ch. 37 (p. 166)",
            studyPlan = "① Lire Dn 1:8-17. ② Demander : pourquoi Daniel a-t-il refusé la nourriture du roi ? ③ Activité : jeu de rôle pour dire « non merci » poliment."
        ),
        StudyMaterialEntry(
            id = "child_courage_5",
            section = StudyCatalogSection.CHILDREN,
            groupLabel = "Courage",
            bookTags = listOf("Marche"),
            title = "Les trois Hébreux",
            materials = "Marche ch. 38 (p. 170)",
            studyPlan = "① Lire Dn 3:13-27. ② Demander : qu'est-ce qui leur a donné la force de rester fermes ? ③ Appliquer : trouver une situation à l'école où l'on doit rester ferme."
        ),
        StudyMaterialEntry(
            id = "child_courage_6",
            section = StudyCatalogSection.CHILDREN,
            groupLabel = "Courage",
            bookTags = listOf("Marche"),
            title = "Joseph refuse de mal agir",
            materials = "Marche ch. 8 (p. 44)",
            studyPlan = "① Lire Gn 39:7-12. ② Demander : que dit Joseph pour refuser, et que fait-il ensuite ? ③ Appliquer : décider à l'avance comment réagir à une mauvaise proposition."
        ),
        // Foi des jeunes (5)
        StudyMaterialEntry(
            id = "child_faith_1",
            section = StudyCatalogSection.CHILDREN,
            groupLabel = "Foi des jeunes",
            bookTags = listOf("Marche", "Foi"),
            title = "Samuel, un garçon au service de Jéhovah",
            materials = "Marche ch. 21 (p. 98) ; Foi ch. 7 (p. 59)",
            studyPlan = "① Lire 1S 3:1-10. ② Demander : comment Samuel a-t-il servi Jéhovah alors qu'il était jeune ? ③ Appliquer : choisir une façon de servir Jéhovah cette semaine."
        ),
        StudyMaterialEntry(
            id = "child_faith_2",
            section = StudyCatalogSection.CHILDREN,
            groupLabel = "Foi des jeunes",
            bookTags = listOf("Marche"),
            title = "La petite esclave qui a parlé de Dieu",
            materials = "Marche ch. 31 (p. 142)",
            studyPlan = "① Lire 2R 5:1-4. ② Demander : qu'a-t-elle osé dire, et à qui ? ③ Activité : chacun prépare une phrase simple pour parler de Jéhovah à un camarade."
        ),
        StudyMaterialEntry(
            id = "child_faith_3",
            section = StudyCatalogSection.CHILDREN,
            groupLabel = "Foi des jeunes",
            bookTags = listOf("Marche"),
            title = "Les femmes qui ont sauvé Moïse bébé",
            materials = "Marche ch. 9 (p. 48)",
            studyPlan = "① Lire Ex 1:15-17 ; 2:1-10. ② Demander : comment de « petites » actions ont-elles eu de grandes conséquences ? ③ Appliquer : citer une petite action courageuse que l'on peut faire."
        ),
        StudyMaterialEntry(
            id = "child_faith_4",
            section = StudyCatalogSection.CHILDREN,
            groupLabel = "Foi des jeunes",
            bookTags = listOf("Marche", "Foi"),
            title = "Esther protège son peuple",
            materials = "Marche ch. 39 (p. 176) ; Foi ch. 15 (p. 125)",
            studyPlan = "① Lire Est 4:10-16. ② Demander : pourquoi la décision d'Esther demandait-elle du courage ? ③ Activité : mettre en scène cette décision."
        ),
        StudyMaterialEntry(
            id = "child_faith_5",
            section = StudyCatalogSection.CHILDREN,
            groupLabel = "Foi des jeunes",
            bookTags = listOf("Marche"),
            title = "Marc, un jeune qui a repris le dessus",
            materials = "Marche ch. 52 (p. 232)",
            studyPlan = "① Lire Ac 13:13 ; 2Tm 4:11. ② Demander : qu'a fait Marc après son erreur ? ③ Appliquer : réfléchir à une erreur récente et à la façon de la réparer."
        ),
        // Qualités (5)
        StudyMaterialEntry(
            id = "child_qualities_1",
            section = StudyCatalogSection.CHILDREN,
            groupLabel = "Qualités",
            bookTags = listOf("Versets"),
            title = "Obéir à Jéhovah et à ses parents",
            materials = "Versets « Obéissance » (p. 89), « Enfants ; jeunes » (p. 52)",
            studyPlan = "① Lire les versets du thème « Obéissance ». ② Demander : pourquoi l'obéissance nous protège-t-elle ? ③ Appliquer : une règle de la maison que l'on veut mieux respecter."
        ),
        StudyMaterialEntry(
            id = "child_qualities_2",
            section = StudyCatalogSection.CHILDREN,
            groupLabel = "Qualités",
            bookTags = listOf("Versets"),
            title = "Dire la vérité",
            materials = "Versets « Honnêteté » (p. 63), « Mensonge » (p. 83)",
            studyPlan = "① Lire les versets des deux thèmes. ② Demander : que pense Jéhovah du mensonge ? ③ Activité : lister des situations où il est tentant de mentir et comment rester honnête."
        ),
        StudyMaterialEntry(
            id = "child_qualities_3",
            section = StudyCatalogSection.CHILDREN,
            groupLabel = "Qualités",
            bookTags = listOf("Versets"),
            title = "Bien choisir ses amis",
            materials = "Versets « Compagnies ; fréquentations » (p. 23)",
            studyPlan = "① Lire les versets du thème. ② Demander : à quoi reconnaît-on un vrai ami ? ③ Appliquer : citer un ami qui nous aide à servir Jéhovah."
        ),
        StudyMaterialEntry(
            id = "child_qualities_4",
            section = StudyCatalogSection.CHILDREN,
            groupLabel = "Qualités",
            bookTags = listOf("Foi", "Versets"),
            title = "Prier avec confiance",
            materials = "Foi ch. 6, Hanna (p. 51) ; Versets « Prière » (p. 109)",
            studyPlan = "① Lire 1S 1:9-18. ② Demander : de quoi Hanna a-t-elle parlé à Jéhovah ? ③ Activité : faire une liste de prières familiale, puis noter les réponses."
        ),
        StudyMaterialEntry(
            id = "child_qualities_5",
            section = StudyCatalogSection.CHILDREN,
            groupLabel = "Qualités",
            bookTags = listOf("Versets", "Foi"),
            title = "Pardonner et réparer",
            materials = "Versets « Pardon » (p. 93) ; Foi ch. 23, Pierre (p. 196)",
            studyPlan = "① Lire Mt 18:21, 22. ② Demander : pourquoi pardonner est-il important ? ③ Appliquer : s'entraîner à demander pardon avec sincérité."
        ),
        // Royaume (3)
        StudyMaterialEntry(
            id = "child_kingdom_1",
            section = StudyCatalogSection.CHILDREN,
            groupLabel = "Royaume",
            bookTags = listOf("Royaume"),
            title = "Le nom de Dieu, notre trésor",
            materials = "Royaume ch. 4 (p. 39)",
            studyPlan = "① Lire le chapitre en famille, par petits passages. ② Demander : pourquoi le nom de Jéhovah est-il précieux ? ③ Appliquer : trouver une façon de faire connaître ce nom."
        ),
        StudyMaterialEntry(
            id = "child_kingdom_2",
            section = StudyCatalogSection.CHILDREN,
            groupLabel = "Royaume",
            bookTags = listOf("Royaume"),
            title = "Une grande famille unie",
            materials = "Royaume ch. 19 (p. 202) et ch. 20 (p. 209)",
            studyPlan = "① Lire des extraits sur la construction et les secours. ② Demander : comment des frères et sœurs s'entraident-ils ? ③ Appliquer : soutenir une activité de secours ou de construction (prière, don, aide)."
        ),
        StudyMaterialEntry(
            id = "child_kingdom_3",
            section = StudyCatalogSection.CHILDREN,
            groupLabel = "Royaume",
            bookTags = listOf("Royaume"),
            title = "Ce que nous attendons",
            materials = "Royaume ch. 22 (p. 231)",
            studyPlan = "① Lire le chapitre. ② Demander : quelles promesses attendons-nous le plus ? ③ Activité : dessiner le monde nouveau."
        )
    )

    // 3. Culte familial avec adolescents (8 thèmes)
    private val TEENS_ENTRIES = listOf(
        StudyMaterialEntry(
            id = "teen_1",
            section = StudyCatalogSection.TEENS,
            groupLabel = "Ados (12+ ans)",
            bookTags = listOf("Marche", "Versets"),
            title = "Résister à la pression des camarades",
            materials = "Marche ch. 37, Daniel (p. 166) ; Versets « Compagnies ; fréquentations » (p. 23)",
            studyPlan = "① Lire Dn 1:8-17. ② Examiner : comment Daniel a-t-il refusé sans provoquer ? Lire les versets du thème. ③ Appliquer : préparer deux réponses courtes à une pression réelle."
        ),
        StudyMaterialEntry(
            id = "teen_2",
            section = StudyCatalogSection.TEENS,
            groupLabel = "Ados (12+ ans)",
            bookTags = listOf("Versets", "Marche"),
            title = "Écrans et divertissements",
            materials = "Versets « Détente ; divertissements » (p. 41), « Pornographie » (p. 102) ; Marche ch. 8, Joseph (p. 44)",
            studyPlan = "① Lire Gn 39:7-12. ② Examiner : quel principe guidait Joseph ? Lire les versets des deux thèmes. ③ Appliquer : fixer ensemble des règles réalistes pour les écrans."
        ),
        StudyMaterialEntry(
            id = "teen_3",
            section = StudyCatalogSection.TEENS,
            groupLabel = "Ados (12+ ans)",
            bookTags = listOf("Foi", "Versets"),
            title = "Doutes et foi",
            materials = "Foi ch. 21, Pierre (p. 180) ; Versets « Doutes » (p. 47)",
            studyPlan = "① Lire Mt 14:28-31 ; Hé 11:1, 6. ② Examiner : qu'est-ce qui a fait douter Pierre, et comment Jésus a-t-il réagi ? ③ Appliquer : écrire une question honnête et chercher la réponse dans la Bible."
        ),
        StudyMaterialEntry(
            id = "teen_4",
            section = StudyCatalogSection.TEENS,
            groupLabel = "Ados (12+ ans)",
            bookTags = listOf("Versets", "Marche"),
            title = "Prendre de bonnes décisions",
            materials = "Versets « Décisions » (p. 38), « Conscience » (p. 29) ; Marche ch. 25, David (p. 118)",
            studyPlan = "① Lire 1S 24:1-7. ② Examiner : pourquoi David a-t-il eu des remords ? Lire les versets des deux thèmes. ③ Appliquer : analyser une décision récente avec ces principes."
        ),
        StudyMaterialEntry(
            id = "teen_5",
            section = StudyCatalogSection.TEENS,
            groupLabel = "Ados (12+ ans)",
            bookTags = listOf("Versets"),
            title = "Étudier la Bible",
            materials = "Versets « Étude » (p. 55)",
            studyPlan = "① Lire Ps 119:105. ② Examiner : lire les versets du thème et noter 3 raisons d'étudier. ③ Appliquer : choisir un moment et une méthode d'étude personnelle."
        ),
        StudyMaterialEntry(
            id = "teen_6",
            section = StudyCatalogSection.TEENS,
            groupLabel = "Ados (12+ ans)",
            bookTags = listOf("Marche", "Versets"),
            title = "Dépasser un échec ou une honte",
            materials = "Marche ch. 52, Marc (p. 232) ; ch. 35, Manassé (p. 158) ; Versets « Repentir » (p. 118)",
            studyPlan = "① Lire Ac 13:13 ; 2Tm 4:11 ; 2R 21:1-9. ② Examiner : qu'ont fait Marc et Manassé pour repartir ? ③ Appliquer : identifier une erreur à reconnaître et à réparer."
        ),
        StudyMaterialEntry(
            id = "teen_7",
            section = StudyCatalogSection.TEENS,
            groupLabel = "Ados (12+ ans)",
            bookTags = listOf("Marche"),
            title = "Assumer ses convictions à l'école",
            materials = "Marche ch. 31 (p. 142) ; ch. 38 (p. 170)",
            studyPlan = "① Lire 2R 5:2, 3 ; Dn 3:16-18. ② Examiner : comment chacun a-t-il montré sa foi dans un milieu hostile ? ③ Appliquer : préparer une présentation simple de ses croyances."
        ),
        StudyMaterialEntry(
            id = "teen_8",
            section = StudyCatalogSection.TEENS,
            groupLabel = "Ados (12+ ans)",
            bookTags = listOf("Marche", "Royaume", "Versets"),
            title = "Objectifs spirituels",
            materials = "Marche ch. 21, Samuel (p. 98) ; Royaume ch. 6 (p. 60) ; Versets « Offrande de soi ; se vouer à Jéhovah » (p. 91)",
            studyPlan = "① Lire 1S 3:1-10. ② Examiner : quels buts Samuel a-t-il atteints jeune ? Lire le thème « Offrande de soi ». ③ Appliquer : écrire 3 objectifs (court, moyen, long terme)."
        )
    )

    // 4. Étude individuelle (28 modules répartis sur Marche, Foi, Royaume, Versets, Croisé)
    private val PERSONAL_ENTRIES = listOf(
        // Marche (9)
        StudyMaterialEntry(
            id = "pers_marche_1",
            section = StudyCatalogSection.PERSONAL,
            groupLabel = "Marche",
            bookTags = listOf("Marche"),
            title = "Introduction",
            materials = "Marche : « Tu peux devenir plus courageux ! » (p. 4)",
            studyPlan = "① Lire l'introduction. ② Examiner : comment définir le vrai courage ? ③ Noter dans quels domaines je veux progresser."
        ),
        StudyMaterialEntry(
            id = "pers_marche_2",
            section = StudyCatalogSection.PERSONAL,
            groupLabel = "Marche",
            bookTags = listOf("Marche"),
            title = "Se distinguer",
            materials = "Marche : Hénoch (ch. 1), Noé (ch. 2), Sara (ch. 3), Rébecca (ch. 6)",
            studyPlan = "① Lire Gn 5:21-24 ; 6:1 – 8:22 ; 12:1-20 ; 24:1-67. ② Examiner : « Question de réflexion » et « Pour aller plus loin » de chaque chapitre. ③ Appliquer : « Tire des leçons » : où dois-je me distinguer aujourd'hui ?"
        ),
        StudyMaterialEntry(
            id = "pers_marche_3",
            section = StudyCatalogSection.PERSONAL,
            groupLabel = "Marche",
            bookTags = listOf("Marche"),
            title = "Obéir quand c'est difficile",
            materials = "Marche : Abraham (ch. 4, 5), Moïse (ch. 10, 11), Josué (ch. 13)",
            studyPlan = "① Lire Gn 14 ; 22:1-19 ; Ex 2:11-22 ; Ex 2:15 – 5:23 ; Jos 2:1. ② Examiner : qu'est-ce qui a rendu l'obéissance coûteuse ? ③ Appliquer : une instruction que je trouve difficile et comment je la suis."
        ),
        StudyMaterialEntry(
            id = "pers_marche_4",
            section = StudyCatalogSection.PERSONAL,
            groupLabel = "Marche",
            bookTags = listOf("Marche"),
            title = "Choisir Jéhovah",
            materials = "Marche : Rahab (ch. 14), Noémi et Ruth (ch. 15), Barak et Déborah (ch. 16), Gédéon (ch. 18)",
            studyPlan = "① Lire Jos 2:1-24 ; Rt 1:1 – 4:22 ; Jg 4:1-16 ; 6:1 – 7:22. ② Examiner : à quel moment chacun a-t-il fait son choix ? ③ « Élargis ta réflexion » : que révèlent ces récits sur Jéhovah ?"
        ),
        StudyMaterialEntry(
            id = "pers_marche_5",
            section = StudyCatalogSection.PERSONAL,
            groupLabel = "Marche",
            bookTags = listOf("Marche"),
            title = "Fidélité dans la faiblesse",
            materials = "Marche : Samson (ch. 20), Jonathan (ch. 22), David (ch. 23), Abigaïl (ch. 24)",
            studyPlan = "① Lire Jg 13 – 16 ; 1S 13:2 ; 16 – 17 ; 25. ② Examiner : comment Jéhovah a-t-il soutenu chacun malgré ses limites ? ③ Appliquer : une faiblesse que je dois confier à Jéhovah."
        ),
        StudyMaterialEntry(
            id = "pers_marche_6",
            section = StudyCatalogSection.PERSONAL,
            groupLabel = "Marche",
            bookTags = listOf("Marche"),
            title = "Conscience et correction",
            materials = "Marche : David (ch. 25), Nathan (ch. 26), Mephibosheth (ch. 27), Manassé (ch. 35)",
            studyPlan = "① Lire 2S 11 – 12 ; 9:1-13 ; 2R 21:1-26. ② Examiner : comment chacun a-t-il réagi à la correction ou à l'injustice ? ③ Appliquer : une correction que j'ai du mal à accepter."
        ),
        StudyMaterialEntry(
            id = "pers_marche_7",
            section = StudyCatalogSection.PERSONAL,
            groupLabel = "Marche",
            bookTags = listOf("Marche"),
            title = "Foi sous la pression",
            materials = "Marche : Daniel (ch. 37), les trois Hébreux (ch. 38), Esther (ch. 39), Néhémie (ch. 40)",
            studyPlan = "① Lire Dn 1 ; 3 ; Est 4 – 5 ; Né 1 – 6. ② Examiner : quel prix chacun était-il prêt à payer ? ③ Appliquer : préparer ma réaction face à une pression probable."
        ),
        StudyMaterialEntry(
            id = "pers_marche_8",
            section = StudyCatalogSection.PERSONAL,
            groupLabel = "Marche",
            bookTags = listOf("Marche"),
            title = "Les débuts du christianisme",
            materials = "Marche : Zacharie et Élisabeth (ch. 41), Marie (ch. 42), Joseph (ch. 43), Jean le Baptiseur (ch. 44), Pierre (ch. 45, 49)",
            studyPlan = "① Lire Lc 1:5-56 ; Mt 1:18-25 ; 3:1-17 ; 14:23-29 ; Ac 2:14-43. ② Examiner : « Question de réflexion » de chaque chapitre. ③ Appliquer : une responsabilité que Jéhovah m'a confiée."
        ),
        StudyMaterialEntry(
            id = "pers_marche_9",
            section = StudyCatalogSection.PERSONAL,
            groupLabel = "Marche",
            bookTags = listOf("Marche"),
            title = "Servir malgré tout",
            materials = "Marche : Marie de Magdala (ch. 46), Étienne (ch. 48), Saul de Tarse (ch. 50), Barnabé (ch. 51), Marc (ch. 52), Paul (ch. 53), Jean (ch. 54) ; conclusion (p. 246)",
            studyPlan = "① Lire Lc 8:1-3 ; Ac 6:5 – 8:2 ; 9:1-25 ; 4:34-37 ; 13:2-5 ; 2Co 11:23-27 ; Jn 16 – 17. ② Examiner : ce qui a permis à chacun de continuer. ③ Lire la conclusion « Remplis de courage » et choisir un exemple à imiter."
        ),
        // Foi (8)
        StudyMaterialEntry(
            id = "pers_foi_1",
            section = StudyCatalogSection.PERSONAL,
            groupLabel = "Foi",
            bookTags = listOf("Foi"),
            title = "Les fondations de la foi",
            materials = "Foi : Abel, Noé, Abraham (ch. 1-3, p. 9-25)",
            studyPlan = "① Lire Gn 4:1-10 ; Hé 11:4, 7, 8-10. ② Examiner : sur quoi repose la foi de chacun ? Répondre aux questions de paragraphes. ③ Appliquer : ce que je peux faire pour que ma foi « parle encore »."
        ),
        StudyMaterialEntry(
            id = "pers_foi_2",
            section = StudyCatalogSection.PERSONAL,
            groupLabel = "Foi",
            bookTags = listOf("Foi"),
            title = "Loyauté et confiance en Dieu",
            materials = "Foi : Ruth, Hanna (ch. 4-6, p. 33-51)",
            studyPlan = "① Lire Rt 1 – 4 ; 1S 1:1 – 2:11. ② Examiner : comment Ruth et Hanna ont-elles fait confiance à Jéhovah ? ③ Appliquer : une situation où je dois m'en remettre à lui."
        ),
        StudyMaterialEntry(
            id = "pers_foi_3",
            section = StudyCatalogSection.PERSONAL,
            groupLabel = "Foi",
            bookTags = listOf("Foi"),
            title = "Grandir, faire face aux déceptions",
            materials = "Foi : Samuel, Abigaïl (ch. 7-9, p. 59-76)",
            studyPlan = "① Lire 1S 2:18-26 ; 3 ; 8 ; 25. ② Examiner : comment Samuel a-t-il géré les déceptions ? ③ Appliquer : une déception récente et la manière de la surmonter."
        ),
        StudyMaterialEntry(
            id = "pers_foi_4",
            section = StudyCatalogSection.PERSONAL,
            groupLabel = "Foi",
            bookTags = listOf("Foi"),
            title = "Défendre le culte pur, patienter, être consolé",
            materials = "Foi : Élie (ch. 10-12, p. 84-99)",
            studyPlan = "① Lire 1R 18 ; 1R 19:1-18. ② Examiner : qu'est-ce qui a soutenu Élie ? ③ Appliquer : quelqu'un que je peux consoler ou une consolation que j'accepte."
        ),
        StudyMaterialEntry(
            id = "pers_foi_5",
            section = StudyCatalogSection.PERSONAL,
            groupLabel = "Foi",
            bookTags = listOf("Foi"),
            title = "Tirer leçon de ses erreurs, miséricorde",
            materials = "Foi : Jonas (ch. 13-14, p. 108-116)",
            studyPlan = "① Lire Jon 1 – 4. ② Examiner : ce que Jonas a compris sur la miséricorde de Jéhovah. ③ Appliquer : une erreur dont je tire leçon, une personne envers qui je dois être miséricordieux."
        ),
        StudyMaterialEntry(
            id = "pers_foi_6",
            section = StudyCatalogSection.PERSONAL,
            groupLabel = "Foi",
            bookTags = listOf("Foi"),
            title = "Risquer sa vie, sagesse et courage",
            materials = "Foi : Esther (ch. 15-16, p. 125-135)",
            studyPlan = "① Lire Est 2 – 8. ② Examiner : comment Esther a-t-elle allié sagesse et courage ? ③ Appliquer : une occasion où prudence et courage vont ensemble."
        ),
        StudyMaterialEntry(
            id = "pers_foi_7",
            section = StudyCatalogSection.PERSONAL,
            groupLabel = "Foi",
            bookTags = listOf("Foi"),
            title = "La foi en famille et dans la douleur",
            materials = "Foi : Marie, Joseph, Marthe (ch. 17-20, p. 145-172)",
            studyPlan = "① Lire Lc 1:26-56 ; Mt 1 – 2 ; Jn 11:1-44. ② Examiner : comment chacun a-t-il gardé la foi dans l'épreuve ? ③ Appliquer : renforcer la foi de ma famille ou de moi-même face à une perte."
        ),
        StudyMaterialEntry(
            id = "pers_foi_8",
            section = StudyCatalogSection.PERSONAL,
            groupLabel = "Foi",
            bookTags = listOf("Foi"),
            title = "Crainte, doute, épreuve, pardon",
            materials = "Foi : Pierre (ch. 21-23, p. 180-196) ; conclusion (p. 206)",
            studyPlan = "① Lire Mt 14:28-31 ; Jn 21:15-19. ② Examiner : comment Jésus a-t-il aidé Pierre à surmonter peur, échec et culpabilité ? ③ Appliquer : lire la conclusion et dire en quoi j'imite sa foi."
        ),
        // Royaume (7)
        StudyMaterialEntry(
            id = "pers_royaume_1",
            section = StudyCatalogSection.PERSONAL,
            groupLabel = "Royaume",
            bookTags = listOf("Royaume"),
            title = "La vérité du Royaume",
            materials = "Royaume ch. 1-5 (p. 6-49)",
            studyPlan = "① Lire chaque chapitre avec ses questions. ② Examiner : ce que Jéhovah a révélé et comment. ③ Appliquer : ce pour quoi je remercie Jéhovah."
        ),
        StudyMaterialEntry(
            id = "pers_royaume_2",
            section = StudyCatalogSection.PERSONAL,
            groupLabel = "Royaume",
            bookTags = listOf("Royaume"),
            title = "La prédication",
            materials = "Royaume ch. 6-9 (p. 60-87)",
            studyPlan = "① Lire les 4 chapitres. ② Examiner : volontaires, moyens, outils, résultats. ③ Appliquer : une façon d'améliorer mon service."
        ),
        StudyMaterialEntry(
            id = "pers_royaume_3",
            section = StudyCatalogSection.PERSONAL,
            groupLabel = "Royaume",
            bookTags = listOf("Royaume"),
            title = "Les normes",
            materials = "Royaume ch. 10-12 (p. 100-118)",
            studyPlan = "① Lire les 3 chapitres. ② Examiner : affinage, moralité, organisation. ③ Appliquer : un point de ma conduite à affiner."
        ),
        StudyMaterialEntry(
            id = "pers_royaume_4",
            section = StudyCatalogSection.PERSONAL,
            groupLabel = "Royaume",
            bookTags = listOf("Royaume"),
            title = "Les victoires",
            materials = "Royaume ch. 13-15 (p. 134-157)",
            studyPlan = "① Lire les 3 chapitres. ② Examiner : défense en justice, neutralité, liberté de culte. ③ Appliquer : comment je soutiens cette neutralité."
        ),
        StudyMaterialEntry(
            id = "pers_royaume_5",
            section = StudyCatalogSection.PERSONAL,
            groupLabel = "Royaume",
            bookTags = listOf("Royaume"),
            title = "L'instruction",
            materials = "Royaume ch. 16-17 (p. 170-182)",
            studyPlan = "① Lire les 2 chapitres. ② Examiner : rôle des réunions et de la formation. ③ Appliquer : comment mieux profiter des réunions."
        ),
        StudyMaterialEntry(
            id = "pers_royaume_6",
            section = StudyCatalogSection.PERSONAL,
            groupLabel = "Royaume",
            bookTags = listOf("Royaume"),
            title = "La solidarité",
            materials = "Royaume ch. 18-20 (p. 194-209)",
            studyPlan = "① Lire les 3 chapitres. ② Examiner : financement, construction, secours. ③ Appliquer : comment je participe à ces activités."
        ),
        StudyMaterialEntry(
            id = "pers_royaume_7",
            section = StudyCatalogSection.PERSONAL,
            groupLabel = "Royaume",
            bookTags = listOf("Royaume"),
            title = "Les promesses",
            materials = "Royaume ch. 21-22 (p. 222-231)",
            studyPlan = "① Lire les 2 chapitres. ② Examiner : ce que Dieu accomplira. ③ Appliquer : comment cette espérance guide mes décisions."
        ),
        // Versets (3)
        StudyMaterialEntry(
            id = "pers_versets_1",
            section = StudyCatalogSection.PERSONAL,
            groupLabel = "Versets",
            bookTags = listOf("Versets"),
            title = "Spiritualité",
            materials = "Versets : Jéhovah (p. 68), Jésus Christ (p. 71), Foi (p. 60), Amour (p. 12), Joie (p. 73), Paix (p. 92), Patience (p. 97), Bonté (p. 18), Douceur (p. 47), Maîtrise de soi (p. 76), Humilité (p. 64), Sagesse (p. 119)",
            studyPlan = "① Choisir un thème et lire ses phrases en gras. ② Examiner : versets associés, puis « précédents bibliques ». ③ Appliquer : une qualité à cultiver aujourd'hui."
        ),
        StudyMaterialEntry(
            id = "pers_versets_2",
            section = StudyCatalogSection.PERSONAL,
            groupLabel = "Versets",
            bookTags = listOf("Versets"),
            title = "Conduite",
            materials = "Versets : Conduite chrétienne (p. 25), Conscience (p. 29), Neutralité (p. 89), Obéissance (p. 89), Honnêteté (p. 63), Idolâtrie (p. 65), Compagnies (p. 23), Étude (p. 55)",
            studyPlan = "① Choisir un thème et lire ses phrases en gras. ② Examiner : versets associés et précédents bibliques. ③ Appliquer : un changement concret de conduite."
        ),
        StudyMaterialEntry(
            id = "pers_versets_3",
            section = StudyCatalogSection.PERSONAL,
            groupLabel = "Versets",
            bookTags = listOf("Versets"),
            title = "Difficultés",
            materials = "Versets : Crainte (p. 36), Déception (p. 37), Découragement (p. 40), Deuil (p. 42), Doutes (p. 47), Inquiétude (p. 65), Persécution (p. 100), Péché (p. 97)",
            studyPlan = "① Choisir la difficulté du moment. ② Examiner : versets, précédents bibliques, puis le tableau de repères (Face à une difficulté). ③ Appliquer : un verset à mémoriser et une personne à contacter."
        ),
        // Croisé (1)
        StudyMaterialEntry(
            id = "pers_croise_1",
            section = StudyCatalogSection.PERSONAL,
            groupLabel = "Croisé",
            bookTags = listOf("Versets", "Marche", "Foi", "Royaume"),
            title = "Un thème, un récit, un éclairage",
            materials = "Exemple « Persécution » : Versets p. 100 ; Marche ch. 48, Étienne (p. 216) ; Royaume ch. 13-15 (p. 134-157)",
            studyPlan = "① Lire le thème dans Versets. ② Examiner : un récit de Marche ou Foi, puis le contexte dans Royaume. ③ Appliquer : une phrase résumant ce que je retiens."
        )
    )

    // 5. Face à une difficulté (10 thèmes)
    private val DIFFICULTY_ENTRIES = listOf(
        StudyMaterialEntry(
            id = "diff_1",
            section = StudyCatalogSection.DIFFICULTIES,
            groupLabel = "Réconfort & persévérance",
            bookTags = listOf("Versets", "Foi", "Marche"),
            title = "Découragement",
            materials = "Versets « Découragement » (p. 40) ; Foi ch. 12, Élie (p. 99) ; Marche ch. 53, Paul (p. 236)",
            studyPlan = "① Lire 1R 19:1-18 ; 2Co 11:23-27. ② Examiner : ce qui a relevé Élie et Paul. ③ Appliquer : un verset du thème à mémoriser, une personne à contacter."
        ),
        StudyMaterialEntry(
            id = "diff_2",
            section = StudyCatalogSection.DIFFICULTIES,
            groupLabel = "Courage & sérénité",
            bookTags = listOf("Versets", "Marche"),
            title = "Crainte, peur",
            materials = "Versets « Crainte ; peur » (p. 36) ; Marche ch. 11, Moïse (p. 58) ; ch. 39, Esther (p. 176)",
            studyPlan = "① Lire Ex 2:15 – 5:23 ; Est 4:10-16. ② Examiner : comment chacun a-t-il agi malgré la peur ? ③ Appliquer : nommer ma peur et prier à ce sujet."
        ),
        StudyMaterialEntry(
            id = "diff_3",
            section = StudyCatalogSection.DIFFICULTIES,
            groupLabel = "Affermir sa foi",
            bookTags = listOf("Versets", "Foi", "Marche"),
            title = "Doutes",
            materials = "Versets « Doutes » (p. 47) ; Foi ch. 21, Pierre (p. 180) ; Marche ch. 45, Pierre (p. 204)",
            studyPlan = "① Lire Mt 14:28-31. ② Examiner : d'où venait le doute de Pierre, et comment Jésus l'a-t-il aidé ? ③ Appliquer : formuler la question et chercher la réponse dans les publications."
        ),
        StudyMaterialEntry(
            id = "diff_4",
            section = StudyCatalogSection.DIFFICULTIES,
            groupLabel = "Espérance",
            bookTags = listOf("Versets", "Foi"),
            title = "Déception",
            materials = "Versets « Déception » (p. 37) ; Foi ch. 8, Samuel (p. 67)",
            studyPlan = "① Lire 1S 8:1-9. ② Examiner : comment Samuel a-t-il géré la déception ? ③ Appliquer : confier ma déception à Jéhovah par la prière."
        ),
        StudyMaterialEntry(
            id = "diff_5",
            section = StudyCatalogSection.DIFFICULTIES,
            groupLabel = "Consolation",
            bookTags = listOf("Versets", "Foi", "Marche"),
            title = "Deuil, tristesse",
            materials = "Versets « Deuil » (p. 42), « Réconfort ; consolation » (p. 113) ; Foi ch. 20, Marthe (p. 172) ; Marche ch. 15, Noémi et Ruth (p. 74)",
            studyPlan = "① Lire Jn 11:17-27 ; Rt 1:1-22. ② Examiner : ce que Marthe croyait, et comment Ruth a soutenu Noémi. ③ Appliquer : lire des versets de réconfort et en parler à quelqu'un."
        ),
        StudyMaterialEntry(
            id = "diff_6",
            section = StudyCatalogSection.DIFFICULTIES,
            groupLabel = "Miséricorde",
            bookTags = listOf("Versets", "Foi", "Marche"),
            title = "Culpabilité, repentir",
            materials = "Versets « Repentir » (p. 118) ; Foi ch. 13, Jonas (p. 108) ; Marche ch. 35, Manassé (p. 158)",
            studyPlan = "① Lire Jon 1 – 2 ; 2R 21:1-9. ② Examiner : comment chacun a-t-il changé ? ③ Appliquer : une faute à reconnaître et la démarche à faire."
        ),
        StudyMaterialEntry(
            id = "diff_7",
            section = StudyCatalogSection.DIFFICULTIES,
            groupLabel = "Paix & pardon",
            bookTags = listOf("Versets", "Foi", "Marche"),
            title = "Rancœur, amertume",
            materials = "Versets « Pardon » (p. 93) ; Foi ch. 23, Pierre (p. 196) ; Marche ch. 27, Mephibosheth (p. 126)",
            studyPlan = "① Lire 2S 9:1-13 ; Mt 18:21, 22. ② Examiner : pourquoi Mephibosheth n'a-t-il pas cédé à l'amertume ? ③ Appliquer : une rancœur à abandonner."
        ),
        StudyMaterialEntry(
            id = "diff_8",
            section = StudyCatalogSection.DIFFICULTIES,
            groupLabel = "Endurance",
            bookTags = listOf("Versets", "Marche"),
            title = "Persécution, opposition",
            materials = "Versets « Persécution » (p. 100) ; Marche ch. 38 (p. 170), ch. 48 (p. 216), ch. 54 (p. 242)",
            studyPlan = "① Lire Dn 3 ; Ac 6:5 – 8:2 ; Jn 16:1-4. ② Examiner : ce qui a soutenu ces fidèles. ③ Appliquer : se préparer à répondre à une opposition probable."
        ),
        StudyMaterialEntry(
            id = "diff_9",
            section = StudyCatalogSection.DIFFICULTIES,
            groupLabel = "Zèle",
            bookTags = listOf("Versets", "Marche"),
            title = "Vieillesse",
            materials = "Versets « Vieillesse » (p. 123) ; Marche ch. 12, Caleb (p. 62) ; ch. 41 (p. 188)",
            studyPlan = "① Lire Jos 14:6-15 ; Lc 1:5-25. ② Examiner : comment Caleb, Zacharie et Élisabeth ont-ils gardé leur zèle ? ③ Appliquer : une façon de rester actif spirituellement ou d'encourager une personne âgée."
        ),
        StudyMaterialEntry(
            id = "diff_10",
            section = StudyCatalogSection.DIFFICULTIES,
            groupLabel = "Sérénité",
            bookTags = listOf("Versets"),
            title = "Inquiétude",
            materials = "Versets « Inquiétude » (p. 65)",
            studyPlan = "① Lire Ph 4:6, 7. ② Examiner : lire les versets du thème et noter ce qui apaise. ③ Appliquer : faire la liste de mes soucis, prier, puis agir sur ce qui dépend de moi."
        )
    )

    val EXTRACTED_LINK_ENTRY_IDS: Set<String> =
        JwReferenceBooksCatalog.ALL_ENTRIES.map { it.id }.toSet()

    fun isFromProvidedLinks(entry: StudyMaterialEntry): Boolean =
        entry.id in EXTRACTED_LINK_ENTRY_IDS

    val ALL_ENTRIES: List<StudyMaterialEntry> = (
        COUPLE_ENTRIES +
            CHILDREN_ENTRIES +
            TEENS_ENTRIES +
            PERSONAL_ENTRIES +
            DIFFICULTY_ENTRIES +
            JwReferenceBooksCatalog.ALL_ENTRIES
        ).filter { it.materials.isNotBlank() }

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
                        append(entry.materials).append(' ')
                        append(entry.studyPlan).append(' ')
                        append(entry.groupLabel).append(' ')
                        append(entry.resolveThemeCategory().labelFr).append(' ')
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
        jwSuggestedUrl: String? = null
    ): List<StudyResourceLink> {
        val links = linkedMapOf<String, StudyResourceLink>()

        val catalogMatch = ENTRY_BY_TITLE_LOWER[themeTitle.trim().lowercase()]
        if (catalogMatch != null) {
            if (catalogMatch.sourceUrl.isNotBlank()) {
                links[catalogMatch.sourceUrl] = StudyResourceLink("Ouvrir la matière", catalogMatch.sourceUrl)
            }
            catalogMatch.extraLinks.forEach { link ->
                if (link.url.isNotBlank()) {
                    links.putIfAbsent(link.url, link)
                }
            }
        }

        if (!jwSuggestedUrl.isNullOrBlank() && jwSuggestedUrl.startsWith("http")) {
            links.putIfAbsent(jwSuggestedUrl, StudyResourceLink("Accès direct jw.org / WOL", jwSuggestedUrl))
        }

        extractFirstHttpUrl(chosenArticle)?.let { url ->
            links.putIfAbsent(url, StudyResourceLink("Ouvrir la matière choisie", url))
        }
        extractFirstHttpUrl(notes)?.let { url ->
            links.putIfAbsent(url, StudyResourceLink("Ouvrir le lien joint", url))
        }

        return links.values.toList()
    }
}
