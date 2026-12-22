package com.example.ui.study

import android.content.Context
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.example.data.local.CustomStudyThemeEntity
import com.example.data.local.JwArticleCacheEntity
import com.example.data.local.StudyMaterialEntry
import com.example.data.local.StudyProgramSeedData
import com.example.data.local.StudySessionEntity
import com.example.data.local.StudyThemeIdea
import com.example.data.local.UserSituationPreferences
import com.example.data.remote.AiFunActivitiesService
import com.example.data.remote.AiFunActivity
import com.example.data.remote.AiProgramGeneratorService
import com.example.data.remote.AiProgramScope
import com.example.data.remote.CommunityThemeDoc
import com.example.data.remote.FamilyHouseholdDoc
import com.example.data.remote.FamilyProgramTailor
import com.example.data.remote.FamilyType
import com.example.data.remote.FunActivityAudience
import com.example.data.remote.UserProfileDoc
import com.example.data.repository.FamilyAndCommunityRepository
import com.example.data.repository.StudyProgramRepository
import com.example.i18n.AppDateLocalization
import com.example.i18n.AppLanguage
import com.example.i18n.LanguagePreferences
import com.example.i18n.StudyContentLocalization
import com.example.i18n.txt
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.async
import kotlinx.coroutines.awaitAll
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.util.Calendar

data class MonthProgramGroup(
    val monthIndex: Int,
    val monthName: String,
    val isCurrentMonth: Boolean,
    val completedCount: Int,
    val totalCount: Int,
    val sessions: List<StudySessionEntity>
)

data class CommunityThemeDraft(
    val title: String,
    val references: String,
    val material: String,
    val category: String = "Thème personnalisé",
    val targetAudience: String = "all"
)

data class FunActivitiesUiState(
    val sessionId: String? = null,
    val isLoading: Boolean = false,
    val audience: FunActivityAudience = FunActivityAudience.AUTO,
    val activities: List<AiFunActivity> = emptyList(),
    val errorMessage: String? = null
)

enum class QuickFamilyViewProfile(
    val labelFr: String,
    val defaultFamilyType: FamilyType,
    val testTagSuffix: String
) {
    COUPLE("Couple", FamilyType.COUPLE, "couple"),
    WITH_CHILDREN("Avec enfants", FamilyType.COUPLE_WITH_CHILDREN, "with_children"),
    SINGLE("Célibataire", FamilyType.SINGLE, "single");

    fun localizedLabel(lang: AppLanguage = LanguagePreferences.currentLanguage): String = when (this) {
        COUPLE -> txt("Couple", "Couple", "Pareja", lang)
        WITH_CHILDREN -> txt("Avec enfants", "With children", "Con hijos", lang)
        SINGLE -> txt("Célibataire", "Single", "Soltero/a", lang)
    }

    companion object {
        fun fromFamilyType(type: FamilyType): QuickFamilyViewProfile = when (type) {
            FamilyType.COUPLE -> COUPLE
            FamilyType.COUPLE_WITH_CHILDREN, FamilyType.SINGLE_PARENT -> WITH_CHILDREN
            FamilyType.SINGLE -> SINGLE
        }
    }
}

data class StudyProgramUiState(
    val profileType: String = StudyProgramSeedData.PROFILE_FAMILY,
    val allSessions: List<StudySessionEntity> = emptyList(),
    val currentWeekMondayIso: String = UserSituationPreferences.currentWeekMondayIso(),
    val currentWeekSession: StudySessionEntity? = null,
    val hasAnyAssignedUpcomingTheme: Boolean = false,
    val monthGroups: List<MonthProgramGroup> = emptyList(),
    val expandedMonthIndices: Set<Int> = emptySet(),
    val cachedJwArticles: List<JwArticleCacheEntity> = emptyList(),
    val searchQuery: String = "",
    val showPastMonths: Boolean = false,
    val showOnlyPending: Boolean = false,
    val totalSessionsCount: Int = 0,
    val completedSessionsCount: Int = 0,
    val isSyncingJw: Boolean = false,
    val syncStatusMessage: String = txt(
        "Cache local Room prêt hors-ligne",
        "Local Room cache ready offline",
        "Caché local Room listo sin conexión"
    ),
    val isOffline: Boolean = false,
    val toastMessage: String? = null,
    val isLoading: Boolean = true,
    val isUpdatingThemes: Boolean = false,
    val isGeneratingAiProgram: Boolean = false,
    val aiGenerationProgressText: String? = null,
    val aiGenerationProgressFraction: Float = 0f,
    val aiGenerationError: String? = null,
    // Cloud, Famille, Communauté & Administration
    val userProfile: UserProfileDoc? = null,
    val familyHousehold: FamilyHouseholdDoc? = null,
    val activeFamilyViewProfile: QuickFamilyViewProfile = QuickFamilyViewProfile.COUPLE,
    val effectiveFamilyTypeCode: String = FamilyType.COUPLE.code,
    val effectiveChildrenAges: List<Int> = emptyList(),
    val isQuickFamilyViewOverridden: Boolean = false,
    val familySummaryLabel: String = "Couple seul",
    val familyAgeBrackets: List<String> = emptyList(),
    val suggestionCategories: List<String> = emptyList(),
    val selectedSuggestionFilter: String? = null,
    val tailoredSuggestions: List<StudyThemeIdea> = emptyList(),
    val filteredTailoredSuggestions: List<StudyThemeIdea> = emptyList(),
    val customThemeEntries: List<StudyMaterialEntry> = emptyList(),
    val approvedCommunityThemes: List<CommunityThemeDoc> = emptyList(),
    val mySubmittedThemes: List<CommunityThemeDoc> = emptyList(),
    val pendingThemesForAdmin: List<CommunityThemeDoc> = emptyList(),
    val isAdmin: Boolean = false,
    val pendingShareProposal: CommunityThemeDraft? = null
) {
    val progressPercent: Int
        get() = if (totalSessionsCount > 0) (completedSessionsCount * 100) / totalSessionsCount else 0
}

