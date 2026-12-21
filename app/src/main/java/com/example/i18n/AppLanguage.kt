package com.example.i18n

import android.content.Context
import android.net.Uri
import androidx.compose.runtime.Composable
import androidx.compose.runtime.ReadOnlyComposable
import androidx.compose.runtime.staticCompositionLocalOf
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Locale
import java.util.TimeZone

enum class AppLanguage(
    val code: String,
    val label: String,
    val shortCode: String,
    val flagEmoji: String,
    val locale: Locale,
    val jwBaseUrl: String,
    val wolHomeUrl: String,
    val wolSearchBase: String,
    val jwSearchBase: String
) {
    FRENCH(
        code = "fr",
        label = "Français",
        shortCode = "FR",
        flagEmoji = "\uD83C\uDDEB\uD83C\uDDF7",
        locale = Locale.FRENCH,
        jwBaseUrl = "https://www.jw.org/fr",
        wolHomeUrl = "https://wol.jw.org/fr/wol/h/r30/lp-f",
        wolSearchBase = "https://wol.jw.org/fr/wol/s/r30/lp-f",
        jwSearchBase = "https://www.jw.org/fr/recherche/"
    ),
    ENGLISH(
        code = "en",
        label = "English",
        shortCode = "EN",
        flagEmoji = "\uD83C\uDDEC\uD83C\uDDE7",
        locale = Locale.ENGLISH,
        jwBaseUrl = "https://www.jw.org/en",
        wolHomeUrl = "https://wol.jw.org/en/wol/h/r1/lp-e",
        wolSearchBase = "https://wol.jw.org/en/wol/s/r1/lp-e",
        jwSearchBase = "https://www.jw.org/en/search/"
    ),
    SPANISH(
        code = "es",
        label = "Español",
        shortCode = "ES",
        flagEmoji = "\uD83C\uDDEA\uD83C\uDDF8",
        locale = Locale.forLanguageTag("es"),
        jwBaseUrl = "https://www.jw.org/es",
        wolHomeUrl = "https://wol.jw.org/es/wol/h/r4/lp-s",
        wolSearchBase = "https://wol.jw.org/es/wol/s/r4/lp-s",
        jwSearchBase = "https://www.jw.org/es/busqueda/"
    );

    companion object {
        fun fromCode(code: String?): AppLanguage =
            entries.firstOrNull { it.code.equals(code?.trim(), ignoreCase = true) } ?: FRENCH
    }
}

object LanguagePreferences {
    private const val PREFS_NAME = "app_language_prefs"
    private const val KEY_LANGUAGE = "app_language_code"

    private val _languageFlow = MutableStateFlow(AppLanguage.FRENCH)
    val languageFlow: StateFlow<AppLanguage> = _languageFlow.asStateFlow()

    val currentLanguage: AppLanguage
        get() = _languageFlow.value

    fun getLanguage(context: Context): AppLanguage {
        val prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        val stored = prefs.getString(KEY_LANGUAGE, null)
        val loaded = AppLanguage.fromCode(stored)
        if (_languageFlow.value != loaded) {
            _languageFlow.value = loaded
        }
        return loaded
    }

    fun setLanguage(context: Context, language: AppLanguage) {
        val prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        prefs.edit().putString(KEY_LANGUAGE, language.code).apply()
        _languageFlow.value = language
    }
}

val LocalAppLanguage = staticCompositionLocalOf { AppLanguage.FRENCH }

@Composable
@ReadOnlyComposable
fun L(fr: String, en: String, es: String): String {
    return when (LocalAppLanguage.current) {
        AppLanguage.FRENCH -> fr
        AppLanguage.ENGLISH -> en
        AppLanguage.SPANISH -> es
    }
}

fun txt(
    fr: String,
    en: String,
    es: String,
    lang: AppLanguage = LanguagePreferences.currentLanguage
): String {
    return when (lang) {
        AppLanguage.FRENCH -> fr
        AppLanguage.ENGLISH -> en
        AppLanguage.SPANISH -> es
    }
}

