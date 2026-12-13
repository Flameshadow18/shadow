package com.example.data.local

import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Locale
import java.util.TimeZone

data class StudyTemplateSession(
    val week: Int,
    val objective: String,
    val theme: String,
    val references: String
)

data class StudyResourceLink(
    val label: String,
    val url: String
)

data class StudyThemeIdea(
    val title: String,
    val references: String,
    val category: String,
    val materials: String = "",
    val studyPlan: String = "",
    val bookSource: String = "",
    val targetAudience: String = "all",
    val sourceUrl: String = "",
    val extraLinks: List<StudyResourceLink> = emptyList(),
    val estimatedDurationMinutes: Int = 60
)

object StudyProgramSeedData {

    const val PROFILE_FAMILY = "family"
    const val PROFILE_PERSONAL = "personal"

    private const val BASE_YEAR = 2026
    private const val BASE_MONTH = 10 // Novembre (0-indexed)

    private val MONTH_NAMES_FR = listOf(
        "Janvier", "Février", "Mars", "Avril", "Mai", "Juin",
        "Juillet", "Août", "Septembre", "Octobre", "Novembre", "Décembre"
    )

    private val MONTH_SHORT_FR = listOf(
        "janv.", "févr.", "mars", "avr.", "mai", "juin",
        "juil.", "août", "sept.", "oct.", "nov.", "déc."
    )

    val CURATED_THEME_BANK: List<StudyThemeIdea> by lazy {
        StudyMaterialsCatalog.ALL_ENTRIES
            .filter { it.materials.isNotBlank() }
            .map { entry ->
                entry.toStudyThemeIdea().copy(
                    category = entry.resolveThemeCategory().labelFr
                )
            }
    }