@OptIn(ExperimentalCoroutinesApi::class)
open class BaseStudyProgramViewModel(
    private val repository: StudyProgramRepository,
    val profileType: String,
    private val currentUid: String? = null,
    private val familyRepository: FamilyAndCommunityRepository? = null,
    private val aiGeneratorService: AiProgramGeneratorService = AiProgramGeneratorService(),
    private val aiFunActivitiesService: AiFunActivitiesService = AiFunActivitiesService()
) : ViewModel() {

    private val currentMonthIndex: Int
        get() {
            val now = Calendar.getInstance()
            return StudyProgramSeedData.getMonthIndex(now.get(Calendar.YEAR), now.get(Calendar.MONTH)).coerceAtLeast(0)
        }

    private val _searchQuery = MutableStateFlow("")
    private val _showPastMonths = MutableStateFlow(false)
    private val _showOnlyPending = MutableStateFlow(false)
    private val _expandedMonths = MutableStateFlow(setOf(0))
    private val _isSyncing = MutableStateFlow(false)
    private val _isUpdatingThemes = MutableStateFlow(false)
    private val _syncMessage = MutableStateFlow<String?>(null)
    private val _isOffline = MutableStateFlow(false)
    private val _toastMessage = MutableStateFlow<String?>(null)
    private val _isGeneratingAiProgram = MutableStateFlow(false)
    private val _aiGenerationProgressText = MutableStateFlow<String?>(null)
    private val _aiGenerationProgressFraction = MutableStateFlow(0f)
    private val _aiGenerationError = MutableStateFlow<String?>(null)
    private val _isAdmin = MutableStateFlow(false)
    private val _pendingShareProposal = MutableStateFlow<CommunityThemeDraft?>(null)
    private val _selectedSuggestionFilter = MutableStateFlow<String?>(null)
    private val _quickFamilyViewOverride = MutableStateFlow<QuickFamilyViewProfile?>(null)
    private val _funActivitiesState = MutableStateFlow(FunActivitiesUiState())
    val funActivitiesState: StateFlow<FunActivitiesUiState> = _funActivitiesState.asStateFlow()

    private val userProfileFlow: Flow<UserProfileDoc?> = if (currentUid != null && familyRepository != null) {
        familyRepository.observeUserProfile(currentUid).catch { emit(null) }
    } else {
        flowOf(null)
    }

    private val familyHouseholdFlow: Flow<FamilyHouseholdDoc?> = if (currentUid != null && familyRepository != null) {
        userProfileFlow.flatMapLatest { profile ->
            val famId = profile?.familyId.orEmpty()
            if (famId.isNotBlank()) {
                familyRepository.observeFamilyHousehold(famId, currentUid).catch { emit(null) }
            } else {
                flowOf(null)
            }
        }
    } else {
        flowOf(null)
    }

    private val approvedCommunityFlow: Flow<List<CommunityThemeDoc>> = if (currentUid != null && familyRepository != null) {
        familyRepository.observeApprovedCommunityThemes(currentUid).catch { emit(emptyList()) }
    } else {
        flowOf(emptyList())
    }

    private val mySubmissionsFlow: Flow<List<CommunityThemeDoc>> = if (currentUid != null && familyRepository != null) {
        familyRepository.observeMySubmittedThemes(currentUid).catch { emit(emptyList()) }
    } else {
        flowOf(emptyList())
    }

    private val adminPendingFlow: Flow<List<CommunityThemeDoc>> = if (currentUid != null && familyRepository != null) {
        _isAdmin.flatMapLatest { admin ->
            if (admin) {
                familyRepository.observePendingCommunityThemesForAdmin(currentUid).catch { emit(emptyList()) }
            } else {
                flowOf(emptyList())
            }
        }
    } else {
        flowOf(emptyList())
    }

    init {
        viewModelScope.launch(Dispatchers.IO) {
            repository.ensureHorizonSeeded()
        }

        if (currentUid != null && familyRepository != null) {
            viewModelScope.launch(Dispatchers.IO) {
                _isAdmin.value = familyRepository.checkIsAdmin()
            }

            if (profileType == StudyProgramSeedData.PROFILE_FAMILY) {
                // Adapte le programme Culte familial dès que la composition familiale change
                viewModelScope.launch(Dispatchers.IO) {
                    userProfileFlow
                        .distinctUntilChanged { a, b ->
                            a?.familyType == b?.familyType && a?.childrenAges == b?.childrenAges
                        }
                        .collect { profile ->
                            if (profile != null) {
                                repository.adaptFamilySessionsForComposition(
                                    familyTypeCode = profile.familyType,
                                    childrenAges = profile.childrenAges
                                )
                            }
                        }
                }

                // Synchronisation temps réel Culte familial (partagé avec les membres du foyer)
                viewModelScope.launch(Dispatchers.IO) {
                    familyHouseholdFlow
                        .flatMapLatest { household ->
                            val famId = household?.id.orEmpty()
                            if (famId.isNotBlank()) {
                                if (household != null && household.members.size > 1) {
                                    launch(Dispatchers.IO) {
                                        familyRepository.reconcileFamilySessionMembers(famId, household.members)
                                    }
                                }
                                familyRepository.observeFamilySessions(famId, currentUid)
                                    .catch { emit(emptyList()) }
                            } else {
                                flowOf(emptyList())
                            }
                        }
                        .collect { remoteDocs ->
                            if (remoteDocs.isNotEmpty()) {
                                repository.mergeRemoteFamilySessions(remoteDocs)
                            }
                        }
                }
            } else {
                // Étude individuelle : strictement privée par UID
                viewModelScope.launch(Dispatchers.IO) {
                    familyRepository.observePersonalSessions(currentUid)
                        .catch { emit(emptyList()) }
                        .collect { remoteDocs ->
                            if (remoteDocs.isNotEmpty()) {
                                repository.mergeRemotePersonalSessions(remoteDocs)
                            }
                        }
                }
            }
        }
    }

    private val filterFlow = combine(
        _searchQuery,
        _showPastMonths,
        _showOnlyPending,
        _expandedMonths,
        _selectedSuggestionFilter
    ) { query, past, pending, expanded, sugFilter ->
        FilterParams(query, past, pending, expanded, sugFilter)
    }

    private val aiMetaFlow = combine(
        _isGeneratingAiProgram,
        _aiGenerationProgressText,
        _aiGenerationProgressFraction,
        _aiGenerationError,
        UserSituationPreferences.revision
    ) { generating, progressText, progressFraction, error, _ ->
        AiMeta(generating, progressText, progressFraction, error)
    }

    private val syncMetaFlow = combine(
        combine(_isSyncing, _isUpdatingThemes, _syncMessage) { s, u, m -> Triple(s, u, m) },
        _isOffline,
        _toastMessage,
        aiMetaFlow
    ) { triple, offline, toast, aiMeta ->
        SyncMeta(
            isSyncing = triple.first,
            isUpdatingThemes = triple.second,
            message = triple.third,
            isOffline = offline,
            toast = toast,
            aiMeta = aiMeta
        )
    }

    private val cloudContextFlow = combine(
        combine(userProfileFlow, _quickFamilyViewOverride) { profile, quickView ->
            profile to quickView
        },
        familyHouseholdFlow,
        approvedCommunityFlow,
        mySubmissionsFlow,
        combine(adminPendingFlow, _isAdmin, _pendingShareProposal) { pending, admin, proposal ->
            Triple(pending, admin, proposal)
        }
    ) { profilePair, household, approved, mine, adminBundle ->
        CloudContext(
            userProfile = profilePair.first,
            quickFamilyViewOverride = profilePair.second,
            familyHousehold = household,
            approvedCommunity = approved,
            mySubmitted = mine,
            pendingAdmin = adminBundle.first,
            isAdmin = adminBundle.second,
            shareProposal = adminBundle.third
        )
    }

    private val studyContentFlow = combine(
        repository.getSessions(profileType),
        repository.getCachedJwArticles(),
        repository.getCustomStudyThemes()
    ) { sessions, cachedArticles, customThemes ->
        Triple(sessions, cachedArticles, customThemes)
    }

    val uiState: StateFlow<StudyProgramUiState> = combine(
        studyContentFlow,
        filterFlow,
        syncMetaFlow,
        cloudContextFlow,
        LanguagePreferences.languageFlow
    ) { contentBundle, filters, syncMeta, cloud, lang ->
        val (allSessions, cachedArticles, customThemes) = contentBundle
        withContext(Dispatchers.Default) {
            val totalCount = allSessions.size
            val completedTotal = allSessions.count { it.isCompleted }
            val currentWeekIso = UserSituationPreferences.currentWeekMondayIso()
            val activeMonthIndex = currentMonthIndex

            val filteredSessions = allSessions.filter { session ->
                val inRange = filters.query.isNotBlank() ||
                    filters.showPast ||
                    session.mondayDateIso.isBlank() ||
                    session.mondayDateIso >= currentWeekIso
                val locTheme = StudyContentLocalization.translateTheme(session.theme, lang)
                val locRefs = StudyContentLocalization.translateReferences(session.references, lang)
                val locObj = StudyContentLocalization.translateObjective(session.objective, lang)
                val locMonth = AppDateLocalization.formatMonthYear(session.year, session.month, lang)
                val matchesQuery = filters.query.isBlank() ||
                    session.theme.contains(filters.query, ignoreCase = true) ||
                    locTheme.contains(filters.query, ignoreCase = true) ||
                    session.references.contains(filters.query, ignoreCase = true) ||
                    locRefs.contains(filters.query, ignoreCase = true) ||
                    session.objective.contains(filters.query, ignoreCase = true) ||
                    locObj.contains(filters.query, ignoreCase = true) ||
                    session.notes.contains(filters.query, ignoreCase = true) ||
                    session.chosenArticle.contains(filters.query, ignoreCase = true) ||
                    session.monthName.contains(filters.query, ignoreCase = true) ||
                    locMonth.contains(filters.query, ignoreCase = true)
                val matchesPending = !filters.showPending || !session.isCompleted
                inRange && matchesQuery && matchesPending
            }

            val currentWeekSession = allSessions
                .filter { it.mondayDateIso == currentWeekIso }
                .minByOrNull { it.week }
                ?: filteredSessions.minByOrNull { it.mondayDateIso }
            val hasAnyAssignedUpcomingTheme = allSessions.any {
                (it.mondayDateIso.isBlank() || it.mondayDateIso >= currentWeekIso) && it.theme.isNotBlank()
            }

            val groups = filteredSessions
                .groupBy { it.monthIndex }
                .entries
                .sortedBy { it.key }
                .map { (mIdx, list) ->
                    val sorted = list.sortedWith(compareBy<StudySessionEntity> { it.mondayDateIso }.thenBy { it.week })
                    val first = sorted.firstOrNull()
                    val localizedMonthName = if (first != null) {
                        AppDateLocalization.formatMonthYear(first.year, first.month, lang)
                    } else ""
                    MonthProgramGroup(
                        monthIndex = mIdx,
                        monthName = localizedMonthName.ifBlank { first?.monthName ?: "" },
                        isCurrentMonth = mIdx == activeMonthIndex,
                        completedCount = sorted.count { it.isCompleted },
                        totalCount = sorted.size,
                        sessions = sorted
                    )
                }

            val savedFamilyType = FamilyType.fromCode(cloud.userProfile?.familyType ?: FamilyType.COUPLE.code)
            val savedChildAges = cloud.userProfile?.childrenAges ?: emptyList()
            val activeQuickView = cloud.quickFamilyViewOverride
                ?: QuickFamilyViewProfile.fromFamilyType(savedFamilyType)
            val effectiveFamilyType = when {
                activeQuickView == QuickFamilyViewProfile.WITH_CHILDREN &&
                    savedFamilyType == FamilyType.SINGLE_PARENT -> FamilyType.SINGLE_PARENT
                else -> activeQuickView.defaultFamilyType
            }
            val famTypeCode = effectiveFamilyType.code
            val childAges = if (effectiveFamilyType.supportsChildren) savedChildAges else emptyList()
            val isQuickViewOverridden = cloud.quickFamilyViewOverride != null &&
                activeQuickView != QuickFamilyViewProfile.fromFamilyType(savedFamilyType)
            val famSummary = buildFamilySummary(effectiveFamilyType, childAges, lang)
            val brackets = FamilyProgramTailor.describeAgeBrackets(famTypeCode, childAges, lang)
            val customEntries = customThemes.map { it.toStudyMaterialEntry() }
            val customIdeasForProfile = customThemes
                .filter { custom ->
                    val aud = custom.targetAudience
                    aud == "all" || aud.isBlank() ||
                        (profileType == StudyProgramSeedData.PROFILE_PERSONAL && aud == "personal") ||
                        (profileType == StudyProgramSeedData.PROFILE_FAMILY &&
                            (aud != "personal" && FamilyProgramTailor.matchesFamilyProfile(aud, famTypeCode, childAges)))
                }
                .map { it.toStudyThemeIdea().copy(category = "Ajoutés (Agent)") }
            val suggestions = customIdeasForProfile
                .distinctBy { it.title.trim().lowercase() }
            val categories = suggestions.map { it.category }.distinct()
            val activeFilter = filters.suggestionFilter?.takeIf { categories.contains(it) }
            val filteredSuggestions = if (activeFilter == null) {
                suggestions
            } else {
                suggestions.filter { it.category == activeFilter }.ifEmpty { suggestions }
            }
            val rankedCommunity = FamilyProgramTailor.filterAndSortCommunityThemes(
                themes = cloud.approvedCommunity,
                familyTypeCode = famTypeCode,
                childrenAges = childAges,
                onlyMatching = false
            )
            val resolvedSyncMsg = syncMeta.message ?: txt(
                "Cache local Room prêt hors-ligne",
                "Local Room cache ready offline",
                "Caché local Room listo sin conexión",
                lang
            )

            StudyProgramUiState(
                profileType = profileType,
                allSessions = allSessions,
                currentWeekMondayIso = currentWeekIso,
                currentWeekSession = currentWeekSession,
                hasAnyAssignedUpcomingTheme = hasAnyAssignedUpcomingTheme,
                monthGroups = groups,
                expandedMonthIndices = if (filters.query.isNotBlank()) {
                    groups.map { it.monthIndex }.toSet()
                } else {
                    filters.expanded + activeMonthIndex
                },
                cachedJwArticles = cachedArticles,
                searchQuery = filters.query,
                showPastMonths = filters.showPast,
                showOnlyPending = filters.showPending,
                totalSessionsCount = totalCount,
                completedSessionsCount = completedTotal,
                isSyncingJw = syncMeta.isSyncing,
                syncStatusMessage = resolvedSyncMsg,
                isOffline = syncMeta.isOffline,
                toastMessage = syncMeta.toast,
                isLoading = false,
                isUpdatingThemes = syncMeta.isUpdatingThemes,
                isGeneratingAiProgram = syncMeta.aiMeta.isGenerating,
                aiGenerationProgressText = syncMeta.aiMeta.progressText,
                aiGenerationProgressFraction = syncMeta.aiMeta.progressFraction,
                aiGenerationError = syncMeta.aiMeta.error,
                userProfile = cloud.userProfile,
                familyHousehold = cloud.familyHousehold,
                activeFamilyViewProfile = activeQuickView,
                effectiveFamilyTypeCode = famTypeCode,
                effectiveChildrenAges = childAges,
                isQuickFamilyViewOverridden = isQuickViewOverridden,
                familySummaryLabel = famSummary,
                familyAgeBrackets = brackets,
                suggestionCategories = categories,
                selectedSuggestionFilter = activeFilter,
                tailoredSuggestions = suggestions,
                filteredTailoredSuggestions = filteredSuggestions,
                customThemeEntries = customEntries,
                approvedCommunityThemes = rankedCommunity,
                mySubmittedThemes = cloud.mySubmitted,
                pendingThemesForAdmin = cloud.pendingAdmin,
                isAdmin = cloud.isAdmin,
                pendingShareProposal = cloud.shareProposal
            )
        }
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5000),
        initialValue = StudyProgramUiState(profileType = profileType)
    )

    private fun buildFamilySummary(type: FamilyType, ages: List<Int>, lang: AppLanguage): String {
        return if (type.supportsChildren && ages.isNotEmpty()) {
            val agesStr = ages.joinToString(", ") {
                txt("$it ans", "$it yrs", "$it años", lang)
            }
            "${type.localizedLabel(lang)} (${ages.size} : $agesStr)"
        } else {
            type.localizedLabel(lang)
        }
    }

    private suspend fun syncSessionToCloud(sessionId: String) {
        val repo = familyRepository ?: return
        if (currentUid == null) return
        val session = repository.getSessionById(sessionId) ?: return
        syncSessionsBatchToCloud(listOf(session))
    }

    private suspend fun syncSessionsBatchToCloud(sessions: List<StudySessionEntity>) {
        val repo = familyRepository ?: return
        val nonBlankSessions = sessions.filter { it.theme.isNotBlank() && it.objective.isNotBlank() }
        if (currentUid == null || nonBlankSessions.isEmpty()) return
        val userProfile = uiState.value.userProfile
        val famId = userProfile?.familyId.orEmpty()
        val members = uiState.value.familyHousehold?.members?.ifEmpty { listOf(currentUid) }
            ?: listOf(currentUid)
        coroutineScope {
            nonBlankSessions.chunked(8).forEach { batch ->
                batch.map { session ->
                    async {
                        if (session.profileType == StudyProgramSeedData.PROFILE_FAMILY) {
                            if (famId.isNotBlank()) {
                                repo.syncFamilySession(famId, members, session, userProfile)
                            }
                        } else {
                            repo.syncPersonalSession(session)
                        }
                    }
                }.awaitAll()
            }
        }
    }

    fun setNetworkOnline(isOnline: Boolean) {
        val lang = LanguagePreferences.currentLanguage
        _isOffline.value = !isOnline
        val currentMsg = _syncMessage.value.orEmpty()
        if (!isOnline) {
            _syncMessage.value = txt(
                "Mode hors-ligne · Room actif",
                "Offline mode · Room active",
                "Modo sin conexión · Room activo",
                lang
            )
        } else if (currentMsg.contains("hors-ligne", ignoreCase = true) ||
            currentMsg.contains("hors connexion", ignoreCase = true) ||
            currentMsg.contains("offline", ignoreCase = true) ||
            currentMsg.contains("sin conexión", ignoreCase = true)
        ) {
            _syncMessage.value = txt(
                "Connecté · Room synchronisé",
                "Connected · Room synced",
                "Conectado · Room sincronizado",
                lang
            )
        }
    }

    fun syncWithJwOrg(context: Context, force: Boolean = false) {
        viewModelScope.launch {
            _isSyncing.value = true
            val outcome = repository.syncWithJwOrg(context, force)
            _isSyncing.value = false
            _isOffline.value = !outcome.syncedFromNetwork && (
                outcome.statusMessage.contains("Hors connexion", ignoreCase = true) ||
                    outcome.statusMessage.contains("Offline", ignoreCase = true) ||
                    outcome.statusMessage.contains("Sin conexión", ignoreCase = true)
                )
            _syncMessage.value = outcome.statusMessage
            if (force) {
                _toastMessage.value = outcome.statusMessage
            }
        }
    }

    fun onSearchQueryChanged(query: String) {
        _searchQuery.value = query
    }

    fun setSuggestionFilter(category: String?) {
        _selectedSuggestionFilter.value = if (_selectedSuggestionFilter.value == category) null else category
    }

    fun selectFamilyProfileView(profile: QuickFamilyViewProfile) {
        _quickFamilyViewOverride.value = profile
        _selectedSuggestionFilter.value = null
    }

    fun resetFamilyProfileView() {
        _quickFamilyViewOverride.value = null
        _selectedSuggestionFilter.value = null
    }

    fun generateProgramWithAi(
        context: Context,
        scope: AiProgramScope,
        specificNeeds: String,
        keepExistingNotes: Boolean = true,
        onFinishedSuccess: () -> Unit = {}
    ) {
        if (_isGeneratingAiProgram.value) return
        viewModelScope.launch {
            val lang = LanguagePreferences.currentLanguage
            _isGeneratingAiProgram.value = true
            _isUpdatingThemes.value = true
            _aiGenerationError.value = null
            _aiGenerationProgressFraction.value = 0.08f
            _aiGenerationProgressText.value = txt(
                "Préparation de votre programme (${scope.localizedShortLabel(lang)}) avec l'IA…",
                "Preparing your ${scope.localizedShortLabel(lang)} schedule with AI…",
                "Preparando tu programa (${scope.localizedShortLabel(lang)}) con IA…",
                lang
            )
            try {
                withContext(Dispatchers.IO) {
                    UserSituationPreferences.ensureLaunchAnchorInitialized(context)
                    repository.ensureHorizonSeeded(context)
                }
                val situationConfig = UserSituationPreferences.loadConfig(context)
                val snapshot = uiState.value
                val effectiveType = FamilyType.fromCode(snapshot.effectiveFamilyTypeCode)
                val launchMondayIso = UserSituationPreferences.currentWeekMondayIso()
                val accumulatedUpdated = mutableListOf<StudySessionEntity>()

                aiGeneratorService.generateProgramBatches(
                    profileType = profileType,
                    scope = scope,
                    specificNeeds = specificNeeds,
                    familyType = effectiveType,
                    childrenAges = snapshot.effectiveChildrenAges,
                    situationConfig = situationConfig,
                    cachedArticles = snapshot.cachedJwArticles,
                    isOnline = !snapshot.isOffline,
                    lang = lang
                ) { batchIdx, totalBatches, batchItems ->
                    val applied = repository.applyGeneratedAiSessions(
                        profileType = profileType,
                        items = batchItems,
                        startMondayIso = launchMondayIso,
                        keepExistingNotes = keepExistingNotes
                    )
                    accumulatedUpdated.addAll(applied)
                    _aiGenerationProgressFraction.value = batchIdx.toFloat() / totalBatches.toFloat()
                    _aiGenerationProgressText.value = if (totalBatches > 1) {
                        txt(
                            "Génération IA en cours ($batchIdx/$totalBatches trimestres)…",
                            "AI generation in progress ($batchIdx/$totalBatches quarters)…",
                            "Generación con IA en curso ($batchIdx/$totalBatches trimestres)…",
                            lang
                        )
                    } else {
                        txt(
                            "Enregistrement des séances dans votre planning…",
                            "Saving sessions to your schedule…",
                            "Guardando sesiones en tu programa…",
                            lang
                        )
                    }
                }

                withContext(Dispatchers.IO) {
                    syncSessionsBatchToCloud(accumulatedUpdated)
                }
                val touchedMonths = accumulatedUpdated.map { it.monthIndex }.toSet()
                _expandedMonths.value = _expandedMonths.value + touchedMonths + currentMonthIndex
                _toastMessage.value = txt(
                    "${accumulatedUpdated.size} semaine(s) générée(s) avec l'IA !",
                    "${accumulatedUpdated.size} week(s) generated with AI!",
                    "¡${accumulatedUpdated.size} semana(s) generada(s) con IA!",
                    lang
                )
                onFinishedSuccess()
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                val msg = e.localizedMessage?.take(140) ?: txt(
                    "Vérifiez votre connexion Internet pour la génération IA.",
                    "Check your Internet connection for AI generation.",
                    "Verifica tu conexión a Internet para la generación con IA.",
                    lang
                )
                _aiGenerationError.value = txt(
                    "Erreur lors de la génération : $msg",
                    "Generation error: $msg",
                    "Error al generar: $msg",
                    lang
                )
                _toastMessage.value = _aiGenerationError.value
            } finally {
                _isGeneratingAiProgram.value = false
                _isUpdatingThemes.value = false
                _aiGenerationProgressText.value = null
                _aiGenerationProgressFraction.value = 0f
            }
        }
    }

    fun clearAiGenerationError() {
        _aiGenerationError.value = null
    }

    fun clearUpcomingThemes(
        includeCompleted: Boolean = false,
        keepExistingNotes: Boolean = true
    ) {
        if (_isUpdatingThemes.value) return
        viewModelScope.launch {
            val lang = LanguagePreferences.currentLanguage
            _isUpdatingThemes.value = true
            try {
                val cleared = repository.clearProgramThemes(
                    profileType = profileType,
                    includeCompleted = includeCompleted,
                    keepExistingNotes = keepExistingNotes,
                    minMondayIso = UserSituationPreferences.currentWeekMondayIso()
                ).size
                _toastMessage.value = if (cleared == 0) {
                    txt(
                        "Aucun thème à vider sur les semaines à venir.",
                        "No topics to clear on upcoming weeks.",
                        "No hay temas que vaciar en las próximas semanas.",
                        lang
                    )
                } else {
                    txt(
                        "$cleared semaine(s) remise(s) à zéro pour une nouvelle génération.",
                        "$cleared week(s) cleared for fresh generation.",
                        "$cleared semana(s) vaciada(s) para nueva generación.",
                        lang
                    )
                }
            } finally {
                _isUpdatingThemes.value = false
            }
        }
    }

    fun applySuggestedThemeToNextSession(idea: StudyThemeIdea) {
        val lang = LanguagePreferences.currentLanguage
        val target = uiState.value.monthGroups
            .flatMap { it.sessions }
            .firstOrNull { !it.isCompleted && it.monthIndex >= currentMonthIndex }
            ?: uiState.value.monthGroups.flatMap { it.sessions }.firstOrNull()
        if (target == null) {
            _toastMessage.value = txt(
                "Aucune séance disponible.",
                "No session available.",
                "No hay ninguna sesión disponible.",
                lang
            )
            return
        }
        applyThemeToSession(target, idea)
    }

    fun applyThemeToSession(target: StudySessionEntity, idea: StudyThemeIdea) {
        viewModelScope.launch {
            val lang = LanguagePreferences.currentLanguage
            repository.applyThemeIdeaToSession(target.id, idea)
            syncSessionToCloud(target.id)
            val dateLabel = AppDateLocalization.formatShortDateFromIso(
                target.mondayDateIso,
                target.mondayDateShortFr,
                lang
            )
            _toastMessage.value = txt(
                "Thème et plan d'étude appliqués au $dateLabel !",
                "Theme and study plan applied to $dateLabel!",
                "¡Tema y plan de estudio aplicados al $dateLabel!",
                lang
            )
        }
    }

    fun toggleShowPastMonths() {
        _showPastMonths.value = !_showPastMonths.value
    }

    fun toggleShowOnlyPending() {
        _showOnlyPending.value = !_showOnlyPending.value
    }

    fun toggleMonthExpanded(monthIndex: Int) {
        val current = _expandedMonths.value.toMutableSet()
        if (current.contains(monthIndex)) {
            current.remove(monthIndex)
        } else {
            current.add(monthIndex)
        }
        _expandedMonths.value = current
    }

    fun toggleSessionDone(session: StudySessionEntity) {
        viewModelScope.launch {
            repository.toggleCompleted(session)
            syncSessionToCloud(session.id)
        }
    }

    fun insertThemeOnDate(
        idea: StudyThemeIdea,
        year: Int,
        monthZeroIndexed: Int,
        dayOfMonth: Int
    ) {
        val articleText = StudyProgramSeedData.buildCompactChosenArticle(
            title = idea.title,
            materials = idea.materials,
            sourceUrl = idea.sourceUrl,
            maxLength = 400
        )
        val linksSection = if (idea.extraLinks.isNotEmpty()) {
            "\n\nLiens directs :\n" + idea.extraLinks.joinToString("\n") { "• ${it.label} : ${it.url}" }
        } else if (idea.sourceUrl.isNotBlank()) {
            "\n\nLien direct : ${idea.sourceUrl}"
        } else {
            ""
        }
        val notesText = buildString {
            if (idea.studyPlan.isNotBlank()) {
                append("Plan d'étude :\n")
                append(idea.studyPlan)
            }
            if (linksSection.isNotBlank()) {
                append(linksSection)
            }
        }.trim().take(4000)

        scheduleNewSessionOnDate(
            year = year,
            monthZeroIndexed = monthZeroIndexed,
            dayOfMonth = dayOfMonth,
            objective = idea.category.trim().ifBlank {
                if (profileType == StudyProgramSeedData.PROFILE_PERSONAL) "Étude individuelle" else "Culte familial"
            }.take(80),
            theme = idea.title.trim().take(200),
            references = idea.references.trim().take(300),
            chosenArticle = articleText,
            notes = notesText,
            isCompleted = false,
            jwOrgSuggestedTitle = idea.title.trim().take(200),
            jwOrgSuggestedUrl = idea.sourceUrl.trim()
        )
    }

    fun scheduleNewSessionOnDate(
        year: Int,
        monthZeroIndexed: Int,
        dayOfMonth: Int,
        objective: String,
        theme: String,
        references: String,
        chosenArticle: String = "",
        notes: String = "",
        isCompleted: Boolean = false,
        jwOrgSuggestedTitle: String = "",
        jwOrgSuggestedUrl: String = ""
    ) {
        val lang = LanguagePreferences.currentLanguage
        if (theme.isBlank()) {
            _toastMessage.value = txt(
                "Veuillez saisir un thème pour la session.",
                "Please enter a theme for the session.",
                "Por favor, ingresa un tema para la sesión.",
                lang
            )
            return
        }
        viewModelScope.launch {
            val created = repository.createCustomSessionOnDate(
                profileType = profileType,
                year = year,
                monthZeroIndexed = monthZeroIndexed,
                dayOfMonth = dayOfMonth,
                objective = objective,
                theme = theme,
                references = references,
                chosenArticle = chosenArticle,
                notes = notes,
                isCompleted = isCompleted,
                jwOrgSuggestedTitle = jwOrgSuggestedTitle,
                jwOrgSuggestedUrl = jwOrgSuggestedUrl
            )
            syncSessionToCloud(created.id)
            val dateLabel = AppDateLocalization.formatShortDateFromIso(
                created.mondayDateIso,
                created.mondayDateShortFr,
                lang
            )
            _toastMessage.value = if (isCompleted) {
                txt(
                    "Thème enregistré dans l'historique ($dateLabel).",
                    "Theme saved to history ($dateLabel).",
                    "Tema guardado en el historial ($dateLabel).",
                    lang
                )
            } else {
                val label = if (profileType == StudyProgramSeedData.PROFILE_PERSONAL) {
                    txt("Étude individuelle", "Personal Study", "Estudio personal", lang)
                } else {
                    txt("Culte familial", "Family Worship", "Adoración en familia", lang)
                }
                txt(
                    "$label planifié pour le $dateLabel !",
                    "$label scheduled for $dateLabel!",
                    "¡$label programado para el $dateLabel!",
                    lang
                )
            }
        }
    }

    fun rescheduleSessionToDate(
        sessionId: String,
        year: Int,
        monthZeroIndexed: Int,
        dayOfMonth: Int
    ) {
        viewModelScope.launch {
            val lang = LanguagePreferences.currentLanguage
            val updated = repository.rescheduleSession(
                sessionId = sessionId,
                year = year,
                monthZeroIndexed = monthZeroIndexed,
                dayOfMonth = dayOfMonth
            )
            if (updated != null) {
                syncSessionToCloud(updated.id)
                val dateLabel = AppDateLocalization.formatShortDateFromIso(
                    updated.mondayDateIso,
                    updated.mondayDateShortFr,
                    lang
                )
                _toastMessage.value = txt(
                    "Séance planifiée pour le $dateLabel !",
                    "Session scheduled for $dateLabel!",
                    "¡Sesión programada para el $dateLabel!",
                    lang
                )
            }
        }
    }

    fun deleteCustomSession(sessionId: String) {
        if (!sessionId.contains("_cal_")) return
        viewModelScope.launch {
            val lang = LanguagePreferences.currentLanguage
            repository.deleteCustomSession(sessionId)
            _toastMessage.value = txt(
                "Session supprimée du calendrier.",
                "Session removed from calendar.",
                "Sesión eliminada del calendario.",
                lang
            )
        }
    }

    fun updateChosenArticle(sessionId: String, article: String) {
        viewModelScope.launch {
            repository.updateChosenArticle(sessionId, article)
            syncSessionToCloud(sessionId)
        }
    }

    fun updateNotes(sessionId: String, notes: String) {
        viewModelScope.launch {
            repository.updateNotes(sessionId, notes)
            syncSessionToCloud(sessionId)
        }
    }

    fun updateTheme(
        sessionId: String,
        newTheme: String,
        newReferences: String,
        material: String = "",
        targetAudience: String = "all",
        offerCommunityShare: Boolean = false
    ) {
        viewModelScope.launch {
            val lang = LanguagePreferences.currentLanguage
            val cleanRefs = newReferences.trim()
            val cleanMaterial = material.trim()
            val combinedRefs = when {
                cleanRefs.isNotBlank() -> cleanRefs
                cleanMaterial.isNotBlank() -> cleanMaterial.take(120)
                else -> ""
            }
            repository.updateTheme(sessionId, newTheme, combinedRefs, isCustom = true)
            if (cleanMaterial.isNotBlank()) {
                val existing = repository.getSessionById(sessionId)
                if (existing != null && existing.notes.isBlank()) {
                    repository.updateNotes(sessionId, cleanMaterial)
                }
            }
            syncSessionToCloud(sessionId)

            if (offerCommunityShare && familyRepository != null && (cleanMaterial.isNotBlank() || cleanRefs.isNotBlank())) {
                _pendingShareProposal.value = CommunityThemeDraft(
                    title = newTheme.trim(),
                    references = cleanRefs,
                    material = cleanMaterial.ifBlank { cleanRefs },
                    category = if (profileType == StudyProgramSeedData.PROFILE_FAMILY) "Culte familial" else "Étude individuelle",
                    targetAudience = targetAudience
                )
            } else {
                _toastMessage.value = txt("Thème mis à jour.", "Theme updated.", "Tema actualizado.", lang)
            }
        }
    }

    fun confirmCommunityShareProposal() {
        val draft = _pendingShareProposal.value ?: return
        val repo = familyRepository ?: return
        val lang = LanguagePreferences.currentLanguage
        val authorName = uiState.value.userProfile?.displayName?.ifBlank {
            txt("Membre", "Member", "Miembro", lang)
        } ?: txt("Membre", "Member", "Miembro", lang)
        viewModelScope.launch {
            _pendingShareProposal.value = null
            val res = repo.proposeCommunityTheme(
                authorName = authorName,
                title = draft.title,
                references = draft.references,
                material = draft.material,
                category = draft.category,
                targetAudience = draft.targetAudience
            )
            _toastMessage.value = if (res.isSuccess) {
                txt(
                    "Thème envoyé ! Il sera visible à tous après validation par l'administrateur.",
                    "Theme sent! It will be visible to everyone once approved by an admin.",
                    "¡Tema enviado! Será visible para todos tras la aprobación del administrador.",
                    lang
                )
            } else {
                res.exceptionOrNull()?.localizedMessage ?: txt(
                    "Erreur lors de l'envoi du thème.",
                    "Error sending theme.",
                    "Error al enviar el tema.",
                    lang
                )
            }
        }
    }

    fun dismissCommunityShareProposal() {
        val lang = LanguagePreferences.currentLanguage
        _pendingShareProposal.value = null
        _toastMessage.value = txt(
            "Thème enregistré pour votre programme.",
            "Theme saved to your schedule.",
            "Tema guardado en tu programa.",
            lang
        )
    }

    fun moderateCommunityTheme(themeId: String, approve: Boolean) {
        val repo = familyRepository ?: return
        viewModelScope.launch {
            val lang = LanguagePreferences.currentLanguage
            val res = repo.moderateCommunityTheme(themeId, approve)
            _toastMessage.value = if (res.isSuccess) {
                if (approve) {
                    txt(
                        "Thème validé et publié à la communauté !",
                        "Theme approved and published to the community!",
                        "¡Tema aprobado y publicado en la comunidad!",
                        lang
                    )
                } else {
                    txt("Proposition refusée.", "Proposal declined.", "Propuesta rechazada.", lang)
                }
            } else {
                txt(
                    "Seul l'administrateur peut valider ou refuser ce thème.",
                    "Only an administrator can approve or decline this theme.",
                    "Solo un administrador puede aprobar o rechazar este tema.",
                    lang
                )
            }
        }
    }

    fun copyToPersonalStudy(session: StudySessionEntity) {
        viewModelScope.launch {
            val lang = LanguagePreferences.currentLanguage
            val ok = repository.copyFamilyThemeToPersonalStudy(
                theme = session.theme,
                references = session.references,
                weekNumber = session.week,
                monthIndex = session.monthIndex
            )
            if (ok && familyRepository != null && currentUid != null) {
                val targetId = "${StudyProgramSeedData.PROFILE_PERSONAL}_${session.monthIndex}_${session.week}"
                repository.getSessionById(targetId)?.let { personalTarget ->
                    familyRepository.syncPersonalSession(personalTarget)
                }
            }
            _toastMessage.value = if (ok) {
                txt(
                    "Thème envoyé vers votre onglet Étude individuelle (privé) !",
                    "Theme sent to your Personal Study tab (private)!",
                    "¡Tema enviado a tu pestaña Estudio personal (privado)!",
                    lang
                )
            } else {
                txt(
                    "Impossible de copier vers l'étude individuelle.",
                    "Unable to copy to Personal Study.",
                    "No se pudo copiar al Estudio personal.",
                    lang
                )
            }
        }
    }

    fun clearToast() {
        _toastMessage.value = null
    }

    fun generateFunActivitiesForSession(
        session: StudySessionEntity,
        audience: FunActivityAudience,
        extraPreference: String
    ) {
        if (session.theme.isBlank()) return
        val lang = LanguagePreferences.currentLanguage
        val isFamily = profileType == StudyProgramSeedData.PROFILE_FAMILY
        val childrenAges = if (isFamily) uiState.value.effectiveChildrenAges else emptyList()

        _funActivitiesState.value = FunActivitiesUiState(
            sessionId = session.id,
            isLoading = true,
            audience = audience,
            activities = emptyList(),
            errorMessage = null
        )

        viewModelScope.launch {
            try {
                val results = aiFunActivitiesService.suggestActivities(
                    theme = session.theme,
                    references = session.references,
                    contextNotes = session.notes,
                    audience = audience,
                    childrenAges = childrenAges,
                    isFamily = isFamily,
                    extraPreference = extraPreference,
                    lang = lang
                )
                _funActivitiesState.value = FunActivitiesUiState(
                    sessionId = session.id,
                    isLoading = false,
                    audience = audience,
                    activities = results,
                    errorMessage = null
                )
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                _funActivitiesState.value = FunActivitiesUiState(
                    sessionId = session.id,
                    isLoading = false,
                    audience = audience,
                    activities = emptyList(),
                    errorMessage = e.localizedMessage?.takeIf { it.isNotBlank() } ?: txt(
                        "Impossible de générer les activités pour le moment. Vérifiez votre connexion puis réessayez.",
                        "Unable to generate activities right now. Check your connection and try again.",
                        "No se pudieron generar actividades en este momento. Comprueba tu conexión e inténtalo de nuevo.",
                        lang
                    )
                )
            }
        }
    }

    fun saveFunActivityToSession(session: StudySessionEntity, activity: AiFunActivity) {
        viewModelScope.launch {
            val lang = LanguagePreferences.currentLanguage
            val existingNotes = repository.getSessionById(session.id)?.notes ?: session.notes
            val formatted = activity.formatForSessionNotes(lang)
            val merged = if (existingNotes.isBlank()) formatted else "${existingNotes.trimEnd()}\n\n$formatted"
            repository.updateNotes(session.id, merged)
            syncSessionToCloud(session.id)
            _toastMessage.value = txt(
                "Activité ajoutée aux notes de la séance !",
                "Activity added to session notes!",
                "¡Actividad añadida a las notas de la sesión!",
                lang
            )
        }
    }

    fun clearFunActivitiesState() {
        _funActivitiesState.value = FunActivitiesUiState()
    }

    private data class FilterParams(
        val query: String,
        val showPast: Boolean,
        val showPending: Boolean,
        val expanded: Set<Int>,
        val suggestionFilter: String?
    )

    private data class AiMeta(
        val isGenerating: Boolean,
        val progressText: String?,
        val progressFraction: Float,
        val error: String?
    )

    private data class SyncMeta(
        val isSyncing: Boolean,
        val isUpdatingThemes: Boolean,
        val message: String?,
        val isOffline: Boolean,
        val toast: String?,
        val aiMeta: AiMeta
    )

    private data class CloudContext(
        val userProfile: UserProfileDoc?,
        val quickFamilyViewOverride: QuickFamilyViewProfile?,
        val familyHousehold: FamilyHouseholdDoc?,
        val approvedCommunity: List<CommunityThemeDoc>,
        val mySubmitted: List<CommunityThemeDoc>,
        val pendingAdmin: List<CommunityThemeDoc>,
        val isAdmin: Boolean,
        val shareProposal: CommunityThemeDraft?
    )
}