object AppDateLocalization {
    private val MONTHS_FR = listOf(
        "Janvier", "Février", "Mars", "Avril", "Mai", "Juin",
        "Juillet", "Août", "Septembre", "Octobre", "Novembre", "Décembre"
    )
    private val MONTHS_EN = listOf(
        "January", "February", "March", "April", "May", "June",
        "July", "August", "September", "October", "November", "December"
    )
    private val MONTHS_ES = listOf(
        "Enero", "Febrero", "Marzo", "Abril", "Mayo", "Junio",
        "Julio", "Agosto", "Septiembre", "Octubre", "Noviembre", "Diciembre"
    )

    private val MONTHS_SHORT_FR = listOf(
        "janv.", "févr.", "mars", "avr.", "mai", "juin",
        "juil.", "août", "sept.", "oct.", "nov.", "déc."
    )
    private val MONTHS_SHORT_EN = listOf(
        "Jan", "Feb", "Mar", "Apr", "May", "Jun",
        "Jul", "Aug", "Sep", "Oct", "Nov", "Dec"
    )
    private val MONTHS_SHORT_ES = listOf(
        "ene", "feb", "mar", "abr", "may", "jun",
        "jul", "ago", "sep", "oct", "nov", "dic"
    )

    private val WEEKDAYS_MON_FIRST_FR = listOf("Lun", "Mar", "Mer", "Jeu", "Ven", "Sam", "Dim")
    private val WEEKDAYS_MON_FIRST_EN = listOf("Mon", "Tue", "Wed", "Thu", "Fri", "Sat", "Sun")
    private val WEEKDAYS_MON_FIRST_ES = listOf("Lun", "Mar", "Mié", "Jue", "Vie", "Sáb", "Dom")

    private val WEEKDAYS_SUN_FIRST_FR = listOf("Dim", "Lun", "Mar", "Mer", "Jeu", "Ven", "Sam")
    private val WEEKDAYS_SUN_FIRST_EN = listOf("Sun", "Mon", "Tue", "Wed", "Thu", "Fri", "Sat")
    private val WEEKDAYS_SUN_FIRST_ES = listOf("Dom", "Lun", "Mar", "Mié", "Jue", "Vie", "Sáb")

    fun monthName(monthZeroIndexed: Int, lang: AppLanguage = LanguagePreferences.currentLanguage): String {
        val idx = ((monthZeroIndexed % 12) + 12) % 12
        return when (lang) {
            AppLanguage.FRENCH -> MONTHS_FR[idx]
            AppLanguage.ENGLISH -> MONTHS_EN[idx]
            AppLanguage.SPANISH -> MONTHS_ES[idx]
        }
    }

    fun monthShort(monthZeroIndexed: Int, lang: AppLanguage = LanguagePreferences.currentLanguage): String {
        val idx = ((monthZeroIndexed % 12) + 12) % 12
        return when (lang) {
            AppLanguage.FRENCH -> MONTHS_SHORT_FR[idx]
            AppLanguage.ENGLISH -> MONTHS_SHORT_EN[idx]
            AppLanguage.SPANISH -> MONTHS_SHORT_ES[idx]
        }
    }

    fun formatMonthYear(
        year: Int,
        monthZeroIndexed: Int,
        lang: AppLanguage = LanguagePreferences.currentLanguage
    ): String {
        return "${monthName(monthZeroIndexed, lang)} $year"
    }

    fun formatMonthKey(monthKey: String, lang: AppLanguage = LanguagePreferences.currentLanguage): String {
        val parts = monthKey.split("-")
        if (parts.size != 2) return monthKey
        val year = parts[0].toIntOrNull() ?: return monthKey
        val monthOneBased = parts[1].toIntOrNull() ?: return monthKey
        if (monthOneBased !in 1..12) return monthKey
        return formatMonthYear(year, monthOneBased - 1, lang)
    }

