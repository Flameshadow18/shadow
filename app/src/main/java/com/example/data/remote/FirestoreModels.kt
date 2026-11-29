package com.example.data.remote

import com.example.data.local.StudyThemeIdea
import com.google.firebase.Timestamp
import com.google.firebase.firestore.DocumentId
import com.google.firebase.firestore.IgnoreExtraProperties
import com.google.firebase.firestore.PropertyName
import com.google.firebase.firestore.ServerTimestamp

enum class FamilyType(
    val code: String,
    val labelFr: String,
    val subtitleFr: String,
    val supportsChildren: Boolean
) {
    SINGLE(
        code = "single",
        labelFr = "Célibataire",
        subtitleFr = "Enrichit le programme varié avec des idées pour la croissance spirituelle et le service",
        supportsChildren = false
    ),
    COUPLE(
        code = "couple",
        labelFr = "Couple seul",
        subtitleFr = "Enrichit le programme varié avec des idées sur l'unité conjugale et les objectifs à deux",
        supportsChildren = false
    ),
    COUPLE_WITH_CHILDREN(
        code = "couple_with_children",
        labelFr = "Couple avec enfant(s)",
        subtitleFr = "Complète les thèmes bibliques variés avec des ateliers adaptés à l'âge de vos enfants",
        supportsChildren = true
    ),
    SINGLE_PARENT(
        code = "single_parent",
        labelFr = "Parent seul avec enfant(s)",
        subtitleFr = "Complète les thèmes bibliques variés avec des pistes pratiques selon l'âge des enfants",
        supportsChildren = true
    );

    companion object {
        fun fromCode(code: String?): FamilyType =
            entries.firstOrNull { it.code == code } ?: COUPLE
    }
}

enum class ServiceProfileCategory(
    val code: String,
    val labelFr: String,
    val descriptionFr: String,
    val defaultProfile: ServiceProfile
) {
    PUBLISHER(
        code = "publisher",
        labelFr = "Proclamateur",
        descriptionFr = "Suivi libre sans objectif horaire mensuel ou annuel fixe",
        defaultProfile = ServiceProfile.PUBLISHER
    ),
    AUXILIARY_PIONEER(
        code = "auxiliary_pioneer",
        labelFr = "Pionnier auxiliaire",
        descriptionFr = "Engagement mensuel au choix (15h ou 30h), sans objectif annuel",
        defaultProfile = ServiceProfile.AUX_30
    ),
    REGULAR_PIONEER(
        code = "regular_pioneer",
        labelFr = "Pionnier permanent",
        descriptionFr = "50h par mois soit 600h calculées automatiquement sur l'année",
        defaultProfile = ServiceProfile.REGULAR_50
    ),
    SPECIAL_PIONEER(
        code = "special_pioneer",
        labelFr = "Pionnier spécial",
        descriptionFr = "90h ou 100h par mois (1 080h ou 1 200h sur l'année)",
        defaultProfile = ServiceProfile.SPECIAL_100
    ),
    MISSIONARY(
        code = "missionary",
        labelFr = "Missionnaire",
        descriptionFr = "90h ou 100h par mois (1 080h ou 1 200h sur l'année)",
        defaultProfile = ServiceProfile.MISSIONARY_100
    )
}

