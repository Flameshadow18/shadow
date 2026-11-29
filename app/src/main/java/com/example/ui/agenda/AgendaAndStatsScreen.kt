package com.example.ui.agenda

import android.content.Intent
import android.net.Uri
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.ArrowForward
import androidx.compose.material.icons.filled.AutoGraph
import androidx.compose.material.icons.filled.CalendarMonth
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.EditNote
import androidx.compose.material.icons.filled.EventAvailable
import androidx.compose.material.icons.filled.FamilyRestroom
import androidx.compose.material.icons.filled.MenuBook
import androidx.compose.material.icons.filled.OpenInBrowser
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.PictureAsPdf
import androidx.compose.material.icons.filled.Timeline
import androidx.compose.material.icons.filled.Today
import androidx.compose.material.icons.filled.WarningAmber
import androidx.compose.material.icons.outlined.Circle
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Tab
import androidx.compose.material3.TabRow
import androidx.compose.material3.TabRowDefaults
import androidx.compose.material3.TabRowDefaults.tabIndicatorOffset
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.data.local.BibleCalendarNoteEntity
import com.example.data.local.StudyProgramSeedData
import com.example.data.local.StudySessionEntity
import com.example.data.remote.JwOrgContentService
import com.example.data.repository.StudyProgramRepository
import com.example.ui.adaptive.AdaptiveWindowInfo
import com.example.ui.adaptive.LocalAdaptiveWindowInfo
import com.example.ui.adaptive.desktopPointerHover
import com.example.ui.bible.BibleReadingItem
import com.example.ui.bible.BibleReadingUiState
import com.example.ui.bible.BibleReadingViewModel
import com.example.ui.bible.ReadingDayStatus
import com.example.ui.bible.ReadingNoteDialog
import com.example.ui.study.NotesExportDialog
import com.example.ui.study.WeeklyStudyDashboardCard
import com.example.ui.theme.ChartOchre
import com.example.ui.theme.ChartPlum
import com.example.ui.theme.ChartTerracotta
import com.example.ui.theme.ForestGreenTertiary
import com.example.ui.theme.warmScreenBackgroundBrush
import kotlinx.coroutines.flow.flowOf
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Locale

data class MonthAgendaWeek(
    val weekNumber: Int,
    val dateRangeLabel: String,
    val familyTheme: String,
    val personalTheme: String,
    val bibleReading: String,
    val objectiveName: String,
    val objectiveColor: Color
)

private data class CalendarDayCell(
    val dayOfMonth: Int,
    val isoDate: String,
    val readings: List<BibleReadingItem>,
    val status: ReadingDayStatus?
)

@Composable
fun AgendaAndStatsScreen(
    viewModel: BibleReadingViewModel,
    studyRepository: StudyProgramRepository? = null,
    modifier: Modifier = Modifier
) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    val familySessions by (studyRepository?.getSessions(StudyProgramSeedData.PROFILE_FAMILY)
        ?: flowOf(emptyList())).collectAsStateWithLifecycle(initialValue = emptyList())
    val personalSessions by (studyRepository?.getSessions(StudyProgramSeedData.PROFILE_PERSONAL)
        ?: flowOf(emptyList())).collectAsStateWithLifecycle(initialValue = emptyList())

    var selectedTab by rememberSaveable { mutableIntStateOf(0) } // 0 = Calendrier & Agenda, 1 = Statistiques

    Column(
        modifier = modifier
            .fillMaxSize()
            .background(warmScreenBackgroundBrush())
    ) {
        TabRow(
            selectedTabIndex = selectedTab,
            containerColor = MaterialTheme.colorScheme.surface,
            contentColor = MaterialTheme.colorScheme.primary,
            indicator = { tabPositions ->
                if (selectedTab < tabPositions.size) {
                    TabRowDefaults.SecondaryIndicator(
                        modifier = Modifier.tabIndicatorOffset(tabPositions[selectedTab]),
                        color = MaterialTheme.colorScheme.primary
                    )
                }
            },
            modifier = Modifier.testTag("agenda_stats_tabs")
        ) {
            Tab(
                selected = selectedTab == 0,
                onClick = { selectedTab = 0 },
                text = { Text("Calendrier & Agenda", fontWeight = FontWeight.SemiBold) },
                icon = { Icon(Icons.Default.CalendarMonth, contentDescription = null, modifier = Modifier.size(20.dp)) },
                selectedContentColor = MaterialTheme.colorScheme.primary,
                unselectedContentColor = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.testTag("tab_agenda")
            )
            Tab(
                selected = selectedTab == 1,
                onClick = { selectedTab = 1 },
                text = { Text("Statistiques & Export", fontWeight = FontWeight.SemiBold) },
                icon = { Icon(Icons.Default.AutoGraph, contentDescription = null, modifier = Modifier.size(20.dp)) },
                selectedContentColor = MaterialTheme.colorScheme.primary,
                unselectedContentColor = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.testTag("tab_stats")
            )
        }

        when (selectedTab) {
            0 -> InteractiveCalendarAndAgendaView(
                uiState = uiState,
                familySessions = familySessions,
                personalSessions = personalSessions,
                onToggleReadingCompleted = { viewModel.toggleReadingCompleted(it) },
                onUpdateReadingNotes = { id, notes -> viewModel.updateReadingNotes(id, notes) }
            )
            1 -> EvolutionStatsView(uiState = uiState)
        }
    }
}

