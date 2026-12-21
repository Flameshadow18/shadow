package com.example.data.local

import android.content.Context
import com.example.i18n.AppDateLocalization
import com.example.i18n.AppLanguage
import com.example.i18n.LanguagePreferences
import com.example.i18n.txt
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Locale

data class UserSituationConfig(
    val launchWeekMondayIso: String,
    val launchBaseYear: Int,
    val launchBaseMonthZero: Int,
    val familyWorshipDayOfWeek: Int = Calendar.SUNDAY,
    val familySessionDurationMinutes: Int = 60,
    val familyFocusTopics: String = "",
    val personalSessionDurationMinutes: Int = 60,
    val personalFocusTopics: String = ""
)

/**
 * Préférences locales des 4 situations de l'utilisateur et ancrage sur la semaine de lancement :
 * 1. Culte familial (jour habituel, durée, axes d'étude)
 * 2. Étude individuelle (durée cible, besoins / sujets personnels)
 * 3. Lecture de la Bible (stockée dans BiblePlanPreferences)
 * 4. Service (stocké dans UserProfileDoc.serviceProfile)
 */
object UserSituationPreferences {

    private const val PREFS_NAME = "user_situation_prefs"
    private const val KEY_LAUNCH_MONDAY_ISO = "launch_week_monday_iso"
    private const val KEY_LAUNCH_BASE_YEAR = "launch_base_year"
    private const val KEY_LAUNCH_BASE_MONTH = "launch_base_month"
    private const val KEY_LEGACY_CLEANUP_DONE = "legacy_preseeded_cleanup_v10_done"

    private const val KEY_FAMILY_WORSHIP_DAY = "family_worship_day_of_week"
    private const val KEY_FAMILY_DURATION = "family_session_duration_min"
    private const val KEY_FAMILY_FOCUS = "family_focus_topics"

    private const val KEY_PERSONAL_DURATION = "personal_session_duration_min"
    private const val KEY_PERSONAL_FOCUS = "personal_focus_topics"

    private val _revision = MutableStateFlow(0L)
    val revision: StateFlow<Long> = _revision.asStateFlow()

    @Volatile
    private var overrideAnchorYearMonth: Pair<Int, Int>? = null

    @Volatile
    private var overrideLaunchMondayIso: String? = null

    private fun isoFormat(): SimpleDateFormat =
        SimpleDateFormat("yyyy-MM-dd", Locale.US)

    /**
     * Retourne le lundi (00:00) de la semaine contenant [timeMillis].
     */
    fun mondayCalendarFor(timeMillis: Long = System.currentTimeMillis()): Calendar {
        return Calendar.getInstance().apply {
            timeInMillis = timeMillis
            firstDayOfWeek = Calendar.MONDAY
            set(Calendar.HOUR_OF_DAY, 0)
            set(Calendar.MINUTE, 0)
            set(Calendar.SECOND, 0)
            set(Calendar.MILLISECOND, 0)
            val dow = get(Calendar.DAY_OF_WEEK)
            val diffToMonday = when (dow) {
                Calendar.MONDAY -> 0
                Calendar.TUESDAY -> -1
                Calendar.WEDNESDAY -> -2
                Calendar.THURSDAY -> -3
                Calendar.FRIDAY -> -4
                Calendar.SATURDAY -> -5
                Calendar.SUNDAY -> -6
                else -> 0
            }
            add(Calendar.DAY_OF_YEAR, diffToMonday)
        }
    }

    fun currentWeekMondayIso(nowMillis: Long = System.currentTimeMillis()): String {
        val override = overrideLaunchMondayIso
        if (!override.isNullOrBlank()) return override
        return isoFormat().format(mondayCalendarFor(nowMillis).time)
    }

    fun currentWeekMondayMillis(nowMillis: Long = System.currentTimeMillis()): Long =
        mondayCalendarFor(nowMillis).timeInMillis

    fun getCurrentAnchorYearMonth(nowMillis: Long = System.currentTimeMillis()): Pair<Int, Int> {
        overrideAnchorYearMonth?.let { return it }
        val mondayCal = mondayCalendarFor(nowMillis)
        return mondayCal.get(Calendar.YEAR) to mondayCal.get(Calendar.MONTH)
    }

    fun ensureLaunchAnchorInitialized(
        context: Context,
        nowMillis: Long = System.currentTimeMillis()
    ): UserSituationConfig {
        val prefs = context.applicationContext.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        val mondayCal = mondayCalendarFor(nowMillis)
        val defaultIso = isoFormat().format(mondayCal.time)
        val defaultYear = mondayCal.get(Calendar.YEAR)
        val defaultMonth = mondayCal.get(Calendar.MONTH)

        val storedIso = prefs.getString(KEY_LAUNCH_MONDAY_ISO, null)
        if (storedIso.isNullOrBlank()) {
            prefs.edit()
                .putString(KEY_LAUNCH_MONDAY_ISO, defaultIso)
                .putInt(KEY_LAUNCH_BASE_YEAR, defaultYear)
                .putInt(KEY_LAUNCH_BASE_MONTH, defaultMonth)
                .apply()
        }
        return loadConfig(context, nowMillis)
    }

