package com.example.ui.service

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.example.data.local.ServiceReportDraftEntity
import com.example.data.remote.ServiceActivityType
import com.example.data.remote.ServiceLogDoc
import com.example.data.remote.ServiceProfile
import com.example.data.repository.FamilyAndCommunityRepository
import com.example.data.repository.ServiceReportRepository
import com.example.i18n.AppDateLocalization
import com.example.i18n.AppLanguage
import com.example.i18n.LanguagePreferences
import com.example.i18n.txt
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.flowOn
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.onStart
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Locale
import kotlin.math.ceil

data class ServiceDashboardSummary(
    val monthlyGoalMinutes: Int = 0,
    val monthlyDoneMinutes: Int = 0,
    val monthlyRemainingMinutes: Int = 0,
    val monthlySurplusMinutes: Int = 0,
    val monthlyCompletionPercent: Int = 0,
    val monthlyFraction: Float = 0f,
    val predicationMinutes: Int = 0,
    val rawCreditMinutes: Int = 0,
    val validatedCreditMinutes: Int = 0,
    val creditCappedOutMinutes: Int = 0,
    val isCreditCapped: Boolean = false,
    val otherActivitiesMinutes: Int = 0,
    val predicationSharePercent: Int = 0,
    val remainingDaysInPeriod: Int = 0,
    val recommendedDailyMinutes: Int = 0,
    val isPastMonth: Boolean = false,
    val annualGoalMinutes: Int = 0,
    val annualDoneMinutes: Int = 0,
    val annualRemainingMinutes: Int = 0,
    val annualCompletionPercent: Int = 0,
    val annualFraction: Float = 0f
)

object ServiceDashboardCalculator {
    /** Règle : heures de prédication + crédit d'heures validées = 55 heures maximum par mois. */
    const val MAX_COMBINED_CREDIT_CAP_MINUTES = 55 * 60 // 3300 minutes

    /**
     * Applique la règle mensuelle :
     * Prédication + Crédit d'heures validé <= 55h (3300 min).
     * Retourne (predicationMinutes, rawCreditMinutes, validatedCreditMinutes).
     */
    fun applyMonthlyCreditCap(
        predicationMinutes: Int,
        otherActivitiesMinutes: Int
    ): Triple<Int, Int, Int> {
        val safePreaching = predicationMinutes.coerceAtLeast(0)
        val safeOther = otherActivitiesMinutes.coerceAtLeast(0)
        val remainingRoomForCredit = (MAX_COMBINED_CREDIT_CAP_MINUTES - safePreaching).coerceAtLeast(0)
        val validatedCredit = safeOther.coerceAtMost(remainingRoomForCredit)
        return Triple(safePreaching, safeOther, validatedCredit)
    }

    fun computeEffectiveMonthMinutes(monthLogs: List<ServiceLogDoc>): Int {
        val preaching = monthLogs
            .filter { it.activityType == ServiceActivityType.PREDICATION.labelFr }
            .sumOf { it.minutes }
        val other = monthLogs
            .filter { it.activityType != ServiceActivityType.PREDICATION.labelFr }
            .sumOf { it.minutes }
        val (safePreaching, _, validatedCredit) = applyMonthlyCreditCap(preaching, other)
        return safePreaching + validatedCredit
    }