    // 14 mois officiels (indice 0 = Nov 2026 .. indice 13 = Déc 2027)
    private val FAMILY_MONTHS: List<List<StudyTemplateSession>> = listOf(
        // 0: Novembre 2026
        listOf(
            StudyTemplateSession(1, "Connaître Jéhovah", "Jéhovah, notre Père et notre ami", "Ps 25:14 ; Jacq 4:8"),
            StudyTemplateSession(2, "Qualité chrétienne", "La persévérance et la régularité", "Gal 6:9 ; Ps 1:1-3"),
            StudyTemplateSession(3, "Vie de couple", "Mettre en place une routine spirituelle à deux", "Ecc 4:12 ; Mat 6:33"),
            StudyTemplateSession(4, "Connaissances", "Bien utiliser la Bibliothèque en ligne et JW Library", "wol.jw.org")
        ),
        // 1: Décembre 2026
        listOf(
            StudyTemplateSession(1, "Connaître Jéhovah", "Jéhovah, le Dieu heureux", "1 Tim 1:11 ; Ps 16:11"),
            StudyTemplateSession(2, "Qualité chrétienne", "La joie", "Gal 5:22 ; Phil 4:4"),
            StudyTemplateSession(3, "Vie de couple", "Un geste spontané pour son conjoint", "Actes 20:35 ; Prov 3:27"),
            StudyTemplateSession(4, "Connaissances", "Prophéties sur le Messie accomplies en Jésus", "Mic 5:2 ; Luc 1, 2")
        ),
        // 2: Janvier 2027
        listOf(
            StudyTemplateSession(1, "Connaître Jéhovah", "Ses noms et sa personnalité", "Ex 34:6, 7 ; Ps 83:18"),
            StudyTemplateSession(2, "Qualité chrétienne", "L’amour", "1 Co 13"),
            StudyTemplateSession(3, "Vie de couple", "Fixer des objectifs spirituels pour l’année", "Prov 16:3 ; Luc 14:28"),
            StudyTemplateSession(4, "Connaissances", "Vue d’ensemble de la Bible", "Outils d’étude de la Bible")
        ),
        // 3: Février 2027
        listOf(
            StudyTemplateSession(1, "Connaître Jéhovah", "Comment Jéhovah montre son amour", "1 Jean 4:8-10"),
            StudyTemplateSession(2, "Qualité chrétienne", "L’affection et la bonté", "Col 3:12-14"),
            StudyTemplateSession(3, "Vie de couple", "Exprimer son appréciation à son conjoint", "Éph 5:28, 33 ; Prov 31"),
            StudyTemplateSession(4, "Connaissances", "Le Cantique des cantiques", "Cantique des cantiques")
        ),
        // 4: Mars 2027
        listOf(
            StudyTemplateSession(1, "Connaître Jéhovah", "Sa miséricorde et la rançon", "Ps 103:8-14 ; Jean 3:16"),
            StudyTemplateSession(2, "Qualité chrétienne", "La reconnaissance", "Luc 17:11-19"),
            StudyTemplateSession(3, "Vie de couple", "Se préparer ensemble au Mémorial", "Évangiles"),
            StudyTemplateSession(4, "Connaissances", "La dernière semaine de Jésus", "Outils d’étude de la Bible")
        ),
        // 5: Avril 2027
        listOf(
            StudyTemplateSession(1, "Connaître Jéhovah", "Jésus, reflet de son Père", "Jean 14:9"),
            StudyTemplateSession(2, "Qualité chrétienne", "L’humilité", "Phil 2:5-8"),
            StudyTemplateSession(3, "Vie de couple", "Prendre des décisions en équipe", "Gen 2:18 ; Prov 15:22"),
            StudyTemplateSession(4, "Connaissances", "Les miracles de Jésus", "Évangiles")
        ),
        // 6: Mai 2027
        listOf(
            StudyTemplateSession(1, "Connaître Jéhovah", "Jéhovah entend nos prières", "Ps 65:2"),
            StudyTemplateSession(2, "Qualité chrétienne", "La douceur et la maîtrise de la langue", "Prov 15:1"),
            StudyTemplateSession(3, "Vie de couple", "Communication et désaccords", "Éph 4:26, 32 ; Jacq 1:19"),
            StudyTemplateSession(4, "Connaissances", "Le livre des Proverbes", "Proverbes")
        ),
        // 7: Juin 2027
        listOf(
            StudyTemplateSession(1, "Connaître Jéhovah", "Un Dieu digne de confiance", "Héb 11:1, 6"),
            StudyTemplateSession(2, "Qualité chrétienne", "La foi et le courage", "Héb 11"),
            StudyTemplateSession(3, "Vie de couple", "Prier ensemble à voix haute", "Ps 62:8 ; Mat 18:19"),
            StudyTemplateSession(4, "Connaissances", "Les personnages de foi", "Imitez leur foi")
        ),
        // 8: Juillet 2027
        listOf(
            StudyTemplateSession(1, "Connaître Jéhovah", "Sa sagesse dans la création", "Ps 104"),
            StudyTemplateSession(2, "Qualité chrétienne", "L’émerveillement", "Ps 8 ; Job 38, 39"),
            StudyTemplateSession(3, "Vie de couple", "Sortie nature ou détente à deux", "Marc 6:31"),
            StudyTemplateSession(4, "Connaissances", "La création", "Réveillez-vous !")
        ),
        // 9: Août 2027
        listOf(
            StudyTemplateSession(1, "Connaître Jéhovah", "Jéhovah pourvoit à nos besoins", "Mat 6:25-34"),
            StudyTemplateSession(2, "Qualité chrétienne", "Le contentement et la générosité", "1 Tim 6:6-8"),
            StudyTemplateSession(3, "Vie de couple", "Faire un budget commun", "Prov 21:5 ; Luc 14:28"),
            StudyTemplateSession(4, "Connaissances", "Le bon usage des biens", "Luc 12 ; Ecclésiaste")
        ),
        // 10: Septembre 2027 (S4 = thème fixe Catastrophes)
        listOf(
            StudyTemplateSession(1, "Connaître Jéhovah", "Jéhovah veut que tous soient sauvés", "1 Tim 2:4"),
            StudyTemplateSession(2, "Qualité chrétienne", "Le courage et le zèle", "Actes 4:29-31"),
            StudyTemplateSession(3, "Vie de couple", "Préparer le ministère à deux", "Mat 28:19, 20"),
            StudyTemplateSession(4, "Connaissances", "Catastrophes : se préparer (sac de survie, directives anticipées)", "Prov 22:3 ; recherche jw.org : catastrophe, sac de secours, directives anticipées")
        ),
        // 11: Octobre 2027
        listOf(
            StudyTemplateSession(1, "Connaître Jéhovah", "Jéhovah soutient ses serviteurs", "Ps 55:22 ; És 41:10"),
            StudyTemplateSession(2, "Qualité chrétienne", "L’endurance (Job)", "Jacq 5:11 ; Job"),
            StudyTemplateSession(3, "Vie de couple", "Se soutenir dans les épreuves", "Ecc 4:9, 10 ; 2 Co 1:3, 4"),
            StudyTemplateSession(4, "Connaissances", "Joseph et Job", "Lectures bibliques théâtrales")
        ),
        // 12: Novembre 2027
        listOf(
            StudyTemplateSession(1, "Connaître Jéhovah", "Jéhovah tient ses promesses", "Jos 23:14"),
            StudyTemplateSession(2, "Qualité chrétienne", "L’hospitalité", "Héb 13:2 ; Rom 12:13"),
            StudyTemplateSession(3, "Vie de couple", "Une lettre de remerciement à l’autre", "1 Th 5:18 ; Prov 31:28"),
            StudyTemplateSession(4, "Connaissances", "Prophéties accomplies (Daniel)", "Daniel")
        ),
        // 13: Décembre 2027
        listOf(
            StudyTemplateSession(1, "Connaître Jéhovah", "Son projet pour l’avenir", "Rév 21:3, 4"),
            StudyTemplateSession(2, "Qualité chrétienne", "L’espérance et la paix", "Rom 15:13 ; Phil 4:6, 7"),
            StudyTemplateSession(3, "Vie de couple", "Bilan de l’année et objectifs de couple", "Index des publications WOL (« Mariage » ; « Objectifs ») ; Prov 16:3 ; Phil 3:16"),
            StudyTemplateSession(4, "Connaissances", "Quiz de révision biblique", "Versets pour la vie chrétienne ; Étude perspicace des Écritures")
        )
    )