@Composable
private fun InteractiveCalendarAndAgendaView(
    uiState: BibleReadingUiState,
    familySessions: List<StudySessionEntity>,
    personalSessions: List<StudySessionEntity>,
    onToggleReadingCompleted: (BibleReadingItem) -> Unit,
    onUpdateReadingNotes: (Int, String) -> Unit
) {
    val context = LocalContext.current
    val adaptiveInfo = LocalAdaptiveWindowInfo.current
    val todayCal = remember { Calendar.getInstance() }
    val isoFormat = remember { SimpleDateFormat("yyyy-MM-dd", Locale.US) }
    val todayIso = remember { isoFormat.format(todayCal.time) }
    val monthFormat = remember { SimpleDateFormat("MMMM yyyy", Locale.FRENCH) }
    val fullDayFormat = remember { SimpleDateFormat("EEEE d MMMM yyyy", Locale.FRENCH) }

    var year by rememberSaveable { mutableIntStateOf(todayCal.get(Calendar.YEAR)) }
    var month by rememberSaveable { mutableIntStateOf(todayCal.get(Calendar.MONTH)) }
    var selectedDateIso by rememberSaveable { mutableStateOf(todayIso) }
    var showWeeklyMode by rememberSaveable { mutableStateOf(false) }
    var itemToEditNote by remember { mutableStateOf<BibleReadingItem?>(null) }

    val readingsByDate = remember(uiState.allEnrichedItems) {
        uiState.allEnrichedItems.groupBy { it.scheduledDateIso }
    }

    val monthTitle = remember(year, month) {
        val cal = Calendar.getInstance().apply {
            set(Calendar.YEAR, year)
            set(Calendar.MONTH, month)
            set(Calendar.DAY_OF_MONTH, 1)
        }
        monthFormat.format(cal.time).replaceFirstChar { it.uppercase() }
    }

    val calendarData = remember(year, month, readingsByDate, todayIso) {
        buildMonthCalendarCells(year, month, readingsByDate, todayIso)
    }

    val selectedDayReadings = remember(selectedDateIso, readingsByDate) {
        readingsByDate[selectedDateIso].orEmpty()
    }

    val selectedDayDisplayLabel = remember(selectedDateIso) {
        runCatching {
            val parsed = isoFormat.parse(selectedDateIso)
            if (parsed != null) fullDayFormat.format(parsed).replaceFirstChar { it.uppercase() }
            else selectedDateIso
        }.getOrDefault(selectedDateIso)
    }

    // Séances d'étude familiale / personnelle pour le mois affiché ou la semaine sélectionnée
    val currentMonthIndex = remember(year, month) {
        StudyProgramSeedData.getMonthIndex(year, month)
    }
    val monthFamilySessions = remember(familySessions, currentMonthIndex) {
        familySessions.filter { it.monthIndex == currentMonthIndex }.sortedBy { it.week }
    }
    val monthPersonalSessions = remember(personalSessions, currentMonthIndex) {
        personalSessions.filter { it.monthIndex == currentMonthIndex }.sortedBy { it.week }
    }

    val selectedWeekSessions = remember(selectedDateIso, familySessions, personalSessions) {
        val fam = familySessions.lastOrNull { it.mondayDateIso <= selectedDateIso }
            ?: familySessions.firstOrNull()
        val pers = personalSessions.lastOrNull { it.mondayDateIso <= selectedDateIso }
            ?: personalSessions.firstOrNull()
        fam to pers
    }

    val weeklyFallback = remember(year, month) {
        calculateWeeksForMonth(year = year, month = month)
    }

    val onPreviousMonth = {
        if (month == 0) {
            month = 11
            year -= 1
        } else {
            month -= 1
        }
    }
    val onNextMonth = {
        if (month == 11) {
            month = 0
            year += 1
        } else {
            month += 1
        }
    }
    val onJumpToday = {
        year = todayCal.get(Calendar.YEAR)
        month = todayCal.get(Calendar.MONTH)
        selectedDateIso = todayIso
    }

    val resolvedWeeks: List<MonthAgendaWeek> = remember(monthFamilySessions, monthPersonalSessions, weeklyFallback) {
        if (monthFamilySessions.isNotEmpty()) {
            monthFamilySessions.mapIndexed { idx, fam ->
                val pers = monthPersonalSessions.getOrNull(idx)
                val bibleFallback = weeklyFallback.getOrNull(idx)?.bibleReading ?: "Voir onglet Plan Biblique"
                MonthAgendaWeek(
                    weekNumber = fam.week,
                    dateRangeLabel = fam.mondayDateShortFr,
                    familyTheme = fam.theme,
                    personalTheme = pers?.theme ?: "Sujet personnel au choix",
                    bibleReading = bibleFallback,
                    objectiveName = fam.objective,
                    objectiveColor = ChartTerracotta
                )
            }
        } else {
            weeklyFallback
        }
    }

    if (adaptiveInfo.showTwoPane) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(horizontal = 16.dp, vertical = 12.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Column(
                modifier = Modifier
                    .widthIn(max = 1360.dp)
                    .fillMaxSize(),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                AgendaModeToolbar(
                    showWeeklyMode = showWeeklyMode,
                    onSelectInteractive = { showWeeklyMode = false },
                    onSelectWeekly = { showWeeklyMode = true },
                    onJumpToday = onJumpToday
                )

                if (!showWeeklyMode) {
                    Row(
                        modifier = Modifier.fillMaxSize(),
                        horizontalArrangement = Arrangement.spacedBy(16.dp)
                    ) {
                        LazyColumn(
                            modifier = Modifier
                                .weight(1.05f)
                                .fillMaxHeight(),
                            verticalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            item {
                                AgendaMonthHeaderCard(
                                    monthTitle = monthTitle,
                                    onPreviousMonth = onPreviousMonth,
                                    onNextMonth = onNextMonth
                                )
                            }
                            item {
                                InteractiveCalendarGridCard(
                                    calendarData = calendarData,
                                    selectedDateIso = selectedDateIso,
                                    todayIso = todayIso,
                                    cellMinHeight = 58.dp,
                                    onSelectDate = { selectedDateIso = it }
                                )
                            }
                        }

                        LazyColumn(
                            modifier = Modifier
                                .weight(0.95f)
                                .fillMaxHeight()
                                .testTag("perpetual_agenda_list"),
                            verticalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            item {
                                SelectedDayDetailPanelCard(
                                    selectedDayDisplayLabel = selectedDayDisplayLabel,
                                    selectedDateIso = selectedDateIso,
                                    selectedDayReadings = selectedDayReadings,
                                    selectedWeekSessions = selectedWeekSessions,
                                    calendarNotesByKey = uiState.calendarNotesByKey,
                                    firstPlanDateStr = uiState.allEnrichedItems.firstOrNull()?.scheduledDateStr,
                                    onToggleReadingCompleted = onToggleReadingCompleted,
                                    onEditNote = { itemToEditNote = it },
                                    onOpenJwOrg = { readingItem ->
                                        val url = JwOrgContentService.buildSearchUrl(
                                            "${readingItem.displayBook} ${readingItem.displayChapters}"
                                        )
                                        runCatching {
                                            context.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(url)))
                                        }
                                    }
                                )
                            }
                        }
                    }
                } else {
                    LazyColumn(
                        modifier = Modifier
                            .fillMaxSize()
                            .testTag("perpetual_agenda_list"),
                        verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        item {
                            AgendaMonthHeaderCard(
                                monthTitle = monthTitle,
                                onPreviousMonth = onPreviousMonth,
                                onNextMonth = onNextMonth
                            )
                        }
                        items(resolvedWeeks.chunked(2)) { pair ->
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(IntrinsicSize.Min),
                                horizontalArrangement = Arrangement.spacedBy(12.dp)
                            ) {
                                pair.forEach { week ->
                                    Box(modifier = Modifier.weight(1f).fillMaxHeight()) {
                                        WeekAgendaCard(week = week)
                                    }
                                }
                                if (pair.size == 1) {
                                    Spacer(modifier = Modifier.weight(1f))
                                }
                            }
                        }
                    }
                }
            }
        }
    } else {
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .testTag("perpetual_agenda_list"),
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            item {
                Box(modifier = Modifier.widthIn(max = 760.dp).fillMaxWidth()) {
                    AgendaModeToolbar(
                        showWeeklyMode = showWeeklyMode,
                        onSelectInteractive = { showWeeklyMode = false },
                        onSelectWeekly = { showWeeklyMode = true },
                        onJumpToday = onJumpToday
                    )
                }
            }

            item {
                Box(modifier = Modifier.widthIn(max = 760.dp).fillMaxWidth()) {
                    AgendaMonthHeaderCard(
                        monthTitle = monthTitle,
                        onPreviousMonth = onPreviousMonth,
                        onNextMonth = onNextMonth
                    )
                }
            }

            if (!showWeeklyMode) {
                item {
                    Box(modifier = Modifier.widthIn(max = 760.dp).fillMaxWidth()) {
                        InteractiveCalendarGridCard(
                            calendarData = calendarData,
                            selectedDateIso = selectedDateIso,
                            todayIso = todayIso,
                            cellMinHeight = 48.dp,
                            onSelectDate = { selectedDateIso = it }
                        )
                    }
                }

                item {
                    Box(modifier = Modifier.widthIn(max = 760.dp).fillMaxWidth()) {
                        SelectedDayDetailPanelCard(
                            selectedDayDisplayLabel = selectedDayDisplayLabel,
                            selectedDateIso = selectedDateIso,
                            selectedDayReadings = selectedDayReadings,
                            selectedWeekSessions = selectedWeekSessions,
                            calendarNotesByKey = uiState.calendarNotesByKey,
                            firstPlanDateStr = uiState.allEnrichedItems.firstOrNull()?.scheduledDateStr,
                            onToggleReadingCompleted = onToggleReadingCompleted,
                            onEditNote = { itemToEditNote = it },
                            onOpenJwOrg = { readingItem ->
                                val url = JwOrgContentService.buildSearchUrl(
                                    "${readingItem.displayBook} ${readingItem.displayChapters}"
                                )
                                runCatching {
                                    context.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(url)))
                                }
                            }
                        )
                    }
                }
            } else {
                items(resolvedWeeks) { week ->
                    Box(modifier = Modifier.widthIn(max = 760.dp).fillMaxWidth()) {
                        WeekAgendaCard(week = week)
                    }
                }
            }
        }
    }

    itemToEditNote?.let { target ->
        ReadingNoteDialog(
            item = target,
            onDismiss = { itemToEditNote = null },
            onSaveNotes = { newNotes ->
                onUpdateReadingNotes(target.entity.id, newNotes)
                itemToEditNote = null
            }
        )
    }
}

