package com.example.ui.study

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.ArrowForward
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.CalendarMonth
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.DeleteOutline
import androidx.compose.material.icons.filled.EditCalendar
import androidx.compose.material.icons.filled.EventRepeat
import androidx.compose.material.icons.filled.History
import androidx.compose.material.icons.filled.Replay
import androidx.compose.material.icons.filled.Today
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Checkbox
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.ScrollableTabRow
import androidx.compose.material3.Surface
import androidx.compose.material3.Tab
import androidx.compose.material3.TabRowDefaults
import androidx.compose.material3.TabRowDefaults.tabIndicatorOffset
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.local.StudySessionEntity
import com.example.i18n.AppDateLocalization
import com.example.i18n.AppLanguage
import com.example.i18n.L
import com.example.i18n.LanguagePreferences
import com.example.i18n.LocalAppLanguage
import com.example.i18n.StudyContentLocalization
import com.example.i18n.txt
import com.example.ui.adaptive.LocalAdaptiveWindowInfo
import com.example.ui.adaptive.desktopPointerHover
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Locale

enum class HistoryFilterMode {
    ALL_COMPLETED,
    VIEWED_MONTH,
    WITH_NOTES
}

data class FamilyCalendarDayCell(
    val dayOfMonth: Int,
    val isoDate: String,
    val sessions: List<StudySessionEntity>,
    val isToday: Boolean
)

object FamilyCalendarHelper {
    fun formatMonthTitleFr(
        year: Int,
        monthZeroIndexed: Int,
        lang: AppLanguage = LanguagePreferences.currentLanguage
    ): String {
        return AppDateLocalization.formatMonthYear(year, monthZeroIndexed, lang)
    }

    fun parseIsoYmd(isoDate: String): Triple<Int, Int, Int>? {
        val parts = isoDate.split("-")
        if (parts.size != 3) return null
        val y = parts[0].toIntOrNull() ?: return null
        val m = parts[1].toIntOrNull()?.minus(1) ?: return null
        val d = parts[2].toIntOrNull() ?: return null
        if (m !in 0..11 || d !in 1..31) return null
        return Triple(y, m, d)
    }

    fun formatFullFrenchDate(
        isoDate: String,
        lang: AppLanguage = LanguagePreferences.currentLanguage
    ): String {
        val fmtIso = SimpleDateFormat("yyyy-MM-dd", Locale.US)
        return runCatching {
            val date = fmtIso.parse(isoDate)
            if (date != null) {
                AppDateLocalization.formatFullDateWithWeekday(date.time, lang)
                    .replaceFirstChar { it.uppercase(lang.locale) }
            } else {
                isoDate
            }
        }.getOrDefault(isoDate)
    }

    fun buildMonthGrid(
        year: Int,
        monthZeroIndexed: Int,
        sessionsByDate: Map<String, List<StudySessionEntity>>,
        todayIso: String
    ): List<FamilyCalendarDayCell?> {
        val cal = Calendar.getInstance().apply {
            set(Calendar.YEAR, year)
            set(Calendar.MONTH, monthZeroIndexed)
            set(Calendar.DAY_OF_MONTH, 1)
        }
        val daysInMonth = cal.getActualMaximum(Calendar.DAY_OF_MONTH)
        val firstDow = cal.get(Calendar.DAY_OF_WEEK) // Sun=1, Mon=2..Sat=7
        val leadingEmpty = (firstDow - Calendar.MONDAY + 7) % 7

        val result = mutableListOf<FamilyCalendarDayCell?>()
        repeat(leadingEmpty) { result.add(null) }
        for (day in 1..daysInMonth) {
            val iso = String.format(Locale.US, "%04d-%02d-%02d", year, monthZeroIndexed + 1, day)
            result.add(
                FamilyCalendarDayCell(
                    dayOfMonth = day,
                    isoDate = iso,
                    sessions = sessionsByDate[iso].orEmpty(),
                    isToday = iso == todayIso
                )
            )
        }
        while (result.size % 7 != 0) {
            result.add(null)
        }
        return result
    }