class CulteFamilialViewModel(
    repository: StudyProgramRepository,
    currentUid: String? = null,
    familyRepository: FamilyAndCommunityRepository? = null
) : BaseStudyProgramViewModel(
    repository = repository,
    profileType = StudyProgramSeedData.PROFILE_FAMILY,
    currentUid = currentUid,
    familyRepository = familyRepository
)

class EtudeIndividuelleViewModel(
    repository: StudyProgramRepository,
    currentUid: String? = null,
    familyRepository: FamilyAndCommunityRepository? = null
) : BaseStudyProgramViewModel(
    repository = repository,
    profileType = StudyProgramSeedData.PROFILE_PERSONAL,
    currentUid = currentUid,
    familyRepository = familyRepository
)

class StudyProgramViewModelFactory(
    private val repository: StudyProgramRepository,
    private val currentUid: String? = null,
    private val familyRepository: FamilyAndCommunityRepository? = null
) : ViewModelProvider.Factory {
    @Suppress("UNCHECKED_CAST")
    override fun <T : ViewModel> create(modelClass: Class<T>): T {
        return when {
            modelClass.isAssignableFrom(CulteFamilialViewModel::class.java) ->
                CulteFamilialViewModel(repository, currentUid, familyRepository) as T
            modelClass.isAssignableFrom(EtudeIndividuelleViewModel::class.java) ->
                EtudeIndividuelleViewModel(repository, currentUid, familyRepository) as T
            else -> throw IllegalArgumentException("Unknown StudyProgramViewModel class: ${modelClass.name}")
        }
    }
}