@Composable
private fun AgendaModeToolbar(
    showWeeklyMode: Boolean,
    onSelectInteractive: () -> Unit,
    onSelectWeekly: () -> Unit,
    onJumpToday: () -> Unit
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        FilterChip(
            selected = !showWeeklyMode,
            onClick = onSelectInteractive,
            label = { Text("Calendrier interactif", fontSize = 12.5.sp, fontWeight = FontWeight.SemiBold) },
            leadingIcon = {
                Icon(Icons.Default.EventAvailable, contentDescription = null, modifier = Modifier.size(16.dp))
            },
            colors = FilterChipDefaults.filterChipColors(
                selectedContainerColor = MaterialTheme.colorScheme.primary,
                selectedLabelColor = MaterialTheme.colorScheme.onPrimary,
                selectedLeadingIconColor = MaterialTheme.colorScheme.onPrimary
            ),
            modifier = Modifier
                .desktopPointerHover()
                .testTag("mode_interactive_calendar_chip")
        )

        FilterChip(
            selected = showWeeklyMode,
            onClick = onSelectWeekly,
            label = { Text("Programme hebdo", fontSize = 12.5.sp, fontWeight = FontWeight.SemiBold) },
            leadingIcon = {
                Icon(Icons.Default.CalendarMonth, contentDescription = null, modifier = Modifier.size(16.dp))
            },
            colors = FilterChipDefaults.filterChipColors(
                selectedContainerColor = MaterialTheme.colorScheme.primary,
                selectedLabelColor = MaterialTheme.colorScheme.onPrimary,
                selectedLeadingIconColor = MaterialTheme.colorScheme.onPrimary
            ),
            modifier = Modifier
                .desktopPointerHover()
                .testTag("mode_weekly_agenda_chip")
        )

        Spacer(modifier = Modifier.weight(1f))

        TextButton(
            onClick = onJumpToday,
            modifier = Modifier
                .desktopPointerHover()
                .testTag("jump_to_today_button")
        ) {
            Icon(Icons.Default.Today, contentDescription = "Aller à aujourd'hui", modifier = Modifier.size(16.dp))
            Spacer(modifier = Modifier.width(4.dp))
            Text("Auj.", fontSize = 12.sp, fontWeight = FontWeight.Bold)
        }
    }
}

@Composable
private fun AgendaMonthHeaderCard(
    monthTitle: String,
    onPreviousMonth: () -> Unit,
    onNextMonth: () -> Unit
) {
    Card(
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        elevation = CardDefaults.cardElevation(defaultElevation = 1.dp),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
        modifier = Modifier.fillMaxWidth()
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 8.dp, vertical = 6.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            IconButton(
                onClick = onPreviousMonth,
                modifier = Modifier
                    .desktopPointerHover()
                    .testTag("prev_month_button")
            ) {
                Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Mois précédent")
            }

            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                Text(
                    text = monthTitle,
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.onSurface
                )
                Text(
                    text = "Agenda perpétuel • Vus & Manqués auto",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.primary
                )
            }

            IconButton(
                onClick = onNextMonth,
                modifier = Modifier
                    .desktopPointerHover()
                    .testTag("next_month_button")
            ) {
                Icon(Icons.AutoMirrored.Filled.ArrowForward, contentDescription = "Mois suivant")
            }
        }
    }
}