enum class ServiceProfile(
    val code: String,
    val labelFr: String,
    val monthlyGoalHours: Int,
    val hasAnnualGoal: Boolean
) {
    PUBLISHER("publisher", "Proclamateur", 0, false),
    AUX_15("aux_15", "Pionnier auxiliaire (15h)", 15, false),
    AUX_30("aux_30", "Pionnier auxiliaire (30h)", 30, false),
    REGULAR_50("regular_50", "Pionnier permanent (50h)", 50, true),
    SPECIAL_90("special_90", "Pionnier spécial (90h)", 90, true),
    SPECIAL_100("special_100", "Pionnier spécial (100h)", 100, true),
    MISSIONARY_90("missionary_90", "Missionnaire (90h)", 90, true),
    MISSIONARY_100("missionary_100", "Missionnaire (100h)", 100, true);

    val annualGoalHours: Int
        get() = if (hasAnnualGoal) monthlyGoalHours * 12 else 0

    val category: ServiceProfileCategory
        get() = when (this) {
            PUBLISHER -> ServiceProfileCategory.PUBLISHER
            AUX_15, AUX_30 -> ServiceProfileCategory.AUXILIARY_PIONEER
            REGULAR_50 -> ServiceProfileCategory.REGULAR_PIONEER
            SPECIAL_90, SPECIAL_100 -> ServiceProfileCategory.SPECIAL_PIONEER
            MISSIONARY_90, MISSIONARY_100 -> ServiceProfileCategory.MISSIONARY
        }

    val indicativeWeeklyLabelFr: String
        get() = when (monthlyGoalHours) {
            0 -> "Rythme libre"
            15 -> "~3h 30 / sem."
            30 -> "~7h / sem."
            50 -> "~11h 30 / sem."
            90 -> "~21h / sem."
            100 -> "~23h 15 / sem."
            else -> "~${(monthlyGoalHours / 4.33).toInt()}h / sem."
        }

    companion object {
        fun fromCode(code: String?): ServiceProfile =
            entries.firstOrNull { it.code == code } ?: PUBLISHER

        fun profilesForCategory(category: ServiceProfileCategory): List<ServiceProfile> =
            entries.filter { it.category == category }
    }
}

enum class ServiceActivityType(val labelFr: String) {
    PREDICATION("Prédication"),
    CLH("CLH"),
    LDC("LDC"),
    FORMATION("Formation"),
    AUTRES("Autres");

    companion object {
        fun fromLabel(label: String?): ServiceActivityType =
            entries.firstOrNull { it.labelFr == label } ?: PREDICATION
    }
}