    private val PERSONAL_MONTHS: List<List<StudyTemplateSession>> = listOf(
        // 0: Novembre 2026
        listOf(
            StudyTemplateSession(1, "Mieux connaître Jéhovah", "Les noms et titres de Jéhovah", "Ps 83:18 ; Ex 3:14"),
            StudyTemplateSession(2, "Qualité chrétienne", "La régularité dans l’étude", "Ps 1:2 ; Jos 1:8"),
            StudyTemplateSession(3, "Approfondir un sujet", "Apprendre à faire des recherches", "Prov 2:1-5"),
            StudyTemplateSession(4, "Méditer et appliquer", "Une prière personnelle plus profonde", "Ps 62:8 ; Phil 4:6, 7")
        ),
        // 1: Décembre 2026
        listOf(
            StudyTemplateSession(1, "Mieux connaître Jéhovah", "Jéhovah, le Créateur", "Ps 19:1-4"),
            StudyTemplateSession(2, "Qualité chrétienne", "La gratitude", "1 Th 5:18"),
            StudyTemplateSession(3, "Approfondir un sujet", "Les prophéties sur le Messie", "És 53 ; Mic 5:2"),
            StudyTemplateSession(4, "Méditer et appliquer", "Méditer sur un texte", "Ps 77:12")
        ),
        // 2: Janvier 2027
        listOf(
            StudyTemplateSession(1, "Mieux connaître Jéhovah", "La personnalité de Jéhovah", "Ex 34:6, 7"),
            StudyTemplateSession(2, "Qualité chrétienne", "L’amour du prochain", "Mat 22:37-39"),
            StudyTemplateSession(3, "Approfondir un sujet", "Le plan de Dieu pour la terre", "Gen 1:28 ; Ps 37:29"),
            StudyTemplateSession(4, "Méditer et appliquer", "Mes objectifs spirituels de l’année", "Phil 3:16")
        ),
        // 3: Février 2027
        listOf(
            StudyTemplateSession(1, "Mieux connaître Jéhovah", "La justice de Jéhovah", "Deut 32:4"),
            StudyTemplateSession(2, "Qualité chrétienne", "La bonté", "Gal 5:22 ; Luc 6:35"),
            StudyTemplateSession(3, "Approfondir un sujet", "La Bible est-elle fiable ?", "2 Tim 3:16, 17"),
            StudyTemplateSession(4, "Méditer et appliquer", "Appliquer un principe biblique au travail ou à l’école", "Col 3:23")
        ),
        // 4: Mars 2027
        listOf(
            StudyTemplateSession(1, "Mieux connaître Jéhovah", "La rançon, preuve de l’amour de Jéhovah", "Jean 3:16"),
            StudyTemplateSession(2, "Qualité chrétienne", "La reconnaissance", "Col 3:15"),
            StudyTemplateSession(3, "Approfondir un sujet", "La dernière semaine de Jésus", "Mat 26-28"),
            StudyTemplateSession(4, "Méditer et appliquer", "Se préparer au Mémorial", "Luc 22:19")
        ),
        // 5: Avril 2027
        listOf(
            StudyTemplateSession(1, "Mieux connaître Jéhovah", "Jésus, notre modèle", "1 Pi 2:21"),
            StudyTemplateSession(2, "Qualité chrétienne", "L’humilité", "Mic 6:8"),
            StudyTemplateSession(3, "Approfondir un sujet", "Le Sermon sur la montagne", "Mat 5-7"),
            StudyTemplateSession(4, "Méditer et appliquer", "Mettre en pratique un conseil de Jésus", "Jacq 1:22")
        ),
        // 6: Mai 2027
        listOf(
            StudyTemplateSession(1, "Mieux connaître Jéhovah", "Jéhovah, source de sagesse", "Prov 3:5, 6"),
            StudyTemplateSession(2, "Qualité chrétienne", "La maîtrise de soi", "Prov 25:28"),
            StudyTemplateSession(3, "Approfondir un sujet", "Le livre des Proverbes", "Proverbes"),
            StudyTemplateSession(4, "Méditer et appliquer", "Mieux gérer mon temps", "Éph 5:15, 16")
        ),
        // 7: Juin 2027
        listOf(
            StudyTemplateSession(1, "Mieux connaître Jéhovah", "La foi en Jéhovah", "Héb 11:6"),
            StudyTemplateSession(2, "Qualité chrétienne", "Le courage", "Jos 1:9"),
            StudyTemplateSession(3, "Approfondir un sujet", "Les hommes et femmes de foi", "Héb 11"),
            StudyTemplateSession(4, "Méditer et appliquer", "Fortifier ma foi face au doute", "Marc 9:24")
        ),
        // 8: Juillet 2027
        listOf(
            StudyTemplateSession(1, "Mieux connaître Jéhovah", "Les œuvres de Jéhovah", "Ps 104"),
            StudyTemplateSession(2, "Qualité chrétienne", "L’émerveillement", "Job 38"),
            StudyTemplateSession(3, "Approfondir un sujet", "Rechercher des preuves de la création", "Rom 1:20"),
            StudyTemplateSession(4, "Méditer et appliquer", "Un moment dans la nature", "Ps 8")
        ),
        // 9: Août 2027
        listOf(
            StudyTemplateSession(1, "Mieux connaître Jéhovah", "Jéhovah pourvoit", "Mat 6:33"),
            StudyTemplateSession(2, "Qualité chrétienne", "Le contentement", "1 Tim 6:6-8"),
            StudyTemplateSession(3, "Approfondir un sujet", "Les principes bibliques sur l’argent", "Luc 12"),
            StudyTemplateSession(4, "Méditer et appliquer", "Simplifier ma vie", "Mat 6:22")
        ),
        // 10: Septembre 2027 (S4 = thème fixe Catastrophes)
        listOf(
            StudyTemplateSession(1, "Mieux connaître Jéhovah", "Jéhovah veut que tous soient sauvés", "2 Pi 3:9"),
            StudyTemplateSession(2, "Qualité chrétienne", "Le zèle", "Rom 12:11"),
            StudyTemplateSession(3, "Approfondir un sujet", "Mieux enseigner la Bible", "Mat 28:19, 20"),
            StudyTemplateSession(4, "Méditer et appliquer", "Catastrophes : se préparer (sac de survie, directives anticipées)", "Prov 22:3 ; recherche jw.org : catastrophe, sac de secours, directives anticipées")
        ),
        // 11: Octobre 2027
        listOf(
            StudyTemplateSession(1, "Mieux connaître Jéhovah", "Jéhovah, notre soutien", "Ps 55:22"),
            StudyTemplateSession(2, "Qualité chrétienne", "L’endurance", "Jacq 1:2-4"),
            StudyTemplateSession(3, "Approfondir un sujet", "Job et Joseph", "Job ; Gen 37-50"),
            StudyTemplateSession(4, "Méditer et appliquer", "Mon plan face à l’anxiété", "Phil 4:6, 7")
        ),
        // 12: Novembre 2027
        listOf(
            StudyTemplateSession(1, "Mieux connaître Jéhovah", "Jéhovah tient ses promesses", "Jos 23:14"),
            StudyTemplateSession(2, "Qualité chrétienne", "L’hospitalité", "Héb 13:2"),
            StudyTemplateSession(3, "Approfondir un sujet", "Prophéties accomplies", "Daniel"),
            StudyTemplateSession(4, "Méditer et appliquer", "Écrire mes remerciements à Jéhovah", "Ps 116:12")
        ),
        // 13: Décembre 2027
        listOf(
            StudyTemplateSession(1, "Mieux connaître Jéhovah", "L’avenir selon Jéhovah", "Rév 21:3, 4"),
            StudyTemplateSession(2, "Qualité chrétienne", "L’espérance", "Rom 15:13"),
            StudyTemplateSession(3, "Approfondir un sujet", "Ce que j’ai appris cette année", "Index des publications WOL (articles étudiés) ; Ps 119:11, 105"),
            StudyTemplateSession(4, "Méditer et appliquer", "Mes objectifs pour l’année suivante", "Prov 16:3")
        )
    )

