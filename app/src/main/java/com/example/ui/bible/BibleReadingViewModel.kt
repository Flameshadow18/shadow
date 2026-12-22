package com.example.ui.bible

import android.content.Context
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.example.data.local.BibleCalendarNoteEntity
import com.example.data.local.BiblePlanConfig
import com.example.data.local.BiblePlanDuration
import com.example.data.local.BiblePlanEngine
import com.example.data.local.BiblePlanOrder
import com.example.data.local.BiblePlanPreferences
import com.example.data.local.BibleReadingEntity
import com.example.data.local.StudyProgramSeedData
import com.example.data.local.StudySessionEntity
import com.example.data.local.ThemeMaterialNoteDao
import com.example.data.local.ThemeMaterialNoteEntity
import com.example.data.local.ThemeMaterialProgressDao
import com.example.data.local.ThemeMaterialProgressEntity
import com.example.data.remote.AdaptedBibleStory
import com.example.data.remote.AiBibleStoryService
import com.example.data.remote.BibleStorySuggestion
import com.example.data.remote.StoryAgeAudience
import com.example.data.remote.StoryTone
import com.example.data.repository.BibleReadingRepository
import com.example.data.repository.StudyProgramRepository
import com.example.i18n.AppLanguage
import com.example.i18n.BibleLocalization
import com.example.i18n.LanguagePreferences
import com.example.i18n.txt
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Locale

enum class ReadingDayStatus {
    READ,      // Vu / Lu (complété)
    MISSED,    // Manqué (date passée et non complété)
    TODAY,     // Aujourd'hui (en cours)
    UPCOMING   // À venir (date future)
}

data class BibleReadingItem(
    val entity: BibleReadingEntity,
    val scheduledDateIso: String,
    val scheduledDateStr: String,
    val isToday: Boolean,
    val isPast: Boolean,
    val dayStatus: ReadingDayStatus,
    val planPosition: Int = entity.id,
    val themeGroupLabel: String = entity.sectionName,
    val displayBook: String = entity.book,
    val displayChapters: String = entity.chapters,
    val portionKey: String = "${entity.id}_1_1",
    val partIndex: Int = 1,
    val totalPartsForEntity: Int = 1,
    val isCompletedForPlan: Boolean = entity.isCompleted,
    val canonicalBook: String = entity.book,
    val canonicalChapters: String = displayChapters
)

data class SectionStat(
    val id: Int,
    val name: String,
    val colorHex: String,
    val completed: Int,
    val total: Int,
    val percent: Int
)

data class EvolutionStats(
    val completedCount: Int = 0,
    val totalCount: Int = 364,
    val progressPercent: Int = 0,
    val remainingCount: Int = 364,
    val missedCount: Int = 0,
    val notesCount: Int = 0,
    val sectionStats: List<SectionStat> = emptyList(),
    val estimatedEndDateStr: String = ""
)

data class BibleReadingUiState(
    val items: List<BibleReadingItem> = emptyList(),
    val allEnrichedItems: List<BibleReadingItem> = emptyList(),
    val bibleNotesList: List<BibleReadingEntity> = emptyList(),
    val familyNotesList: List<StudySessionEntity> = emptyList(),
    val personalNotesList: List<StudySessionEntity> = emptyList(),
    val totalCount: Int = 364,
    val completedCount: Int = 0,
    val notesCount: Int = 0,
    val searchQuery: String = "",
    val selectedSectionId: Int? = null,
    val showOnlyPending: Boolean = false,
    val showOnlyNotes: Boolean = false,
    val isLoading: Boolean = true,
    val planConfig: BiblePlanConfig = BiblePlanConfig(),
    val isPlanConfigSaved: Boolean = false,
    val evolutionStats: EvolutionStats = EvolutionStats(),
    val checkedChapterKeys: Set<String> = emptySet(),
    val calendarNotesList: List<BibleCalendarNoteEntity> = emptyList(),
    val calendarNotesByKey: Map<String, BibleCalendarNoteEntity> = emptyMap(),
    val themeMaterialNotesList: List<ThemeMaterialNoteEntity> = emptyList(),
    val readMaterialsList: List<ThemeMaterialProgressEntity> = emptyList()
) {
    val progressPercent: Int
        get() = if (totalCount > 0) (completedCount * 100) / totalCount else 0
}