    fun buildTopicHistory(
        allSessions: List<StudySessionEntity>,
        filterMode: HistoryFilterMode,
        viewedYear: Int,
        viewedMonthZero: Int,
        query: String = "",
        lang: AppLanguage = LanguagePreferences.currentLanguage
    ): List<StudySessionEntity> {
        val monthPrefix = String.format(Locale.US, "%04d-%02d", viewedYear, viewedMonthZero + 1)
        val cleanQuery = query.trim()
        return allSessions
            .asSequence()
            .filter { it.isCompleted }
            .filter { session ->
                when (filterMode) {
                    HistoryFilterMode.ALL_COMPLETED -> true
                    HistoryFilterMode.VIEWED_MONTH -> session.mondayDateIso.startsWith(monthPrefix)
                    HistoryFilterMode.WITH_NOTES -> session.notes.isNotBlank() || session.chosenArticle.isNotBlank()
                }
            }
            .filter { session ->
                cleanQuery.isBlank() ||
                    session.theme.contains(cleanQuery, ignoreCase = true) ||
                    StudyContentLocalization.translateTheme(session.theme, lang).contains(cleanQuery, ignoreCase = true) ||
                    session.references.contains(cleanQuery, ignoreCase = true) ||
                    StudyContentLocalization.translateReferences(session.references, lang).contains(cleanQuery, ignoreCase = true) ||
                    session.notes.contains(cleanQuery, ignoreCase = true) ||
                    session.objective.contains(cleanQuery, ignoreCase = true) ||
                    StudyContentLocalization.translateObjective(session.objective, lang).contains(cleanQuery, ignoreCase = true)
            }
            .sortedWith(compareByDescending<StudySessionEntity> { it.mondayDateIso }.thenByDescending { it.updatedAt })
            .toList()
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun FamilyWorshipCalendarView(
    allSessions: List<StudySessionEntity>,
    searchQuery: String,
    onToggleSessionDone: (StudySessionEntity) -> Unit,
    onOpenThemeEditor: (StudySessionEntity) -> Unit,
    onScheduleNewSession: (
        year: Int,
        monthZeroIndexed: Int,
        dayOfMonth: Int,
        objective: String,
        theme: String,
        references: String,
        chosenArticle: String,
        notes: String,
        isCompleted: Boolean
    ) -> Unit,
    onRescheduleSession: (sessionId: String, year: Int, monthZeroIndexed: Int, dayOfMonth: Int) -> Unit,
    onDeleteCustomSession: (String) -> Unit,
    modifier: Modifier = Modifier
) {
    val appLanguage = LocalAppLanguage.current
    val todayCal = remember { Calendar.getInstance() }
    val todayIso = remember {
        SimpleDateFormat("yyyy-MM-dd", Locale.US).format(todayCal.time)
    }

    var year by remember { mutableIntStateOf(todayCal.get(Calendar.YEAR)) }
    var month by remember { mutableIntStateOf(todayCal.get(Calendar.MONTH)) }
    var selectedDateIso by remember { mutableStateOf(todayIso) }
    var historyFilter by remember { mutableStateOf(HistoryFilterMode.ALL_COMPLETED) }
    var showPlanDialogForDate by remember { mutableStateOf<String?>(null) }
    var sessionToMove by remember { mutableStateOf<StudySessionEntity?>(null) }

    val sessionsByDate = remember(allSessions) {
        allSessions.groupBy { it.mondayDateIso }
    }
    val gridCells = remember(year, month, sessionsByDate, todayIso) {
        FamilyCalendarHelper.buildMonthGrid(year, month, sessionsByDate, todayIso)
    }
    val monthPrefix = remember(year, month) {
        String.format(Locale.US, "%04d-%02d", year, month + 1)
    }
    val sessionsInViewedMonth = remember(allSessions, monthPrefix) {
        allSessions.filter { it.mondayDateIso.startsWith(monthPrefix) }.sortedBy { it.mondayDateIso }
    }
    val completedInMonthCount = remember(sessionsInViewedMonth) {
        sessionsInViewedMonth.count { it.isCompleted }
    }
    val plannedUpcomingInMonthCount = remember(sessionsInViewedMonth, todayIso) {
        sessionsInViewedMonth.count { !it.isCompleted && it.mondayDateIso >= todayIso }
    }
    val pastPendingInMonthCount = remember(sessionsInViewedMonth, todayIso) {
        sessionsInViewedMonth.count { !it.isCompleted && it.mondayDateIso < todayIso }
    }

    val selectedDaySessions = remember(selectedDateIso, sessionsByDate) {
        sessionsByDate[selectedDateIso].orEmpty()
    }

    val historyEntries = remember(allSessions, historyFilter, year, month, searchQuery, appLanguage) {
        FamilyCalendarHelper.buildTopicHistory(
            allSessions = allSessions,
            filterMode = historyFilter,
            viewedYear = year,
            viewedMonthZero = month,
            query = searchQuery,
            lang = appLanguage
        )
    }
    val totalCompletedAllTime = remember(allSessions) { allSessions.count { it.isCompleted } }

    val adaptiveInfo = LocalAdaptiveWindowInfo.current

    val monthNavCard: @Composable () -> Unit = {
        Card(
            shape = RoundedCornerShape(16.dp),
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(modifier = Modifier.padding(10.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    IconButton(
                        onClick = {
                            if (month == 0) {
                                month = 11
                                year -= 1
                            } else {
                                month -= 1
                            }
                        },
                        modifier = Modifier
                            .desktopPointerHover()
                            .testTag("prev_family_calendar_month")
                    ) {
                        Icon(
                            Icons.AutoMirrored.Filled.ArrowBack,
                            contentDescription = L("Mois précédent", "Previous month", "Mes anterior")
                        )
                    }

                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        Text(
                            text = FamilyCalendarHelper.formatMonthTitleFr(year, month, appLanguage),
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold
                        )
                        Text(
                            text = L(
                                "${sessionsInViewedMonth.size} session(s) ce mois",
                                "${sessionsInViewedMonth.size} session(s) this month",
                                "${sessionsInViewedMonth.size} sesión(es) este mes"
                            ),
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.primary
                        )
                    }

                    Row(verticalAlignment = Alignment.CenterVertically) {
                        TextButton(
                            onClick = {
                                year = todayCal.get(Calendar.YEAR)
                                month = todayCal.get(Calendar.MONTH)
                                selectedDateIso = todayIso
                            },
                            contentPadding = PaddingValues(horizontal = 6.dp),
                            modifier = Modifier
                                .desktopPointerHover()
                                .testTag("jump_family_calendar_today")
                        ) {
                            Icon(Icons.Default.Today, contentDescription = null, modifier = Modifier.size(14.dp))
                            Spacer(modifier = Modifier.width(3.dp))
                            Text(L("Auj.", "Today", "Hoy"), fontSize = 11.5.sp, fontWeight = FontWeight.Bold)
                        }
                        IconButton(
                            onClick = {
                                if (month == 11) {
                                    month = 0
                                    year += 1
                                } else {
                                    month += 1
                                }
                            },
                            modifier = Modifier
                                .desktopPointerHover()
                                .testTag("next_family_calendar_month")
                        ) {
                            Icon(
                                Icons.AutoMirrored.Filled.ArrowForward,
                                contentDescription = L("Mois suivant", "Next month", "Mes siguiente")
                            )
                        }
                    }
                }

                Spacer(modifier = Modifier.height(6.dp))

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceEvenly
                ) {
                    CalendarStatusBadge(
                        label = L(
                            "$completedInMonthCount abordé(s)",
                            "$completedInMonthCount completed",
                            "$completedInMonthCount completado(s)"
                        ),
                        dotColor = MaterialTheme.colorScheme.tertiary,
                        bgColor = MaterialTheme.colorScheme.tertiaryContainer,
                        textColor = MaterialTheme.colorScheme.onTertiaryContainer
                    )
                    CalendarStatusBadge(
                        label = L(
                            "$plannedUpcomingInMonthCount planifié(s)",
                            "$plannedUpcomingInMonthCount planned",
                            "$plannedUpcomingInMonthCount planificado(s)"
                        ),
                        dotColor = MaterialTheme.colorScheme.primary,
                        bgColor = MaterialTheme.colorScheme.primaryContainer,
                        textColor = MaterialTheme.colorScheme.onPrimaryContainer
                    )
                    CalendarStatusBadge(
                        label = L(
                            "$pastPendingInMonthCount à reporter",
                            "$pastPendingInMonthCount overdue",
                            "$pastPendingInMonthCount pendiente(s)"
                        ),
                        dotColor = MaterialTheme.colorScheme.error,
                        bgColor = MaterialTheme.colorScheme.errorContainer,
                        textColor = MaterialTheme.colorScheme.onErrorContainer
                    )
                }
            }
        }
    }