    fun getMonthIndex(year: Int, monthZeroIndexed: Int): Int {
        return (year - BASE_YEAR) * 12 + (monthZeroIndexed - BASE_MONTH)
    }

    fun getYearMonthFromIndex(monthIndex: Int): Pair<Int, Int> {
        val totalMonths = BASE_YEAR * 12 + BASE_MONTH + monthIndex
        val year = Math.floorDiv(totalMonths, 12)
        val month = ((totalMonths % 12) + 12) % 12
        return year to month
    }

    fun getMonthLabel(year: Int, monthZeroIndexed: Int): String {
        return "${MONTH_NAMES_FR[monthZeroIndexed]} $year"
    }

    /**
     * Génère les sessions pour une plage de mois (permet une mise à jour perpétuelle année après année).
     */
    fun generateSessionsForRange(
        profileType: String,
        startMonthIndex: Int = 0,
        endMonthIndex: Int = 25 // Jusqu'à déc 2028 par défaut
    ): List<StudySessionEntity> {
        val isFamily = profileType == PROFILE_FAMILY
        val dataset = if (isFamily) FAMILY_MONTHS else PERSONAL_MONTHS
        val isoFmt = SimpleDateFormat("yyyy-MM-dd", Locale.US).apply {
            timeZone = TimeZone.getTimeZone("UTC")
        }

        val list = mutableListOf<StudySessionEntity>()
        for (mIdx in startMonthIndex..endMonthIndex) {
            val (year, month) = getYearMonthFromIndex(mIdx)
            val monthName = getMonthLabel(year, month)
            val sourceIndex = if (mIdx in 0..13) {
                mIdx
            } else {
                2 + (((mIdx - 2) % 12 + 12) % 12)
            }
            val templates = dataset[sourceIndex]

            // Calculer le premier lundi du mois
            val firstMonday = Calendar.getInstance(TimeZone.getTimeZone("UTC")).apply {
                set(Calendar.YEAR, year)
                set(Calendar.MONTH, month)
                set(Calendar.DAY_OF_MONTH, 1)
                set(Calendar.HOUR_OF_DAY, 0)
                set(Calendar.MINUTE, 0)
                set(Calendar.SECOND, 0)
                set(Calendar.MILLISECOND, 0)
                val dow = get(Calendar.DAY_OF_WEEK) // Sun=1, Mon=2..Sat=7
                val offset = if (dow == Calendar.MONDAY) 0 else ((Calendar.MONDAY - dow + 7) % 7)
                add(Calendar.DAY_OF_MONTH, offset)
            }

            templates.forEach { tpl ->
                val sessionCal = (firstMonday.clone() as Calendar).apply {
                    add(Calendar.DAY_OF_YEAR, 7 * (tpl.week - 1))
                }
                val mondayIso = isoFmt.format(sessionCal.time)
                val dayNum = sessionCal.get(Calendar.DAY_OF_MONTH)
                val sessMonth = sessionCal.get(Calendar.MONTH)
                val shortDate = "$dayNum ${MONTH_SHORT_FR[sessMonth]}"

                // Thème fixe de Septembre S4 chaque année
                val finalTheme: String
                val finalRefs: String
                val finalObjective: String
                if (month == Calendar.SEPTEMBER && tpl.week == 4) {
                    finalTheme = "Catastrophes : se préparer (sac de survie, directives anticipées)"
                    finalRefs = "Prov 22:3 ; recherche jw.org : catastrophe, sac de secours, directives anticipées"
                    finalObjective = if (isFamily) "Connaissances" else "Méditer et appliquer"
                } else {
                    finalTheme = tpl.theme
                    finalRefs = tpl.references
                    finalObjective = tpl.objective
                }

                list.add(
                    StudySessionEntity(
                        id = "${profileType}_${mIdx}_${tpl.week}",
                        profileType = profileType,
                        monthIndex = mIdx,
                        year = year,
                        month = month,
                        monthName = monthName,
                        week = tpl.week,
                        mondayDateIso = mondayIso,
                        mondayDateShortFr = shortDate,
                        objective = finalObjective,
                        theme = finalTheme,
                        references = finalRefs
                    )
                )
            }
        }
        return list
    }

