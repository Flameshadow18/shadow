package com.example.ui.agenda

import android.content.Intent
import androidx.activity.compose.rememberLauncherForActivityResult
import com.example.ui.common.InAppLinkBrowserDialog
import androidx.activity.result.contract.ActivityResultContracts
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
import androidx.compose.runtime.LaunchedEffect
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
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.calendar.GoogleCalendarSyncViewModel
import com.example.calendar.GoogleCalendarSyncViewModelFactory
import com.example.calendar.SyncedGoogleCalendarEvent
import com.example.data.local.BibleCalendarNoteEntity
import com.example.data.local.StudyProgramSeedData
import com.example.data.local.StudySessionEntity
import com.example.data.remote.JwOrgContentService
import com.example.data.repository.StudyProgramRepository
import com.example.i18n.AppDateLocalization
import com.example.i18n.AppLanguage
import com.example.i18n.BibleLocalization
import com.example.i18n.L
import com.example.i18n.LanguagePreferences
import com.example.i18n.LocalAppLanguage
import com.example.i18n.StudyContentLocalization
import com.example.i18n.txt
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
    googleCalendarViewModel: GoogleCalendarSyncViewModel? = null,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val resolvedGoogleCalVm = googleCalendarViewModel ?: viewModel(
        factory = GoogleCalendarSyncViewModelFactory(context.applicationContext)
    )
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
                text = {
                    Text(
                        L("Calendrier & Agenda", "Calendar & Agenda", "Calendario y Agenda"),
                        fontWeight = FontWeight.SemiBold
                    )
                },
                icon = { Icon(Icons.Default.CalendarMonth, contentDescription = null, modifier = Modifier.size(20.dp)) },
                selectedContentColor = MaterialTheme.colorScheme.primary,
                unselectedContentColor = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.testTag("tab_agenda")
            )
            Tab(
                selected = selectedTab == 1,
                onClick = { selectedTab = 1 },
                text = {
                    Text(
                        L("Statistiques & Export", "Stats & Export", "Estadísticas y Exportar"),
                        fontWeight = FontWeight.SemiBold
                    )
                },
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
                googleCalendarViewModel = resolvedGoogleCalVm,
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
    googleCalendarViewModel: GoogleCalendarSyncViewModel,
    onToggleReadingCompleted: (BibleReadingItem) -> Unit,
    onUpdateReadingNotes: (Int, String) -> Unit
) {
    val appLanguage = LocalAppLanguage.current
    val context = LocalContext.current
    val adaptiveInfo = LocalAdaptiveWindowInfo.current
    val todayCal = remember { Calendar.getInstance() }
    val isoFormat = remember { SimpleDateFormat("yyyy-MM-dd", Locale.US) }
    val todayIso = remember { isoFormat.format(todayCal.time) }
    val fullDayFormat = remember(appLanguage) { SimpleDateFormat("EEEE d MMMM yyyy", appLanguage.locale) }

    var year by rememberSaveable { mutableIntStateOf(todayCal.get(Calendar.YEAR)) }
    var month by rememberSaveable { mutableIntStateOf(todayCal.get(Calendar.MONTH)) }
    var selectedDateIso by rememberSaveable { mutableStateOf(todayIso) }
    var showWeeklyMode by rememberSaveable { mutableStateOf(false) }
    var itemToEditNote by remember { mutableStateOf<BibleReadingItem?>(null) }
    var inAppBrowserTarget by remember { mutableStateOf<Pair<String, String>?>(null) }

    val calendarSyncState by googleCalendarViewModel.uiState.collectAsStateWithLifecycle()

    val consentLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.StartIntentSenderForResult()
    ) { activityResult ->
        googleCalendarViewModel.onConsentResult(
            context = context,
            resultCode = activityResult.resultCode,
            data = activityResult.data,
            displayYear = year,
            displayMonthZero = month,
            familySessions = familySessions,
            personalSessions = personalSessions,
            bibleReadings = uiState.allEnrichedItems
        )
    }

    LaunchedEffect(calendarSyncState.pendingConsentRequest) {
        val req = calendarSyncState.pendingConsentRequest ?: return@LaunchedEffect
        googleCalendarViewModel.onConsentLaunched()
        runCatching {
            consentLauncher.launch(req)
        }.onFailure {
            googleCalendarViewModel.clearMessages()
        }
    }

    LaunchedEffect(
        year,
        month,
        calendarSyncState.isConnected,
        calendarSyncState.autoSyncEnabled,
        familySessions.size,
        personalSessions.size,
        uiState.allEnrichedItems.size
    ) {
        if (calendarSyncState.isConnected && calendarSyncState.autoSyncEnabled) {
            googleCalendarViewModel.syncForMonthIfConnected(
                context = context,
                displayYear = year,
                displayMonthZero = month,
                familySessions = familySessions,
                personalSessions = personalSessions,
                bibleReadings = uiState.allEnrichedItems,
                pushChanges = true
            )
        }
    }

    val readingsByDate = remember(uiState.allEnrichedItems) {
        uiState.allEnrichedItems.groupBy { it.scheduledDateIso }
    }

    val monthTitle = remember(year, month, appLanguage) {
        AppDateLocalization.formatMonthYear(year, month, appLanguage)
    }

    val calendarData = remember(year, month, readingsByDate, todayIso) {
        buildMonthCalendarCells(year, month, readingsByDate, todayIso)
    }

    val selectedDayReadings = remember(selectedDateIso, readingsByDate) {
        readingsByDate[selectedDateIso].orEmpty()
    }

    val selectedDayDisplayLabel = remember(selectedDateIso, fullDayFormat) {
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

    val weeklyFallback = remember(year, month, appLanguage) {
        calculateWeeksForMonth(year = year, month = month, lang = appLanguage)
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

    val resolvedWeeks: List<MonthAgendaWeek> = remember(monthFamilySessions, monthPersonalSessions, weeklyFallback, appLanguage) {
        if (monthFamilySessions.isNotEmpty()) {
            monthFamilySessions.mapIndexed { idx, fam ->
                val pers = monthPersonalSessions.getOrNull(idx)
                val bibleFallback = weeklyFallback.getOrNull(idx)?.bibleReading
                    ?: txt("Voir onglet Plan Biblique", "See Bible Plan tab", "Ver pestaña Plan Bíblico", appLanguage)
                MonthAgendaWeek(
                    weekNumber = fam.week,
                    dateRangeLabel = AppDateLocalization.formatShortDateFromIso(
                        fam.mondayDateIso,
                        fam.mondayDateShortFr,
                        appLanguage
                    ),
                    familyTheme = StudyContentLocalization.translateTheme(fam.theme, appLanguage),
                    personalTheme = pers?.theme?.let { StudyContentLocalization.translateTheme(it, appLanguage) }
                        ?: txt("Sujet personnel au choix", "Personal topic of choice", "Tema personal a elección", appLanguage),
                    bibleReading = bibleFallback,
                    objectiveName = StudyContentLocalization.translateObjective(fam.objective, appLanguage),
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

                GoogleCalendarSyncBannerCard(
                    state = calendarSyncState,
                    onConnectOrSyncClick = {
                        googleCalendarViewModel.connectOrSyncNow(
                            context = context,
                            displayYear = year,
                            displayMonthZero = month,
                            familySessions = familySessions,
                            personalSessions = personalSessions,
                            bibleReadings = uiState.allEnrichedItems
                        )
                    },
                    onToggleAutoSync = { googleCalendarViewModel.setAutoSyncEnabled(it) },
                    onToggleSyncFamily = { googleCalendarViewModel.setSyncFamilyWorship(it) },
                    onToggleSyncPersonal = { googleCalendarViewModel.setSyncPersonalStudy(it) },
                    onToggleSyncBible = { googleCalendarViewModel.setSyncBibleReading(it) },
                    onDisconnect = { googleCalendarViewModel.disconnect(appLanguage) },
                    onDismissMessages = { googleCalendarViewModel.clearMessages() }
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
                                    googleEventsByDate = calendarSyncState.externalEventsByDate,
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
                                    isGoogleCalendarConnected = calendarSyncState.isConnected,
                                    selectedDayGoogleEvents = calendarSyncState.externalEventsByDate[selectedDateIso].orEmpty(),
                                    onToggleReadingCompleted = onToggleReadingCompleted,
                                    onEditNote = { itemToEditNote = it },
                                    onOpenJwOrg = { readingItem ->
                                        val url = JwOrgContentService.buildSearchUrl(
                                            "${readingItem.displayBook} ${readingItem.displayChapters}",
                                            appLanguage
                                        )
                                        inAppBrowserTarget = url to "${readingItem.displayBook} ${readingItem.displayChapters}"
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
                    GoogleCalendarSyncBannerCard(
                        state = calendarSyncState,
                        onConnectOrSyncClick = {
                            googleCalendarViewModel.connectOrSyncNow(
                                context = context,
                                displayYear = year,
                                displayMonthZero = month,
                                familySessions = familySessions,
                                personalSessions = personalSessions,
                                bibleReadings = uiState.allEnrichedItems
                            )
                        },
                        onToggleAutoSync = { googleCalendarViewModel.setAutoSyncEnabled(it) },
                        onToggleSyncFamily = { googleCalendarViewModel.setSyncFamilyWorship(it) },
                        onToggleSyncPersonal = { googleCalendarViewModel.setSyncPersonalStudy(it) },
                        onToggleSyncBible = { googleCalendarViewModel.setSyncBibleReading(it) },
                        onDisconnect = { googleCalendarViewModel.disconnect(appLanguage) },
                        onDismissMessages = { googleCalendarViewModel.clearMessages() }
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
                            googleEventsByDate = calendarSyncState.externalEventsByDate,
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
                            isGoogleCalendarConnected = calendarSyncState.isConnected,
                            selectedDayGoogleEvents = calendarSyncState.externalEventsByDate[selectedDateIso].orEmpty(),
                            onToggleReadingCompleted = onToggleReadingCompleted,
                            onEditNote = { itemToEditNote = it },
                            onOpenJwOrg = { readingItem ->
                                val url = JwOrgContentService.buildSearchUrl(
                                    "${readingItem.displayBook} ${readingItem.displayChapters}",
                                    appLanguage
                                )
                                inAppBrowserTarget = url to "${readingItem.displayBook} ${readingItem.displayChapters}"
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

    inAppBrowserTarget?.let { (url, title) ->
        InAppLinkBrowserDialog(
            url = url,
            title = title,
            onDismiss = { inAppBrowserTarget = null }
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
            label = {
                Text(
                    L("Calendrier interactif", "Interactive Calendar", "Calendario interactivo"),
                    fontSize = 12.5.sp,
                    fontWeight = FontWeight.SemiBold
                )
            },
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
            label = {
                Text(
                    L("Programme hebdo", "Weekly Program", "Programa semanal"),
                    fontSize = 12.5.sp,
                    fontWeight = FontWeight.SemiBold
                )
            },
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
            Icon(
                Icons.Default.Today,
                contentDescription = L("Aller à aujourd'hui", "Jump to today", "Ir a hoy"),
                modifier = Modifier.size(16.dp)
            )
            Spacer(modifier = Modifier.width(4.dp))
            Text(L("Auj.", "Today", "Hoy"), fontSize = 12.sp, fontWeight = FontWeight.Bold)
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
                Icon(
                    Icons.AutoMirrored.Filled.ArrowBack,
                    contentDescription = L("Mois précédent", "Previous month", "Mes anterior")
                )
            }

            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                Text(
                    text = monthTitle,
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.onSurface
                )
                Text(
                    text = L(
                        "Agenda perpétuel • Vus & Manqués auto",
                        "Perpetual Agenda • Auto Read & Missed",
                        "Agenda perpetua • Leídos y pendientes auto"
                    ),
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
                Icon(
                    Icons.AutoMirrored.Filled.ArrowForward,
                    contentDescription = L("Mois suivant", "Next month", "Mes siguiente")
                )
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
    googleEventsByDate: Map<String, List<SyncedGoogleCalendarEvent>> = emptyMap(),
    onSelectDate: (String) -> Unit
) {
    val appLanguage = LocalAppLanguage.current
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
                    label = L("$readCount vu(s)", "$readCount read", "$readCount leído(s)"),
                    dotColor = MaterialTheme.colorScheme.tertiary,
                    bgColor = MaterialTheme.colorScheme.tertiaryContainer,
                    textColor = MaterialTheme.colorScheme.onTertiaryContainer
                )
                StatusLegendPill(
                    label = L("$missedCount manqué(s)", "$missedCount missed", "$missedCount perdido(s)"),
                    dotColor = MaterialTheme.colorScheme.error,
                    bgColor = MaterialTheme.colorScheme.errorContainer,
                    textColor = MaterialTheme.colorScheme.onErrorContainer
                )
                StatusLegendPill(
                    label = L("$upcomingCount à venir", "$upcomingCount upcoming", "$upcomingCount por venir"),
                    dotColor = MaterialTheme.colorScheme.primary,
                    bgColor = MaterialTheme.colorScheme.primaryContainer,
                    textColor = MaterialTheme.colorScheme.onPrimaryContainer
                )
            }

            Spacer(modifier = Modifier.height(12.dp))

            val dayHeaders = remember(appLanguage) { AppDateLocalization.weekdayHeadersMonFirst(appLanguage) }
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
                                        val hasGoogleEvent = !googleEventsByDate[cell.isoDate].isNullOrEmpty()
                                        Text(
                                            text = cell.dayOfMonth.toString(),
                                            style = MaterialTheme.typography.bodySmall,
                                            fontWeight = if (isSelected || isToday || cell.status != null || hasGoogleEvent) FontWeight.Bold else FontWeight.Normal,
                                            color = textColor
                                        )
                                        if (cell.status != null || hasGoogleEvent) {
                                            Spacer(modifier = Modifier.height(2.dp))
                                            Row(
                                                horizontalArrangement = Arrangement.spacedBy(3.dp),
                                                verticalAlignment = Alignment.CenterVertically
                                            ) {
                                                if (cell.status != null) {
                                                    Box(
                                                        modifier = Modifier
                                                            .size(6.dp)
                                                            .background(dotColor, CircleShape)
                                                    )
                                                }
                                                if (hasGoogleEvent) {
                                                    Box(
                                                        modifier = Modifier
                                                            .size(6.dp)
                                                            .background(MaterialTheme.colorScheme.secondary, CircleShape)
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
    isGoogleCalendarConnected: Boolean = false,
    selectedDayGoogleEvents: List<SyncedGoogleCalendarEvent> = emptyList(),
    onToggleReadingCompleted: (BibleReadingItem) -> Unit,
    onEditNote: (BibleReadingItem) -> Unit,
    onOpenJwOrg: (BibleReadingItem) -> Unit
) {
    val appLanguage = LocalAppLanguage.current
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
                        text = L(
                            "📝 Note du jour : ${dateNote.content}",
                            "📝 Note for the day: ${dateNote.content}",
                            "📝 Nota del día: ${dateNote.content}"
                        ),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurface,
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 8.dp)
                    )
                }
                Spacer(modifier = Modifier.height(8.dp))
            }

            if (selectedDayReadings.isEmpty()) {
                val startRef = firstPlanDateStr ?: L("début du plan", "plan start", "inicio del plan")
                Text(
                    text = L(
                        "Aucune lecture biblique planifiée précisément à cette date (hors cycle annuel démarré le $startRef).",
                        "No Bible reading scheduled for this specific date (outside the cycle started on $startRef).",
                        "No hay ninguna lectura bíblica programada para esta fecha (fuera del ciclo iniciado el $startRef)."
                    ),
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
                    text = L(
                        "Programme d'étude de cette semaine",
                        "This week's study program",
                        "Programa de estudio de esta semana"
                    ),
                    style = MaterialTheme.typography.labelMedium,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.primary
                )
                Spacer(modifier = Modifier.height(6.dp))
                famSession?.let {
                    val localizedFamTheme = StudyContentLocalization.translateTheme(it.theme, appLanguage)
                    Row(verticalAlignment = Alignment.Top) {
                        Icon(
                            Icons.Default.FamilyRestroom,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.tertiary,
                            modifier = Modifier.size(16.dp)
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(
                            text = L(
                                "Culte familial : $localizedFamTheme",
                                "Family worship: $localizedFamTheme",
                                "Adoración en familia: $localizedFamTheme"
                            ),
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                    }
                    Spacer(modifier = Modifier.height(4.dp))
                }
                persSession?.let {
                    val localizedPersTheme = StudyContentLocalization.translateTheme(it.theme, appLanguage)
                    Row(verticalAlignment = Alignment.Top) {
                        Icon(
                            Icons.Default.Person,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.size(16.dp)
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(
                            text = L(
                                "Étude individuelle : $localizedPersTheme",
                                "Personal study: $localizedPersTheme",
                                "Estudio personal: $localizedPersTheme"
                            ),
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                    }
                }
            }

            GoogleCalendarDayEventsSection(
                isConnected = isGoogleCalendarConnected,
                dayEvents = selectedDayGoogleEvents
            )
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
    val appLanguage = LocalAppLanguage.current
    val isDone = item.isCompletedForPlan
    val (statusLabel, statusBg, statusFg) = when (item.dayStatus) {
        ReadingDayStatus.READ -> Triple(
            L("Vu / Lu ✓", "Read ✓", "Leído ✓"),
            MaterialTheme.colorScheme.tertiaryContainer,
            MaterialTheme.colorScheme.onTertiaryContainer
        )
        ReadingDayStatus.MISSED -> Triple(
            L("Manqué — À rattraper", "Missed — Catch up", "Pendiente — Por recuperar"),
            MaterialTheme.colorScheme.errorContainer,
            MaterialTheme.colorScheme.onErrorContainer
        )
        ReadingDayStatus.TODAY -> Triple(
            L("Aujourd'hui", "Today", "Hoy"),
            MaterialTheme.colorScheme.primaryContainer,
            MaterialTheme.colorScheme.onPrimaryContainer
        )
        ReadingDayStatus.UPCOMING -> Triple(
            L("À venir", "Upcoming", "Próximo"),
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
                    text = L(
                        "Lecture #${item.planPosition}",
                        "Reading #${item.planPosition}",
                        "Lectura #${item.planPosition}"
                    ),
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
                        contentDescription = if (isDone) {
                            L("Marquer comme non lu", "Mark as unread", "Marcar como no leído")
                        } else {
                            L("Marquer comme lu", "Mark as read", "Marcar como leído")
                        },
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
                        text = BibleLocalization.translateSection(item.entity.sectionName, appLanguage),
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
                    Text(
                        if (item.entity.notes.isNullOrBlank()) {
                            L("Ajouter note", "Add note", "Añadir nota")
                        } else {
                            L("Modifier note", "Edit note", "Editar nota")
                        },
                        fontSize = 12.sp
                    )
                }

                OutlinedButton(
                    onClick = onOpenJwOrg,
                    shape = RoundedCornerShape(10.dp),
                    contentPadding = PaddingValues(horizontal = 10.dp, vertical = 6.dp)
                ) {
                    Icon(Icons.Default.OpenInBrowser, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(modifier = Modifier.width(4.dp))
                    Text(L("Lire sur jw.org", "Read on jw.org", "Leer en jw.org"), fontSize = 12.sp)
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
                            text = L(
                                "Semaine ${week.weekNumber}",
                                "Week ${week.weekNumber}",
                                "Semana ${week.weekNumber}"
                            ),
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
                        text = L("Culte familial :", "Family worship:", "Adoración en familia:"),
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
                        text = L("Étude individuelle :", "Personal study:", "Estudio personal:"),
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
                    text = L("Repère biblique : ", "Bible reading: ", "Lectura bíblica: "),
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
                text = L(
                    "Progression par Section Biblique (10 parties)",
                    "Progress by Bible Section (10 parts)",
                    "Progreso por Sección Bíblica (10 partes)"
                ),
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
                        text = L(
                            "Les 4 Objectifs Chrétiens du Programme",
                            "The 4 Christian Program Goals",
                            "Las 4 Metas Cristianas del Programa"
                        ),
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    Spacer(modifier = Modifier.height(8.dp))
                    Text(
                        text = L(
                            "Chaque session du culte familial et de l'étude individuelle cible un objectif de vie chrétienne :",
                            "Each family worship and personal study session targets a Christian life goal:",
                            "Cada sesión de adoración en familia y estudio personal apunta a una meta de vida cristiana:"
                        ),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )

                    Spacer(modifier = Modifier.height(10.dp))

                    val objectives = listOf(
                        Triple(
                            L("Pionnier & Prédication", "Pioneer & Ministry", "Precursor y Predicación"),
                            L(
                                "Proclamer activement le Royaume et perfectionner ses compétences",
                                "Actively proclaim the Kingdom and sharpen teaching skills",
                                "Proclamar activamente el Reino y mejorar la enseñanza"
                            ),
                            ChartTerracotta
                        ),
                        Triple(
                            L("Ancien / Serviteur & Responsabilités", "Elder / MS & Responsibilities", "Anciano / Siervo y Responsabilidades"),
                            L(
                                "Bâtir des qualités spirituelles pour paître la congrégation",
                                "Build spiritual qualities to shepherd the congregation",
                                "Desarrollar cualidades espirituales para pastorear la congregación"
                            ),
                            ForestGreenTertiary
                        ),
                        Triple(
                            L("Béthel & Service Spécial", "Bethel & Special Service", "Betel y Servicio Especial"),
                            L(
                                "Développer le renoncement à soi et la rigueur d'organisation",
                                "Cultivate self-sacrifice and organizational diligence",
                                "Cultivar el espíritu de sacrificio y el orden organizativo"
                            ),
                            ChartPlum
                        ),
                        Triple(
                            L("Missionnaire & Besoin", "Missionary & Where Need Is Great", "Misionero y Mayor Necesidad"),
                            L(
                                "Surmonter les barrières culturelles et s'adapter partout",
                                "Overcome cultural barriers and adapt anywhere",
                                "Superar barreras culturales y adaptarse en cualquier lugar"
                            ),
                            ChartOchre
                        )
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
                text = L(
                    "Évolution Globale de la Lecture",
                    "Overall Reading Progress",
                    "Progreso Global de Lectura"
                ),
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
                        text = L("Chapitres lus", "Chapters read", "Capítulos leídos"),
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
                        text = L(
                            "${stats.remainingCount} restants · ${stats.missedCount} manqué(s)",
                            "${stats.remainingCount} remaining · ${stats.missedCount} missed",
                            "${stats.remainingCount} restantes · ${stats.missedCount} pendiente(s)"
                        ),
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
                        text = L(
                            "Date de fin estimée au rythme quotidien : ${stats.estimatedEndDateStr}",
                            "Estimated completion at daily pace: ${stats.estimatedEndDateStr}",
                            "Fecha estimada de finalización al ritmo diario: ${stats.estimatedEndDateStr}"
                        ),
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
                    text = L(
                        "Exporter & Imprimer mes Notes",
                        "Export & Print My Notes",
                        "Exportar e Imprimir Mis Notas"
                    ),
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.onSurface
                )
                Spacer(modifier = Modifier.height(4.dp))
                Text(
                    text = L(
                        "$totalNotes note(s) enregistrée(s) (Lecture biblique, Culte familial & Étude individuelle).",
                        "$totalNotes saved note(s) (Bible Reading, Family Worship & Personal Study).",
                        "$totalNotes nota(s) guardada(s) (Lectura bíblica, Adoración en familia y Estudio personal)."
                    ),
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
                Text(
                    L(
                        "Exporter en PDF / Texte ou Imprimer",
                        "Export as PDF / Text or Print",
                        "Exportar en PDF / Texto o Imprimir"
                    )
                )
            }
        }
    }
}

@Composable
private fun SectionProgressCard(
    section: com.example.ui.bible.SectionStat,
    modifier: Modifier = Modifier
) {
    val appLanguage = LocalAppLanguage.current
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
                        text = "${section.id}. ${BibleLocalization.translateSection(section.name, appLanguage)}",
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

private fun calculateWeeksForMonth(
    year: Int,
    month: Int,
    lang: AppLanguage = LanguagePreferences.currentLanguage
): List<MonthAgendaWeek> {
    val weeks = mutableListOf<MonthAgendaWeek>()
    val cal = Calendar.getInstance().apply {
        set(Calendar.YEAR, year)
        set(Calendar.MONTH, month)
        set(Calendar.DAY_OF_MONTH, 1)
    }

    val maxDays = cal.getActualMaximum(Calendar.DAY_OF_MONTH)
    val shortMonth = AppDateLocalization.monthShort(month, lang)

    val objectives = listOf(
        Pair(txt("Pionnier", "Pioneer", "Precursor", lang), ChartTerracotta),
        Pair(txt("Ancien / Serviteur", "Elder / MS", "Anciano / Siervo", lang), ForestGreenTertiary),
        Pair(txt("Béthel", "Bethel", "Betel", lang), ChartPlum),
        Pair(txt("Missionnaire", "Missionary", "Misionero", lang), ChartOchre)
    )

    val familyThemes = listOf(
        txt("Communication ouverte dans le foyer chrétien", "Open communication in the Christian home", "Comunicación abierta en el hogar cristiano", lang),
        txt("Gérer la technologie et les écrans en famille", "Managing technology and screens as a family", "Manejar la tecnología y las pantallas en familia", lang),
        txt("La prière fervente comme bouclier familial", "Fervent prayer as a family shield", "La oración ferviente como escudo familiar", lang),
        txt("Préparer les enfants aux épreuves à l'école", "Preparing children for tests of faith at school", "Preparar a los hijos para las pruebas en la escuela", lang),
        txt("Régler les désaccords dans l'amour et la douceur", "Resolving disagreements with love and mildness", "Resolver desacuerdos con amor y apacibilidad", lang),
        txt("L'hospitalité chrétienne au sein de l'assemblée", "Christian hospitality in the congregation", "La hospitalidad cristiana en la congregación", lang),
        txt("Les bienfaits d'un mode de vie simple", "Benefits of keeping a simple lifestyle", "Beneficios de llevar una vida sencilla", lang),
        txt("La fidélité dans les petites choses", "Faithfulness in what is least", "La fidelidad en las cosas pequeñas", lang)
    )

    val personalThemes = listOf(
        txt("Approfondir la méditation sur les prophéties", "Deepening meditation on Bible prophecies", "Profundizar la meditación sobre las profecías", lang),
        txt("Cultiver la patience dans les épreuves", "Cultivating patience during trials", "Cultivar la paciencia en las pruebas", lang),
        txt("La foi inébranlable dans le monde moderne", "Unshakable faith in the modern world", "Fe inquebrantable en el mundo moderno", lang),
        txt("L'art d'enseigner avec les illustrations bibliques", "The art of teaching with Bible illustrations", "El arte de enseñar con ilustraciones bíblicas", lang),
        txt("Surmonter le découragement spirituel", "Overcoming spiritual discouragement", "Superar el desánimo espiritual", lang),
        txt("L'importance de l'auto-examen sincère", "The value of honest self-examination", "La importancia del autoexamen sincero", lang),
        txt("La prière personnelle et l'intimité avec Dieu", "Personal prayer and closeness to God", "La oración personal y cercanía a Dios", lang),
        txt("S'appuyer sur la force de Jéhovah", "Relying on Jehovah's strength", "Apoyarse en la fuerza de Jehová", lang)
    )

    val bibleReadings = listOf(
        "Genèse" to "1–11",
        "Genèse" to "12–25",
        "Exode" to "1–15",
        "Lévitique" to "1–10",
        "Nombres" to "11–25",
        "Deutéronome" to "1–15",
        "Josué" to "1–12",
        "Juges" to "1–16"
    ).map { (book, ch) -> "${BibleLocalization.translateBook(book, lang)} $ch" }

    var day = 1
    var weekNum = 1
    while (day <= maxDays) {
        val endDay = (day + 6).coerceAtMost(maxDays)

        val label = when (lang) {
            AppLanguage.ENGLISH -> "$shortMonth $day - $shortMonth $endDay"
            else -> "$day $shortMonth - $endDay $shortMonth"
        }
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