@IgnoreExtraProperties
data class UserProfileDoc(
    @DocumentId val id: String = "",
    val userId: String = "",
    val displayName: String = "",
    val email: String = "",
    val familyType: String = FamilyType.COUPLE.code,
    val childrenCount: Int = 0,
    val childrenAges: List<Int> = emptyList(),
    val familyId: String = "",
    val familyRole: String = "",
    val serviceProfile: String = ServiceProfile.PUBLISHER.code,
    val onboardingCompleted: Boolean = false,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@IgnoreExtraProperties
data class FamilyHouseholdDoc(
    @DocumentId val id: String = "",
    val ownerId: String = "",
    val familyName: String = "",
    val familyType: String = FamilyType.COUPLE.code,
    val childrenCount: Int = 0,
    val childrenAges: List<Int> = emptyList(),
    val members: List<String> = emptyList(),
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@IgnoreExtraProperties
data class FamilySessionDoc(
    @DocumentId val id: String = "",
    val familyId: String = "",
    val memberUids: List<String> = emptyList(),
    val monthIndex: Int = 0,
    val week: Int = 1,
    val monthName: String = "",
    val mondayDateIso: String = "",
    val mondayDateShortFr: String = "",
    val objective: String = "",
    val theme: String = "",
    val references: String = "",
    val chosenArticle: String = "",
    val notes: String = "",
    @get:PropertyName("isCompleted") @set:PropertyName("isCompleted")
    var isCompleted: Boolean = false,
    @get:PropertyName("isCustomTheme") @set:PropertyName("isCustomTheme")
    var isCustomTheme: Boolean = false,
    val updatedBy: String = "",
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@IgnoreExtraProperties
data class PersonalSessionDoc(
    @DocumentId val id: String = "",
    val userId: String = "",
    val monthIndex: Int = 0,
    val week: Int = 1,
    val monthName: String = "",
    val mondayDateIso: String = "",
    val mondayDateShortFr: String = "",
    val objective: String = "",
    val theme: String = "",
    val references: String = "",
    val chosenArticle: String = "",
    val notes: String = "",
    @get:PropertyName("isCompleted") @set:PropertyName("isCompleted")
    var isCompleted: Boolean = false,
    @get:PropertyName("isCustomTheme") @set:PropertyName("isCustomTheme")
    var isCustomTheme: Boolean = false,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@IgnoreExtraProperties
data class ServiceLogDoc(
    @DocumentId val id: String = "",
    val userId: String = "",
    val dateIso: String = "",
    val monthKey: String = "",
    val yearKey: String = "",
    val activityType: String = ServiceActivityType.PREDICATION.labelFr,
    val minutes: Int = 60,
    val note: String = "",
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@IgnoreExtraProperties
data class ServiceMonthlyReportDoc(
    @DocumentId val id: String = "",
    val userId: String = "",
    val monthKey: String = "",
    val bibleStudiesCount: Int = 0,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@IgnoreExtraProperties
data class CommunityThemeDoc(
    @DocumentId val id: String = "",
    val authorId: String = "",
    val authorName: String = "",
    val title: String = "",
    val references: String = "",
    val material: String = "",
    val category: String = "",
    val targetAudience: String = "all",
    val status: String = "pending",
    val reviewedBy: String = "",
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

object FamilyProgramTailor {
    /**
     * Retourne les tranches d'âge ou catégories actives pour le foyer.
     */
    fun describeAgeBrackets(familyTypeCode: String, childrenAges: List<Int>): List<String> {
        val type = FamilyType.fromCode(familyTypeCode)
        return when (type) {
            FamilyType.SINGLE -> listOf("Célibataire")
            FamilyType.COUPLE -> listOf("Couple seul")
            FamilyType.COUPLE_WITH_CHILDREN, FamilyType.SINGLE_PARENT -> {
                val labels = mutableListOf<String>()
                if (childrenAges.any { it < 6 }) labels.add("Tout-petits (< 6 ans)")
                if (childrenAges.any { it in 6..11 }) labels.add("Enfants (6-11 ans)")
                if (childrenAges.any { it >= 12 }) labels.add("Ados (12+ ans)")
                if (labels.isEmpty()) labels.add("Vie de famille")
                labels
            }
        }
    }

    /**
     * Tronc commun de thèmes variés (Connaître Jéhovah, personnages bibliques,
     * qualités chrétiennes, création, espérance, ministère) toujours proposé quel que soit le profil
     * afin que le Culte familial reste riche et diversifié.
     */
    private val VARIED_CORE_SUGGESTIONS: List<StudyThemeIdea> by lazy {
        listOf(
            StudyThemeIdea(
                title = "Les noms et qualités de Jéhovah dans les Psaumes",
                references = "Ex 34:6, 7 ; Ps 83:18",
                category = "Connaître Jéhovah",
                materials = "Versets « Jéhovah » (p. 68) ; Étude perspicace : article « Jéhovah »",
                studyPlan = "① Lire Ex 34:6, 7 ; Ps 83:18. ② Examiner l'article « Jéhovah » dans Étude perspicace et les versets clés. ③ Appliquer : citer une qualité divine qui renforce ma confiance aujourd'hui.",
                bookSource = "Versets, Perspicace",
                sourceUrl = com.example.data.local.JwReferenceBooksCatalog.URL_INSIGHT,
                extraLinks = listOf(
                    com.example.data.local.StudyResourceLink(
                        "Étude perspicace : Jéhovah",
                        com.example.data.local.JwReferenceBooksCatalog.wolSearchUrl("Jéhovah qualités Étude perspicace")
                    ),
                    com.example.data.local.StudyResourceLink(
                        "Versets : Jéhovah",
                        com.example.data.local.JwReferenceBooksCatalog.jwSearchUrl("Versets pour la vie chrétienne Jéhovah")
                    )
                )
            ),
            StudyThemeIdea(
                title = "Imiter le courage de Daniel et de ses compagnons",
                references = "Dan 1:8 ; Dan 3:16-18",
                category = "Personnages bibliques",
                materials = "Daniel ch. 3 (« Quatre adolescents qui refusent de se souiller ») & ch. 5 ; Marche ch. 37-38",
                studyPlan = "① Lire Dan 1:8 ; 3:16-18. ② Examiner comment les 4 jeunes Hébreux sont restés fidèles sous la pression. ③ Appliquer : décider à l'avance de sa position face à un compromis.",
                bookSource = "Daniel, Marche",
                sourceUrl = com.example.data.local.JwReferenceBooksCatalog.URL_DANIEL,
                extraLinks = listOf(
                    com.example.data.local.StudyResourceLink(
                        "Prêtons attention à Daniel (jw.org)",
                        com.example.data.local.JwReferenceBooksCatalog.URL_DANIEL
                    ),
                    com.example.data.local.StudyResourceLink(
                        "Marche : Daniel & trois Hébreux",
                        com.example.data.local.JwReferenceBooksCatalog.jwSearchUrl("Marche courageusement Daniel")
                    )
                )
            ),
            StudyThemeIdea(
                title = "Observer la création pour fortifier notre foi",
                references = "Ps 104:24 ; Rom 1:20",
                category = "Création",
                materials = "Recherche de Dieu ch. 1 (« Pourquoi s'intéresser aux autres religions ? ») ; Index : rubrique « Création »",
                studyPlan = "① Lire Ps 104:24 ; Rom 1:20. ② Examiner des merveilles de la nature via l'Index et Recherche de Dieu. ③ Appliquer : exprimer sa gratitude au Créateur lors d'une sortie ou prière.",
                bookSource = "Recherche de Dieu, Index",
                sourceUrl = com.example.data.local.JwReferenceBooksCatalog.URL_MANKIND_SEARCH,
                extraLinks = listOf(
                    com.example.data.local.StudyResourceLink(
                        "Index : Création & merveilles",
                        com.example.data.local.JwReferenceBooksCatalog.wolSearchUrl("Création hasard ou conception")
                    ),
                    com.example.data.local.StudyResourceLink(
                        "L'humanité à la recherche de Dieu",
                        com.example.data.local.JwReferenceBooksCatalog.URL_MANKIND_SEARCH
                    )
                )
            ),
            StudyThemeIdea(
                title = "Cultiver la douceur et l'écoute bienveillante",
                references = "Prov 15:1 ; Jacq 1:19",
                category = "Qualité chrétienne",
                materials = "Versets « Douceur » (p. 47) & « Règlement des désaccords » (p. 115) ; Marche ch. 24 (Abigaïl)",
                studyPlan = "① Lire Pr 15:1 ; Jc 1:19. ② Examiner le tact d'Abigaïl et les versets sur la douceur. ③ Appliquer : pratiquer l'écoute active avant de répondre cette semaine.",
                bookSource = "Versets, Marche",
                sourceUrl = com.example.data.local.JwReferenceBooksCatalog.jwSearchUrl("Versets douceur Abigaïl"),
                extraLinks = listOf(
                    com.example.data.local.StudyResourceLink(
                        "Versets : Douceur & tact",
                        com.example.data.local.JwReferenceBooksCatalog.jwSearchUrl("Versets pour la vie chrétienne Douceur")
                    ),
                    com.example.data.local.StudyResourceLink(
                        "Marche ch. 24 : Abigaïl",
                        com.example.data.local.JwReferenceBooksCatalog.jwSearchUrl("Marche courageusement Abigaïl")
                    )
                )
            ),
            StudyThemeIdea(
                title = "Le monde nouveau et les promesses du Royaume",
                references = "És 65:17-25 ; Rév 21:3, 4",
                category = "Espérance",
                materials = "Isaïe II ch. 26 (« Jéhovah crée de nouveaux cieux et une nouvelle terre ») ; Royaume ch. 21-22",
                studyPlan = "① Lire És 65:17-25 ; Rév 21:3, 4. ② Examiner les chapitres finaux d'Isaïe II et du livre Royaume. ③ Appliquer : dire quelle promesse du Paradis aide à persévérer.",
                bookSource = "Isaïe II, Royaume",
                sourceUrl = com.example.data.local.JwReferenceBooksCatalog.URL_ISAIAH_II,
                extraLinks = listOf(
                    com.example.data.local.StudyResourceLink(
                        "Isaïe II (jw.org)",
                        com.example.data.local.JwReferenceBooksCatalog.URL_ISAIAH_II
                    ),
                    com.example.data.local.StudyResourceLink(
                        "Ch. 26 : Nouveaux cieux et nouvelle terre",
                        com.example.data.local.JwReferenceBooksCatalog.wolSearchUrl("Jéhovah crée de nouveaux cieux et une nouvelle terre")
                    )
                )
            ),
            StudyThemeIdea(
                title = "La foi de Ruth, d'Esther et d'Abigaïl",
                references = "Ruth 1:16 ; Esther 4:14",
                category = "Personnages bibliques",
                materials = "Foi ch. 4-5 (Ruth), ch. 9 (Abigaïl), ch. 15-16 (Esther) ; Étude perspicace : Ruth & Esther",
                studyPlan = "① Lire Rt 1:16 ; Est 4:14. ② Examiner comment chacune a agi avec loyauté et sagesse. ③ Appliquer : identifier une occasion de montrer fidélité et courage.",
                bookSource = "Foi, Perspicace",
                sourceUrl = com.example.data.local.JwReferenceBooksCatalog.URL_INSIGHT,
                extraLinks = listOf(
                    com.example.data.local.StudyResourceLink(
                        "Imitez leur foi : Ruth & Esther",
                        com.example.data.local.JwReferenceBooksCatalog.jwSearchUrl("Imitez leur foi Ruth Esther")
                    ),
                    com.example.data.local.StudyResourceLink(
                        "Perspicace : Esther & Ruth",
                        com.example.data.local.JwReferenceBooksCatalog.wolSearchUrl("Esther Ruth Étude perspicace")
                    )
                )
            ),
            StudyThemeIdea(
                title = "Préparer nos présentations et réponses aux réunions",
                references = "Héb 10:24, 25 ; Mat 28:19",
                category = "Recherche de vérité",
                materials = "Index des publications (WOL) : « Prédication », « Réunions » ; Royaume ch. 16-17",
                studyPlan = "① Lire Héb 10:24, 25 ; Mt 28:19. ② Examiner dans l'Index et Royaume comment préparer des réponses simples. ③ Appliquer : s'exercer à une courte présentation en famille.",
                bookSource = "Index, Royaume",
                sourceUrl = com.example.data.local.JwReferenceBooksCatalog.URL_INDEX,
                extraLinks = listOf(
                    com.example.data.local.StudyResourceLink(
                        "Index des publications (WOL)",
                        com.example.data.local.JwReferenceBooksCatalog.URL_INDEX
                    ),
                    com.example.data.local.StudyResourceLink(
                        "Royaume ch. 16-17 : Réunions",
                        com.example.data.local.JwReferenceBooksCatalog.jwSearchUrl("Le Royaume de Dieu en action réunions")
                    )
                )
            ),
            StudyThemeIdea(
                title = "Comment la Bible répond à l'anxiété quotidienne",
                references = "Mat 6:25-34 ; Phil 4:6, 7",
                category = "Qualité chrétienne",
                materials = "Versets « Inquiétude » (p. 65) ; Isaïe II ch. 2 (« Des paroles consolantes pour son peuple »)",
                studyPlan = "① Lire Mt 6:25-34 ; Ph 4:6, 7. ② Examiner les versets du thème « Inquiétude » et Isaïe 40. ③ Appliquer : confier chaque souci précis dans la prière.",
                bookSource = "Versets, Isaïe II",
                sourceUrl = com.example.data.local.JwReferenceBooksCatalog.URL_ISAIAH_II,
                extraLinks = listOf(
                    com.example.data.local.StudyResourceLink(
                        "Versets : Inquiétude",
                        com.example.data.local.JwReferenceBooksCatalog.jwSearchUrl("Versets pour la vie chrétienne Inquiétude")
                    ),
                    com.example.data.local.StudyResourceLink(
                        "Isaïe II ch. 2 : Consolation",
                        com.example.data.local.JwReferenceBooksCatalog.wolSearchUrl("Des paroles consolantes pour son peuple")
                    )
                )
            )
        )
    }

    /**
     * Génère une sélection toujours variée de thèmes pour le Culte familial, en combinant
     * des idées propres à la composition du foyer avec un socle diversifié de thèmes bibliques
     * et spirituels. Chaque proposition dispose de matières concrètes à examiner.
     */
    fun getTailoredSuggestions(
        familyTypeCode: String,
        childrenAges: List<Int>
    ): List<StudyThemeIdea> {
        val type = FamilyType.fromCode(familyTypeCode)
        val profileIdeas: List<StudyThemeIdea> = when (type) {
            FamilyType.SINGLE -> {
                com.example.data.local.StudyMaterialsCatalog
                    .entriesBySection(com.example.data.local.StudyCatalogSection.PERSONAL)
                    .take(6)
                    .map { it.toStudyThemeIdea().copy(category = "Célibataire") }
            }
            FamilyType.COUPLE -> {
                com.example.data.local.StudyMaterialsCatalog
                    .entriesBySection(com.example.data.local.StudyCatalogSection.COUPLE)
                    .map { it.toStudyThemeIdea().copy(category = "Couple seul") }
            }
            FamilyType.COUPLE_WITH_CHILDREN, FamilyType.SINGLE_PARENT -> {
                val items = mutableListOf<StudyThemeIdea>()
                val childrenEntries = com.example.data.local.StudyMaterialsCatalog
                    .entriesBySection(com.example.data.local.StudyCatalogSection.CHILDREN)
                val teenEntries = com.example.data.local.StudyMaterialsCatalog
                    .entriesBySection(com.example.data.local.StudyCatalogSection.TEENS)
                if (childrenAges.any { it < 6 }) {
                    items += childrenEntries.take(5).map {
                        it.toStudyThemeIdea().copy(category = "Tout-petits (< 6 ans)")
                    }
                }
                if (childrenAges.any { it in 6..11 }) {
                    items += childrenEntries.drop(5).take(6).map {
                        it.toStudyThemeIdea().copy(category = "Enfants (6-11 ans)")
                    }
                }
                if (childrenAges.any { it >= 12 }) {
                    items += teenEntries.map {
                        it.toStudyThemeIdea().copy(category = "Ados (12+ ans)")
                    }
                }
                if (items.isEmpty()) {
                    items += childrenEntries.take(5).map {
                        it.toStudyThemeIdea().copy(category = "Vie de famille")
                    }
                    items += teenEntries.take(3).map {
                        it.toStudyThemeIdea().copy(category = "Ados (12+ ans)")
                    }
                }
                items
            }
        }

        val difficultyAndLinksBonus = (
            com.example.data.local.StudyMaterialsCatalog
                .entriesBySection(com.example.data.local.StudyCatalogSection.DIFFICULTIES)
                .take(4) +
                com.example.data.local.JwReferenceBooksCatalog.ISAIAH_ENTRIES.take(3) +
                com.example.data.local.JwReferenceBooksCatalog.DANIEL_ENTRIES.take(2) +
                com.example.data.local.JwReferenceBooksCatalog.RELIGIONS_ENTRIES.take(2) +
                com.example.data.local.JwReferenceBooksCatalog.INSIGHT_INDEX_ENTRIES.take(2)
            ).map { entry ->
                entry.toStudyThemeIdea().copy(category = entry.resolveThemeCategory().labelFr)
            }

        // Alterne les suggestions propres au foyer avec le socle varié et les thèmes issus des 6 liens
        val enrichedProfileIdeas = profileIdeas.filter { it.materials.isNotBlank() }.distinctBy { it.title }
        val enrichedCore = (VARIED_CORE_SUGGESTIONS + difficultyAndLinksBonus)
            .filter { it.materials.isNotBlank() }
            .distinctBy { it.title }
        val mixed = mutableListOf<StudyThemeIdea>()
        val maxLen = maxOf(enrichedProfileIdeas.size, enrichedCore.size)
        for (i in 0 until maxLen) {
            if (i < enrichedProfileIdeas.size) mixed += enrichedProfileIdeas[i]
            if (i < enrichedCore.size) mixed += enrichedCore[i]
        }
        return mixed
            .filter { it.materials.isNotBlank() }
            .distinctBy { it.title }
    }

    fun matchesFamilyProfile(
        targetAudience: String,
        familyTypeCode: String,
        childrenAges: List<Int>
    ): Boolean {
        val type = FamilyType.fromCode(familyTypeCode)
        return when (targetAudience) {
            "all", "" -> true
            "single" -> type == FamilyType.SINGLE
            "couple" -> type == FamilyType.COUPLE || type == FamilyType.COUPLE_WITH_CHILDREN
            "couple_with_children", "single_parent", "family_kids" -> type.supportsChildren
            "kids_under_6" -> type.supportsChildren && childrenAges.any { it < 6 }
            "kids_6_11" -> type.supportsChildren && childrenAges.any { it in 6..11 }
            "teens_12_plus" -> type.supportsChildren && childrenAges.any { it >= 12 }
            else -> true
        }
    }

    fun filterAndSortCommunityThemes(
        themes: List<CommunityThemeDoc>,
        familyTypeCode: String,
        childrenAges: List<Int>,
        onlyMatching: Boolean
    ): List<CommunityThemeDoc> {
        val filtered = if (onlyMatching) {
            themes.filter { matchesFamilyProfile(it.targetAudience, familyTypeCode, childrenAges) }
        } else {
            themes
        }
        return filtered.sortedByDescending { doc ->
            when {
                doc.targetAudience == "all" || doc.targetAudience.isBlank() -> 1
                matchesFamilyProfile(doc.targetAudience, familyTypeCode, childrenAges) -> 2
                else -> 0
            }
        }
    }

    fun filterCuratedBankForFamily(
        bank: List<StudyThemeIdea>,
        familyTypeCode: String,
        childrenAges: List<Int>,
        onlyMatching: Boolean
    ): List<StudyThemeIdea> {
        val type = FamilyType.fromCode(familyTypeCode)
        fun isCompatible(idea: StudyThemeIdea): Boolean {
            if (idea.targetAudience != "all" && idea.targetAudience.isNotBlank()) {
                return matchesFamilyProfile(idea.targetAudience, familyTypeCode, childrenAges)
            }
            return when {
                idea.category == "Vie de couple" || idea.category.startsWith("Couple seul") ->
                    type == FamilyType.COUPLE || type == FamilyType.COUPLE_WITH_CHILDREN
                idea.category == "Vie de famille" ||
                    idea.category.startsWith("Avec enfants") ||
                    idea.category.startsWith("Avec adolescents") ->
                    type.supportsChildren
                else -> true
            }
        }

        val list = if (onlyMatching) bank.filter(::isCompatible) else bank
        return list.sortedByDescending { idea ->
            when {
                type.supportsChildren && (idea.category == "Vie de famille" || idea.category == "Vie de famille & Couple") -> 1
                type == FamilyType.COUPLE && (idea.category == "Vie de couple" || idea.category == "Couple seul") -> 1
                isCompatible(idea) -> 1
                else -> 0
            }
        }
    }
}