    private val SINGLE_WEEK3_THEMES = listOf(
        StudyTemplateSession(3, "Vie spirituelle", "Mettre à profit sa liberté au service de Jéhovah", "1 Cor 7:32-35 ; Ps 119:105"),
        StudyTemplateSession(3, "Amitiés", "Cultiver des amitiés spirituelles solides dans l'assemblée", "Prov 17:17 ; 2 Cor 6:13"),
        StudyTemplateSession(3, "Objectifs personnels", "Fixer mes objectifs spirituels et mon emploi du temps", "Prov 16:3 ; Phil 3:16"),
        StudyTemplateSession(3, "Sérénité", "Vaincre la solitude en restant proche de Jéhovah", "Ps 55:22 ; Mat 6:33"),
        StudyTemplateSession(3, "Ministère", "Élargir mon ministère et goûter à la joie de donner", "Actes 20:35 ; Rom 12:11"),
        StudyTemplateSession(3, "Vie pratique", "Gérer mon foyer et mes finances avec sagesse", "Luc 14:28 ; 1 Tim 6:6-8")
    )

    private val YOUNG_CHILD_WEEK3_THEMES = listOf(
        StudyTemplateSession(3, "Tout-petits (< 6 ans)", "Découvrir Jéhovah par la création (vidéos & dessins)", "Gen 1:1 ; Deut 6:6-7"),
        StudyTemplateSession(3, "Tout-petits (< 6 ans)", "Apprendre à prier avec ses propres mots chaque soir", "Ps 62:8 ; Mat 21:16"),
        StudyTemplateSession(3, "Tout-petits (< 6 ans)", "Histoires bibliques animées : Noé, David et Daniel", "2 Tim 3:14-15"),
        StudyTemplateSession(3, "Tout-petits (< 6 ans)", "Être obéissant, poli et reconnaissant comme Jésus enfant", "Éph 6:1-3 ; Luc 2:51")
    )

    private val PRIMARY_CHILD_WEEK3_THEMES = listOf(
        StudyTemplateSession(3, "Enfants (6-11 ans)", "Faire preuve de courage à l'école comme jeune Daniel", "Dan 1:8 ; Prov 29:25"),
        StudyTemplateSession(3, "Enfants (6-11 ans)", "Ateliers ludiques : mimer des récits bibliques en famille", "2 Tim 3:14-15"),
        StudyTemplateSession(3, "Enfants (6-11 ans)", "Bien utiliser son temps entre devoirs, jeux et prière", "Éph 5:15-16 ; Mat 6:33"),
        StudyTemplateSession(3, "Enfants (6-11 ans)", "Choisir de bons amis et être gentil envers tous", "Prov 13:20 ; Gal 5:22")
    )

    private val TEEN_WEEK3_THEMES = listOf(
        StudyTemplateSession(3, "Ados (12+ ans)", "Gérer les réseaux sociaux, écrans et pression des camarades", "Prov 13:20 ; 1 Cor 15:33"),
        StudyTemplateSession(3, "Ados (12+ ans)", "Bâtir sa foi personnelle et savoir défendre ses croyances", "Rom 12:2 ; 1 Pierre 3:15"),
        StudyTemplateSession(3, "Ados (12+ ans)", "Préparer son avenir spirituel et ses objectifs de jeune", "Ecc 12:1 ; 1 Tim 4:12"),
        StudyTemplateSession(3, "Ados (12+ ans)", "Communiquer ouvertement avec ses parents sur ses défis", "Prov 15:22 ; Jacq 1:19")
    )