data class BibleStoryModeUiState(
    val topicOrPassage: String = "",
    val selectedAudience: StoryAgeAudience = StoryAgeAudience.AUTO,
    val selectedTone: StoryTone = StoryTone.BEDTIME_CALM,
    val isSuggestingStories: Boolean = false,
    val suggestions: List<BibleStorySuggestion> = emptyList(),
    val suggestionsError: String? = null,
    val isAdaptingStory: Boolean = false,
    val adaptedStoryTitle: String? = null,
    val adaptedStoryRef: String? = null,
    val adaptedStory: AdaptedBibleStory? = null,
    val adaptError: String? = null,
    val noteSavedMessage: String? = null,
    val isDyslexiaMode: Boolean = false,
    val isSimplifiedStory: Boolean = false
)

class BibleReadingViewModel(
    private val repository: BibleReadingRepository,
    private val studyRepository: StudyProgramRepository? = null,
    private val startDateMillis: Long? = null,
    private val planPreferences: BiblePlanPreferences? = null,
    private val themeNoteDao: ThemeMaterialNoteDao? = null,
    private val themeProgressDao: ThemeMaterialProgressDao? = null,
    private val aiBibleStoryService: AiBibleStoryService = AiBibleStoryService()
) : ViewModel() {

    @Volatile private var planModifiedLocally = false
    @Volatile private var progressModifiedLocally = false

    private val _searchQuery = MutableStateFlow("")
    private val _selectedSectionId = MutableStateFlow<Int?>(null)
    private val _showOnlyPending = MutableStateFlow(false)
    private val _showOnlyNotes = MutableStateFlow(false)
    private val _planConfig = MutableStateFlow(
        BiblePlanConfig(startDateMillis = startDateMillis ?: defaultStartDateMillis())
    )
    private val _isPlanConfigSaved = MutableStateFlow(false)
    private val _completedSliceKeys = MutableStateFlow<Set<String>>(emptySet())
    private val _completedChapterKeys = MutableStateFlow<Set<String>>(emptySet())
    private val _storyModeState = MutableStateFlow(BibleStoryModeUiState())
    val storyModeState: StateFlow<BibleStoryModeUiState> = _storyModeState.asStateFlow()

    init {
        if (planPreferences != null) {
            viewModelScope.launch(Dispatchers.IO) {
                val cfg = planPreferences.loadConfig()
                val configured = planPreferences.isPlanExplicitlyConfigured()
                val slices = planPreferences.loadCompletedSliceKeys()
                val chapters = planPreferences.loadCompletedChapterKeys()
                if (!planModifiedLocally) {
                    _planConfig.value = cfg
                    _isPlanConfigSaved.value = configured
                }
                if (!progressModifiedLocally) {
                    _completedSliceKeys.value = slices
                    _completedChapterKeys.value = chapters
                }
            }
        }
        viewModelScope.launch(Dispatchers.IO) {
            repository.seedIfEmpty()
        }
    }

    private val filterFlow = combine(
        combine(_searchQuery, _selectedSectionId, _showOnlyPending, _showOnlyNotes) { q, sec, pend, notes ->
            FilterBundle(q, sec, pend, notes, _planConfig.value, _isPlanConfigSaved.value)
        },
        _planConfig,
        _isPlanConfigSaved,
        LanguagePreferences.languageFlow
    ) { base, plan, saved, lang ->
        base.copy(planConfig = plan, isPlanConfigSaved = saved, language = lang)
    }

    private val studyNotesFlow = if (studyRepository != null) {
        combine(
            studyRepository.getSessionsWithNotes(StudyProgramSeedData.PROFILE_FAMILY),
            studyRepository.getSessionsWithNotes(StudyProgramSeedData.PROFILE_PERSONAL)
        ) { fam, pers -> fam to pers }
    } else {
        flowOf(emptyList<StudySessionEntity>() to emptyList<StudySessionEntity>())
    }

    private val progressKeysFlow = combine(
        _completedSliceKeys,
        _completedChapterKeys
    ) { sliceKeys, chapterKeys ->
        sliceKeys to chapterKeys
    }

    private val calendarAndThemeNotesFlow = combine(
        repository.allCalendarNotes,
        themeNoteDao?.observeAllNotes() ?: flowOf(emptyList()),
        themeProgressDao?.observeReadMaterials() ?: flowOf(emptyList())
    ) { calNotes, themeNotes, readMats ->
        Triple(calNotes, themeNotes, readMats)
    }

    val uiState: StateFlow<BibleReadingUiState> = combine(
        repository.allReadings,
        filterFlow,
        studyNotesFlow,
        progressKeysFlow,
        calendarAndThemeNotesFlow
    ) { allEntities, filters, (famNotes, persNotes), (sliceKeys, chapterKeys), (calendarNotes, themeNotes, readMaterials) ->
        withContext(Dispatchers.Default) {
        val lang = filters.language
        val dateFormatPattern = when (lang) {
            AppLanguage.FRENCH -> "EEE d MMM yyyy"
            AppLanguage.ENGLISH -> "EEE, MMM d, yyyy"
            AppLanguage.SPANISH -> "EEE d MMM yyyy"
        }
        val fullDateFormatPattern = when (lang) {
            AppLanguage.FRENCH -> "d MMMM yyyy"
            AppLanguage.ENGLISH -> "MMMM d, yyyy"
            AppLanguage.SPANISH -> "d 'de' MMMM 'de' yyyy"
        }
        val dateFormat = SimpleDateFormat(dateFormatPattern, lang.locale)
        val isoFormat = SimpleDateFormat("yyyy-MM-dd", Locale.US)
        val fullDateFormat = SimpleDateFormat(fullDateFormatPattern, lang.locale)

        val activePlan = filters.planConfig
        val effectiveStartMillis = startDateMillis ?: activePlan.startDateMillis

        val calendar = Calendar.getInstance().apply {
            timeInMillis = effectiveStartMillis
            set(Calendar.HOUR_OF_DAY, 0)
            set(Calendar.MINUTE, 0)
            set(Calendar.SECOND, 0)
            set(Calendar.MILLISECOND, 0)
        }
        val startTime = calendar.timeInMillis

        val todayCal = Calendar.getInstance().apply {
            set(Calendar.HOUR_OF_DAY, 0)
            set(Calendar.MINUTE, 0)
            set(Calendar.SECOND, 0)
            set(Calendar.MILLISECOND, 0)
        }
        val todayIso = isoFormat.format(todayCal.time)

        val scheduledList = BiblePlanEngine.scheduleReadings(allEntities, activePlan)
        val bibleWithNotes = allEntities.filter { !it.notes.isNullOrBlank() }

        val maxDayOffset = scheduledList.maxOfOrNull { it.dayOffset } ?: (activePlan.duration.totalDays - 1)
        val endCal = Calendar.getInstance().apply {
            timeInMillis = startTime
            add(Calendar.DAY_OF_YEAR, maxDayOffset.coerceAtLeast(0))
        }
        val estimatedEnd = fullDateFormat.format(endCal.time)

        val sectionMap = mutableMapOf<Int, Triple<String, String, Int>>()
        val sectionDoneMap = mutableMapOf<Int, Int>()

        for (e in allEntities) {
            val current = sectionMap[e.sectionId]
            if (current == null) {
                sectionMap[e.sectionId] = Triple(e.sectionName, e.sectionColor, 1)
            } else {
                sectionMap[e.sectionId] = Triple(current.first, current.second, current.third + 1)
            }
            if (e.isCompleted) {
                sectionDoneMap[e.sectionId] = (sectionDoneMap[e.sectionId] ?: 0) + 1
            }
        }

        val sectionStats = sectionMap.entries.sortedBy { it.key }.map { (secId, triple) ->
            val done = sectionDoneMap[secId] ?: 0
            val total = triple.third
            val p = if (total > 0) (done * 100) / total else 0
            SectionStat(
                id = secId,
                name = BibleLocalization.translateSection(triple.first, lang),
                colorHex = triple.second,
                completed = done,
                total = total,
                percent = p
            )
        }

        var missedCount = 0
        val readingCal = Calendar.getInstance()
        val todayWord = txt("Aujourd'hui", "Today", "Hoy", lang)
        val enriched = scheduledList.map { scheduled ->
            val entity = scheduled.entity
            readingCal.timeInMillis = startTime
            readingCal.add(Calendar.DAY_OF_YEAR, scheduled.dayOffset)
            val readingIso = isoFormat.format(readingCal.time)
            val dateLabel = dateFormat.format(readingCal.time)
            val isToday = readingIso == todayIso
            val isPast = readingIso < todayIso

            val isDoneForPlan = entity.isCompleted ||
                (scheduled.totalPartsForEntity > 1 && sliceKeys.contains(scheduled.portionKey))

            val status = when {
                isDoneForPlan -> ReadingDayStatus.READ
                isPast -> ReadingDayStatus.MISSED
                isToday -> ReadingDayStatus.TODAY
                else -> ReadingDayStatus.UPCOMING
            }
            if (status == ReadingDayStatus.MISSED) missedCount++

            BibleReadingItem(
                entity = entity,
                scheduledDateIso = readingIso,
                scheduledDateStr = if (isToday) "$todayWord ($dateLabel)" else dateLabel,
                isToday = isToday,
                isPast = isPast,
                dayStatus = status,
                planPosition = scheduled.planPosition,
                themeGroupLabel = scheduled.localizedThemeGroupLabel(lang),
                displayBook = scheduled.localizedDisplayBook(lang),
                displayChapters = scheduled.localizedDisplayChapters(lang),
                portionKey = scheduled.portionKey,
                partIndex = scheduled.partIndex,
                totalPartsForEntity = scheduled.totalPartsForEntity,
                isCompletedForPlan = isDoneForPlan,
                canonicalBook = scheduled.displayBook,
                canonicalChapters = scheduled.displayChapters
            )
        }

        val totalPortions = enriched.size.coerceAtLeast(allEntities.size).coerceAtLeast(364)
        val completedPortions = enriched.count { it.isCompletedForPlan }
        val remainingPortions = (enriched.size - completedPortions).coerceAtLeast(0)

        val evolution = EvolutionStats(
            completedCount = completedPortions,
            totalCount = totalPortions,
            progressPercent = if (enriched.isNotEmpty()) (completedPortions * 100) / enriched.size else 0,
            remainingCount = remainingPortions,
            missedCount = missedCount,
            notesCount = bibleWithNotes.size,
            sectionStats = sectionStats,
            estimatedEndDateStr = estimatedEnd
        )

        val calendarNotesMap = calendarNotes.associateBy { it.noteKey }

        val filtered = enriched.filter { item ->
            val itemChapterNotes = BibleCalendarHelper.extractChapters(
                item.canonicalBook,
                item.canonicalChapters,
                lang
            ).mapNotNull { calendarNotesMap[BibleCalendarNoteEntity.chapterKey(it.storageFullLabel)] }
            val dateNote = calendarNotesMap[BibleCalendarNoteEntity.dateKey(item.scheduledDateIso)]
            val localizedSection = BibleLocalization.translateSection(item.entity.sectionName, lang)

            val matchesQuery = filters.query.isBlank() ||
                item.displayBook.contains(filters.query, ignoreCase = true) ||
                item.displayChapters.contains(filters.query, ignoreCase = true) ||
                item.entity.book.contains(filters.query, ignoreCase = true) ||
                item.entity.chapters.contains(filters.query, ignoreCase = true) ||
                item.entity.sectionName.contains(filters.query, ignoreCase = true) ||
                localizedSection.contains(filters.query, ignoreCase = true) ||
                item.themeGroupLabel.contains(filters.query, ignoreCase = true) ||
                (item.entity.notes?.contains(filters.query, ignoreCase = true) == true) ||
                itemChapterNotes.any { it.content.contains(filters.query, ignoreCase = true) } ||
                (dateNote?.content?.contains(filters.query, ignoreCase = true) == true)

            val matchesSection = filters.sectionId == null || item.entity.sectionId == filters.sectionId
            val matchesPending = !filters.pendingOnly || !item.isCompletedForPlan
            val matchesNotes = !filters.notesOnly ||
                !item.entity.notes.isNullOrBlank() ||
                itemChapterNotes.isNotEmpty() ||
                dateNote != null

            matchesQuery && matchesSection && matchesPending && matchesNotes
        }

        val totalNotesCount = bibleWithNotes.size + calendarNotes.size

        BibleReadingUiState(
            items = filtered,
            allEnrichedItems = enriched,
            bibleNotesList = bibleWithNotes,
            familyNotesList = famNotes,
            personalNotesList = persNotes,
            totalCount = totalPortions,
            completedCount = completedPortions,
            notesCount = totalNotesCount,
            searchQuery = filters.query,
            selectedSectionId = filters.sectionId,
            showOnlyPending = filters.pendingOnly,
            showOnlyNotes = filters.notesOnly,
            isLoading = false,
            planConfig = activePlan,
            isPlanConfigSaved = filters.isPlanConfigSaved,
            evolutionStats = evolution,
            checkedChapterKeys = chapterKeys,
            calendarNotesList = calendarNotes,
            calendarNotesByKey = calendarNotesMap,
            themeMaterialNotesList = themeNotes,
            readMaterialsList = readMaterials
        )
        }
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5000),
        initialValue = BibleReadingUiState()
    )

    fun updatePlanDuration(duration: BiblePlanDuration) {
        updateBiblePlan(
            duration = duration,
            order = _planConfig.value.order,
            startToday = false,
            markConfigured = false
        )
    }

    fun updatePlanOrder(order: BiblePlanOrder) {
        updateBiblePlan(
            duration = _planConfig.value.duration,
            order = order,
            startToday = false,
            markConfigured = false
        )
    }

    fun confirmInlinePlanConfig() {
        planModifiedLocally = true
        _isPlanConfigSaved.value = true
        planPreferences?.saveConfig(_planConfig.value)
        planPreferences?.markPlanExplicitlyConfigured(true)
    }

    fun updateBiblePlan(
        duration: BiblePlanDuration,
        order: BiblePlanOrder,
        startToday: Boolean = false,
        markConfigured: Boolean = true
    ) {
        planModifiedLocally = true
        val current = _planConfig.value
        val newStart = if (startToday) {
            Calendar.getInstance().apply {
                set(Calendar.HOUR_OF_DAY, 0)
                set(Calendar.MINUTE, 0)
                set(Calendar.SECOND, 0)
                set(Calendar.MILLISECOND, 0)
            }.timeInMillis
        } else {
            current.startDateMillis
        }
        val updated = BiblePlanConfig(
            duration = duration,
            order = order,
            startDateMillis = newStart
        )
        _planConfig.value = updated
        planPreferences?.saveConfig(updated)
        if (markConfigured) {
            _isPlanConfigSaved.value = true
            planPreferences?.markPlanExplicitlyConfigured(true)
        }
    }

    fun onSearchQueryChanged(newQuery: String) {
        _searchQuery.value = newQuery
    }

    fun onSectionSelected(sectionId: Int?) {
        _selectedSectionId.value = sectionId
    }

    fun toggleShowOnlyPending() {
        _showOnlyPending.value = !_showOnlyPending.value
    }

    fun toggleShowOnlyNotes() {
        _showOnlyNotes.value = !_showOnlyNotes.value
    }

    fun toggleReadingCompleted(item: BibleReadingItem) {
        progressModifiedLocally = true
        viewModelScope.launch {
            val targetCompleted = !item.isCompletedForPlan
            val updatedSlices = _completedSliceKeys.value.toMutableSet()
            val updatedChapters = _completedChapterKeys.value.toMutableSet()
            applyReadingCompleted(
                item = item,
                completed = targetCompleted,
                updatedSlices = updatedSlices,
                updatedChapters = updatedChapters,
                rehydratedEntities = mutableSetOf(),
                clearChapterKeys = true
            )
            persistSlicesAndChapters(updatedSlices, updatedChapters)
        }
    }

    fun setReadingCompleted(item: BibleReadingItem, completed: Boolean) {
        progressModifiedLocally = true
        viewModelScope.launch {
            val updatedSlices = _completedSliceKeys.value.toMutableSet()
            val updatedChapters = _completedChapterKeys.value.toMutableSet()
            applyReadingCompleted(
                item = item,
                completed = completed,
                updatedSlices = updatedSlices,
                updatedChapters = updatedChapters,
                rehydratedEntities = mutableSetOf(),
                clearChapterKeys = true
            )
            persistSlicesAndChapters(updatedSlices, updatedChapters)
        }
    }

    fun markAllReadingsForDay(items: List<BibleReadingItem>, completed: Boolean) {
        if (items.isEmpty()) return
        progressModifiedLocally = true
        viewModelScope.launch {
            val updatedSlices = _completedSliceKeys.value.toMutableSet()
            val updatedChapters = _completedChapterKeys.value.toMutableSet()
            val rehydratedEntities = mutableSetOf<Int>()
            items.forEach { item ->
                applyReadingCompleted(
                    item = item,
                    completed = completed,
                    updatedSlices = updatedSlices,
                    updatedChapters = updatedChapters,
                    rehydratedEntities = rehydratedEntities,
                    clearChapterKeys = true
                )
            }
            persistSlicesAndChapters(updatedSlices, updatedChapters)
        }
    }

    fun toggleChapterCompleted(item: BibleReadingItem, chapterKeySuffix: String) {
        progressModifiedLocally = true
        viewModelScope.launch {
            val chapters = BibleCalendarHelper.extractChapters(item.canonicalBook, item.canonicalChapters)
            if (chapters.size <= 1) {
                val updatedSlices = _completedSliceKeys.value.toMutableSet()
                val updatedChapters = _completedChapterKeys.value.toMutableSet()
                applyReadingCompleted(
                    item = item,
                    completed = !item.isCompletedForPlan,
                    updatedSlices = updatedSlices,
                    updatedChapters = updatedChapters,
                    rehydratedEntities = mutableSetOf(),
                    clearChapterKeys = true
                )
                persistSlicesAndChapters(updatedSlices, updatedChapters)
                return@launch
            }

            val allKeysForPortion = chapters.map {
                BibleCalendarHelper.chapterStorageKey(item.portionKey, it.keySuffix)
            }
            val currentCheckedForPortion = if (item.isCompletedForPlan) {
                allKeysForPortion.toMutableSet()
            } else {
                _completedChapterKeys.value.filterTo(mutableSetOf()) {
                    it.startsWith("${item.portionKey}#")
                }
            }

            val targetKey = BibleCalendarHelper.chapterStorageKey(item.portionKey, chapterKeySuffix)
            if (currentCheckedForPortion.contains(targetKey)) {
                currentCheckedForPortion.remove(targetKey)
            } else {
                currentCheckedForPortion.add(targetKey)
            }

            val updatedSlices = _completedSliceKeys.value.toMutableSet()
            val updatedChapters = _completedChapterKeys.value.toMutableSet()
            updatedChapters.removeAll { it.startsWith("${item.portionKey}#") }

            val allChaptersDone = allKeysForPortion.all { currentCheckedForPortion.contains(it) }
            if (allChaptersDone) {
                persistSlicesAndChapters(updatedSlices, updatedChapters)
                applyReadingCompleted(
                    item = item,
                    completed = true,
                    updatedSlices = updatedSlices,
                    updatedChapters = updatedChapters,
                    rehydratedEntities = mutableSetOf(),
                    clearChapterKeys = true
                )
                persistSlicesAndChapters(updatedSlices, updatedChapters)
            } else {
                updatedChapters.addAll(currentCheckedForPortion)
                persistSlicesAndChapters(updatedSlices, updatedChapters)
                if (item.isCompletedForPlan) {
                    applyReadingCompleted(
                        item = item,
                        completed = false,
                        updatedSlices = updatedSlices,
                        updatedChapters = updatedChapters,
                        rehydratedEntities = mutableSetOf(),
                        clearChapterKeys = false
                    )
                    persistSlicesAndChapters(updatedSlices, updatedChapters)
                }
            }
        }
    }

    private suspend fun applyReadingCompleted(
        item: BibleReadingItem,
        completed: Boolean,
        updatedSlices: MutableSet<String>,
        updatedChapters: MutableSet<String>,
        rehydratedEntities: MutableSet<Int>,
        clearChapterKeys: Boolean
    ) {
        if (clearChapterKeys) {
            updatedChapters.removeAll { it.startsWith("${item.portionKey}#") }
        }

        if (item.totalPartsForEntity <= 1) {
            repository.setCompleted(item.entity.id, completed)
            return
        }

        val siblingKeys = uiState.value.allEnrichedItems
            .filter { it.entity.id == item.entity.id }
            .map { it.portionKey }
            .ifEmpty { listOf(item.portionKey) }

        if (!completed) {
            if (item.entity.isCompleted && rehydratedEntities.add(item.entity.id)) {
                updatedSlices.addAll(siblingKeys)
            }
            updatedSlices.remove(item.portionKey)
            repository.setCompleted(item.entity.id, false)
        } else {
            updatedSlices.add(item.portionKey)
            val allDone = siblingKeys.all { updatedSlices.contains(it) }
            if (allDone) {
                repository.setCompleted(item.entity.id, true)
            }
        }
    }

    private fun persistSlicesAndChapters(
        updatedSlices: Set<String>,
        updatedChapters: Set<String>
    ) {
        if (updatedSlices != _completedSliceKeys.value) {
            val copy = updatedSlices.toSet()
            _completedSliceKeys.value = copy
            planPreferences?.saveCompletedSliceKeys(copy)
        }
        if (updatedChapters != _completedChapterKeys.value) {
            val copy = updatedChapters.toSet()
            _completedChapterKeys.value = copy
            planPreferences?.saveCompletedChapterKeys(copy)
        }
    }

    fun updateReadingNotes(readingId: Int, notes: String) {
        viewModelScope.launch {
            repository.updateNotes(readingId, notes)
        }
    }

    fun saveDateNote(dateIso: String, content: String) {
        viewModelScope.launch {
            repository.saveCalendarDateNote(dateIso = dateIso, content = content)
        }
    }

    fun saveChapterNote(dateIso: String, chapterFullLabel: String, content: String) {
        viewModelScope.launch {
            repository.saveChapterNote(
                dateIso = dateIso,
                chapterFullLabel = chapterFullLabel,
                content = content
            )
        }
    }

    fun reloadFromPreferences() {
        val prefs = planPreferences ?: return
        viewModelScope.launch(Dispatchers.IO) {
            planModifiedLocally = true
            progressModifiedLocally = true
            _planConfig.value = prefs.loadConfig()
            _isPlanConfigSaved.value = prefs.isPlanExplicitlyConfigured()
            _completedSliceKeys.value = prefs.loadCompletedSliceKeys()
            _completedChapterKeys.value = prefs.loadCompletedChapterKeys()
        }
    }

    fun updateStoryTopicInput(value: String) {
        _storyModeState.value = _storyModeState.value.copy(topicOrPassage = value)
    }

    fun updateStoryPreferences(audience: StoryAgeAudience, tone: StoryTone) {
        _storyModeState.value = _storyModeState.value.copy(
            selectedAudience = audience,
            selectedTone = tone
        )
    }

    fun suggestBibleStories(
        passageOrTheme: String,
        audience: StoryAgeAudience,
        childrenAges: List<Int>
    ) {
        val lang = LanguagePreferences.currentLanguage
        _storyModeState.value = _storyModeState.value.copy(
            topicOrPassage = passageOrTheme,
            selectedAudience = audience,
            isSuggestingStories = true,
            suggestionsError = null,
            noteSavedMessage = null
        )
        viewModelScope.launch {
            try {
                val results = aiBibleStoryService.suggestStories(
                    passageOrTheme = passageOrTheme,
                    audience = audience,
                    childrenAges = childrenAges,
                    lang = lang
                )
                _storyModeState.value = _storyModeState.value.copy(
                    isSuggestingStories = false,
                    suggestions = results,
                    suggestionsError = null
                )
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                android.util.Log.e("BibleReadingVM", "Failed to suggest Bible stories", e)
                _storyModeState.value = _storyModeState.value.copy(
                    isSuggestingStories = false,
                    suggestionsError = e.localizedMessage?.takeIf { it.isNotBlank() } ?: txt(
                        "Impossible de proposer des histoires pour le moment. Vérifiez votre connexion et réessayez.",
                        "Unable to suggest stories right now. Check your connection and try again.",
                        "No se pudieron sugerir historias en este momento. Comprueba tu conexión e inténtalo de nuevo.",
                        lang
                    )
                )
            }
        }
    }

    fun toggleDyslexiaMode() {
        _storyModeState.value = _storyModeState.value.copy(
            isDyslexiaMode = !_storyModeState.value.isDyslexiaMode
        )
    }

    fun adaptBibleStory(
        title: String,
        bibleReference: String,
        audience: StoryAgeAudience,
        tone: StoryTone,
        childrenAges: List<Int>,
        extraInstruction: String = "",
        simplifiedForDyslexia: Boolean = _storyModeState.value.isDyslexiaMode
    ) {
        if (title.isBlank() && bibleReference.isBlank()) return
        val lang = LanguagePreferences.currentLanguage
        val effectiveTitle = title.ifBlank { bibleReference }
        _storyModeState.value = _storyModeState.value.copy(
            selectedAudience = audience,
            selectedTone = tone,
            isAdaptingStory = true,
            adaptedStoryTitle = effectiveTitle,
            adaptedStoryRef = bibleReference,
            adaptedStory = null,
            adaptError = null,
            noteSavedMessage = null,
            isSimplifiedStory = simplifiedForDyslexia
        )
        viewModelScope.launch {
            try {
                val story = aiBibleStoryService.adaptStoryForReading(
                    title = effectiveTitle,
                    bibleReference = bibleReference,
                    audience = audience,
                    tone = tone,
                    childrenAges = childrenAges,
                    extraInstruction = extraInstruction,
                    simplifiedForDyslexia = simplifiedForDyslexia,
                    lang = lang
                )
                _storyModeState.value = _storyModeState.value.copy(
                    isAdaptingStory = false,
                    adaptedStory = story,
                    adaptError = null
                )
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                android.util.Log.e("BibleReadingVM", "Failed to adapt Bible story", e)
                _storyModeState.value = _storyModeState.value.copy(
                    isAdaptingStory = false,
                    adaptError = e.localizedMessage?.takeIf { it.isNotBlank() } ?: txt(
                        "Impossible d'adapter cette histoire pour le moment. Vérifiez votre connexion et réessayez.",
                        "Unable to adapt this story right now. Check your connection and try again.",
                        "No se pudo adaptar esta historia en este momento. Comprueba tu conexión e inténtalo de nuevo.",
                        lang
                    )
                )
            }
        }
    }

    fun clearAdaptedStory() {
        _storyModeState.value = _storyModeState.value.copy(
            isAdaptingStory = false,
            adaptedStory = null,
            adaptedStoryTitle = null,
            adaptedStoryRef = null,
            adaptError = null,
            noteSavedMessage = null
        )
    }

    fun saveStoryToTodayNotes(story: AdaptedBibleStory) {
        val lang = LanguagePreferences.currentLanguage
        val isoFormat = SimpleDateFormat("yyyy-MM-dd", Locale.US)
        val todayIso = isoFormat.format(Calendar.getInstance().time)
        viewModelScope.launch {
            val existing = uiState.value.calendarNotesByKey[BibleCalendarNoteEntity.dateKey(todayIso)]?.content.orEmpty()
            val formatted = story.formatForNotes(lang)
            val merged = if (existing.isBlank()) formatted else "${existing.trimEnd()}\n\n$formatted"
            repository.saveCalendarDateNote(dateIso = todayIso, content = merged)
            _storyModeState.value = _storyModeState.value.copy(
                noteSavedMessage = txt(
                    "Histoire enregistrée dans vos notes du jour !",
                    "Story saved to today's notes!",
                    "¡Historia guardada en tus notas de hoy!",
                    lang
                )
            )
        }
    }

    fun clearStorySavedMessage() {
        _storyModeState.value = _storyModeState.value.copy(noteSavedMessage = null)
    }

    private data class FilterBundle(
        val query: String,
        val sectionId: Int?,
        val pendingOnly: Boolean,
        val notesOnly: Boolean,
        val planConfig: BiblePlanConfig,
        val isPlanConfigSaved: Boolean = false,
        val language: AppLanguage = AppLanguage.FRENCH
    )

    companion object {
        fun defaultStartDateMillis(): Long = BiblePlanConfig.defaultStartDateMillis()
    }
}

class BibleReadingViewModelFactory(
    private val repository: BibleReadingRepository,
    private val studyRepository: StudyProgramRepository? = null,
    private val context: Context? = null,
    private val themeNoteDao: ThemeMaterialNoteDao? = null,
    private val themeProgressDao: ThemeMaterialProgressDao? = null
) : ViewModelProvider.Factory {
    @Suppress("UNCHECKED_CAST")
    override fun <T : ViewModel> create(modelClass: Class<T>): T {
        if (modelClass.isAssignableFrom(BibleReadingViewModel::class.java)) {
            val prefs = context?.let { BiblePlanPreferences(it.applicationContext) }
            return BibleReadingViewModel(
                repository = repository,
                studyRepository = studyRepository,
                planPreferences = prefs,
                themeNoteDao = themeNoteDao,
                themeProgressDao = themeProgressDao
            ) as T
        }
        throw IllegalArgumentException("Unknown ViewModel class")
    }
}
