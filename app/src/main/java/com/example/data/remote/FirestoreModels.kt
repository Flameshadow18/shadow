package com.example.data.remote

import com.example.data.local.StudyThemeIdea
import com.example.i18n.AppLanguage
import com.example.i18n.LanguagePreferences
import com.example.i18n.txt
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

    fun localizedLabel(lang: AppLanguage = LanguagePreferences.currentLanguage): String = when (this) {
        SINGLE -> txt("Célibataire", "Single", "Soltero/a", lang)
        COUPLE -> txt("Couple seul", "Couple", "Pareja sin hijos", lang)
        COUPLE_WITH_CHILDREN -> txt("Couple avec enfant(s)", "Couple with child(ren)", "Pareja con hijos", lang)
        SINGLE_PARENT -> txt("Parent seul avec enfant(s)", "Single parent with child(ren)", "Padre/madre solo con hijos", lang)
    }

    fun localizedSubtitle(lang: AppLanguage = LanguagePreferences.currentLanguage): String = when (this) {
        SINGLE -> txt(
            subtitleFr,
            "Enriches the varied program with ideas for spiritual growth and ministry",
            "Enriquece el programa con ideas para el crecimiento espiritual y el servicio",
            lang
        )
        COUPLE -> txt(
            subtitleFr,
            "Enriches the varied program with ideas for marital unity and shared goals",
            "Enriquece el programa con ideas sobre la unidad conyugal y metas juntos",
            lang
        )
        COUPLE_WITH_CHILDREN -> txt(
            subtitleFr,
            "Complements varied Bible topics with activities adapted to your children's ages",
            "Completa los temas bíblicos con talleres adaptados a la edad de sus hijos",
            lang
        )
        SINGLE_PARENT -> txt(
            subtitleFr,
            "Complements varied Bible topics with practical ideas for your children's ages",
            "Completa los temas bíblicos con ideas prácticas según la edad de sus hijos",
            lang
        )
    }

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
    );

    fun localizedLabel(lang: AppLanguage = LanguagePreferences.currentLanguage): String = when (this) {
        PUBLISHER -> txt("Proclamateur", "Publisher", "Publicador", lang)
        AUXILIARY_PIONEER -> txt("Pionnier auxiliaire", "Auxiliary Pioneer", "Precursor auxiliar", lang)
        REGULAR_PIONEER -> txt("Pionnier permanent", "Regular Pioneer", "Precursor regular", lang)
        SPECIAL_PIONEER -> txt("Pionnier spécial", "Special Pioneer", "Precursor especial", lang)
        MISSIONARY -> txt("Missionnaire", "Missionary", "Misionero", lang)
    }

    fun localizedDescription(lang: AppLanguage = LanguagePreferences.currentLanguage): String = when (this) {
        PUBLISHER -> txt(
            descriptionFr,
            "Flexible tracking without a fixed monthly or annual hour goal",
            "Seguimiento libre sin meta mensual ni anual fija de horas",
            lang
        )
        AUXILIARY_PIONEER -> txt(
            descriptionFr,
            "Monthly goal of your choice (15h or 30h), no annual goal",
            "Compromiso mensual a elegir (15h o 30h), sin meta anual",
            lang
        )
        REGULAR_PIONEER -> txt(
            descriptionFr,
            "50h per month, or 600h calculated automatically over the year",
            "50h al mes, es decir 600h calculadas automáticamente al año",
            lang
        )
        SPECIAL_PIONEER -> txt(
            descriptionFr,
            "90h or 100h per month (1,080h or 1,200h per year)",
            "90h o 100h al mes (1.080h o 1.200h al año)",
            lang
        )
        MISSIONARY -> txt(
            descriptionFr,
            "90h or 100h per month (1,080h or 1,200h per year)",
            "90h o 100h al mes (1.080h o 1.200h al año)",
            lang
        )
    }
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

    fun localizedLabel(lang: AppLanguage = LanguagePreferences.currentLanguage): String = when (this) {
        PUBLISHER -> txt("Proclamateur", "Publisher", "Publicador", lang)
        AUX_15 -> txt("Pionnier auxiliaire (15h)", "Auxiliary Pioneer (15h)", "Precursor auxiliar (15h)", lang)
        AUX_30 -> txt("Pionnier auxiliaire (30h)", "Auxiliary Pioneer (30h)", "Precursor auxiliar (30h)", lang)
        REGULAR_50 -> txt("Pionnier permanent (50h)", "Regular Pioneer (50h)", "Precursor regular (50h)", lang)
        SPECIAL_90 -> txt("Pionnier spécial (90h)", "Special Pioneer (90h)", "Precursor especial (90h)", lang)
        SPECIAL_100 -> txt("Pionnier spécial (100h)", "Special Pioneer (100h)", "Precursor especial (100h)", lang)
        MISSIONARY_90 -> txt("Missionnaire (90h)", "Missionary (90h)", "Misionero (90h)", lang)
        MISSIONARY_100 -> txt("Missionnaire (100h)", "Missionary (100h)", "Misionero (100h)", lang)
    }

    fun localizedIndicativeWeeklyLabel(lang: AppLanguage = LanguagePreferences.currentLanguage): String =
        when (monthlyGoalHours) {
            0 -> txt("Rythme libre", "Flexible pace", "Ritmo libre", lang)
            15 -> txt("~3h 30 / sem.", "~3h 30 / wk", "~3h 30 / sem.", lang)
            30 -> txt("~7h / sem.", "~7h / wk", "~7h / sem.", lang)
            50 -> txt("~11h 30 / sem.", "~11h 30 / wk", "~11h 30 / sem.", lang)
            90 -> txt("~21h / sem.", "~21h / wk", "~21h / sem.", lang)
            100 -> txt("~23h 15 / sem.", "~23h 15 / wk", "~23h 15 / sem.", lang)
            else -> txt(
                "~${(monthlyGoalHours / 4.33).toInt()}h / sem.",
                "~${(monthlyGoalHours / 4.33).toInt()}h / wk",
                "~${(monthlyGoalHours / 4.33).toInt()}h / sem.",
                lang
            )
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

    fun localizedLabel(lang: AppLanguage = LanguagePreferences.currentLanguage): String = when (this) {
        PREDICATION -> txt("Prédication", "Ministry", "Predicación", lang)
        CLH -> txt("CLH", "HLC", "CEH", lang)
        LDC -> "LDC"
        FORMATION -> txt("Formation", "Training", "Capacitación", lang)
        AUTRES -> txt("Autres", "Other", "Otros", lang)
    }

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
    fun describeAgeBrackets(
        familyTypeCode: String,
        childrenAges: List<Int>,
        lang: AppLanguage = LanguagePreferences.currentLanguage
    ): List<String> {
        val type = FamilyType.fromCode(familyTypeCode)
        return when (type) {
            FamilyType.SINGLE -> listOf(txt("Célibataire", "Single", "Soltero/a", lang))
            FamilyType.COUPLE -> listOf(txt("Couple seul", "Couple", "Pareja sin hijos", lang))
            FamilyType.COUPLE_WITH_CHILDREN, FamilyType.SINGLE_PARENT -> {
                val labels = mutableListOf<String>()
                if (childrenAges.any { it < 6 }) labels.add(txt("Tout-petits (< 6 ans)", "Toddlers (< 6 yrs)", "Pequeños (< 6 años)", lang))
                if (childrenAges.any { it in 6..11 }) labels.add(txt("Enfants (6-11 ans)", "Children (6-11 yrs)", "Niños (6-11 años)", lang))
                if (childrenAges.any { it >= 12 }) labels.add(txt("Ados (12+ ans)", "Teens (12+ yrs)", "Jóvenes (12+ años)", lang))
                if (labels.isEmpty()) labels.add(txt("Vie de famille", "Family life", "Vida de familia", lang))
                labels
            }
        }
    }

    /**
     * Toutes les thématiques pré-ajoutées ont été supprimées :
     * chaque utilisateur génère son programme sur mesure avec l'outil IA ou selon ses besoins.
     */
    fun getTailoredSuggestions(
        familyTypeCode: String,
        childrenAges: List<Int>
    ): List<StudyThemeIdea> = emptyList()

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