    private val GENERAL_FAMILY_KIDS_WEEK3_THEMES = listOf(
        StudyTemplateSession(3, "Vie de famille", "Transmettre l'amour de la Bible avec joie en famille", "Deut 6:6-7 ; Éph 6:4"),
        StudyTemplateSession(3, "Vie de famille", "Fixer des règles claires et bienveillantes pour les écrans", "Éph 5:15-16 ; Phil 4:8"),
        StudyTemplateSession(3, "Vie de famille", "Préparer les réunions et la prédication ensemble", "Héb 10:24-25 ; Mat 28:19"),
        StudyTemplateSession(3, "Vie de famille", "Soirée de gratitude : remercier Jéhovah en famille", "1 Th 5:18 ; Ps 103:1-5")
    )

    private val DIVERSE_WEEK3_THEMES = listOf(
        StudyTemplateSession(3, "Personnages bibliques", "Ruth, Esther et David : fidélité dans les choix", "Ruth 1:16 ; 1 Sam 17:45"),
        StudyTemplateSession(3, "Création", "Observer la création pour renforcer notre confiance", "Ps 104:24 ; Rom 1:20"),
        StudyTemplateSession(3, "Prophéties", "Les prophéties de Daniel et l'avenir du Royaume", "Dan 2:44 ; Rév 21:3-4"),
        StudyTemplateSession(3, "Ministère", "Préparer ensemble des réponses et présentations bibliques", "Col 4:6 ; 1 Pierre 3:15"),
        StudyTemplateSession(3, "Vie pratique", "Simplifier le quotidien et garder la paix intérieure", "Phil 4:6-7 ; Mat 6:22"),
        StudyTemplateSession(3, "Recherches jw.org", "Explorer un sujet biblique passionnant avec les outils d'étude", "Prov 2:1-5 ; wol.jw.org")
    )

    /**
     * Retourne le thème adapté (objectif, thème, références) pour une séance du Culte familial
     * selon la composition du foyer tout en préservant une grande diversité de thèmes :
     * aucun profil (couple, célibataire ou famille avec enfants) n'est figé sur un seul type de sujet.
     */
    fun getAdaptedFamilySessionContent(
        monthIndex: Int,
        week: Int,
        month: Int,
        familyTypeCode: String,
        childrenAges: List<Int>
    ): StudyTemplateSession {
        // Septembre S4 reste fixe ("Catastrophes : se préparer")
        if (month == Calendar.SEPTEMBER && week == 4) {
            return StudyTemplateSession(
                4,
                "Connaissances",
                "Catastrophes : se préparer (sac de survie, directives anticipées)",
                "Prov 22:3 ; recherche jw.org : catastrophe, sac de secours, directives anticipées"
            )
        }

        val sourceIndex = if (monthIndex in 0..13) {
            monthIndex
        } else {
            2 + (((monthIndex - 2) % 12 + 12) % 12)
        }
        val baseTpl = FAMILY_MONTHS[sourceIndex].firstOrNull { it.week == week }
            ?: FAMILY_MONTHS[sourceIndex].first()

        if (week != 3) {
            return baseTpl
        }

        // Un mois sur deux (mois impairs), propose un thème varié issu du tronc diversifié
        // afin que les couples, célibataires et familles profitent aussi d'autres thèmes que leur seul profil.
        val useVariedCoreThisMonth = Math.floorMod(monthIndex, 2) == 1
        if (useVariedCoreThisMonth) {
            val diversePick = DIVERSE_WEEK3_THEMES[Math.floorMod(monthIndex / 2, DIVERSE_WEEK3_THEMES.size)]
            return diversePick.copy(week = 3)
        }

        return when (familyTypeCode) {
            "couple" -> baseTpl
            "single" -> {
                val pick = SINGLE_WEEK3_THEMES[Math.floorMod(monthIndex / 2, SINGLE_WEEK3_THEMES.size)]
                pick.copy(week = 3)
            }
            "couple_with_children", "single_parent" -> {
                val pools = mutableListOf<List<StudyTemplateSession>>()
                if (childrenAges.any { it < 6 }) pools.add(YOUNG_CHILD_WEEK3_THEMES)
                if (childrenAges.any { it in 6..11 }) pools.add(PRIMARY_CHILD_WEEK3_THEMES)
                if (childrenAges.any { it >= 12 }) pools.add(TEEN_WEEK3_THEMES)
                if (pools.isEmpty()) pools.add(GENERAL_FAMILY_KIDS_WEEK3_THEMES)

                val cycleIndex = monthIndex / 2
                val selectedPool = pools[Math.floorMod(cycleIndex, pools.size)]
                val pick = selectedPool[Math.floorMod(cycleIndex / pools.size, selectedPool.size)]
                pick.copy(week = 3)
            }
            else -> baseTpl
        }
    }