    fun formatMonthKeyShort(monthKey: String, lang: AppLanguage = LanguagePreferences.currentLanguage): String {
        val parts = monthKey.split("-")
        if (parts.size != 2) return monthKey
        val monthOneBased = parts[1].toIntOrNull() ?: return monthKey
        if (monthOneBased !in 1..12) return monthKey
        return monthShort(monthOneBased - 1, lang)
    }

    fun weekdayHeadersMonFirst(lang: AppLanguage = LanguagePreferences.currentLanguage): List<String> =
        when (lang) {
            AppLanguage.FRENCH -> WEEKDAYS_MON_FIRST_FR
            AppLanguage.ENGLISH -> WEEKDAYS_MON_FIRST_EN
            AppLanguage.SPANISH -> WEEKDAYS_MON_FIRST_ES
        }

    fun weekdayHeadersSunFirst(lang: AppLanguage = LanguagePreferences.currentLanguage): List<String> =
        when (lang) {
            AppLanguage.FRENCH -> WEEKDAYS_SUN_FIRST_FR
            AppLanguage.ENGLISH -> WEEKDAYS_SUN_FIRST_EN
            AppLanguage.SPANISH -> WEEKDAYS_SUN_FIRST_ES
        }

    fun formatShortDateFromIso(
        isoDate: String,
        fallback: String = isoDate,
        lang: AppLanguage = LanguagePreferences.currentLanguage
    ): String {
        val parts = isoDate.trim().split("-")
        if (parts.size != 3) return fallback
        val month = parts[1].toIntOrNull() ?: return fallback
        val day = parts[2].toIntOrNull() ?: return fallback
        if (month !in 1..12) return fallback
        val shortM = monthShort(month - 1, lang)
        return when (lang) {
            AppLanguage.ENGLISH -> "$shortM $day"
            else -> "$day $shortM"
        }
    }

    fun formatDayMonthYearMillis(
        timeMillis: Long,
        lang: AppLanguage = LanguagePreferences.currentLanguage
    ): String {
        val cal = Calendar.getInstance().apply { timeInMillis = timeMillis }
        val day = cal.get(Calendar.DAY_OF_MONTH)
        val month = cal.get(Calendar.MONTH)
        val year = cal.get(Calendar.YEAR)
        return when (lang) {
            AppLanguage.ENGLISH -> "${monthShort(month, lang)} $day, $year"
            AppLanguage.SPANISH -> "$day ${monthShort(month, lang)} $year"
            AppLanguage.FRENCH -> "$day ${monthShort(month, lang)} $year"
        }
    }

    fun formatIsoDateNice(
        isoDate: String,
        lang: AppLanguage = LanguagePreferences.currentLanguage
    ): String {
        val parts = isoDate.trim().split("-")
        if (parts.size != 3) return isoDate
        val y = parts[0].toIntOrNull() ?: return isoDate
        val m = parts[1].toIntOrNull() ?: return isoDate
        val d = parts[2].toIntOrNull() ?: return isoDate
        if (m !in 1..12) return isoDate
        return when (lang) {
            AppLanguage.ENGLISH -> "${monthShort(m - 1, lang)} $d, $y"
            AppLanguage.SPANISH -> "$d ${monthShort(m - 1, lang)} $y"
            AppLanguage.FRENCH -> "$d ${monthShort(m - 1, lang)} $y"
        }
    }

    fun formatFullDateWithWeekday(
        timeMillis: Long,
        lang: AppLanguage = LanguagePreferences.currentLanguage
    ): String {
        val pattern = when (lang) {
            AppLanguage.FRENCH -> "EEEE d MMMM yyyy"
            AppLanguage.ENGLISH -> "EEEE, MMMM d, yyyy"
            AppLanguage.SPANISH -> "EEEE, d 'de' MMMM 'de' yyyy"
        }
        return SimpleDateFormat(pattern, lang.locale).format(timeMillis)
    }