    /**
     * Réaligne l'ancre sur la semaine courante (utile si la semaine actuelle a dépassé une ancienne semaine).
     */
    fun refreshLaunchWeekToCurrent(
        context: Context,
        nowMillis: Long = System.currentTimeMillis()
    ) {
        val mondayCal = mondayCalendarFor(nowMillis)
        val iso = isoFormat().format(mondayCal.time)
        val y = mondayCal.get(Calendar.YEAR)
        val m = mondayCal.get(Calendar.MONTH)
        val prefs = context.applicationContext.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        prefs.edit()
            .putString(KEY_LAUNCH_MONDAY_ISO, iso)
            .putInt(KEY_LAUNCH_BASE_YEAR, y)
            .putInt(KEY_LAUNCH_BASE_MONTH, m)
            .apply()
        _revision.update { it + 1L }
    }

    fun loadConfig(
        context: Context,
        nowMillis: Long = System.currentTimeMillis()
    ): UserSituationConfig {
        val prefs = context.applicationContext.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        val mondayCal = mondayCalendarFor(nowMillis)
        val fallbackIso = overrideLaunchMondayIso ?: isoFormat().format(mondayCal.time)
        val fallbackYearMonth = overrideAnchorYearMonth ?: (mondayCal.get(Calendar.YEAR) to mondayCal.get(Calendar.MONTH))

        val launchIso = prefs.getString(KEY_LAUNCH_MONDAY_ISO, null).takeUnless { it.isNullOrBlank() } ?: fallbackIso
        val baseYear = if (prefs.contains(KEY_LAUNCH_BASE_YEAR)) prefs.getInt(KEY_LAUNCH_BASE_YEAR, fallbackYearMonth.first) else fallbackYearMonth.first
        val baseMonth = if (prefs.contains(KEY_LAUNCH_BASE_MONTH)) prefs.getInt(KEY_LAUNCH_BASE_MONTH, fallbackYearMonth.second) else fallbackYearMonth.second

        return UserSituationConfig(
            launchWeekMondayIso = launchIso,
            launchBaseYear = baseYear,
            launchBaseMonthZero = baseMonth,
            familyWorshipDayOfWeek = prefs.getInt(KEY_FAMILY_WORSHIP_DAY, Calendar.SUNDAY),
            familySessionDurationMinutes = prefs.getInt(KEY_FAMILY_DURATION, 60).coerceIn(30, 180),
            familyFocusTopics = prefs.getString(KEY_FAMILY_FOCUS, "") ?: "",
            personalSessionDurationMinutes = prefs.getInt(KEY_PERSONAL_DURATION, 60).coerceIn(30, 180),
            personalFocusTopics = prefs.getString(KEY_PERSONAL_FOCUS, "") ?: ""
        )
    }

    fun saveFamilyPreferences(
        context: Context,
        worshipDayOfWeek: Int,
        durationMinutes: Int,
        focusTopics: String
    ) {
        val prefs = context.applicationContext.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        prefs.edit()
            .putInt(KEY_FAMILY_WORSHIP_DAY, worshipDayOfWeek)
            .putInt(KEY_FAMILY_DURATION, durationMinutes.coerceIn(30, 180))
            .putString(KEY_FAMILY_FOCUS, focusTopics.trim())
            .apply()
        _revision.update { it + 1L }
    }

    fun savePersonalPreferences(
        context: Context,
        durationMinutes: Int,
        focusTopics: String
    ) {
        val prefs = context.applicationContext.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        prefs.edit()
            .putInt(KEY_PERSONAL_DURATION, durationMinutes.coerceIn(30, 180))
            .putString(KEY_PERSONAL_FOCUS, focusTopics.trim())
            .apply()
        _revision.update { it + 1L }
    }

    fun isLegacyCleanupDone(context: Context): Boolean {
        val prefs = context.applicationContext.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        return prefs.getBoolean(KEY_LEGACY_CLEANUP_DONE, false)
    }

    fun markLegacyCleanupDone(context: Context, done: Boolean = true) {
        val prefs = context.applicationContext.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        prefs.edit().putBoolean(KEY_LEGACY_CLEANUP_DONE, done).apply()
    }

    fun localizedDayOfWeekLabel(
        dayOfWeek: Int,
        lang: AppLanguage = LanguagePreferences.currentLanguage
    ): String = when (dayOfWeek) {
        Calendar.MONDAY -> txt("Lundi", "Monday", "Lunes", lang)
        Calendar.TUESDAY -> txt("Mardi", "Tuesday", "Martes", lang)
        Calendar.WEDNESDAY -> txt("Mercredi", "Wednesday", "Miércoles", lang)
        Calendar.THURSDAY -> txt("Jeudi", "Thursday", "Jueves", lang)
        Calendar.FRIDAY -> txt("Vendredi", "Friday", "Viernes", lang)
        Calendar.SATURDAY -> txt("Samedi", "Saturday", "Sábado", lang)
        else -> txt("Dimanche", "Sunday", "Domingo", lang)
    }

    fun setTestOverrides(baseYear: Int?, baseMonthZero: Int?, launchMondayIso: String?) {
        overrideAnchorYearMonth = if (baseYear != null && baseMonthZero != null) baseYear to baseMonthZero else null
        overrideLaunchMondayIso = launchMondayIso
        _revision.update { it + 1L }
    }
}