    /**
     * Retourne tous les titres de thèmes programmés initialement (tous profils confondus)
     * afin de garantir que le chargement de nouveaux thèmes propose exclusivement des sujets différents.
     */
    fun getInitialSeedThemeTitlesNormalized(): Set<String> {
        val titles = mutableSetOf<String>()
        FAMILY_MONTHS.flatten().forEach { titles.add(it.theme.trim().lowercase()) }
        PERSONAL_MONTHS.flatten().forEach { titles.add(it.theme.trim().lowercase()) }
        SINGLE_WEEK3_THEMES.forEach { titles.add(it.theme.trim().lowercase()) }
        YOUNG_CHILD_WEEK3_THEMES.forEach { titles.add(it.theme.trim().lowercase()) }
        PRIMARY_CHILD_WEEK3_THEMES.forEach { titles.add(it.theme.trim().lowercase()) }
        TEEN_WEEK3_THEMES.forEach { titles.add(it.theme.trim().lowercase()) }
        GENERAL_FAMILY_KIDS_WEEK3_THEMES.forEach { titles.add(it.theme.trim().lowercase()) }
        DIVERSE_WEEK3_THEMES.forEach { titles.add(it.theme.trim().lowercase()) }
        return titles
    }

    /**
     * Construit une liste ordonnée de nouveaux thèmes variés (1h+ d'étude, plans ①②③ et liens directs)
     * garantis différents de ceux du programme initial et rotatifs selon [rotationSeed].
     */
    fun buildFreshDifferentThemeCandidates(
        profileType: String,
        familyTypeCode: String,
        childrenAges: List<Int>,
        source: StudyThemePoolSource,
        rotationSeed: Int,
        customEntries: List<StudyMaterialEntry> = emptyList(),
        cachedArticles: List<JwArticleCacheEntity> = emptyList(),
        excludedTitlesNormalized: Set<String> = emptySet()
    ): List<StudyThemeIdea> {
        val initialTitles = getInitialSeedThemeTitlesNormalized()
        val isFamily = profileType == PROFILE_FAMILY

        val customIdeas = customEntries.map {
            it.toStudyThemeIdea().copy(category = "Ajoutés (${it.resolveThemeCategory().labelFr})")
        }

        val articleIdeas = cachedArticles
            .filter { it.title.isNotBlank() && it.url.startsWith("http") }
            .map { art ->
                val catLabel = if (art.category.isNotBlank()) "jw.org · ${art.category}" else "jw.org / WOL"
                StudyThemeIdea(
                    title = art.title.trim(),
                    references = art.summary.take(110).ifBlank { "Article jw.org / wol.jw.org" },
                    category = catLabel,
                    materials = "${art.title.trim()} (${art.url})",
                    studyPlan = "① Lire intégralement l'article et ses versets cités (${art.title.trim()}). ② Examiner les leçons doctrinales et pratiques dans Étude perspicace / Index WOL. ③ Appliquer une résolution concrète cette semaine.",
                    bookSource = "jw.org / WOL",
                    targetAudience = if (art.profileHint == "personal") "personal" else "all",
                    sourceUrl = art.url,
                    extraLinks = listOf(StudyResourceLink(art.title.trim().take(48), art.url))
                )
            }

        val propheticAndResearchSections = setOf(
            StudyCatalogSection.ISAIAH,
            StudyCatalogSection.DANIEL,
            StudyCatalogSection.RELIGIONS,
            StudyCatalogSection.INSIGHT_INDEX
        )

        val catalogFiltered = when (source) {
            StudyThemePoolSource.PROPHETIC_AND_RESEARCH -> {
                StudyMaterialsCatalog.ALL_ENTRIES.filter { it.section in propheticAndResearchSections }
            }
            StudyThemePoolSource.ALL_VARIED -> {
                StudyMaterialsCatalog.ALL_ENTRIES.filter { entry ->
                    if (!isFamily) {
                        entry.targetAudience == "personal" || entry.targetAudience == "all"
                    } else {
                        when (familyTypeCode) {
                            "single" -> entry.targetAudience != "couple" &&
                                entry.targetAudience != "couple_with_children" &&
                                !entry.targetAudience.startsWith("kids_") &&
                                entry.targetAudience != "teens_12_plus"
                            "couple" -> !entry.targetAudience.startsWith("kids_") &&
                                entry.targetAudience != "teens_12_plus" &&
                                entry.section != StudyCatalogSection.CHILDREN &&
                                entry.section != StudyCatalogSection.TEENS
                            else -> {
                                val hasYoung = childrenAges.any { it < 6 }
                                val hasPrimary = childrenAges.any { it in 6..11 }
                                val hasTeen = childrenAges.any { it >= 12 }
                                when (entry.targetAudience) {
                                    "kids_under_6" -> hasYoung || childrenAges.isEmpty()
                                    "kids_6_11" -> hasPrimary || childrenAges.isEmpty()
                                    "teens_12_plus" -> hasTeen
                                    else -> true
                                }
                            }
                        }
                    }
                }
            }
            StudyThemePoolSource.JW_ORG_LIVE -> {
                // Complète avec les thèmes de recherche et du catalogue complet si moins d'articles en cache
                StudyMaterialsCatalog.ALL_ENTRIES.filter { entry ->
                    entry.section in propheticAndResearchSections || entry.targetAudience == "all"
                }
            }
        }.map { entry ->
            entry.toStudyThemeIdea().copy(category = entry.resolveThemeCategory().labelFr)
        }

        val combined = when (source) {
            StudyThemePoolSource.JW_ORG_LIVE -> articleIdeas + customIdeas + catalogFiltered
            StudyThemePoolSource.PROPHETIC_AND_RESEARCH -> catalogFiltered + customIdeas
            StudyThemePoolSource.ALL_VARIED -> customIdeas + catalogFiltered + articleIdeas
        }

        val strictlyFresh = combined
            .filter { idea ->
                val norm = idea.title.trim().lowercase()
                norm.isNotBlank() &&
                    norm !in initialTitles &&
                    norm !in excludedTitlesNormalized
            }
            .distinctBy { it.title.trim().lowercase() }

        val effectivePool = if (strictlyFresh.isNotEmpty()) {
            strictlyFresh
        } else {
            // Si toutes les options non-initiales ont déjà été vues, autoriser une nouvelle rotation
            // tout en continuant d'exclure STRICTEMENT les thèmes programmés initialement !
            combined
                .filter { idea ->
                    val norm = idea.title.trim().lowercase()
                    norm.isNotBlank() && norm !in initialTitles
                }
                .distinctBy { it.title.trim().lowercase() }
        }

        if (effectivePool.isEmpty()) return emptyList()

        // Mélanger de façon déterministe par groupes de catégories pour garantir la variété mois après mois
        val stride = when {
            effectivePool.size > 11 -> 7
            effectivePool.size > 5 -> 3
            else -> 1
        }
        val offset = Math.floorMod(rotationSeed * 5, effectivePool.size)
        val rotated = ArrayList<StudyThemeIdea>(effectivePool.size)
        val seenIndices = HashSet<Int>(effectivePool.size)
        var cursor = offset
        var steps = 0
        while (rotated.size < effectivePool.size && steps < effectivePool.size * 3) {
            if (seenIndices.add(cursor)) {
                rotated.add(effectivePool[cursor])
            }
            cursor = (cursor + stride) % effectivePool.size
            if (cursor == offset && rotated.size < effectivePool.size) {
                cursor = (cursor + 1) % effectivePool.size
            }
            steps++
        }
        for (i in effectivePool.indices) {
            if (seenIndices.add(i)) {
                rotated.add(effectivePool[i])
            }
        }
        return rotated
    }