    val calendarGridCard: @Composable () -> Unit = {
        val isLargeCells = adaptiveInfo.showTwoPane
        Card(
            shape = RoundedCornerShape(16.dp),
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
            modifier = Modifier
                .fillMaxWidth()
                .testTag("family_calendar_grid_card")
        ) {
            Column(modifier = Modifier.padding(10.dp)) {
                val dayHeaders = AppDateLocalization.weekdayHeadersMonFirst(appLanguage)
                Row(modifier = Modifier.fillMaxWidth()) {
                    dayHeaders.forEach { hdr ->
                        Text(
                            text = hdr,
                            modifier = Modifier.weight(1f),
                            textAlign = TextAlign.Center,
                            style = MaterialTheme.typography.labelSmall,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
                Spacer(modifier = Modifier.height(6.dp))

                gridCells.chunked(7).forEach { weekRow ->
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(vertical = 2.dp),
                        horizontalArrangement = Arrangement.spacedBy(if (isLargeCells) 5.dp else 3.dp)
                    ) {
                        weekRow.forEach { cell ->
                            if (cell == null) {
                                Spacer(
                                    modifier = Modifier
                                        .weight(1f)
                                        .height(if (isLargeCells) 66.dp else 50.dp)
                                )
                            } else {
                                FamilyCalendarDayBox(
                                    cell = cell,
                                    isSelected = cell.isoDate == selectedDateIso,
                                    todayIso = todayIso,
                                    showMiniLabels = isLargeCells,
                                    onClick = { selectedDateIso = cell.isoDate },
                                    modifier = Modifier.weight(1f)
                                )
                            }
                        }
                    }
                }
            }
        }
    }

    val selectedDayPanel: @Composable () -> Unit = {
        Card(
            shape = RoundedCornerShape(16.dp),
            colors = CardDefaults.cardColors(
                containerColor = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.25f)
            ),
            border = BorderStroke(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.3f)),
            modifier = Modifier
                .fillMaxWidth()
                .testTag("family_calendar_selected_day_card")
        ) {
            Column(
                modifier = Modifier.padding(14.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = FamilyCalendarHelper.formatFullFrenchDate(selectedDateIso, appLanguage),
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.Bold
                        )
                        Text(
                            text = if (selectedDaySessions.isEmpty()) {
                                L(
                                    "Aucune session planifiée à cette date",
                                    "No session scheduled on this date",
                                    "Ninguna sesión planificada en esta fecha"
                                )
                            } else {
                                L(
                                    "${selectedDaySessions.size} session(s) de culte familial",
                                    "${selectedDaySessions.size} family worship session(s)",
                                    "${selectedDaySessions.size} sesión(es) de adoración en familia"
                                )
                            },
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    Button(
                        onClick = { showPlanDialogForDate = selectedDateIso },
                        shape = RoundedCornerShape(10.dp),
                        contentPadding = PaddingValues(horizontal = 12.dp, vertical = 8.dp),
                        modifier = Modifier
                            .desktopPointerHover()
                            .testTag("plan_family_session_for_day")
                    ) {
                        Icon(Icons.Default.Add, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(modifier = Modifier.width(4.dp))
                        Text(L("Planifier", "Schedule", "Planificar"), fontSize = 12.sp, fontWeight = FontWeight.Bold)
                    }
                }

                if (selectedDaySessions.isEmpty()) {
                    Surface(
                        shape = RoundedCornerShape(12.dp),
                        color = MaterialTheme.colorScheme.surface,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text(
                            text = L(
                                "Appuyez sur « Planifier » pour fixer un culte familial ce jour-là (nouveau thème ou séance hebdomadaire déplacée).",
                                "Tap \"Schedule\" to set a family worship session on this day (new topic or moved weekly session).",
                                "Pulsa «Planificar» para fijar una adoración en familia ese día (nuevo tema o sesión semanal movida)."
                            ),
                            modifier = Modifier.padding(12.dp),
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                } else {
                    selectedDaySessions.forEach { session ->
                        CalendarDaySessionItem(
                            session = session,
                            todayIso = todayIso,
                            onToggleDone = { onToggleSessionDone(session) },
                            onEditTheme = { onOpenThemeEditor(session) },
                            onMoveDate = { sessionToMove = session },
                            onDeleteCustom = { onDeleteCustomSession(session.id) }
                        )
                    }
                }
            }
        }
    }

    val historyHeaderBlock: @Composable () -> Unit = {
        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(
                        imageVector = Icons.Default.History,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.size(20.dp)
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(
                        text = L(
                            "Historique des thèmes abordés ($totalCompletedAllTime)",
                            "Completed topics history ($totalCompletedAllTime)",
                            "Historial de temas tratados ($totalCompletedAllTime)"
                        ),
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.Bold
                    )
                }
            }

            LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                item(key = "hist_all") {
                    FilterChip(
                        selected = historyFilter == HistoryFilterMode.ALL_COMPLETED,
                        onClick = { historyFilter = HistoryFilterMode.ALL_COMPLETED },
                        label = {
                            Text(
                                L(
                                    "Tous abordés ($totalCompletedAllTime)",
                                    "All completed ($totalCompletedAllTime)",
                                    "Todos ($totalCompletedAllTime)"
                                ),
                                fontSize = 11.5.sp
                            )
                        },
                        modifier = Modifier.desktopPointerHover()
                    )
                }
                item(key = "hist_month") {
                    FilterChip(
                        selected = historyFilter == HistoryFilterMode.VIEWED_MONTH,
                        onClick = { historyFilter = HistoryFilterMode.VIEWED_MONTH },
                        label = {
                            Text(
                                L(
                                    "Ce mois ($completedInMonthCount)",
                                    "This month ($completedInMonthCount)",
                                    "Este mes ($completedInMonthCount)"
                                ),
                                fontSize = 11.5.sp
                            )
                        },
                        modifier = Modifier.desktopPointerHover()
                    )
                }
                item(key = "hist_notes") {
                    FilterChip(
                        selected = historyFilter == HistoryFilterMode.WITH_NOTES,
                        onClick = { historyFilter = HistoryFilterMode.WITH_NOTES },
                        label = {
                            Text(
                                L("Avec notes & leçons", "With notes & lessons", "Con notas y lecciones"),
                                fontSize = 11.5.sp
                            )
                        },
                        modifier = Modifier.desktopPointerHover()
                    )
                }
            }
        }
    }

