package com.example.ui.study

import android.content.Context
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.example.data.local.CustomStudyThemeEntity
import com.example.data.local.JwArticleCacheEntity
import com.example.data.local.JwReferenceBooksCatalog
import com.example.data.local.StudyCatalogSection
import com.example.data.local.StudyMaterialEntry
import com.example.data.local.StudyMaterialsCatalog
import com.example.data.local.StudyProgramSeedData
import com.example.data.local.StudySessionEntity
import com.example.data.local.StudyThemeIdea
import com.example.data.local.StudyThemePoolSource
import com.example.data.remote.CommunityThemeDoc
import com.example.data.remote.FamilyHouseholdDoc
import com.example.data.remote.FamilyProgramTailor
import com.example.data.remote.FamilyType
import com.example.data.remote.UserProfileDoc
import com.example.data.repository.FamilyAndCommunityRepository
import com.example.data.repository.StudyProgramRepository
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.async
import kotlinx.coroutines.awaitAll
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.util.Calendar
import java.util.concurrent.atomic.AtomicInteger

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

enum class QuickFamilyViewProfile(
    val labelFr: String,
    val defaultFamilyType: FamilyType,
    val testTagSuffix: String
) {
    COUPLE("Couple", FamilyType.COUPLE, "couple"),
    WITH_CHILDREN("Avec enfants", FamilyType.COUPLE_WITH_CHILDREN, "with_children"),
    SINGLE("Célibataire", FamilyType.SINGLE, "single");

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
    val monthGroups: List<MonthProgramGroup> = emptyList(),
    val expandedMonthIndices: Set<Int> = emptySet(),
    val cachedJwArticles: List<JwArticleCacheEntity> = emptyList(),
    val searchQuery: String = "",
    val showPastMonths: Boolean = false,
    val showOnlyPending: Boolean = false,
    val totalSessionsCount: Int = 0,
    val completedSessionsCount: Int = 0,
    val isSyncingJw: Boolean = false,
    val syncStatusMessage: String = "Cache local Room prêt hors-ligne",
    val isOffline: Boolean = false,
    val toastMessage: String? = null,
    val isLoading: Boolean = true,
    val isUpdatingThemes: Boolean = false,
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
    private val familyRepository: FamilyAndCommunityRepository? = null
) : ViewModel() {

    private val currentMonthIndex: Int = run {
        val now = Calendar.getInstance()
        StudyProgramSeedData.getMonthIndex(now.get(Calendar.YEAR), now.get(Calendar.MONTH)).coerceAtLeast(0)
    }

    private val _searchQuery = MutableStateFlow("")
    private val _showPastMonths = MutableStateFlow(false)
    private val _showOnlyPending = MutableStateFlow(false)
    private val _expandedMonths = MutableStateFlow(setOf(currentMonthIndex))
    private val _isSyncing = MutableStateFlow(false)
    private val _isUpdatingThemes = MutableStateFlow(false)
    private val _syncMessage = MutableStateFlow("Cache Room actif hors-ligne")
    private val _isOffline = MutableStateFlow(false)
    private val _toastMessage = MutableStateFlow<String?>(null)
    private val _isAdmin = MutableStateFlow(false)
    private val _pendingShareProposal = MutableStateFlow<CommunityThemeDraft?>(null)
    private val _selectedSuggestionFilter = MutableStateFlow<String?>(null)
    private val _quickFamilyViewOverride = MutableStateFlow<QuickFamilyViewProfile?>(null)
    private val _themeRotationCounter = AtomicInteger(0)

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

    private val syncMetaFlow = combine(
        _isSyncing,
        _isUpdatingThemes,
        _syncMessage,
        _isOffline,
        _toastMessage
    ) { syncing, updatingThemes, msg, offline, toast ->
        SyncMeta(syncing, updatingThemes, msg, offline, toast)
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
        cloudContextFlow
    ) { contentBundle, filters, syncMeta, cloud ->
        val (allSessions, cachedArticles, customThemes) = contentBundle
        withContext(Dispatchers.Default) {
            val totalCount = allSessions.size
        val completedTotal = allSessions.count { it.isCompleted }

        val minMonthIdx = if (filters.showPast) 0 else (currentMonthIndex - 1).coerceAtLeast(0)
        val filteredSessions = allSessions.filter { session ->
            val inRange = filters.query.isNotBlank() || session.monthIndex >= minMonthIdx
            val matchesQuery = filters.query.isBlank() ||
                session.theme.contains(filters.query, ignoreCase = true) ||
                session.references.contains(filters.query, ignoreCase = true) ||
                session.objective.contains(filters.query, ignoreCase = true) ||
                session.notes.contains(filters.query, ignoreCase = true) ||
                session.chosenArticle.contains(filters.query, ignoreCase = true) ||
                session.monthName.contains(filters.query, ignoreCase = true)
            val matchesPending = !filters.showPending || !session.isCompleted
            inRange && matchesQuery && matchesPending
        }

        val groups = filteredSessions
            .groupBy { it.monthIndex }
            .entries
            .sortedBy { it.key }
            .map { (mIdx, list) ->
                val sorted = list.sortedWith(compareBy<StudySessionEntity> { it.mondayDateIso }.thenBy { it.week })
                MonthProgramGroup(
                    monthIndex = mIdx,
                    monthName = sorted.firstOrNull()?.monthName ?: "",
                    isCurrentMonth = mIdx == currentMonthIndex,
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
        val famSummary = buildFamilySummary(effectiveFamilyType, childAges)
        val brackets = FamilyProgramTailor.describeAgeBrackets(famTypeCode, childAges)
        val baseSuggestions = if (profileType == StudyProgramSeedData.PROFILE_FAMILY) {
            FamilyProgramTailor.getTailoredSuggestions(famTypeCode, childAges)
        } else {
            (StudyMaterialsCatalog.entriesBySection(StudyCatalogSection.PERSONAL) +
                JwReferenceBooksCatalog.ALL_ENTRIES +
                StudyMaterialsCatalog.entriesBySection(StudyCatalogSection.DIFFICULTIES))
                .map { it.toStudyThemeIdea() }
        }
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
        val suggestions = (customIdeasForProfile + baseSuggestions)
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

        StudyProgramUiState(
            profileType = profileType,
            allSessions = allSessions,
            monthGroups = groups,
            expandedMonthIndices = if (filters.query.isNotBlank()) groups.map { it.monthIndex }.toSet() else filters.expanded,
            cachedJwArticles = cachedArticles,
            searchQuery = filters.query,
            showPastMonths = filters.showPast,
            showOnlyPending = filters.showPending,
            totalSessionsCount = totalCount,
            completedSessionsCount = completedTotal,
            isSyncingJw = syncMeta.isSyncing,
            syncStatusMessage = syncMeta.message,
            isOffline = syncMeta.isOffline,
            toastMessage = syncMeta.toast,
            isLoading = false,
            isUpdatingThemes = syncMeta.isUpdatingThemes,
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

    private fun buildFamilySummary(type: FamilyType, ages: List<Int>): String {
        return if (type.supportsChildren && ages.isNotEmpty()) {
            val agesStr = ages.joinToString(", ") { "$it ans" }
            "${type.labelFr} (${ages.size} : $agesStr)"
        } else {
            type.labelFr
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
        if (currentUid == null || sessions.isEmpty()) return
        val famId = uiState.value.userProfile?.familyId.orEmpty()
        val members = uiState.value.familyHousehold?.members?.ifEmpty { listOf(currentUid) }
            ?: listOf(currentUid)
        coroutineScope {
            sessions.chunked(8).forEach { batch ->
                batch.map { session ->
                    async {
                        if (session.profileType == StudyProgramSeedData.PROFILE_FAMILY) {
                            if (famId.isNotBlank()) {
                                repo.syncFamilySession(famId, members, session)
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
        _isOffline.value = !isOnline
        if (!isOnline) {
            _syncMessage.value = "Mode hors-ligne · Room actif"
        } else if (_syncMessage.value.contains("hors-ligne", ignoreCase = true) ||
            _syncMessage.value.contains("hors connexion", ignoreCase = true)
        ) {
            _syncMessage.value = "Connecté · Room synchronisé"
        }
    }

    fun syncWithJwOrg(context: Context, force: Boolean = false) {
        viewModelScope.launch {
            _isSyncing.value = true
            val outcome = repository.syncWithJwOrg(context, force)
            _isSyncing.value = false
            _isOffline.value = !outcome.syncedFromNetwork && outcome.statusMessage.contains("Hors connexion", ignoreCase = true)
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

    fun resetThemesToInitial(
        includePastAndCompleted: Boolean = false,
        keepExistingNotes: Boolean = true
    ) {
        if (_isUpdatingThemes.value) return
        viewModelScope.launch {
            _isUpdatingThemes.value = true
            try {
                val snapshot = uiState.value
                val updated = repository.resetProgramThemesToInitial(
                    profileType = profileType,
                    familyTypeCode = snapshot.effectiveFamilyTypeCode,
                    childrenAges = snapshot.effectiveChildrenAges,
                    includePastAndCompleted = includePastAndCompleted,
                    keepExistingNotes = keepExistingNotes,
                    currentMonthIndex = currentMonthIndex
                )
                withContext(Dispatchers.IO) {
                    syncSessionsBatchToCloud(updated)
                }
                _expandedMonths.value = _expandedMonths.value + currentMonthIndex
                _toastMessage.value = if (updated.isEmpty()) {
                    "Aucune séance à réinitialiser."
                } else {
                    "Programme réinitialisé aux thèmes initiaux (${updated.size} séances)."
                }
            } catch (e: Exception) {
                _toastMessage.value = "Impossible de réinitialiser les thèmes : ${e.localizedMessage ?: "erreur interne"}"
            } finally {
                _isUpdatingThemes.value = false
            }
        }
    }

    fun loadNewDifferentThemes(
        context: Context,
        source: StudyThemePoolSource = StudyThemePoolSource.ALL_VARIED,
        includePastAndCompleted: Boolean = false,
        keepExistingNotes: Boolean = true
    ) {
        if (_isUpdatingThemes.value) return
        viewModelScope.launch {
            _isUpdatingThemes.value = true
            try {
                if (source == StudyThemePoolSource.JW_ORG_LIVE) {
                    _isSyncing.value = true
                    val syncOutcome = runCatching { repository.syncWithJwOrg(context, force = true) }.getOrNull()
                    _isSyncing.value = false
                    if (syncOutcome != null) {
                        _isOffline.value = !syncOutcome.syncedFromNetwork &&
                            syncOutcome.statusMessage.contains("Hors connexion", ignoreCase = true)
                        _syncMessage.value = syncOutcome.statusMessage
                    }
                }
                val snapshot = uiState.value
                val nextRotation = _themeRotationCounter.incrementAndGet()
                val updated = repository.loadNewDifferentThemes(
                    profileType = profileType,
                    familyTypeCode = snapshot.effectiveFamilyTypeCode,
                    childrenAges = snapshot.effectiveChildrenAges,
                    source = source,
                    rotationSeed = nextRotation,
                    includePastAndCompleted = includePastAndCompleted,
                    keepExistingNotes = keepExistingNotes,
                    currentMonthIndex = currentMonthIndex
                )
                withContext(Dispatchers.IO) {
                    syncSessionsBatchToCloud(updated)
                }
                _expandedMonths.value = _expandedMonths.value + currentMonthIndex
                _toastMessage.value = if (updated.isEmpty()) {
                    "Aucun nouveau thème disponible pour cette sélection."
                } else {
                    "${updated.size} nouveaux thèmes chargés (différents du programme initial) !"
                }
            } catch (e: Exception) {
                _isSyncing.value = false
                _toastMessage.value = "Erreur lors du chargement des nouveaux thèmes : ${e.localizedMessage ?: "erreur"}"
            } finally {
                _isUpdatingThemes.value = false
            }
        }
    }

    fun applySuggestedThemeToNextSession(idea: StudyThemeIdea) {
        val target = uiState.value.monthGroups
            .flatMap { it.sessions }
            .firstOrNull { !it.isCompleted && it.monthIndex >= currentMonthIndex }
            ?: uiState.value.monthGroups.flatMap { it.sessions }.firstOrNull()
        if (target == null) {
            _toastMessage.value = "Aucune séance disponible."
            return
        }
        applyThemeToSession(target, idea)
    }

    fun applyThemeToSession(target: StudySessionEntity, idea: StudyThemeIdea) {
        viewModelScope.launch {
            repository.applyThemeIdeaToSession(target.id, idea)
            syncSessionToCloud(target.id)
            _toastMessage.value = "Thème et plan d'étude appliqués au ${target.mondayDateShortFr} !"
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
        if (theme.isBlank()) {
            _toastMessage.value = "Veuillez saisir un thème pour la session."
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
            _toastMessage.value = if (isCompleted) {
                "Thème enregistré dans l'historique (${created.mondayDateShortFr})."
            } else {
                val label = if (profileType == StudyProgramSeedData.PROFILE_PERSONAL) "Étude individuelle" else "Culte familial"
                "$label planifié pour le ${created.mondayDateShortFr} !"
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
            val updated = repository.rescheduleSession(
                sessionId = sessionId,
                year = year,
                monthZeroIndexed = monthZeroIndexed,
                dayOfMonth = dayOfMonth
            )
            if (updated != null) {
                syncSessionToCloud(updated.id)
                _toastMessage.value = "Séance planifiée pour le ${updated.mondayDateShortFr} !"
            }
        }
    }

    fun deleteCustomSession(sessionId: String) {
        if (!sessionId.contains("_cal_")) return
        viewModelScope.launch {
            repository.deleteCustomSession(sessionId)
            _toastMessage.value = "Session supprimée du calendrier."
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
                _toastMessage.value = "Thème mis à jour."
            }
        }
    }

    fun confirmCommunityShareProposal() {
        val draft = _pendingShareProposal.value ?: return
        val repo = familyRepository ?: return
        val authorName = uiState.value.userProfile?.displayName?.ifBlank { "Membre" } ?: "Membre"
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
                "Thème envoyé ! Il sera visible à tous après validation par l'administrateur."
            } else {
                res.exceptionOrNull()?.localizedMessage ?: "Erreur lors de l'envoi du thème."
            }
        }
    }

    fun dismissCommunityShareProposal() {
        _pendingShareProposal.value = null
        _toastMessage.value = "Thème enregistré pour votre programme."
    }

    fun moderateCommunityTheme(themeId: String, approve: Boolean) {
        val repo = familyRepository ?: return
        viewModelScope.launch {
            val res = repo.moderateCommunityTheme(themeId, approve)
            _toastMessage.value = if (res.isSuccess) {
                if (approve) "Thème validé et publié à la communauté !" else "Proposition refusée."
            } else {
                "Seul l'administrateur peut valider ou refuser ce thème."
            }
        }
    }

    fun copyToPersonalStudy(session: StudySessionEntity) {
        viewModelScope.launch {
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
                "Thème envoyé vers votre onglet Étude individuelle (privé) !"
            } else {
                "Impossible de copier vers l'étude individuelle."
            }
        }
    }

    fun clearToast() {
        _toastMessage.value = null
    }

    private data class FilterParams(
        val query: String,
        val showPast: Boolean,
        val showPending: Boolean,
        val expanded: Set<Int>,
        val suggestionFilter: String?
    )

    private data class SyncMeta(
        val isSyncing: Boolean,
        val isUpdatingThemes: Boolean,
        val message: String,
        val isOffline: Boolean,
        val toast: String?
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