    /**
     * Construit le champ `chosenArticle` sans jamais dépasser la limite Firestore (400 car.),
     * en préservant le lien direct complet lorsqu'il est présent.
     */
    fun buildCompactChosenArticle(
        title: String,
        materials: String,
        sourceUrl: String,
        maxLength: Int = 400
    ): String {
        val cleanMat = materials.trim()
        val cleanUrl = sourceUrl.trim()
        val cleanTitle = title.trim()
        val raw = when {
            cleanMat.isNotBlank() && cleanUrl.isNotBlank() -> "$cleanMat\n$cleanUrl"
            cleanMat.isNotBlank() -> cleanMat
            else -> cleanUrl
        }
        if (raw.length <= maxLength) return raw
        if (cleanUrl.isNotBlank() && cleanUrl.length <= maxLength) {
            val budget = maxLength - cleanUrl.length - 1
            if (budget >= 20) {
                val prefix = when {
                    cleanMat.isNotBlank() && cleanMat.length <= budget -> cleanMat
                    cleanTitle.isNotBlank() && cleanTitle.length <= budget -> cleanTitle
                    cleanMat.isNotBlank() -> cleanMat.take((budget - 1).coerceAtLeast(1)).trimEnd() + "…"
                    else -> cleanTitle.take((budget - 1).coerceAtLeast(1)).trimEnd() + "…"
                }
                return "$prefix\n$cleanUrl"
            }
            return cleanUrl
        }
        return raw.take(maxLength)
    }

    /**
     * Construit le champ `notes` dans la limite Firestore (4000 car.) en préservant
     * en priorité les notes personnelles saisies par l'utilisateur.
     */
    fun buildCompactNotes(
        existingNotes: String,
        planBlock: String,
        keepExistingNotes: Boolean,
        maxLength: Int = 4000
    ): String {
        val cleanExisting = existingNotes.trim()
        val cleanPlan = planBlock.trim()
        val canKeep = keepExistingNotes &&
            cleanExisting.isNotBlank() &&
            !cleanExisting.startsWith("Plan d'étude :")
        if (!canKeep) {
            return cleanPlan.take(maxLength)
        }
        if (cleanPlan.isBlank()) {
            return cleanExisting.take(maxLength)
        }
        val combined = "$cleanExisting\n\n$cleanPlan"
        if (combined.length <= maxLength) return combined
        val userKept = cleanExisting.take(maxLength)
        val remaining = maxLength - userKept.length - 2
        return if (remaining >= 40) {
            "$userKept\n\n${cleanPlan.take(remaining)}"
        } else {
            userKept
        }
    }
}

enum class StudyThemePoolSource(
    val labelFr: String,
    val subtitleFr: String
) {
    ALL_VARIED(
        labelFr = "Catalogue varié (110+ thèmes)",
        subtitleFr = "Thèmes adaptés, Prophéties, Recherche de Dieu, Marche & Foi (hors programme initial)"
    ),
    PROPHETIC_AND_RESEARCH(
        labelFr = "Prophéties & Recherche (Isaïe, Daniel, Index)",
        subtitleFr = "Isaïe I & II, Daniel, L'humanité à la recherche de Dieu, Perspicace & Index WOL"
    ),
    JW_ORG_LIVE(
        labelFr = "Articles récents jw.org / WOL",
        subtitleFr = "Nouveautés jw.org & wol.jw.org complétées par des thèmes d'étude approfondis"
    )
}
