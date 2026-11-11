package com.example.ui.bible

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.example.data.local.BibleReadingEntity
import com.example.data.repository.BibleReadingRepository
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Locale

data class BibleReadingItem(
    val entity: BibleReadingEntity,
    val scheduledDateStr: String,
    val isToday: Boolean,
    val isPast: Boolean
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
    val notesCount: Int = 0,
    val sectionStats: List<SectionStat> = emptyList(),
    val estimatedEndDateStr: String = ""
)

data class BibleReadingUiState(
    val items: List<BibleReadingItem> = emptyList(),
    val totalCount: Int = 364,
    val completedCount: Int = 0,
    val notesCount: Int = 0,
    val searchQuery: String = "",
    val selectedSectionId: Int? = null,
    val showOnlyPending: Boolean = false,
    val showOnlyNotes: Boolean = false,
    val isLoading: Boolean = true,
    val evolutionStats: EvolutionStats = EvolutionStats()
) {
    val progressPercent: Int
        get() = if (totalCount > 0) (completedCount * 100) / totalCount else 0
}

class BibleReadingViewModel(
    private val repository: BibleReadingRepository,
    private val startDateMillis: Long = System.currentTimeMillis()
) : ViewModel() {

    private val _searchQuery = MutableStateFlow("")
    private val _selectedSectionId = MutableStateFlow<Int?>(null)
    private val _showOnlyPending = MutableStateFlow(false)
    private val _showOnlyNotes = MutableStateFlow(false)

    init {
        viewModelScope.launch {
            repository.seedIfEmpty()
        }
    }

    private val dateFormat = SimpleDateFormat("EEE d MMM yyyy", Locale.FRENCH)
    private val isoFormat = SimpleDateFormat("yyyy-MM-dd", Locale.US)
    private val fullDateFormat = SimpleDateFormat("d MMMM yyyy", Locale.FRENCH)

    val uiState: StateFlow<BibleReadingUiState> = combine(
        repository.allReadings,
        _searchQuery,
        _selectedSectionId,
        _showOnlyPending,
        _showOnlyNotes
    ) { allEntities, query, sectionId, pendingOnly, notesOnly ->
        val calendar = Calendar.getInstance().apply {
            timeInMillis = startDateMillis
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

        val completed = allEntities.count { it.isCompleted }
        val remaining = (allEntities.size - completed).coerceAtLeast(0)
        val withNotesCount = allEntities.count { !it.notes.isNullOrBlank() }

        // Date de fin estimée
        val endCal = Calendar.getInstance().apply {
            timeInMillis = startTime
            add(Calendar.DAY_OF_YEAR, 364)
        }
        val estimatedEnd = fullDateFormat.format(endCal.time)

        // Calcul statistiques par section
        val sectionMap = mutableMapOf<Int, Triple<String, String, Int>>() // id -> (name, color, total)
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
                name = triple.first,
                colorHex = triple.second,
                completed = done,
                total = total,
                percent = p
            )
        }

        val evolution = EvolutionStats(
            completedCount = completed,
            totalCount = allEntities.size.coerceAtLeast(364),
            progressPercent = if (allEntities.isNotEmpty()) (completed * 100) / allEntities.size else 0,
            remainingCount = remaining,
            notesCount = withNotesCount,
            sectionStats = sectionStats,
            estimatedEndDateStr = estimatedEnd
        )

        // Mappage avec calcul des dates quotidiennes
        val enriched = allEntities.map { entity ->
            val readingCal = Calendar.getInstance().apply {
                timeInMillis = startTime
                add(Calendar.DAY_OF_YEAR, entity.dayIndex)
            }
            val readingIso = isoFormat.format(readingCal.time)
            val dateLabel = dateFormat.format(readingCal.time)
            val isToday = readingIso == todayIso
            val isPast = readingIso < todayIso

            BibleReadingItem(
                entity = entity,
                scheduledDateStr = if (isToday) "Aujourd'hui ($dateLabel)" else dateLabel,
                isToday = isToday,
                isPast = isPast
            )
        }

        // Filtres (recherche dans le livre, chapitre, section ET dans les notes personnelles)
        val filtered = enriched.filter { item ->
            val matchesQuery = query.isBlank() ||
                item.entity.book.contains(query, ignoreCase = true) ||
                item.entity.chapters.contains(query, ignoreCase = true) ||
                item.entity.sectionName.contains(query, ignoreCase = true) ||
                (item.entity.notes?.contains(query, ignoreCase = true) == true)

            val matchesSection = sectionId == null || item.entity.sectionId == sectionId

            val matchesPending = !pendingOnly || !item.entity.isCompleted

            val matchesNotes = !notesOnly || !item.entity.notes.isNullOrBlank()

            matchesQuery && matchesSection && matchesPending && matchesNotes
        }

        BibleReadingUiState(
            items = filtered,
            totalCount = allEntities.size.coerceAtLeast(364),
            completedCount = completed,
            notesCount = withNotesCount,
            searchQuery = query,
            selectedSectionId = sectionId,
            showOnlyPending = pendingOnly,
            showOnlyNotes = notesOnly,
            isLoading = false,
            evolutionStats = evolution
        )
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5000),
        initialValue = BibleReadingUiState()
    )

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
        viewModelScope.launch {
            repository.toggleCompleted(item.entity)
        }
    }

    fun updateReadingNotes(readingId: Int, notes: String) {
        viewModelScope.launch {
            repository.updateNotes(readingId, notes)
        }
    }
}

class BibleReadingViewModelFactory(
    private val repository: BibleReadingRepository
) : ViewModelProvider.Factory {
    @Suppress("UNCHECKED_CAST")
    override fun <T : ViewModel> create(modelClass: Class<T>): T {
        if (modelClass.isAssignableFrom(BibleReadingViewModel::class.java)) {
            return BibleReadingViewModel(repository) as T
        }
        throw IllegalArgumentException("Unknown ViewModel class")
    }
}