    fun formatExportTimestamp(
        timeMillis: Long = System.currentTimeMillis(),
        lang: AppLanguage = LanguagePreferences.currentLanguage
    ): String {
        val pattern = when (lang) {
            AppLanguage.FRENCH -> "dd MMMM yyyy 'à' HH:mm"
            AppLanguage.ENGLISH -> "MMMM d, yyyy 'at' HH:mm"
            AppLanguage.SPANISH -> "d 'de' MMMM 'de' yyyy 'a las' HH:mm"
        }
        return SimpleDateFormat(pattern, lang.locale).format(timeMillis)
    }

    fun formatMinutesAsHoursMinutes(
        totalMinutes: Int,
        lang: AppLanguage = LanguagePreferences.currentLanguage
    ): String {
        val safe = totalMinutes.coerceAtLeast(0)
        val hours = safe / 60
        val mins = safe % 60
        return when {
            hours == 0 -> txt("${mins} min", "${mins}m", "${mins} min", lang)
            mins == 0 -> "${hours}h"
            else -> "${hours}h ${mins.toString().padStart(2, '0')}"
        }
    }

    fun formatStudyDurationMinutes(
        minutes: Int,
        lang: AppLanguage = LanguagePreferences.currentLanguage
    ): String {
        val safe = minutes.coerceAtLeast(60)
        val h = safe / 60
        val m = safe % 60
        return if (m == 0) {
            "${h}h00"
        } else {
            "${h}h${m.toString().padStart(2, '0')}"
        }
    }

    fun localizeUrl(url: String, lang: AppLanguage = LanguagePreferences.currentLanguage): String {
        val trimmed = url.trim()
        if (trimmed.isEmpty() || lang == AppLanguage.FRENCH) return trimmed
        return when {
            trimmed.startsWith("https://wol.jw.org/fr/wol/s/r30/lp-f") ->
                trimmed.replaceFirst("https://wol.jw.org/fr/wol/s/r30/lp-f", lang.wolSearchBase)
            trimmed.startsWith("https://wol.jw.org/fr/wol/h/r30/lp-f") ->
                trimmed.replaceFirst("https://wol.jw.org/fr/wol/h/r30/lp-f", lang.wolHomeUrl)
            trimmed.startsWith("https://www.jw.org/fr/recherche/") ->
                trimmed.replaceFirst("https://www.jw.org/fr/recherche/", lang.jwSearchBase)
            trimmed == "https://www.jw.org/fr" || trimmed == "https://www.jw.org/fr/" ->
                lang.jwBaseUrl
            trimmed.startsWith("https://wol.jw.org/fr/") && trimmed.contains("index") ->
                when (lang) {
                    AppLanguage.ENGLISH -> "https://wol.jw.org/en/wol/library/r1/lp-e/all-publications/indexes"
                    AppLanguage.SPANISH -> "https://wol.jw.org/es/wol/library/r4/lp-s/todas-las-publicaciones/%C3%ADndices"
                    AppLanguage.FRENCH -> trimmed
                }
            trimmed.startsWith("https://wol.jw.org/fr/") ->
                when (lang) {
                    AppLanguage.ENGLISH -> "https://wol.jw.org/en/wol/library/r1/lp-e/all-publications/insight"
                    AppLanguage.SPANISH -> "https://wol.jw.org/es/wol/library/r4/lp-s/todas-las-publicaciones/perspicacia"
                    AppLanguage.FRENCH -> trimmed
                }
            trimmed.startsWith("https://www.jw.org/fr/") -> {
                val decodedTitle = Uri.decode(trimmed.substringAfter("/livres/", "").trim('/'))
                if (decodedTitle.isNotBlank()) {
                    "${lang.jwSearchBase}?q=${Uri.encode(decodedTitle.replace('-', ' '))}"
                } else {
                    lang.jwBaseUrl
                }
            }
            else -> trimmed
        }
    }
}