    fun compute(
        serviceProfile: ServiceProfile,
        monthlyMinutesTotal: Int,
        annualMinutesTotal: Int,
        breakdownByActivity: Map<ServiceActivityType, Int>,
        selectedYear: Int,
        selectedMonthZero: Int,
        referenceCalendar: Calendar = Calendar.getInstance()
    ): ServiceDashboardSummary {
        val predicationMinutes = (breakdownByActivity[ServiceActivityType.PREDICATION] ?: 0).coerceAtLeast(0)
        val breakdownOtherMinutes = breakdownByActivity
            .filterKeys { it != ServiceActivityType.PREDICATION }
            .values
            .sum()
            .coerceAtLeast(0)

        val rawOtherMinutes = if (breakdownByActivity.isNotEmpty()) {
            breakdownOtherMinutes
        } else {
            (monthlyMinutesTotal - predicationMinutes).coerceAtLeast(0)
        }

        val (safePreaching, rawCreditMinutes, validatedCreditMinutes) = applyMonthlyCreditCap(
            predicationMinutes = predicationMinutes,
            otherActivitiesMinutes = rawOtherMinutes
        )
        val creditCappedOutMinutes = (rawCreditMinutes - validatedCreditMinutes).coerceAtLeast(0)
        val isCreditCapped = creditCappedOutMinutes > 0
        val effectiveMonthlyDoneMinutes = if (breakdownByActivity.isNotEmpty()) {
            safePreaching + validatedCreditMinutes
        } else {
            monthlyMinutesTotal.coerceAtLeast(0)
        }

        val monthlyGoalMinutes = serviceProfile.monthlyGoalHours * 60
        val monthlyRemainingMinutes = if (monthlyGoalMinutes > 0) {
            (monthlyGoalMinutes - effectiveMonthlyDoneMinutes).coerceAtLeast(0)
        } else 0
        val monthlySurplusMinutes = if (monthlyGoalMinutes > 0) {
            (effectiveMonthlyDoneMinutes - monthlyGoalMinutes).coerceAtLeast(0)
        } else 0
        val monthlyFraction = if (monthlyGoalMinutes > 0) {
            (effectiveMonthlyDoneMinutes.toFloat() / monthlyGoalMinutes).coerceIn(0f, 1f)
        } else 0f
        val monthlyCompletionPercent = if (monthlyGoalMinutes > 0) {
            ((effectiveMonthlyDoneMinutes * 100f) / monthlyGoalMinutes).toInt().coerceAtLeast(0)
        } else 0

        val rawLoggedTotal = (safePreaching + rawCreditMinutes).coerceAtLeast(effectiveMonthlyDoneMinutes)
        val predicationSharePercent = if (rawLoggedTotal > 0) {
            ((safePreaching * 100f) / rawLoggedTotal).toInt().coerceIn(0, 100)
        } else 0

        val refYear = referenceCalendar.get(Calendar.YEAR)
        val refMonthZero = referenceCalendar.get(Calendar.MONTH)
        val selectedCal = Calendar.getInstance().apply {
            set(Calendar.YEAR, selectedYear)
            set(Calendar.MONTH, selectedMonthZero)
            set(Calendar.DAY_OF_MONTH, 1)
        }
        val daysInSelectedMonth = selectedCal.getActualMaximum(Calendar.DAY_OF_MONTH).coerceAtLeast(1)

        val isPastMonth = selectedYear < refYear || (selectedYear == refYear && selectedMonthZero < refMonthZero)
        val remainingDaysInPeriod = when {
            isPastMonth -> 0
            selectedYear == refYear && selectedMonthZero == refMonthZero -> {
                val today = referenceCalendar.get(Calendar.DAY_OF_MONTH)
                (daysInSelectedMonth - today + 1).coerceAtLeast(1)
            }
            else -> daysInSelectedMonth
        }

        val recommendedDailyMinutes = if (!isPastMonth && monthlyRemainingMinutes > 0 && remainingDaysInPeriod > 0) {
            ceil(monthlyRemainingMinutes.toDouble() / remainingDaysInPeriod.toDouble()).toInt().coerceAtLeast(1)
        } else 0

        val annualGoalMinutes = if (serviceProfile.hasAnnualGoal) serviceProfile.annualGoalHours * 60 else 0
        val annualDoneMinutes = annualMinutesTotal.coerceAtLeast(0)
        val annualRemainingMinutes = if (annualGoalMinutes > 0) {
            (annualGoalMinutes - annualDoneMinutes).coerceAtLeast(0)
        } else 0
        val annualFraction = if (annualGoalMinutes > 0) {
            (annualDoneMinutes.toFloat() / annualGoalMinutes).coerceIn(0f, 1f)
        } else 0f
        val annualCompletionPercent = if (annualGoalMinutes > 0) {
            ((annualDoneMinutes * 100f) / annualGoalMinutes).toInt().coerceAtLeast(0)
        } else 0

        return ServiceDashboardSummary(
            monthlyGoalMinutes = monthlyGoalMinutes,
            monthlyDoneMinutes = effectiveMonthlyDoneMinutes,
            monthlyRemainingMinutes = monthlyRemainingMinutes,
            monthlySurplusMinutes = monthlySurplusMinutes,
            monthlyCompletionPercent = monthlyCompletionPercent,
            monthlyFraction = monthlyFraction,
            predicationMinutes = safePreaching,
            rawCreditMinutes = rawCreditMinutes,
            validatedCreditMinutes = validatedCreditMinutes,
            creditCappedOutMinutes = creditCappedOutMinutes,
            isCreditCapped = isCreditCapped,
            otherActivitiesMinutes = rawCreditMinutes,
            predicationSharePercent = predicationSharePercent,
            remainingDaysInPeriod = remainingDaysInPeriod,
            recommendedDailyMinutes = recommendedDailyMinutes,
            isPastMonth = isPastMonth,
            annualGoalMinutes = annualGoalMinutes,
            annualDoneMinutes = annualDoneMinutes,
            annualRemainingMinutes = annualRemainingMinutes,
            annualCompletionPercent = annualCompletionPercent,
            annualFraction = annualFraction
        )
    }
}