    val historyEmptyCard: @Composable () -> Unit = {
        Surface(
            shape = RoundedCornerShape(14.dp),
            color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.4f),
            modifier = Modifier
                .fillMaxWidth()
                .testTag("family_history_empty_card")
        ) {
            Column(
                modifier = Modifier.padding(16.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                Icon(
                    imageVector = Icons.Default.CalendarMonth,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.size(30.dp)
                )
                Text(
                    text = L(
                        "Aucun thème abordé pour ce filtre.",
                        "No completed topic matches this filter.",
                        "Ningún tema completado coincide con este filtro."
                    ),
                    style = MaterialTheme.typography.bodySmall,
                    fontWeight = FontWeight.SemiBold
                )
                Text(
                    text = L(
                        "Cochez vos séances terminées ou enregistrez une session passée pour constituer l'historique familial.",
                        "Check off completed sessions or log a past session to build your family history.",
                        "Marca las sesiones terminadas o registra una pasada para crear el historial familiar."
                    ),
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    textAlign = TextAlign.Center
                )
            }
        }
    }

    if (adaptiveInfo.showTwoPane) {
        Box(
            modifier = modifier.fillMaxSize(),
            contentAlignment = Alignment.TopCenter
        ) {
            Row(
                modifier = Modifier
                    .widthIn(max = 1360.dp)
                    .fillMaxSize()
                    .padding(horizontal = 16.dp, vertical = 8.dp),
                horizontalArrangement = Arrangement.spacedBy(16.dp)
            ) {
                // Volet gauche : Navigation mensuelle + Grille calendrier agrandie
                LazyColumn(
                    modifier = Modifier
                        .weight(1.08f)
                        .fillMaxHeight()
                        .testTag("family_worship_calendar_list"),
                    verticalArrangement = Arrangement.spacedBy(12.dp),
                    contentPadding = PaddingValues(bottom = 16.dp)
                ) {
                    item(key = "calendar_month_nav") { monthNavCard() }
                    item(key = "calendar_grid") { calendarGridCard() }
                }

                // Volet droit : Détail du jour sélectionné + Historique des thèmes
                LazyColumn(
                    modifier = Modifier
                        .weight(0.92f)
                        .fillMaxHeight(),
                    verticalArrangement = Arrangement.spacedBy(12.dp),
                    contentPadding = PaddingValues(bottom = 16.dp)
                ) {
                    item(key = "selected_day_panel") { selectedDayPanel() }
                    item(key = "topic_history_header") { historyHeaderBlock() }
                    if (historyEntries.isEmpty()) {
                        item(key = "history_empty") { historyEmptyCard() }
                    } else {
                        items(historyEntries, key = { "history_${it.id}" }) { session ->
                            TopicHistoryCard(
                                session = session,
                                onInspectOrEdit = {
                                    FamilyCalendarHelper.parseIsoYmd(session.mondayDateIso)?.let { (y, m, _) ->
                                        year = y
                                        month = m
                                        selectedDateIso = session.mondayDateIso
                                    }
                                },
                                onReplan = {
                                    val ymd = FamilyCalendarHelper.parseIsoYmd(selectedDateIso)
                                        ?: Triple(year, month, 1)
                                    onScheduleNewSession(
                                        ymd.first,
                                        ymd.second,
                                        ymd.third,
                                        session.objective,
                                        session.theme,
                                        session.references,
                                        session.chosenArticle,
                                        session.notes,
                                        false
                                    )
                                }
                            )
                        }
                    }
                }
            }
        }
    } else {
        LazyColumn(
            modifier = modifier
                .fillMaxSize()
                .testTag("family_worship_calendar_list"),
            contentPadding = PaddingValues(horizontal = 12.dp, vertical = 8.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            item(key = "calendar_month_nav") { monthNavCard() }
            item(key = "calendar_grid") { calendarGridCard() }
            item(key = "selected_day_panel") { selectedDayPanel() }
            item(key = "topic_history_header") { historyHeaderBlock() }
            if (historyEntries.isEmpty()) {
                item(key = "history_empty") { historyEmptyCard() }
            } else {
                items(historyEntries, key = { "history_${it.id}" }) { session ->
                    TopicHistoryCard(
                        session = session,
                        onInspectOrEdit = {
                            FamilyCalendarHelper.parseIsoYmd(session.mondayDateIso)?.let { (y, m, _) ->
                                year = y
                                month = m
                                selectedDateIso = session.mondayDateIso
                            }
                        },
                        onReplan = {
                            val ymd = FamilyCalendarHelper.parseIsoYmd(selectedDateIso)
                                ?: Triple(year, month, 1)
                            onScheduleNewSession(
                                ymd.first,
                                ymd.second,
                                ymd.third,
                                session.objective,
                                session.theme,
                                session.references,
                                session.chosenArticle,
                                session.notes,
                                false
                            )
                        }
                    )
                }
            }
        }
    }

    showPlanDialogForDate?.let { targetIso ->
        val upcomingUncompleted = remember(allSessions) {
            allSessions.filter { !it.isCompleted }.sortedBy { it.mondayDateIso }.take(12)
        }
        PlanFamilySessionDialog(
            targetIso = targetIso,
            upcomingUncompleted = upcomingUncompleted,
            onDismiss = { showPlanDialogForDate = null },
            onCreateNew = { y, m, d, obj, theme, refs, art, notes, done ->
                onScheduleNewSession(y, m, d, obj, theme, refs, art, notes, done)
                showPlanDialogForDate = null
            },
            onMoveExisting = { existingId, y, m, d ->
                onRescheduleSession(existingId, y, m, d)
                showPlanDialogForDate = null
            }
        )
    }

    sessionToMove?.let { moving ->
        RescheduleSessionDayDialog(
            session = moving,
            initialYear = year,
            initialMonthZero = month,
            onDismiss = { sessionToMove = null },
            onConfirmDate = { y, m, d ->
                onRescheduleSession(moving.id, y, m, d)
                year = y
                month = m
                selectedDateIso = String.format(Locale.US, "%04d-%02d-%02d", y, m + 1, d)
                sessionToMove = null
            }
        )
    }
}

@Composable
private fun CalendarStatusBadge(
    label: String,
    dotColor: Color,
    bgColor: Color,
    textColor: Color
) {
    Surface(shape = RoundedCornerShape(10.dp), color = bgColor) {
        Row(
            modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Box(
                modifier = Modifier
                    .size(7.dp)
                    .clip(CircleShape)
                    .background(dotColor)
            )
            Spacer(modifier = Modifier.width(5.dp))
            Text(
                text = label,
                style = MaterialTheme.typography.labelSmall,
                color = textColor,
                fontWeight = FontWeight.SemiBold,
                fontSize = 10.5.sp
            )
        }
    }
}

@Composable
private fun FamilyCalendarDayBox(
    cell: FamilyCalendarDayCell,
    isSelected: Boolean,
    todayIso: String,
    showMiniLabels: Boolean = false,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val hasSessions = cell.sessions.isNotEmpty()
    val allCompleted = hasSessions && cell.sessions.all { it.isCompleted }
    val hasOverdue = hasSessions && cell.sessions.any { !it.isCompleted && cell.isoDate < todayIso }
    val bgColor = when {
        isSelected -> MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.7f)
        allCompleted -> MaterialTheme.colorScheme.tertiaryContainer.copy(alpha = 0.45f)
        hasOverdue -> MaterialTheme.colorScheme.errorContainer.copy(alpha = 0.45f)
        hasSessions -> MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.45f)
        else -> MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.25f)
    }
    val borderStroke = when {
        isSelected -> BorderStroke(2.dp, MaterialTheme.colorScheme.primary)
        cell.isToday -> BorderStroke(1.5.dp, MaterialTheme.colorScheme.tertiary)
        else -> BorderStroke(0.5.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.6f))
    }

    Surface(
        shape = RoundedCornerShape(10.dp),
        color = bgColor,
        border = borderStroke,
        modifier = modifier
            .defaultMinSize(minHeight = if (showMiniLabels) 66.dp else 50.dp)
            .clip(RoundedCornerShape(10.dp))
            .desktopPointerHover()
            .clickable(onClick = onClick)
            .testTag("family_cal_day_${cell.isoDate}")
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(vertical = 5.dp, horizontal = 4.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.SpaceBetween
        ) {
            Text(
                text = "${cell.dayOfMonth}",
                style = MaterialTheme.typography.labelMedium,
                fontWeight = if (cell.isToday || isSelected) FontWeight.ExtraBold else FontWeight.Medium,
                color = if (cell.isToday) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurface
            )
            if (hasSessions) {
                if (showMiniLabels) {
                    val appLanguage = LocalAppLanguage.current
                    Text(
                        text = StudyContentLocalization.translateTheme(cell.sessions.first().theme, appLanguage),
                        style = MaterialTheme.typography.labelSmall,
                        fontSize = 9.sp,
                        lineHeight = 11.sp,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        textAlign = TextAlign.Center
                    )
                }
                Row(
                    horizontalArrangement = Arrangement.spacedBy(3.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    cell.sessions.take(3).forEach { sess ->
                        val dotColor = when {
                            sess.isCompleted -> MaterialTheme.colorScheme.tertiary
                            cell.isoDate < todayIso -> MaterialTheme.colorScheme.error
                            else -> MaterialTheme.colorScheme.primary
                        }
                        Box(
                            modifier = Modifier
                                .size(6.dp)
                                .clip(CircleShape)
                                .background(dotColor)
                        )
                    }
                }
            } else {
                Spacer(modifier = Modifier.height(6.dp))
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun CalendarDaySessionItem(
    session: StudySessionEntity,
    todayIso: String,
    onToggleDone: () -> Unit,
    onEditTheme: () -> Unit,
    onMoveDate: () -> Unit,
    onDeleteCustom: () -> Unit
) {
    val appLanguage = LocalAppLanguage.current
    val isCustomCalendar = session.id.contains("_cal_")
    val isPastPending = !session.isCompleted && session.mondayDateIso < todayIso
    Surface(
        shape = RoundedCornerShape(12.dp),
        color = MaterialTheme.colorScheme.surface,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
        modifier = Modifier
            .fillMaxWidth()
            .testTag("calendar_day_session_${session.id}")
    ) {
        Column(
            modifier = Modifier.padding(10.dp),
            verticalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Checkbox(
                    checked = session.isCompleted,
                    onCheckedChange = { onToggleDone() },
                    modifier = Modifier.testTag("cal_toggle_done_${session.id}")
                )
                Column(modifier = Modifier.weight(1f)) {
                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                        verticalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        Surface(
                            shape = RoundedCornerShape(6.dp),
                            color = when {
                                session.isCompleted -> MaterialTheme.colorScheme.tertiaryContainer
                                isPastPending -> MaterialTheme.colorScheme.errorContainer
                                else -> MaterialTheme.colorScheme.primaryContainer
                            }
                        ) {
                            Text(
                                text = when {
                                    session.isCompleted -> L("Abordé", "Completed", "Completado")
                                    isPastPending -> L("À reporter", "Overdue", "Pendiente")
                                    else -> L("Planifié", "Planned", "Planificado")
                                },
                                modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp),
                                style = MaterialTheme.typography.labelSmall,
                                fontWeight = FontWeight.Bold,
                                fontSize = 10.sp
                            )
                        }
                        Surface(
                            shape = RoundedCornerShape(6.dp),
                            color = MaterialTheme.colorScheme.secondaryContainer
                        ) {
                            Text(
                                text = StudyContentLocalization.translateObjective(session.objective, appLanguage),
                                modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp),
                                style = MaterialTheme.typography.labelSmall,
                                fontSize = 10.sp
                            )
                        }
                    }
                    Spacer(modifier = Modifier.height(3.dp))
                    Text(
                        text = StudyContentLocalization.translateTheme(session.theme, appLanguage),
                        style = MaterialTheme.typography.bodyMedium,
                        fontWeight = FontWeight.Bold,
                        textDecoration = if (session.isCompleted) TextDecoration.LineThrough else TextDecoration.None
                    )
                    if (session.references.isNotBlank()) {
                        Text(
                            text = StudyContentLocalization.translateReferences(session.references, appLanguage),
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.primary
                        )
                    }
                }
            }

            if (session.chosenArticle.isNotBlank()) {
                Text(
                    text = L(
                        "Matière / Support : ${session.chosenArticle}",
                        "Material / Resource: ${session.chosenArticle}",
                        "Material / Recurso: ${session.chosenArticle}"
                    ),
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis
                )
            }
            if (session.notes.isNotBlank()) {
                Surface(
                    shape = RoundedCornerShape(8.dp),
                    color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text(
                        text = session.notes,
                        modifier = Modifier.padding(8.dp),
                        style = MaterialTheme.typography.bodySmall,
                        maxLines = 4,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }

            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                OutlinedButton(
                    onClick = onEditTheme,
                    contentPadding = PaddingValues(horizontal = 10.dp, vertical = 4.dp),
                    shape = RoundedCornerShape(8.dp)
                ) {
                    Text(L("Modifier thème", "Edit topic", "Editar tema"), fontSize = 11.5.sp)
                }
                OutlinedButton(
                    onClick = onMoveDate,
                    contentPadding = PaddingValues(horizontal = 10.dp, vertical = 4.dp),
                    shape = RoundedCornerShape(8.dp),
                    modifier = Modifier.testTag("cal_move_session_${session.id}")
                ) {
                    Icon(Icons.Default.EditCalendar, contentDescription = null, modifier = Modifier.size(14.dp))
                    Spacer(modifier = Modifier.width(4.dp))
                    Text(L("Déplacer", "Move", "Mover"), fontSize = 11.5.sp)
                }
                if (isCustomCalendar) {
                    OutlinedButton(
                        onClick = onDeleteCustom,
                        contentPadding = PaddingValues(horizontal = 10.dp, vertical = 4.dp),
                        shape = RoundedCornerShape(8.dp)
                    ) {
                        Icon(
                            Icons.Default.DeleteOutline,
                            contentDescription = L(
                                "Supprimer cette session",
                                "Delete this session",
                                "Eliminar esta sesión"
                            ),
                            tint = MaterialTheme.colorScheme.error,
                            modifier = Modifier.size(14.dp)
                        )
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun TopicHistoryCard(
    session: StudySessionEntity,
    onInspectOrEdit: () -> Unit,
    onReplan: () -> Unit
) {
    val appLanguage = LocalAppLanguage.current
    val dateShort = AppDateLocalization.formatShortDateFromIso(
        session.mondayDateIso,
        session.mondayDateShortFr,
        appLanguage
    )
    val monthLabel = AppDateLocalization.formatMonthYear(session.year, session.month, appLanguage)
        .ifBlank { session.monthName }

    Card(
        shape = RoundedCornerShape(14.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
        modifier = Modifier
            .fillMaxWidth()
            .clickable { onInspectOrEdit() }
            .testTag("history_topic_card_${session.id}")
    ) {
        Column(
            modifier = Modifier.padding(12.dp),
            verticalArrangement = Arrangement.spacedBy(5.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(
                        imageVector = Icons.Default.CheckCircle,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.tertiary,
                        modifier = Modifier.size(16.dp)
                    )
                    Spacer(modifier = Modifier.width(5.dp))
                    Text(
                        text = "$dateShort · $monthLabel",
                        style = MaterialTheme.typography.labelMedium,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.tertiary
                    )
                }
                Surface(
                    shape = RoundedCornerShape(6.dp),
                    color = MaterialTheme.colorScheme.primaryContainer
                ) {
                    Text(
                        text = StudyContentLocalization.translateObjective(session.objective, appLanguage),
                        modifier = Modifier.padding(horizontal = 7.dp, vertical = 2.dp),
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onPrimaryContainer,
                        fontSize = 10.sp
                    )
                }
            }

            Text(
                text = StudyContentLocalization.translateTheme(session.theme, appLanguage),
                style = MaterialTheme.typography.titleSmall,
                fontWeight = FontWeight.Bold
            )

            if (session.references.isNotBlank()) {
                Text(
                    text = StudyContentLocalization.translateReferences(session.references, appLanguage),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.primary
                )
            }

            if (session.chosenArticle.isNotBlank()) {
                Text(
                    text = L(
                        "Support : ${session.chosenArticle}",
                        "Resource: ${session.chosenArticle}",
                        "Recurso: ${session.chosenArticle}"
                    ),
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }

            if (session.notes.isNotBlank()) {
                Surface(
                    shape = RoundedCornerShape(8.dp),
                    color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.45f),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text(
                        text = session.notes,
                        modifier = Modifier.padding(8.dp),
                        style = MaterialTheme.typography.bodySmall,
                        maxLines = 3,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.End
            ) {
                TextButton(
                    onClick = onReplan,
                    contentPadding = PaddingValues(horizontal = 8.dp, vertical = 2.dp),
                    modifier = Modifier.testTag("replan_history_topic_${session.id}")
                ) {
                    Icon(Icons.Default.Replay, contentDescription = null, modifier = Modifier.size(14.dp))
                    Spacer(modifier = Modifier.width(4.dp))
                    Text(
                        L("Reprogrammer ce thème", "Reschedule this topic", "Reprogramar este tema"),
                        fontSize = 11.5.sp,
                        fontWeight = FontWeight.SemiBold
                    )
                }
            }
        }
    }
}

@Composable
private fun PlanFamilySessionDialog(
    targetIso: String,
    upcomingUncompleted: List<StudySessionEntity>,
    onDismiss: () -> Unit,
    onCreateNew: (
        year: Int,
        monthZeroIndexed: Int,
        dayOfMonth: Int,
        objective: String,
        theme: String,
        references: String,
        chosenArticle: String,
        notes: String,
        isCompleted: Boolean
    ) -> Unit,
    onMoveExisting: (sessionId: String, year: Int, monthZeroIndexed: Int, dayOfMonth: Int) -> Unit
) {
    val appLanguage = LocalAppLanguage.current
    val ymd = FamilyCalendarHelper.parseIsoYmd(targetIso)
    val year = ymd?.first ?: 2026
    val monthZero = ymd?.second ?: 10
    val dayOfMonth = ymd?.third ?: 1

    var tab by remember { mutableIntStateOf(0) } // 0 = Nouveau thème, 1 = Déplacer une séance existante
    var theme by remember { mutableStateOf("") }
    var objective by remember {
        mutableStateOf(txt("Culte familial", "Family Worship", "Adoración en familia", appLanguage))
    }
    var references by remember { mutableStateOf("") }
    var chosenArticle by remember { mutableStateOf("") }
    var notes by remember { mutableStateOf("") }
    var markAlreadyCompleted by remember { mutableStateOf(false) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = {
            Column {
                Text(
                    text = L("Planifier le culte familial", "Schedule family worship", "Planificar adoración en familia"),
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold
                )
                Text(
                    text = FamilyCalendarHelper.formatFullFrenchDate(targetIso, appLanguage),
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.primary
                )
            }
        },
        text = {
            Column(modifier = Modifier.fillMaxWidth()) {
                ScrollableTabRow(
                    selectedTabIndex = tab,
                    edgePadding = 0.dp,
                    containerColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.45f),
                    contentColor = MaterialTheme.colorScheme.primary,
                    indicator = { tabPositions ->
                        if (tab < tabPositions.size) {
                            TabRowDefaults.SecondaryIndicator(
                                modifier = Modifier.tabIndicatorOffset(tabPositions[tab]),
                                color = MaterialTheme.colorScheme.primary
                            )
                        }
                    }
                ) {
                    Tab(
                        selected = tab == 0,
                        onClick = { tab = 0 },
                        icon = { Icon(Icons.Default.EditCalendar, contentDescription = null, modifier = Modifier.size(18.dp)) },
                        text = { Text(L("Nouvelle séance", "New session", "Nueva sesión"), fontSize = 12.sp) }
                    )
                    Tab(
                        selected = tab == 1,
                        onClick = { tab = 1 },
                        icon = { Icon(Icons.Default.EventRepeat, contentDescription = null, modifier = Modifier.size(18.dp)) },
                        text = {
                            Text(
                                L(
                                    "Déplacer existante (${upcomingUncompleted.size})",
                                    "Move existing (${upcomingUncompleted.size})",
                                    "Mover existente (${upcomingUncompleted.size})"
                                ),
                                fontSize = 12.sp
                            )
                        }
                    )
                }

                Spacer(modifier = Modifier.height(10.dp))

                when (tab) {
                    0 -> {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .heightIn(max = 330.dp)
                                .verticalScroll(rememberScrollState()),
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            OutlinedTextField(
                                value = theme,
                                onValueChange = { theme = it },
                                label = { Text(L("Thème du culte", "Worship topic", "Tema de adoración")) },
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .testTag("plan_session_theme_input"),
                                shape = RoundedCornerShape(10.dp)
                            )
                            OutlinedTextField(
                                value = objective,
                                onValueChange = { objective = it },
                                label = { Text(L("Catégorie / Objectif", "Category / Goal", "Categoría / Objetivo")) },
                                modifier = Modifier.fillMaxWidth(),
                                shape = RoundedCornerShape(10.dp)
                            )
                            OutlinedTextField(
                                value = references,
                                onValueChange = { references = it },
                                label = { Text(L("Références ou chapitres", "References or chapters", "Referencias o capítulos")) },
                                modifier = Modifier.fillMaxWidth(),
                                shape = RoundedCornerShape(10.dp)
                            )
                            OutlinedTextField(
                                value = notes,
                                onValueChange = { notes = it },
                                label = { Text(L("Plan ① ② ③ ou notes prévues", "Plan ① ② ③ or planned notes", "Plan ① ② ③ o notas previstas")) },
                                minLines = 2,
                                maxLines = 4,
                                modifier = Modifier.fillMaxWidth(),
                                shape = RoundedCornerShape(10.dp)
                            )
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clickable { markAlreadyCompleted = !markAlreadyCompleted }
                            ) {
                                Checkbox(
                                    checked = markAlreadyCompleted,
                                    onCheckedChange = { markAlreadyCompleted = it }
                                )
                                Text(
                                    text = L(
                                        "Déjà abordé (enregistrer dans l'historique)",
                                        "Already completed (save to history)",
                                        "Ya tratado (guardar en el historial)"
                                    ),
                                    style = MaterialTheme.typography.bodySmall
                                )
                            }
                        }
                    }
                    1 -> {
                        if (upcomingUncompleted.isEmpty()) {
                            Text(
                                text = L(
                                    "Toutes les séances à venir sont déjà terminées.",
                                    "All upcoming sessions are already completed.",
                                    "Todas las sesiones próximas ya están completadas."
                                ),
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        } else {
                            LazyColumn(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .heightIn(max = 290.dp),
                                verticalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                items(upcomingUncompleted, key = { it.id }) { sess ->
                                    val sessDate = AppDateLocalization.formatShortDateFromIso(
                                        sess.mondayDateIso,
                                        sess.mondayDateShortFr,
                                        appLanguage
                                    )
                                    val sessMonth = AppDateLocalization.formatMonthYear(sess.year, sess.month, appLanguage)
                                        .ifBlank { sess.monthName }
                                    Card(
                                        shape = RoundedCornerShape(10.dp),
                                        colors = CardDefaults.cardColors(
                                            containerColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f)
                                        ),
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .clickable { onMoveExisting(sess.id, year, monthZero, dayOfMonth) }
                                    ) {
                                        Column(modifier = Modifier.padding(10.dp)) {
                                            Text(
                                                text = "$sessDate ($sessMonth)",
                                                style = MaterialTheme.typography.labelSmall,
                                                color = MaterialTheme.colorScheme.primary,
                                                fontWeight = FontWeight.Bold
                                            )
                                            Text(
                                                text = StudyContentLocalization.translateTheme(sess.theme, appLanguage),
                                                style = MaterialTheme.typography.bodySmall,
                                                fontWeight = FontWeight.Bold
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            }
        },
        confirmButton = {
            if (tab == 0) {
                Button(
                    onClick = {
                        onCreateNew(
                            year,
                            monthZero,
                            dayOfMonth,
                            objective,
                            theme,
                            references,
                            chosenArticle,
                            notes,
                            markAlreadyCompleted
                        )
                    },
                    enabled = theme.isNotBlank(),
                    modifier = Modifier.testTag("confirm_plan_family_session")
                ) {
                    Text(
                        if (markAlreadyCompleted) {
                            L("Enregistrer", "Save", "Guardar")
                        } else {
                            L("Planifier", "Schedule", "Planificar")
                        }
                    )
                }
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text(L("Annuler", "Cancel", "Cancelar"))
            }
        }
    )
}

@Composable
private fun RescheduleSessionDayDialog(
    session: StudySessionEntity,
    initialYear: Int,
    initialMonthZero: Int,
    onDismiss: () -> Unit,
    onConfirmDate: (year: Int, monthZeroIndexed: Int, dayOfMonth: Int) -> Unit
) {
    val appLanguage = LocalAppLanguage.current
    var pickYear by remember { mutableIntStateOf(initialYear) }
    var pickMonth by remember { mutableIntStateOf(initialMonthZero) }
    val grid = remember(pickYear, pickMonth) {
        FamilyCalendarHelper.buildMonthGrid(pickYear, pickMonth, emptyMap(), "")
    }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = {
            Column {
                Text(
                    text = L("Déplacer la séance", "Move session", "Mover la sesión"),
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold
                )
                Text(
                    text = StudyContentLocalization.translateTheme(session.theme, appLanguage),
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.primary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
        },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    IconButton(onClick = {
                        if (pickMonth == 0) {
                            pickMonth = 11
                            pickYear -= 1
                        } else {
                            pickMonth -= 1
                        }
                    }) {
                        Icon(
                            Icons.AutoMirrored.Filled.ArrowBack,
                            contentDescription = L("Mois précédent", "Previous month", "Mes anterior")
                        )
                    }
                    Text(
                        text = FamilyCalendarHelper.formatMonthTitleFr(pickYear, pickMonth, appLanguage),
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.Bold
                    )
                    IconButton(onClick = {
                        if (pickMonth == 11) {
                            pickMonth = 0
                            pickYear += 1
                        } else {
                            pickMonth += 1
                        }
                    }) {
                        Icon(
                            Icons.AutoMirrored.Filled.ArrowForward,
                            contentDescription = L("Mois suivant", "Next month", "Mes siguiente")
                        )
                    }
                }

                HorizontalDivider()

                grid.chunked(7).forEach { week ->
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        week.forEach { cell ->
                            if (cell == null) {
                                Spacer(modifier = Modifier.weight(1f).height(38.dp))
                            } else {
                                Surface(
                                    shape = RoundedCornerShape(8.dp),
                                    color = if (cell.isoDate == session.mondayDateIso) {
                                        MaterialTheme.colorScheme.primary
                                    } else {
                                        MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f)
                                    },
                                    modifier = Modifier
                                        .weight(1f)
                                        .height(38.dp)
                                        .clip(RoundedCornerShape(8.dp))
                                        .clickable {
                                            onConfirmDate(pickYear, pickMonth, cell.dayOfMonth)
                                        }
                                ) {
                                    Box(contentAlignment = Alignment.Center) {
                                        Text(
                                            text = "${cell.dayOfMonth}",
                                            fontSize = 12.sp,
                                            fontWeight = FontWeight.SemiBold,
                                            color = if (cell.isoDate == session.mondayDateIso) {
                                                MaterialTheme.colorScheme.onPrimary
                                            } else {
                                                MaterialTheme.colorScheme.onSurface
                                            }
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }
        },
        confirmButton = {},
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text(L("Fermer", "Close", "Cerrar"))
            }
        }
    )
}