@Composable
private fun InteractiveCalendarGridCard(
    calendarData: MonthCalendarData,
    selectedDateIso: String,
    todayIso: String,
    cellMinHeight: androidx.compose.ui.unit.Dp,
    onSelectDate: (String) -> Unit
) {
    val readCount = calendarData.cells.count { it?.status == ReadingDayStatus.READ }
    val missedCount = calendarData.cells.count { it?.status == ReadingDayStatus.MISSED }
    val upcomingCount = calendarData.cells.count {
        it?.status == ReadingDayStatus.UPCOMING || it?.status == ReadingDayStatus.TODAY
    }

    Card(
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
        modifier = Modifier
            .fillMaxWidth()
            .testTag("interactive_calendar_card")
    ) {
        Column(modifier = Modifier.padding(12.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceEvenly
            ) {
                StatusLegendPill(
                    label = "$readCount vu(s)",
                    dotColor = MaterialTheme.colorScheme.tertiary,
                    bgColor = MaterialTheme.colorScheme.tertiaryContainer,
                    textColor = MaterialTheme.colorScheme.onTertiaryContainer
                )
                StatusLegendPill(
                    label = "$missedCount manqué(s)",
                    dotColor = MaterialTheme.colorScheme.error,
                    bgColor = MaterialTheme.colorScheme.errorContainer,
                    textColor = MaterialTheme.colorScheme.onErrorContainer
                )
                StatusLegendPill(
                    label = "$upcomingCount à venir",
                    dotColor = MaterialTheme.colorScheme.primary,
                    bgColor = MaterialTheme.colorScheme.primaryContainer,
                    textColor = MaterialTheme.colorScheme.onPrimaryContainer
                )
            }

            Spacer(modifier = Modifier.height(12.dp))

            val dayHeaders = listOf("Lun", "Mar", "Mer", "Jeu", "Ven", "Sam", "Dim")
            Row(modifier = Modifier.fillMaxWidth()) {
                dayHeaders.forEach { header ->
                    Text(
                        text = header,
                        modifier = Modifier.weight(1f),
                        textAlign = TextAlign.Center,
                        style = MaterialTheme.typography.labelSmall,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }

            Spacer(modifier = Modifier.height(6.dp))

            val rows = calendarData.cells.chunked(7)
            Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                rows.forEach { weekCells ->
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        for (i in 0 until 7) {
                            val cell = weekCells.getOrNull(i)
                            if (cell == null) {
                                Spacer(
                                    modifier = Modifier
                                        .weight(1f)
                                        .height(cellMinHeight)
                                )
                            } else {
                                val isSelected = cell.isoDate == selectedDateIso
                                val isToday = cell.isoDate == todayIso
                                val containerColor = when (cell.status) {
                                    ReadingDayStatus.READ -> MaterialTheme.colorScheme.tertiaryContainer
                                    ReadingDayStatus.MISSED -> MaterialTheme.colorScheme.errorContainer
                                    ReadingDayStatus.TODAY -> MaterialTheme.colorScheme.primaryContainer
                                    ReadingDayStatus.UPCOMING -> MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.72f)
                                    null -> Color.Transparent
                                }
                                val textColor = when (cell.status) {
                                    ReadingDayStatus.READ -> MaterialTheme.colorScheme.onTertiaryContainer
                                    ReadingDayStatus.MISSED -> MaterialTheme.colorScheme.onErrorContainer
                                    ReadingDayStatus.TODAY -> MaterialTheme.colorScheme.onPrimaryContainer
                                    else -> MaterialTheme.colorScheme.onSurface
                                }
                                val dotColor = when (cell.status) {
                                    ReadingDayStatus.READ -> MaterialTheme.colorScheme.tertiary
                                    ReadingDayStatus.MISSED -> MaterialTheme.colorScheme.error
                                    ReadingDayStatus.TODAY -> MaterialTheme.colorScheme.primary
                                    ReadingDayStatus.UPCOMING -> MaterialTheme.colorScheme.primary.copy(alpha = 0.65f)
                                    null -> Color.Transparent
                                }
                                val borderMod = when {
                                    isSelected -> Modifier.border(
                                        width = 2.dp,
                                        color = MaterialTheme.colorScheme.primary,
                                        shape = RoundedCornerShape(10.dp)
                                    )
                                    isToday -> Modifier.border(
                                        width = 1.5.dp,
                                        color = MaterialTheme.colorScheme.primary.copy(alpha = 0.7f),
                                        shape = RoundedCornerShape(10.dp)
                                    )
                                    else -> Modifier
                                }

                                Box(
                                    modifier = Modifier
                                        .weight(1f)
                                        .defaultMinSize(minHeight = cellMinHeight)
                                        .clip(RoundedCornerShape(10.dp))
                                        .background(containerColor)
                                        .then(borderMod)
                                        .desktopPointerHover()
                                        .clickable { onSelectDate(cell.isoDate) }
                                        .testTag("calendar_day_${cell.isoDate}"),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Column(
                                        horizontalAlignment = Alignment.CenterHorizontally,
                                        verticalArrangement = Arrangement.Center
                                    ) {
                                        Text(
                                            text = cell.dayOfMonth.toString(),
                                            style = MaterialTheme.typography.bodySmall,
                                            fontWeight = if (isSelected || isToday || cell.status != null) FontWeight.Bold else FontWeight.Normal,
                                            color = textColor
                                        )
                                        if (cell.status != null) {
                                            Spacer(modifier = Modifier.height(2.dp))
                                            Box(
                                                modifier = Modifier
                                                    .size(6.dp)
                                                    .background(dotColor, CircleShape)
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun SelectedDayDetailPanelCard(
    selectedDayDisplayLabel: String,
    selectedDateIso: String,
    selectedDayReadings: List<BibleReadingItem>,
    selectedWeekSessions: Pair<StudySessionEntity?, StudySessionEntity?>,
    calendarNotesByKey: Map<String, BibleCalendarNoteEntity> = emptyMap(),
    firstPlanDateStr: String?,
    onToggleReadingCompleted: (BibleReadingItem) -> Unit,
    onEditNote: (BibleReadingItem) -> Unit,
    onOpenJwOrg: (BibleReadingItem) -> Unit
) {
    val dateNote = calendarNotesByKey[BibleCalendarNoteEntity.dateKey(selectedDateIso)]
    Card(
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
        modifier = Modifier
            .fillMaxWidth()
            .testTag("selected_day_detail_card")
    ) {
        Column(modifier = Modifier.padding(14.dp)) {
            Text(
                text = selectedDayDisplayLabel,
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.onSurface
            )

            Spacer(modifier = Modifier.height(8.dp))

            if (dateNote != null) {
                Surface(
                    shape = RoundedCornerShape(10.dp),
                    color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.35f),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text(
                        text = "📝 Note du jour : ${dateNote.content}",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurface,
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 8.dp)
                    )
                }
                Spacer(modifier = Modifier.height(8.dp))
            }

            if (selectedDayReadings.isEmpty()) {
                Text(
                    text = "Aucune lecture biblique planifiée précisément à cette date (hors cycle annuel démarré le ${firstPlanDateStr ?: "début du plan"}).",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            } else {
                selectedDayReadings.forEach { readingItem ->
                    SelectedDayReadingBlock(
                        item = readingItem,
                        onToggleCompleted = { onToggleReadingCompleted(readingItem) },
                        onEditNote = { onEditNote(readingItem) },
                        onOpenJwOrg = { onOpenJwOrg(readingItem) }
                    )
                }
            }

            val (famSession, persSession) = selectedWeekSessions
            if (famSession != null || persSession != null) {
                Spacer(modifier = Modifier.height(10.dp))
                HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                Spacer(modifier = Modifier.height(10.dp))
                Text(
                    text = "Programme d'étude de cette semaine",
                    style = MaterialTheme.typography.labelMedium,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.primary
                )
                Spacer(modifier = Modifier.height(6.dp))
                famSession?.let {
                    Row(verticalAlignment = Alignment.Top) {
                        Icon(
                            Icons.Default.FamilyRestroom,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.tertiary,
                            modifier = Modifier.size(16.dp)
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(
                            text = "Culte familial : ${it.theme}",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                    }
                    Spacer(modifier = Modifier.height(4.dp))
                }
                persSession?.let {
                    Row(verticalAlignment = Alignment.Top) {
                        Icon(
                            Icons.Default.Person,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.size(16.dp)
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(
                            text = "Étude individuelle : ${it.theme}",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun StatusLegendPill(
    label: String,
    dotColor: Color,
    bgColor: Color,
    textColor: Color
) {
    Surface(
        shape = RoundedCornerShape(12.dp),
        color = bgColor
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Box(
                modifier = Modifier
                    .size(7.dp)
                    .background(dotColor, CircleShape)
            )
            Spacer(modifier = Modifier.width(5.dp))
            Text(
                text = label,
                style = MaterialTheme.typography.labelSmall,
                fontWeight = FontWeight.Bold,
                color = textColor
            )
        }
    }
}

@Composable
private fun SelectedDayReadingBlock(
    item: BibleReadingItem,
    onToggleCompleted: () -> Unit,
    onEditNote: () -> Unit,
    onOpenJwOrg: () -> Unit
) {
    val isDone = item.isCompletedForPlan
    val (statusLabel, statusBg, statusFg) = when (item.dayStatus) {
        ReadingDayStatus.READ -> Triple(
            "Vu / Lu ✓",
            MaterialTheme.colorScheme.tertiaryContainer,
            MaterialTheme.colorScheme.onTertiaryContainer
        )
        ReadingDayStatus.MISSED -> Triple(
            "Manqué — À rattraper",
            MaterialTheme.colorScheme.errorContainer,
            MaterialTheme.colorScheme.onErrorContainer
        )
        ReadingDayStatus.TODAY -> Triple(
            "Aujourd'hui",
            MaterialTheme.colorScheme.primaryContainer,
            MaterialTheme.colorScheme.onPrimaryContainer
        )
        ReadingDayStatus.UPCOMING -> Triple(
            "À venir",
            MaterialTheme.colorScheme.surfaceVariant,
            MaterialTheme.colorScheme.onSurfaceVariant
        )
    }

    Surface(
        shape = RoundedCornerShape(12.dp),
        color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.55f),
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 4.dp)
    ) {
        Column(modifier = Modifier.padding(12.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Surface(shape = RoundedCornerShape(8.dp), color = statusBg) {
                    Row(
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        if (item.dayStatus == ReadingDayStatus.MISSED) {
                            Icon(
                                Icons.Default.WarningAmber,
                                contentDescription = null,
                                tint = statusFg,
                                modifier = Modifier.size(13.dp)
                            )
                            Spacer(modifier = Modifier.width(4.dp))
                        }
                        Text(
                            text = statusLabel,
                            style = MaterialTheme.typography.labelSmall,
                            fontWeight = FontWeight.Bold,
                            color = statusFg
                        )
                    }
                }

                Text(
                    text = "Lecture #${item.planPosition}",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }

            Spacer(modifier = Modifier.height(6.dp))

            Row(verticalAlignment = Alignment.CenterVertically) {
                IconButton(
                    onClick = onToggleCompleted,
                    modifier = Modifier
                        .size(48.dp)
                        .testTag("calendar_toggle_reading_${item.portionKey}")
                ) {
                    Icon(
                        imageVector = if (isDone) Icons.Default.CheckCircle else Icons.Outlined.Circle,
                        contentDescription = if (isDone) "Marquer comme non lu" else "Marquer comme lu",
                        tint = if (isDone) MaterialTheme.colorScheme.tertiary else MaterialTheme.colorScheme.primary,
                        modifier = Modifier.size(26.dp)
                    )
                }

                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "${item.displayBook} ${item.displayChapters}",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold,
                        textDecoration = if (isDone) TextDecoration.LineThrough else TextDecoration.None
                    )
                    Text(
                        text = item.entity.sectionName,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }

            if (!item.entity.notes.isNullOrBlank()) {
                Spacer(modifier = Modifier.height(4.dp))
                Text(
                    text = "📝 ${item.entity.notes}",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 3,
                    overflow = TextOverflow.Ellipsis
                )
            }

            Spacer(modifier = Modifier.height(8.dp))

            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedButton(
                    onClick = onEditNote,
                    shape = RoundedCornerShape(10.dp),
                    contentPadding = PaddingValues(horizontal = 10.dp, vertical = 6.dp)
                ) {
                    Icon(Icons.Default.EditNote, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(modifier = Modifier.width(4.dp))
                    Text(if (item.entity.notes.isNullOrBlank()) "Ajouter note" else "Modifier note", fontSize = 12.sp)
                }

                OutlinedButton(
                    onClick = onOpenJwOrg,
                    shape = RoundedCornerShape(10.dp),
                    contentPadding = PaddingValues(horizontal = 10.dp, vertical = 6.dp)
                ) {
                    Icon(Icons.Default.OpenInBrowser, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(modifier = Modifier.width(4.dp))
                    Text("Lire sur jw.org", fontSize = 12.sp)
                }
            }
        }
    }
}

@Composable
private fun WeekAgendaCard(week: MonthAgendaWeek) {
    Card(
        shape = RoundedCornerShape(14.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(14.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Surface(
                        shape = RoundedCornerShape(6.dp),
                        color = MaterialTheme.colorScheme.primaryContainer
                    ) {
                        Text(
                            text = "Semaine ${week.weekNumber}",
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp),
                            style = MaterialTheme.typography.labelMedium,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.onPrimaryContainer
                        )
                    }
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(
                        text = week.dateRangeLabel,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }

                Surface(
                    shape = RoundedCornerShape(6.dp),
                    color = week.objectiveColor.copy(alpha = 0.14f)
                ) {
                    Text(
                        text = week.objectiveName,
                        modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp),
                        style = MaterialTheme.typography.labelSmall,
                        fontWeight = FontWeight.SemiBold,
                        color = week.objectiveColor
                    )
                }
            }

            Spacer(modifier = Modifier.height(10.dp))

            Row(verticalAlignment = Alignment.Top) {
                Icon(
                    imageVector = Icons.Default.FamilyRestroom,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.tertiary,
                    modifier = Modifier.size(18.dp)
                )
                Spacer(modifier = Modifier.width(8.dp))
                Column {
                    Text(
                        text = "Culte familial :",
                        style = MaterialTheme.typography.labelSmall,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.tertiary
                    )
                    Text(
                        text = week.familyTheme,
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                }
            }

            Spacer(modifier = Modifier.height(8.dp))

            Row(verticalAlignment = Alignment.Top) {
                Icon(
                    imageVector = Icons.Default.Person,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.size(18.dp)
                )
                Spacer(modifier = Modifier.width(8.dp))
                Column {
                    Text(
                        text = "Étude individuelle :",
                        style = MaterialTheme.typography.labelSmall,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.primary
                    )
                    Text(
                        text = week.personalTheme,
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                }
            }

            Spacer(modifier = Modifier.height(8.dp))

            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(
                    imageVector = Icons.Default.MenuBook,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.secondary,
                    modifier = Modifier.size(18.dp)
                )
                Spacer(modifier = Modifier.width(8.dp))
                Text(
                    text = "Repère biblique : ",
                    style = MaterialTheme.typography.labelSmall,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.secondary
                )
                Text(
                    text = week.bibleReading,
                    style = MaterialTheme.typography.bodySmall,
                    fontWeight = FontWeight.SemiBold,
                    color = MaterialTheme.colorScheme.onSurface
                )
            }
        }
    }
}

@Composable
fun EvolutionStatsView(uiState: BibleReadingUiState) {
    val stats = uiState.evolutionStats
    val adaptiveInfo = LocalAdaptiveWindowInfo.current
    val useMultiColumn = adaptiveInfo.widthDp >= 720
    var showExportDialog by remember { mutableStateOf(false) }

    val totalNotes = uiState.bibleNotesList.size +
        uiState.familyNotesList.size +
        uiState.personalNotesList.size

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .testTag("evolution_stats_list"),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        if (useMultiColumn) {
            item {
                Row(
                    modifier = Modifier
                        .widthIn(max = 1160.dp)
                        .fillMaxWidth()
                        .height(IntrinsicSize.Min),
                    horizontalArrangement = Arrangement.spacedBy(14.dp)
                ) {
                    GlobalEvolutionSummaryCard(
                        stats = stats,
                        modifier = Modifier.weight(1.15f).fillMaxHeight()
                    )
                    ExportNotesSummaryCard(
                        totalNotes = totalNotes,
                        onOpenExport = { showExportDialog = true },
                        modifier = Modifier.weight(0.85f).fillMaxHeight()
                    )
                }
            }
        } else {
            item {
                GlobalEvolutionSummaryCard(
                    stats = stats,
                    modifier = Modifier.widthIn(max = 760.dp).fillMaxWidth()
                )
            }
            item {
                ExportNotesSummaryCard(
                    totalNotes = totalNotes,
                    onOpenExport = { showExportDialog = true },
                    modifier = Modifier.widthIn(max = 760.dp).fillMaxWidth()
                )
            }
        }

        item {
            WeeklyStudyDashboardCard(
                readMaterials = uiState.readMaterialsList,
                modifier = Modifier.widthIn(max = 1160.dp).fillMaxWidth()
            )
        }

        // Section Statistiques par partie de la Bible (10 sections)
        item {
            Text(
                text = "Progression par Section Biblique (10 parties)",
                style = MaterialTheme.typography.titleSmall,
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.onSurface,
                modifier = Modifier
                    .widthIn(max = 1160.dp)
                    .fillMaxWidth()
                    .padding(start = 4.dp, bottom = 4.dp)
            )
        }

        if (useMultiColumn) {
            items(stats.sectionStats.chunked(2)) { pair ->
                Row(
                    modifier = Modifier
                        .widthIn(max = 1160.dp)
                        .fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    pair.forEach { section ->
                        SectionProgressCard(
                            section = section,
                            modifier = Modifier.weight(1f)
                        )
                    }
                    if (pair.size == 1) {
                        Spacer(modifier = Modifier.weight(1f))
                    }
                }
            }
        } else {
            items(stats.sectionStats) { section ->
                SectionProgressCard(
                    section = section,
                    modifier = Modifier.widthIn(max = 760.dp).fillMaxWidth()
                )
            }
        }

        // Statistiques des 4 Objectifs Chrétiens
        item {
            Card(
                shape = RoundedCornerShape(16.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                modifier = Modifier
                    .widthIn(max = 1160.dp)
                    .fillMaxWidth()
            ) {
                Column(modifier = Modifier.padding(16.dp)) {
                    Text(
                        text = "Les 4 Objectifs Chrétiens du Programme",
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    Spacer(modifier = Modifier.height(8.dp))
                    Text(
                        text = "Chaque session du culte familial et de l'étude individuelle cible un objectif de vie chrétienne :",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )

                    Spacer(modifier = Modifier.height(10.dp))

                    val objectives = listOf(
                        Triple("Pionnier & Prédication", "Proclamer activement le Royaume et perfectionner ses compétences", ChartTerracotta),
                        Triple("Ancien / Serviteur & Responsabilités", "Bâtir des qualités spirituelles pour paître la congrégation", ForestGreenTertiary),
                        Triple("Béthel & Service Spécial", "Développer le renoncement à soi et la rigueur d'organisation", ChartPlum),
                        Triple("Missionnaire & Besoin", "Surmonter les barrières culturelles et s'adapter partout", ChartOchre)
                    )

                    if (useMultiColumn) {
                        objectives.chunked(2).forEach { pair ->
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(16.dp)
                            ) {
                                pair.forEach { (name, desc, color) ->
                                    Row(
                                        modifier = Modifier
                                            .weight(1f)
                                            .padding(vertical = 4.dp),
                                        verticalAlignment = Alignment.Top
                                    ) {
                                        Box(
                                            modifier = Modifier
                                                .padding(top = 4.dp)
                                                .size(10.dp)
                                                .background(color, CircleShape)
                                        )
                                        Spacer(modifier = Modifier.width(8.dp))
                                        Column {
                                            Text(
                                                text = name,
                                                style = MaterialTheme.typography.bodySmall,
                                                fontWeight = FontWeight.Bold,
                                                color = color
                                            )
                                            Text(
                                                text = desc,
                                                style = MaterialTheme.typography.labelSmall,
                                                color = MaterialTheme.colorScheme.onSurfaceVariant
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    } else {
                        objectives.forEach { (name, desc, color) ->
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(vertical = 4.dp),
                                verticalAlignment = Alignment.Top
                            ) {
                                Box(
                                    modifier = Modifier
                                        .padding(top = 4.dp)
                                        .size(10.dp)
                                        .background(color, CircleShape)
                                )
                                Spacer(modifier = Modifier.width(8.dp))
                                Column {
                                    Text(
                                        text = name,
                                        style = MaterialTheme.typography.bodySmall,
                                        fontWeight = FontWeight.Bold,
                                        color = color
                                    )
                                    Text(
                                        text = desc,
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }
    }

    if (showExportDialog) {
        NotesExportDialog(
            bibleNotes = uiState.bibleNotesList,
            familyNotes = uiState.familyNotesList,
            personalNotes = uiState.personalNotesList,
            calendarNotes = uiState.calendarNotesList,
            themeMaterialNotes = uiState.themeMaterialNotesList,
            onDismiss = { showExportDialog = false }
        )
    }
}

@Composable
private fun GlobalEvolutionSummaryCard(
    stats: com.example.ui.bible.EvolutionStats,
    modifier: Modifier = Modifier
) {
    Card(
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
        modifier = modifier
    ) {
        Column(modifier = Modifier.padding(16.dp)) {
            Text(
                text = "Évolution Globale de la Lecture",
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.onSurface
            )
            Spacer(modifier = Modifier.height(12.dp))

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column {
                    Text(
                        text = "${stats.completedCount} / ${stats.totalCount}",
                        style = MaterialTheme.typography.headlineMedium,
                        fontWeight = FontWeight.ExtraBold,
                        color = MaterialTheme.colorScheme.primary
                    )
                    Text(
                        text = "Chapitres lus",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }

                Column(horizontalAlignment = Alignment.End) {
                    Text(
                        text = "${stats.progressPercent}%",
                        style = MaterialTheme.typography.headlineMedium,
                        fontWeight = FontWeight.ExtraBold,
                        color = MaterialTheme.colorScheme.secondary
                    )
                    Text(
                        text = "${stats.remainingCount} restants · ${stats.missedCount} manqué(s)",
                        style = MaterialTheme.typography.bodySmall,
                        color = if (stats.missedCount > 0) MaterialTheme.colorScheme.error else MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }

            Spacer(modifier = Modifier.height(12.dp))

            LinearProgressIndicator(
                progress = { stats.progressPercent / 100f },
                modifier = Modifier
                    .fillMaxWidth()
                    .height(10.dp)
                    .clip(RoundedCornerShape(5.dp)),
                color = MaterialTheme.colorScheme.primary,
                trackColor = MaterialTheme.colorScheme.surfaceVariant
            )

            if (stats.estimatedEndDateStr.isNotBlank()) {
                Spacer(modifier = Modifier.height(12.dp))
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(
                        imageVector = Icons.Default.Timeline,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.size(16.dp)
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(
                        text = "Date de fin estimée au rythme quotidien : ${stats.estimatedEndDateStr}",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
        }
    }
}

@Composable
private fun ExportNotesSummaryCard(
    totalNotes: Int,
    onOpenExport: () -> Unit,
    modifier: Modifier = Modifier
) {
    Card(
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.35f)),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.25f)),
        modifier = modifier
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(16.dp),
            verticalArrangement = Arrangement.SpaceBetween
        ) {
            Column {
                Text(
                    text = "Exporter & Imprimer mes Notes",
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.onSurface
                )
                Spacer(modifier = Modifier.height(4.dp))
                Text(
                    text = "$totalNotes note(s) enregistrée(s) (Lecture biblique, Culte familial & Étude individuelle).",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
            Spacer(modifier = Modifier.height(12.dp))
            Button(
                onClick = onOpenExport,
                shape = RoundedCornerShape(10.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .desktopPointerHover()
                    .testTag("stats_export_notes_button")
            ) {
                Icon(Icons.Default.PictureAsPdf, contentDescription = null, modifier = Modifier.size(18.dp))
                Spacer(modifier = Modifier.width(8.dp))
                Text("Exporter en PDF / Texte ou Imprimer")
            }
        }
    }
}

@Composable
private fun SectionProgressCard(
    section: com.example.ui.bible.SectionStat,
    modifier: Modifier = Modifier
) {
    val sectionColor = parseColorSafely(section.colorHex)
    Card(
        shape = RoundedCornerShape(12.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
        modifier = modifier
    ) {
        Column(modifier = Modifier.padding(14.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier.weight(1f)
                ) {
                    Box(
                        modifier = Modifier
                            .size(12.dp)
                            .background(sectionColor, CircleShape)
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(
                        text = "${section.id}. ${section.name}",
                        style = MaterialTheme.typography.bodyMedium,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.onSurface,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }

                Spacer(modifier = Modifier.width(8.dp))

                Text(
                    text = "${section.completed}/${section.total} (${section.percent}%)",
                    style = MaterialTheme.typography.bodySmall,
                    fontWeight = FontWeight.SemiBold,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }

            Spacer(modifier = Modifier.height(8.dp))

            LinearProgressIndicator(
                progress = { section.percent / 100f },
                modifier = Modifier
                    .fillMaxWidth()
                    .height(6.dp)
                    .clip(RoundedCornerShape(3.dp)),
                color = sectionColor,
                trackColor = MaterialTheme.colorScheme.surfaceVariant
            )
        }
    }
}

private data class MonthCalendarData(
    val cells: List<CalendarDayCell?>
)

private fun buildMonthCalendarCells(
    year: Int,
    month: Int,
    readingsByDate: Map<String, List<BibleReadingItem>>,
    todayIso: String
): MonthCalendarData {
    val cal = Calendar.getInstance().apply {
        set(Calendar.YEAR, year)
        set(Calendar.MONTH, month)
        set(Calendar.DAY_OF_MONTH, 1)
    }
    val isoFormat = SimpleDateFormat("yyyy-MM-dd", Locale.US)

    // Décalage Lundi = 0 .. Dimanche = 6
    val firstDayOfWeek = cal.get(Calendar.DAY_OF_WEEK)
    val leadingBlanks = when (firstDayOfWeek) {
        Calendar.MONDAY -> 0
        Calendar.TUESDAY -> 1
        Calendar.WEDNESDAY -> 2
        Calendar.THURSDAY -> 3
        Calendar.FRIDAY -> 4
        Calendar.SATURDAY -> 5
        Calendar.SUNDAY -> 6
        else -> 0
    }

    val cells = mutableListOf<CalendarDayCell?>()
    repeat(leadingBlanks) { cells.add(null) }

    val maxDays = cal.getActualMaximum(Calendar.DAY_OF_MONTH)
    for (day in 1..maxDays) {
        cal.set(Calendar.DAY_OF_MONTH, day)
        val iso = isoFormat.format(cal.time)
        val dayReadings = readingsByDate[iso].orEmpty()

        val status = when {
            dayReadings.isNotEmpty() -> {
                when {
                    dayReadings.all { it.isCompletedForPlan } -> ReadingDayStatus.READ
                    iso < todayIso -> ReadingDayStatus.MISSED
                    iso == todayIso -> ReadingDayStatus.TODAY
                    else -> ReadingDayStatus.UPCOMING
                }
            }
            iso == todayIso -> ReadingDayStatus.TODAY
            else -> null
        }

        cells.add(
            CalendarDayCell(
                dayOfMonth = day,
                isoDate = iso,
                readings = dayReadings,
                status = status
            )
        )
    }
    return MonthCalendarData(cells)
}

private fun calculateWeeksForMonth(year: Int, month: Int): List<MonthAgendaWeek> {
    val weeks = mutableListOf<MonthAgendaWeek>()
    val cal = Calendar.getInstance().apply {
        set(Calendar.YEAR, year)
        set(Calendar.MONTH, month)
        set(Calendar.DAY_OF_MONTH, 1)
    }

    val maxDays = cal.getActualMaximum(Calendar.DAY_OF_MONTH)
    val monthShortFormat = SimpleDateFormat("d MMM", Locale.FRENCH)

    val objectives = listOf(
        Pair("Pionnier", ChartTerracotta),
        Pair("Ancien / Serviteur", ForestGreenTertiary),
        Pair("Béthel", ChartPlum),
        Pair("Missionnaire", ChartOchre)
    )

    val familyThemes = listOf(
        "Communication ouverte dans le foyer chrétien",
        "Gérer la technologie et les écrans en famille",
        "La prière fervente comme bouclier familial",
        "Préparer les enfants aux épreuves à l'école",
        "Régler les désaccords dans l'amour et la douceur",
        "L'hospitalité chrétienne au sein de l'assemblée",
        "Les bienfaits d'un mode de vie simple",
        "La fidélité dans les petites choses"
    )

    val personalThemes = listOf(
        "Approfondir la méditation sur les prophéties",
        "Cultiver la patience dans les épreuves",
        "La foi inébranlable dans le monde moderne",
        "L'art d'enseigner avec les illustrations bibliques",
        "Surmonter le découragement spirituel",
        "L'importance de l'auto-examen sincère",
        "La prière personnelle et l'intimité avec Dieu",
        "S'appuyer sur la force de Jéhovah"
    )

    val bibleReadings = listOf(
        "Genèse 1 à 11",
        "Genèse 12 à 25",
        "Exode 1 à 15",
        "Lévitique 1 à 10",
        "Nombres 11 à 25",
        "Deutéronome 1 à 15",
        "Josué 1 à 12",
        "Juges 1 à 16"
    )

    var day = 1
    var weekNum = 1
    while (day <= maxDays) {
        val startCal = Calendar.getInstance().apply {
            set(Calendar.YEAR, year)
            set(Calendar.MONTH, month)
            set(Calendar.DAY_OF_MONTH, day)
        }

        val endDay = (day + 6).coerceAtMost(maxDays)
        val endCal = Calendar.getInstance().apply {
            set(Calendar.YEAR, year)
            set(Calendar.MONTH, month)
            set(Calendar.DAY_OF_MONTH, endDay)
        }

        val label = "${monthShortFormat.format(startCal.time)} - ${monthShortFormat.format(endCal.time)}"
        val globalWeekIndex = (year * 12 + month) * 4 + (weekNum - 1)
        val safeIndex = if (globalWeekIndex < 0) -globalWeekIndex else globalWeekIndex
        val obj = objectives[safeIndex % objectives.size]
        val famTheme = familyThemes[safeIndex % familyThemes.size]
        val persTheme = personalThemes[safeIndex % personalThemes.size]
        val bibleReading = bibleReadings[safeIndex % bibleReadings.size]

        weeks.add(
            MonthAgendaWeek(
                weekNumber = weekNum,
                dateRangeLabel = label,
                familyTheme = famTheme,
                personalTheme = persTheme,
                bibleReading = bibleReading,
                objectiveName = obj.first,
                objectiveColor = obj.second
            )
        )

        day += 7
        weekNum++
    }

    return weeks
}

private fun parseColorSafely(hex: String): Color {
    return try {
        val clean = hex.removePrefix("#")
        val colorInt = clean.toLong(16)
        if (clean.length == 6) {
            Color(0xFF000000 or colorInt)
        } else {
            Color(colorInt)
        }
    } catch (_: Exception) {
        ChartTerracotta
    }
}