data class DraftLoadState(
    val hasLoaded: Boolean = false,
    val draft: ServiceReportDraftEntity? = null
)

data class ServiceReportUiState(
    val selectedYear: Int = 2026,
    val selectedMonthZero: Int = 10,
    val monthKey: String = "2026-11",
    val monthLabelFr: String = "Novembre 2026",
    val serviceProfile: ServiceProfile = ServiceProfile.PUBLISHER,
    val monthLogs: List<ServiceLogDoc> = emptyList(),
    val monthlyMinutesTotal: Int = 0,
    val annualMinutesTotal: Int = 0,
    val bibleStudiesCount: Int = 0,
    val breakdownByActivity: Map<ServiceActivityType, Int> = emptyMap(),
    val dashboard: ServiceDashboardSummary = ServiceDashboardSummary(),
    val activeDraft: ServiceReportDraftEntity? = null,
    val hasLoadedDraft: Boolean = false,
    val pendingSyncCount: Int = 0,
    val isSaving: Boolean = false,
    val toastMessage: String? = null,
    val language: AppLanguage = LanguagePreferences.currentLanguage
)

class ServiceReportViewModel(
    private val uid: String,
    private val serviceRepository: ServiceReportRepository,
    private val familyRepository: FamilyAndCommunityRepository? = null
) : ViewModel() {

    private val initialCal = Calendar.getInstance()
    private val _selectedYear = MutableStateFlow(initialCal.get(Calendar.YEAR))
    private val _selectedMonthZero = MutableStateFlow(initialCal.get(Calendar.MONTH))
    private val _isSaving = MutableStateFlow(false)
    private val _toastMessage = MutableStateFlow<String?>(null)

    private fun currentMonthKey(): String =
        String.format(Locale.US, "%04d-%02d", _selectedYear.value, _selectedMonthZero.value + 1)

    init {
        viewModelScope.launch {
            serviceRepository.syncPendingChanges(uid)
        }
    }

    private val logsFlow = serviceRepository.observeServiceLogs(uid)
        .catch { e ->
            val lang = LanguagePreferences.currentLanguage
            _toastMessage.value = e.localizedMessage ?: txt(
                "Erreur lors du chargement des heures.",
                "Error loading hours.",
                "Error al cargar las horas.",
                lang
            )
            emit(emptyList())
        }

    private val monthlyReportsFlow = serviceRepository.observeMonthlyReports(uid)
        .catch { emit(emptyList()) }

    private val profileFlow = (familyRepository?.observeUserProfile(uid) ?: flowOf(null))
        .catch { emit(null) }

    private val draftFlow = serviceRepository.observeDraft(uid)
        .map { DraftLoadState(hasLoaded = true, draft = it) }
        .onStart { emit(DraftLoadState(hasLoaded = false, draft = null)) }
        .catch { emit(DraftLoadState(hasLoaded = true, draft = null)) }

    private val pendingSyncCountFlow = serviceRepository.observePendingSyncCount(uid)
        .catch { emit(0) }

    val uiState: StateFlow<ServiceReportUiState> = combine(
        combine(logsFlow, monthlyReportsFlow) { logs, reports -> logs to reports },
        combine(profileFlow, draftFlow, pendingSyncCountFlow) { profile, draftState, pendingCount ->
            Triple(profile, draftState, pendingCount)
        },
        combine(_selectedYear, _selectedMonthZero, LanguagePreferences.languageFlow) { year, monthZero, lang ->
            Triple(year, monthZero, lang)
        },
        combine(_isSaving, _toastMessage) { saving, toast -> saving to toast }
    ) { logsAndReports, profileDraftPending, dateAndLang, meta ->
        val (allLogs, monthlyReports) = logsAndReports
        val (userProfile, draftState, pendingSyncCount) = profileDraftPending
        val (year, monthZero, lang) = dateAndLang
        val monthKey = String.format(Locale.US, "%04d-%02d", year, monthZero + 1)
        val yearKey = String.format(Locale.US, "%04d", year)
        val monthLogs = allLogs.filter { it.monthKey == monthKey }
        val yearLogs = allLogs.filter { it.yearKey == yearKey }

        val rawMonthlyMinutes = monthLogs.sumOf { it.minutes }
        // Applique la règle du plafond 55h (prédication + crédit) mois par mois pour le cumul annuel
        val effectiveAnnualMinutes = yearLogs
            .groupBy { it.monthKey }
            .values
            .sumOf { ServiceDashboardCalculator.computeEffectiveMonthMinutes(it) }

        val breakdown = ServiceActivityType.entries.associateWith { type ->
            monthLogs.filter { it.activityType == type.labelFr }.sumOf { it.minutes }
        }

        val bibleStudiesCount = monthlyReports
            .firstOrNull { it.monthKey == monthKey || it.id == monthKey }
            ?.bibleStudiesCount ?: 0

        val profile = ServiceProfile.fromCode(userProfile?.serviceProfile)
        val dashboard = ServiceDashboardCalculator.compute(
            serviceProfile = profile,
            monthlyMinutesTotal = rawMonthlyMinutes,
            annualMinutesTotal = effectiveAnnualMinutes,
            breakdownByActivity = breakdown,
            selectedYear = year,
            selectedMonthZero = monthZero
        )

        ServiceReportUiState(
            selectedYear = year,
            selectedMonthZero = monthZero,
            monthKey = monthKey,
            monthLabelFr = AppDateLocalization.formatMonthYear(year, monthZero, lang),
            serviceProfile = profile,
            monthLogs = monthLogs,
            monthlyMinutesTotal = rawMonthlyMinutes,
            annualMinutesTotal = effectiveAnnualMinutes,
            bibleStudiesCount = bibleStudiesCount,
            breakdownByActivity = breakdown,
            dashboard = dashboard,
            activeDraft = draftState.draft,
            hasLoadedDraft = draftState.hasLoaded,
            pendingSyncCount = pendingSyncCount,
            isSaving = meta.first,
            toastMessage = meta.second,
            language = lang
        )
    }.flowOn(Dispatchers.Default).stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5000),
        initialValue = ServiceReportUiState(
            selectedYear = initialCal.get(Calendar.YEAR),
            selectedMonthZero = initialCal.get(Calendar.MONTH),
            monthKey = String.format(
                Locale.US,
                "%04d-%02d",
                initialCal.get(Calendar.YEAR),
                initialCal.get(Calendar.MONTH) + 1
            ),
            monthLabelFr = AppDateLocalization.formatMonthYear(
                initialCal.get(Calendar.YEAR),
                initialCal.get(Calendar.MONTH),
                LanguagePreferences.currentLanguage
            ),
            language = LanguagePreferences.currentLanguage
        )
    )

    fun previousMonth() {
        val m = _selectedMonthZero.value
        if (m == 0) {
            _selectedMonthZero.value = 11
            _selectedYear.value -= 1
        } else {
            _selectedMonthZero.value = m - 1
        }
    }

    fun nextMonth() {
        val m = _selectedMonthZero.value
        if (m == 11) {
            _selectedMonthZero.value = 0
            _selectedYear.value += 1
        } else {
            _selectedMonthZero.value = m + 1
        }
    }

    fun selectYearMonth(year: Int, monthZero: Int) {
        _selectedYear.value = year
        _selectedMonthZero.value = monthZero.coerceIn(0, 11)
    }

    fun saveDraft(
        dateIso: String,
        activityType: ServiceActivityType,
        hours: Int,
        minutes: Int,
        note: String,
        isComposerOpen: Boolean,
        hasUserEdits: Boolean
    ) {
        val year = _selectedYear.value
        val monthZero = _selectedMonthZero.value
        viewModelScope.launch {
            serviceRepository.saveDraft(
                ServiceReportDraftEntity(
                    uid = uid,
                    selectedYear = year,
                    selectedMonthZero = monthZero,
                    dateIso = dateIso,
                    activityTypeName = activityType.name,
                    hours = hours.coerceIn(0, 24),
                    minutes = minutes.coerceIn(0, 59),
                    note = note.take(500),
                    isComposerOpen = isComposerOpen,
                    hasUserEdits = hasUserEdits,
                    updatedAt = System.currentTimeMillis()
                )
            )
        }
    }

    fun markDraftComposerClosed() {
        viewModelScope.launch {
            val existing = serviceRepository.getDraftOnce(uid) ?: return@launch
            if (existing.isComposerOpen) {
                serviceRepository.saveDraft(
                    existing.copy(
                        isComposerOpen = false,
                        updatedAt = System.currentTimeMillis()
                    )
                )
            }
        }
    }

    fun clearDraft() {
        viewModelScope.launch {
            serviceRepository.clearDraft(uid)
        }
    }

    fun syncPendingReports() {
        viewModelScope.launch {
            serviceRepository.syncPendingChanges(uid)
        }
    }

    fun changeServiceProfile(profile: ServiceProfile) {
        val repo = familyRepository ?: return
        val lang = LanguagePreferences.currentLanguage
        viewModelScope.launch {
            _isSaving.value = true
            val res = repo.updateServiceProfile(profile.code)
            _toastMessage.value = if (res.isSuccess) {
                txt(
                    "Profil mis à jour : ${profile.localizedLabel(lang)}",
                    "Profile updated: ${profile.localizedLabel(lang)}",
                    "Perfil actualizado: ${profile.localizedLabel(lang)}",
                    lang
                )
            } else {
                res.exceptionOrNull()?.localizedMessage ?: txt(
                    "Erreur lors du changement de profil.",
                    "Error changing profile.",
                    "Error al cambiar de perfil.",
                    lang
                )
            }
            _isSaving.value = false
        }
    }

    fun updateBibleStudiesCount(newCount: Int) {
        val clamped = newCount.coerceIn(0, 200)
        val monthKey = currentMonthKey()
        val lang = LanguagePreferences.currentLanguage
        viewModelScope.launch {
            val res = serviceRepository.setMonthlyBibleStudiesCount(
                monthKey = monthKey,
                count = clamped,
                uidOverride = uid
            )
            if (res.isFailure) {
                _toastMessage.value = res.exceptionOrNull()?.localizedMessage
                    ?: txt(
                        "Impossible d'enregistrer le nombre de cours bibliques.",
                        "Unable to save the number of Bible studies.",
                        "No se pudo guardar el número de cursos bíblicos.",
                        lang
                    )
            }
        }
    }

    fun addServiceLog(
        dateIso: String,
        activityType: ServiceActivityType,
        hours: Int,
        minutes: Int,
        note: String
    ) {
        val totalMinutes = (hours.coerceAtLeast(0) * 60 + minutes.coerceIn(0, 59)).coerceAtLeast(1)
        val lang = LanguagePreferences.currentLanguage
        viewModelScope.launch {
            _isSaving.value = true
            val res = serviceRepository.addServiceLog(
                dateIso = dateIso,
                activityType = activityType.labelFr,
                minutes = totalMinutes,
                note = note,
                uidOverride = uid
            )
            _toastMessage.value = if (res.isSuccess) {
                val formatted = formatMinutes(totalMinutes, lang)
                val actLabel = activityType.localizedLabel(lang)
                txt(
                    "Heures enregistrées ($actLabel : $formatted)",
                    "Hours saved ($actLabel: $formatted)",
                    "Horas guardadas ($actLabel: $formatted)",
                    lang
                )
            } else {
                res.exceptionOrNull()?.localizedMessage ?: txt(
                    "Impossible d'ajouter les heures.",
                    "Unable to add hours.",
                    "No se pudieron añadir las horas.",
                    lang
                )
            }
            _isSaving.value = false
        }
    }

    fun deleteServiceLog(logId: String) {
        val lang = LanguagePreferences.currentLanguage
        viewModelScope.launch {
            val res = serviceRepository.deleteServiceLog(logId, uidOverride = uid)
            if (res.isFailure) {
                _toastMessage.value = res.exceptionOrNull()?.localizedMessage ?: txt(
                    "Erreur lors de la suppression.",
                    "Error deleting entry.",
                    "Error al eliminar el registro.",
                    lang
                )
            }
        }
    }

    fun defaultDateForSelectedMonth(): String {
        val now = Calendar.getInstance()
        val year = _selectedYear.value
        val monthZero = _selectedMonthZero.value
        return if (now.get(Calendar.YEAR) == year && now.get(Calendar.MONTH) == monthZero) {
            SimpleDateFormat("yyyy-MM-dd", Locale.US).format(now.time)
        } else {
            "${currentMonthKey()}-01"
        }
    }

    fun buildMonthlyReportText(
        bibleStudiesCountOverride: Int? = null,
        lang: AppLanguage = LanguagePreferences.currentLanguage
    ): String {
        val state = uiState.value
        val d = state.dashboard
        val studies = (bibleStudiesCountOverride ?: state.bibleStudiesCount).coerceAtLeast(0)
        val monthLabel = AppDateLocalization.formatMonthYear(state.selectedYear, state.selectedMonthZero, lang)
        val preachingStr = formatReportHours(d.predicationMinutes, lang)
        val creditStr = formatReportHours(d.validatedCreditMinutes, lang)
        return buildString {
            appendLine(
                txt(
                    "Rapport de prédication — $monthLabel",
                    "Field Service Report — $monthLabel",
                    "Informe de servicio — $monthLabel",
                    lang
                )
            )
            appendLine(
                txt(
                    "Heures : $preachingStr",
                    "Hours: $preachingStr",
                    "Horas: $preachingStr",
                    lang
                )
            )
            appendLine(
                txt(
                    "Cours bibliques donnés pendant le mois : $studies",
                    "Bible studies conducted this month: $studies",
                    "Cursos bíblicos dirigidos durante el mes: $studies",
                    lang
                )
            )
            append(
                txt(
                    "Crédit d'heures : $creditStr",
                    "Hour credit: $creditStr",
                    "Crédito de horas: $creditStr",
                    lang
                )
            )
        }.trim()
    }

    fun clearToast() {
        _toastMessage.value = null
    }

    companion object {
        fun formatMinutesFr(totalMinutes: Int): String {
            val h = totalMinutes / 60
            val m = totalMinutes % 60
            return when {
                h > 0 && m > 0 -> "${h}h ${m}min"
                h > 0 -> "${h}h"
                else -> "${m}min"
            }
        }

        fun formatMinutes(
            totalMinutes: Int,
            lang: AppLanguage = LanguagePreferences.currentLanguage
        ): String {
            val h = totalMinutes / 60
            val m = totalMinutes % 60
            val minSuffix = when (lang) {
                AppLanguage.FRENCH -> "min"
                AppLanguage.ENGLISH -> "m"
                AppLanguage.SPANISH -> "min"
            }
            return when {
                h > 0 && m > 0 -> "${h}h ${m}$minSuffix"
                h > 0 -> "${h}h"
                else -> "${m}$minSuffix"
            }
        }

        fun formatReportHoursFr(totalMinutes: Int): String {
            val safe = totalMinutes.coerceAtLeast(0)
            val h = safe / 60
            val m = safe % 60
            return when {
                safe == 0 -> "0h"
                h > 0 && m > 0 -> "${h}h ${m}min"
                h > 0 -> "${h}h"
                else -> "${m}min"
            }
        }

        fun formatReportHours(
            totalMinutes: Int,
            lang: AppLanguage = LanguagePreferences.currentLanguage
        ): String {
            val safe = totalMinutes.coerceAtLeast(0)
            val h = safe / 60
            val m = safe % 60
            val minSuffix = when (lang) {
                AppLanguage.FRENCH -> "min"
                AppLanguage.ENGLISH -> "m"
                AppLanguage.SPANISH -> "min"
            }
            return when {
                safe == 0 -> "0h"
                h > 0 && m > 0 -> "${h}h ${m}$minSuffix"
                h > 0 -> "${h}h"
                else -> "${m}$minSuffix"
            }
        }
    }
}

class ServiceReportViewModelFactory(
    private val uid: String,
    private val serviceRepository: ServiceReportRepository,
    private val familyRepository: FamilyAndCommunityRepository? = null
) : ViewModelProvider.Factory {
    @Suppress("UNCHECKED_CAST")
    override fun <T : ViewModel> create(modelClass: Class<T>): T {
        if (modelClass.isAssignableFrom(ServiceReportViewModel::class.java)) {
            return ServiceReportViewModel(uid, serviceRepository, familyRepository) as T
        }
        throw IllegalArgumentException("Unknown ServiceReportViewModel: ${modelClass.name}")
    }
}
