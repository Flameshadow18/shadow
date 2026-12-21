package com.example.data.local

import com.example.i18n.AppDateLocalization
import com.example.i18n.AppLanguage
import com.example.i18n.LanguagePreferences
import com.example.i18n.StudyContentLocalization
import com.example.i18n.txt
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
) {
    fun localizedTitle(lang: AppLanguage = LanguagePreferences.currentLanguage): String =
        StudyContentLocalization.translateTheme(title, lang)

    fun localizedReferences(lang: AppLanguage = LanguagePreferences.currentLanguage): String =
        StudyContentLocalization.translateReferences(references, lang)

    fun localizedCategory(lang: AppLanguage = LanguagePreferences.currentLanguage): String =
        StudyContentLocalization.translateCategoryLabel(category, lang)

    fun localizedMaterials(lang: AppLanguage = LanguagePreferences.currentLanguage): String =
        StudyContentLocalization.translateMaterials(materials, lang)

    fun localizedStudyPlan(lang: AppLanguage = LanguagePreferences.currentLanguage): String =
        StudyContentLocalization.translateStudyPlan(studyPlan, lang)

    fun localizedBookSource(lang: AppLanguage = LanguagePreferences.currentLanguage): String =
        StudyContentLocalization.translateBookSource(bookSource, lang)

    fun localizedSourceUrl(lang: AppLanguage = LanguagePreferences.currentLanguage): String =
        AppDateLocalization.localizeUrl(sourceUrl, lang)

    fun localizedExtraLinks(lang: AppLanguage = LanguagePreferences.currentLanguage): List<StudyResourceLink> =
        extraLinks.map {
            StudyResourceLink(
                label = StudyContentLocalization.translateMaterials(it.label, lang),
                url = AppDateLocalization.localizeUrl(it.url, lang)
            )
        }
}

object StudyProgramSeedData {

    const val PROFILE_FAMILY = "family"
    const val PROFILE_PERSONAL = "personal"

    private val MONTH_SHORT_FR = listOf(
        "janv.", "févr.", "mars", "avr.", "mai", "juin",
        "juil.", "août", "sept.", "oct.", "nov.", "déc."
    )

    val CURATED_THEME_BANK: List<StudyThemeIdea> = emptyList()

    fun getMonthIndex(year: Int, monthZeroIndexed: Int): Int {
        val (baseYear, baseMonth) = UserSituationPreferences.getCurrentAnchorYearMonth()
        return (year - baseYear) * 12 + (monthZeroIndexed - baseMonth)
    }

    fun getYearMonthFromIndex(monthIndex: Int): Pair<Int, Int> {
        val (baseYear, baseMonth) = UserSituationPreferences.getCurrentAnchorYearMonth()
        val totalMonths = baseYear * 12 + baseMonth + monthIndex
        val year = Math.floorDiv(totalMonths, 12)
        val month = ((totalMonths % 12) + 12) % 12
        return year to month
    }

    fun getMonthLabel(
        year: Int,
        monthZeroIndexed: Int,
        lang: AppLanguage = LanguagePreferences.currentLanguage
    ): String {
        return AppDateLocalization.formatMonthYear(year, monthZeroIndexed, lang)
    }

    fun formatShortDateFr(monthZeroIndexed: Int, dayOfMonth: Int): String {
        val label = MONTH_SHORT_FR.getOrElse(monthZeroIndexed) { "" }
        return "$dayOfMonth $label"
    }

    /**
     * Génère des créneaux hebdomadaires vierges à partir de la semaine de lancement
     * jusqu'à la fin de l'horizon demandé (au moins 52 semaines / 1 an à venir),
     * sans aucune thématique pré-ajoutée.
     */
    fun generateSessionsForRange(
        profileType: String,
        startMonthIndex: Int = 0,
        endMonthIndex: Int = 12,
        minMondayIso: String = UserSituationPreferences.currentWeekMondayIso()
    ): List<StudySessionEntity> {
        val isoFmt = SimpleDateFormat("yyyy-MM-dd", Locale.US).apply {
            timeZone = TimeZone.getTimeZone("UTC")
        }

        val list = mutableListOf<StudySessionEntity>()
        for (mIdx in startMonthIndex..endMonthIndex) {
            val (year, month) = getYearMonthFromIndex(mIdx)
            val monthName = getMonthLabel(year, month)

            val cursorCal = Calendar.getInstance(TimeZone.getTimeZone("UTC")).apply {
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

            while (cursorCal.get(Calendar.MONTH) == month && cursorCal.get(Calendar.YEAR) == year) {
                val dayNum = cursorCal.get(Calendar.DAY_OF_MONTH)
                val weekOfMonth = ((dayNum - 1) / 7 + 1).coerceIn(1, 5)
                val mondayIso = isoFmt.format(cursorCal.time)

                if (minMondayIso.isBlank() || mondayIso >= minMondayIso) {
                    val shortDate = formatShortDateFr(month, dayNum)
                    list.add(
                        StudySessionEntity(
                            id = "${profileType}_${mIdx}_${weekOfMonth}",
                            profileType = profileType,
                            monthIndex = mIdx,
                            year = year,
                            month = month,
                            monthName = monthName,
                            week = weekOfMonth,
                            mondayDateIso = mondayIso,
                            mondayDateShortFr = shortDate,
                            objective = "",
                            theme = "",
                            references = "",
                            chosenArticle = "",
                            notes = "",
                            isCompleted = false,
                            isCustomTheme = false
                        )
                    )
                }
                cursorCal.add(Calendar.DAY_OF_YEAR, 7)
            }
        }
        return list
    }

    fun getInitialSeedThemeTitlesNormalized(): Set<String> = emptySet()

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

