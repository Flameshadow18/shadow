package com.example.ui.bible

import android.widget.Toast
import androidx.compose.animation.AnimatedVisibility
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
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowLeft
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.CalendarMonth
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.DoneAll
import androidx.compose.material.icons.filled.EditNote
import androidx.compose.material.icons.filled.LocalFireDepartment
import androidx.compose.material.icons.filled.MenuBook
import androidx.compose.material.icons.filled.OpenInBrowser
import androidx.compose.material.icons.filled.Today
import androidx.compose.material.icons.outlined.Circle
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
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
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.minimumInteractiveComponentSize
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
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.local.BibleCalendarNoteEntity
import com.example.ui.adaptive.LocalAdaptiveWindowInfo
import com.example.ui.adaptive.desktopPointerHover
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Locale

enum class BibleCalendarDayState {
    NONE,
    UPCOMING,
    TODAY,
    PARTIAL,
    READ,
    MISSED
}

data class BibleChapterUnit(
    val keySuffix: String,
    val fullLabel: String,
    val shortChipLabel: String
)

data class BibleCalendarDayCell(
    val dayOfMonth: Int,
    val dayOfWeekShortFr: String,
    val isoDate: String,
    val readings: List<BibleReadingItem>,
    val completedPortions: Int,
    val totalPortions: Int,
    val completedChapters: Int,
    val totalChapters: Int,
    val state: BibleCalendarDayState,
    val isToday: Boolean,
    val previewLabel: String,
    val hasNotes: Boolean = false,
    val noteCount: Int = 0
)

data class BibleCalendarMonthSummary(
    val readDays: Int,
    val partialDays: Int,
    val missedDays: Int,
    val upcomingDays: Int,
    val totalScheduledDays: Int,
    val completedPortions: Int,
    val totalPortions: Int,
    val monthProgressPercent: Int,
    val notedDays: Int = 0
)

data class BibleStreakStats(
    val currentStreakDays: Int,
    val bestStreakDays: Int,
    val todayCompletedPortions: Int,
    val todayTotalPortions: Int
)

object BibleCalendarHelper {

    fun chapterStorageKey(portionKey: String, chapterKeySuffix: String): String =
        "$portionKey#$chapterKeySuffix"

    fun extractChapters(displayBook: String, displayChapters: String): List<BibleChapterUnit> {
        val raw = displayChapters.trim()
        if (raw == "Livres entiers") {
            return when (displayBook) {
                "Abdias/Jonas" -> listOf(
                    BibleChapterUnit("Abdias_1", "Abdias 1", "Abdias 1"),
                    BibleChapterUnit("Jonas_1", "Jonas 1", "Jonas 1"),
                    BibleChapterUnit("Jonas_2", "Jonas 2", "Jonas 2"),
                    BibleChapterUnit("Jonas_3", "Jonas 3", "Jonas 3"),
                    BibleChapterUnit("Jonas_4", "Jonas 4", "Jonas 4")
                )
                "Nahum/Habacuc" -> (1..3).map {
                    BibleChapterUnit("Nahum_$it", "Nahum $it", "Nah $it")
                } + (1..3).map {
                    BibleChapterUnit("Habacuc_$it", "Habacuc $it", "Hab $it")
                }
                "Sophonie/Aggée" -> (1..3).map {
                    BibleChapterUnit("Sophonie_$it", "Sophonie $it", "Sop $it")
                } + (1..2).map {
                    BibleChapterUnit("Aggée_$it", "Aggée $it", "Ag $it")
                }
                "Tite/Philémon" -> (1..3).map {
                    BibleChapterUnit("Tite_$it", "Tite $it", "Tite $it")
                } + listOf(BibleChapterUnit("Philemon_1", "Philémon 1", "Phm 1"))
                "2 Jean/3 Jean/Jude" -> listOf(
                    BibleChapterUnit("2Jean_1", "2 Jean 1", "2 Jn 1"),
                    BibleChapterUnit("3Jean_1", "3 Jean 1", "3 Jn 1"),
                    BibleChapterUnit("Jude_1", "Jude 1", "Jude 1")
                )
                else -> listOf(BibleChapterUnit("full", "$displayBook ($raw)", raw))
            }
        }

        if (raw == "116-119:63") {
            return listOf(
                BibleChapterUnit("116", "$displayBook 116", "Ch. 116"),
                BibleChapterUnit("117", "$displayBook 117", "Ch. 117"),
                BibleChapterUnit("118", "$displayBook 118", "Ch. 118"),
                BibleChapterUnit("119_1_63", "$displayBook 119:1-63", "119:1-63")
            )
        }

        if (raw == "119:64-176") {
            return listOf(
                BibleChapterUnit("119_64_120", "$displayBook 119:64-120", "119:64-120"),
                BibleChapterUnit("119_121_176", "$displayBook 119:121-176", "119:121-176")
            )
        }

        val dashParts = raw.split("-")
        if (dashParts.size == 2) {
            val start = dashParts[0].trim().toIntOrNull()
            val end = dashParts[1].trim().toIntOrNull()
            if (start != null && end != null && end >= start && (end - start) <= 20) {
                return (start..end).map { ch ->
                    BibleChapterUnit(
                        keySuffix = ch.toString(),
                        fullLabel = "$displayBook $ch",
                        shortChipLabel = "Ch. $ch"
                    )
                }
            }
        }

        val commaParts = raw.split(",").map { it.trim() }.filter { it.isNotEmpty() }
        if (commaParts.size > 1 && commaParts.all { it.toIntOrNull() != null }) {
            return commaParts.map { ch ->
                BibleChapterUnit(
                    keySuffix = ch,
                    fullLabel = "$displayBook $ch",
                    shortChipLabel = "Ch. $ch"
                )
            }
        }

        val cleanKey = raw.replace(" ", "_").replace(":", "_")
        return listOf(
            BibleChapterUnit(
                keySuffix = cleanKey,
                fullLabel = "$displayBook $raw",
                shortChipLabel = if (raw.toIntOrNull() != null) "Ch. $raw" else raw
            )
        )
    }

    fun countCheckedChaptersForItem(
        item: BibleReadingItem,
        checkedChapterKeys: Set<String>
    ): Pair<Int, Int> {
        val units = extractChapters(item.displayBook, item.displayChapters)
        if (item.isCompletedForPlan) {
            return units.size to units.size
        }
        val checkedCount = units.count { unit ->
            checkedChapterKeys.contains(chapterStorageKey(item.portionKey, unit.keySuffix))
        }
        return checkedCount to units.size
    }

    fun isChapterChecked(
        item: BibleReadingItem,
        chapterKeySuffix: String,
        checkedChapterKeys: Set<String>
    ): Boolean {
        return item.isCompletedForPlan ||
            checkedChapterKeys.contains(chapterStorageKey(item.portionKey, chapterKeySuffix))
    }

    private fun buildDayCell(
        cal: Calendar,
        isoDate: String,
        todayIso: String,
        dayReadings: List<BibleReadingItem>,
        checkedChapterKeys: Set<String>,
        calendarNotesByKey: Map<String, BibleCalendarNoteEntity> = emptyMap()
    ): BibleCalendarDayCell {
        val dayOfMonth = cal.get(Calendar.DAY_OF_MONTH)
        val dayShort = when (cal.get(Calendar.DAY_OF_WEEK)) {
            Calendar.MONDAY -> "Lun"
            Calendar.TUESDAY -> "Mar"
            Calendar.WEDNESDAY -> "Mer"
            Calendar.THURSDAY -> "Jeu"
            Calendar.FRIDAY -> "Ven"
            Calendar.SATURDAY -> "Sam"
            else -> "Dim"
        }

        val totalPortions = dayReadings.size
        val completedPortions = dayReadings.count { it.isCompletedForPlan }

        var totalChapters = 0
        var completedChapters = 0
        var dayNotesCount = if (calendarNotesByKey.containsKey(BibleCalendarNoteEntity.dateKey(isoDate))) 1 else 0
        val countedPortionIds = mutableSetOf<Int>()

        dayReadings.forEach { item ->
            val chapters = extractChapters(item.displayBook, item.displayChapters)
            val (doneCh, totCh) = countCheckedChaptersForItem(item, checkedChapterKeys)
            completedChapters += doneCh
            totalChapters += totCh
            if (!item.entity.notes.isNullOrBlank() && countedPortionIds.add(item.entity.id)) {
                dayNotesCount++
            }
            chapters.forEach { unit ->
                if (calendarNotesByKey.containsKey(BibleCalendarNoteEntity.chapterKey(unit.fullLabel))) {
                    dayNotesCount++
                }
            }
        }

        val isToday = isoDate == todayIso
        val state = when {
            dayReadings.isEmpty() -> if (isToday) BibleCalendarDayState.TODAY else BibleCalendarDayState.NONE
            completedPortions == totalPortions -> BibleCalendarDayState.READ
            completedPortions > 0 || completedChapters > 0 -> BibleCalendarDayState.PARTIAL
            isoDate < todayIso -> BibleCalendarDayState.MISSED
            isToday -> BibleCalendarDayState.TODAY
            else -> BibleCalendarDayState.UPCOMING
        }

        val preview = when {
            dayReadings.isEmpty() -> ""
            dayReadings.size == 1 -> {
                val first = dayReadings.first()
                "${abbreviateBook(first.displayBook)} ${first.displayChapters}"
            }
            else -> "${dayReadings.size} lect."
        }

        return BibleCalendarDayCell(
            dayOfMonth = dayOfMonth,
            dayOfWeekShortFr = dayShort,
            isoDate = isoDate,
            readings = dayReadings,
            completedPortions = completedPortions,
            totalPortions = totalPortions,
            completedChapters = completedChapters,
            totalChapters = totalChapters,
            state = state,
            isToday = isToday,
            previewLabel = preview,
            hasNotes = dayNotesCount > 0,
            noteCount = dayNotesCount
        )
    }

    private fun abbreviateBook(book: String): String {
        return when {
            book.length <= 5 -> book
            book.startsWith("1 ") || book.startsWith("2 ") || book.startsWith("3 ") ->
                book.take(6).trim()
            else -> book.take(4) + "."
        }
    }

    fun buildMonthGrid(
        year: Int,
        monthZeroIndexed: Int,
        readingsByDate: Map<String, List<BibleReadingItem>>,
        checkedChapterKeys: Set<String> = emptySet(),
        todayIso: String,
        calendarNotesByKey: Map<String, BibleCalendarNoteEntity> = emptyMap()
    ): Pair<List<BibleCalendarDayCell?>, BibleCalendarMonthSummary> {
        val cal = Calendar.getInstance().apply {
            set(Calendar.YEAR, year)
            set(Calendar.MONTH, monthZeroIndexed)
            set(Calendar.DAY_OF_MONTH, 1)
            set(Calendar.HOUR_OF_DAY, 0)
            set(Calendar.MINUTE, 0)
            set(Calendar.SECOND, 0)
            set(Calendar.MILLISECOND, 0)
        }
        val isoFormat = SimpleDateFormat("yyyy-MM-dd", Locale.US)

        val leadingBlanks = when (cal.get(Calendar.DAY_OF_WEEK)) {
            Calendar.MONDAY -> 0
            Calendar.TUESDAY -> 1
            Calendar.WEDNESDAY -> 2
            Calendar.THURSDAY -> 3
            Calendar.FRIDAY -> 4
            Calendar.SATURDAY -> 5
            Calendar.SUNDAY -> 6
            else -> 0
        }

        val cells = mutableListOf<BibleCalendarDayCell?>()
        repeat(leadingBlanks) { cells.add(null) }

        var readDays = 0
        var partialDays = 0
        var missedDays = 0
        var upcomingDays = 0
        var totalScheduledDays = 0
        var completedPortions = 0
        var totalPortions = 0
        var notedDays = 0

        val maxDays = cal.getActualMaximum(Calendar.DAY_OF_MONTH)
        for (day in 1..maxDays) {
            cal.set(Calendar.DAY_OF_MONTH, day)
            val iso = isoFormat.format(cal.time)
            val dayReadings = readingsByDate[iso].orEmpty()
            val cell = buildDayCell(cal, iso, todayIso, dayReadings, checkedChapterKeys, calendarNotesByKey)
            cells.add(cell)

            if (cell.hasNotes) notedDays++

            if (dayReadings.isNotEmpty()) {
                totalScheduledDays++
                completedPortions += cell.completedPortions
                totalPortions += cell.totalPortions
                when (cell.state) {
                    BibleCalendarDayState.READ -> readDays++
                    BibleCalendarDayState.PARTIAL -> partialDays++
                    BibleCalendarDayState.MISSED -> missedDays++
                    BibleCalendarDayState.TODAY, BibleCalendarDayState.UPCOMING -> upcomingDays++
                    BibleCalendarDayState.NONE -> Unit
                }
            }
        }

        while (cells.size % 7 != 0) {
            cells.add(null)
        }

        val monthProgressPercent = if (totalPortions > 0) {
            (completedPortions * 100) / totalPortions
        } else {
            0
        }

        return cells to BibleCalendarMonthSummary(
            readDays = readDays,
            partialDays = partialDays,
            missedDays = missedDays,
            upcomingDays = upcomingDays,
            totalScheduledDays = totalScheduledDays,
            completedPortions = completedPortions,
            totalPortions = totalPortions,
            monthProgressPercent = monthProgressPercent,
            notedDays = notedDays
        )
    }

    fun buildCurrentWeekStrip(
        readingsByDate: Map<String, List<BibleReadingItem>>,
        checkedChapterKeys: Set<String> = emptySet(),
        referenceCalendar: Calendar = Calendar.getInstance(),
        calendarNotesByKey: Map<String, BibleCalendarNoteEntity> = emptyMap()
    ): List<BibleCalendarDayCell> {
        val isoFormat = SimpleDateFormat("yyyy-MM-dd", Locale.US)
        val todayIso = isoFormat.format(referenceCalendar.time)

        val mondayCal = (referenceCalendar.clone() as Calendar).apply {
            set(Calendar.HOUR_OF_DAY, 0)
            set(Calendar.MINUTE, 0)
            set(Calendar.SECOND, 0)
            set(Calendar.MILLISECOND, 0)
            val offsetFromMonday = when (get(Calendar.DAY_OF_WEEK)) {
                Calendar.MONDAY -> 0
                Calendar.TUESDAY -> 1
                Calendar.WEDNESDAY -> 2
                Calendar.THURSDAY -> 3
                Calendar.FRIDAY -> 4
                Calendar.SATURDAY -> 5
                Calendar.SUNDAY -> 6
                else -> 0
            }
            add(Calendar.DAY_OF_YEAR, -offsetFromMonday)
        }

        return (0 until 7).map { offset ->
            val dayCal = (mondayCal.clone() as Calendar).apply {
                add(Calendar.DAY_OF_YEAR, offset)
            }
            val iso = isoFormat.format(dayCal.time)
            val dayReadings = readingsByDate[iso].orEmpty()
            buildDayCell(dayCal, iso, todayIso, dayReadings, checkedChapterKeys, calendarNotesByKey)
        }
    }

    fun computeStreakStats(
        readingsByDate: Map<String, List<BibleReadingItem>>,
        todayIso: String
    ): BibleStreakStats {
        val sortedDates = readingsByDate.keys.sorted()
        var bestStreak = 0
        var running = 0
        for (dateIso in sortedDates) {
            val dayList = readingsByDate[dateIso].orEmpty()
            if (dayList.isNotEmpty() && dayList.all { it.isCompletedForPlan }) {
                running++
                if (running > bestStreak) bestStreak = running
            } else if (dateIso <= todayIso) {
                running = 0
            }
        }

        val activeDates = sortedDates.filter { it <= todayIso }
        var currentStreak = 0
        for (idx in activeDates.indices.reversed()) {
            val dateIso = activeDates[idx]
            val dayList = readingsByDate[dateIso].orEmpty()
            val allDone = dayList.isNotEmpty() && dayList.all { it.isCompletedForPlan }
            if (allDone) {
                currentStreak++
            } else {
                // Si la lecture d'aujourd'hui n'est pas encore cochée, la série d'hier reste valide
                if (dateIso == todayIso && idx == activeDates.lastIndex) {
                    continue
                }
                break
            }
        }

        val todayItems = readingsByDate[todayIso].orEmpty()
        return BibleStreakStats(
            currentStreakDays = currentStreak,
            bestStreakDays = bestStreak,
            todayCompletedPortions = todayItems.count { it.isCompletedForPlan },
            todayTotalPortions = todayItems.size
        )
    }
}

@Composable
fun BibleWeeklyCalendarStrip(
    allEnrichedItems: List<BibleReadingItem>,
    checkedChapterKeys: Set<String>,
    onOpenFullCalendarForDate: (String) -> Unit,
    onToggleReadingCompleted: (BibleReadingItem) -> Unit,
    modifier: Modifier = Modifier,
    calendarNotesByKey: Map<String, BibleCalendarNoteEntity> = emptyMap()
) {
    val isoFormat = remember { SimpleDateFormat("yyyy-MM-dd", Locale.US) }
    val todayIso = remember { isoFormat.format(Calendar.getInstance().time) }
    val readingsByDate = remember(allEnrichedItems) {
        allEnrichedItems.groupBy { it.scheduledDateIso }
    }
    val weekCells = remember(readingsByDate, checkedChapterKeys, todayIso, calendarNotesByKey) {
        BibleCalendarHelper.buildCurrentWeekStrip(
            readingsByDate = readingsByDate,
            checkedChapterKeys = checkedChapterKeys,
            calendarNotesByKey = calendarNotesByKey
        )
    }
    val streakStats = remember(readingsByDate, todayIso) {
        BibleCalendarHelper.computeStreakStats(readingsByDate, todayIso)
    }
    val todayReadings = remember(readingsByDate, todayIso) {
        readingsByDate[todayIso].orEmpty()
    }

    Card(
        shape = RoundedCornerShape(14.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
        modifier = modifier
            .fillMaxWidth()
            .testTag("bible_weekly_calendar_strip")
    ) {
        Column(modifier = Modifier.padding(12.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.weight(1f)) {
                    Icon(
                        imageVector = Icons.Default.CalendarMonth,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.size(18.dp)
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(
                        text = "Semaine en cours",
                        style = MaterialTheme.typography.labelLarge,
                        fontWeight = FontWeight.Bold
                    )
                    if (streakStats.currentStreakDays > 0) {
                        Spacer(modifier = Modifier.width(8.dp))
                        Surface(
                            shape = RoundedCornerShape(10.dp),
                            color = MaterialTheme.colorScheme.tertiaryContainer
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 7.dp, vertical = 2.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Icon(
                                    imageVector = Icons.Default.LocalFireDepartment,
                                    contentDescription = null,
                                    tint = MaterialTheme.colorScheme.tertiary,
                                    modifier = Modifier.size(12.dp)
                                )
                                Spacer(modifier = Modifier.width(3.dp))
                                Text(
                                    text = "${streakStats.currentStreakDays}j",
                                    style = MaterialTheme.typography.labelSmall,
                                    fontWeight = FontWeight.ExtraBold,
                                    color = MaterialTheme.colorScheme.onTertiaryContainer
                                )
                            }
                        }
                    }
                }

                TextButton(
                    onClick = { onOpenFullCalendarForDate(todayIso) },
                    contentPadding = PaddingValues(horizontal = 8.dp, vertical = 2.dp),
                    modifier = Modifier
                        .desktopPointerHover()
                        .testTag("open_full_bible_calendar_button")
                ) {
                    Text(
                        text = "Calendrier complet",
                        style = MaterialTheme.typography.labelMedium,
                        fontWeight = FontWeight.Bold
                    )
                }
            }

            Spacer(modifier = Modifier.height(6.dp))

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(5.dp)
            ) {
                weekCells.forEach { cell ->
                    val bgColor = when (cell.state) {
                        BibleCalendarDayState.READ -> MaterialTheme.colorScheme.tertiaryContainer
                        BibleCalendarDayState.PARTIAL -> MaterialTheme.colorScheme.secondaryContainer
                        BibleCalendarDayState.MISSED -> MaterialTheme.colorScheme.errorContainer.copy(alpha = 0.8f)
                        BibleCalendarDayState.TODAY -> MaterialTheme.colorScheme.primaryContainer
                        BibleCalendarDayState.UPCOMING -> MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.45f)
                        BibleCalendarDayState.NONE -> Color.Transparent
                    }
                    val fgColor = when (cell.state) {
                        BibleCalendarDayState.READ -> MaterialTheme.colorScheme.onTertiaryContainer
                        BibleCalendarDayState.PARTIAL -> MaterialTheme.colorScheme.onSecondaryContainer
                        BibleCalendarDayState.MISSED -> MaterialTheme.colorScheme.onErrorContainer
                        BibleCalendarDayState.TODAY -> MaterialTheme.colorScheme.onPrimaryContainer
                        else -> MaterialTheme.colorScheme.onSurface
                    }
                    val borderMod = if (cell.isToday) {
                        Modifier.border(
                            width = 1.5.dp,
                            color = MaterialTheme.colorScheme.primary,
                            shape = RoundedCornerShape(10.dp)
                        )
                    } else {
                        Modifier
                    }

                    Column(
                        modifier = Modifier
                            .weight(1f)
                            .defaultMinSize(minHeight = 48.dp)
                            .clip(RoundedCornerShape(10.dp))
                            .background(bgColor)
                            .then(borderMod)
                            .desktopPointerHover()
                            .clickable { onOpenFullCalendarForDate(cell.isoDate) }
                            .padding(vertical = 6.dp)
                            .testTag("week_strip_day_${cell.isoDate}"),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.Center
                    ) {
                        Text(
                            text = cell.dayOfWeekShortFr,
                            style = MaterialTheme.typography.labelSmall,
                            fontSize = 10.5.sp,
                            fontWeight = FontWeight.SemiBold,
                            color = fgColor
                        )
                        Text(
                            text = cell.dayOfMonth.toString(),
                            style = MaterialTheme.typography.bodySmall,
                            fontWeight = FontWeight.Bold,
                            color = fgColor
                        )
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(2.dp)
                        ) {
                            if (cell.state == BibleCalendarDayState.READ) {
                                Icon(
                                    imageVector = Icons.Default.Check,
                                    contentDescription = "Lu",
                                    tint = MaterialTheme.colorScheme.tertiary,
                                    modifier = Modifier.size(12.dp)
                                )
                            } else if (cell.totalPortions > 0) {
                                val dotColor = when (cell.state) {
                                    BibleCalendarDayState.MISSED -> MaterialTheme.colorScheme.error
                                    BibleCalendarDayState.PARTIAL -> MaterialTheme.colorScheme.secondary
                                    else -> MaterialTheme.colorScheme.primary
                                }
                                Box(
                                    modifier = Modifier
                                        .padding(top = 2.dp)
                                        .size(5.dp)
                                        .background(dotColor, CircleShape)
                                )
                            }
                            if (cell.hasNotes) {
                                Icon(
                                    imageVector = Icons.Default.EditNote,
                                    contentDescription = "Note enregistrée",
                                    tint = MaterialTheme.colorScheme.primary,
                                    modifier = Modifier.size(11.dp)
                                )
                            }
                        }
                    }
                }
            }

            if (todayReadings.isNotEmpty()) {
                Spacer(modifier = Modifier.height(8.dp))
                val nextToday = todayReadings.firstOrNull { !it.isCompletedForPlan } ?: todayReadings.first()
                val allTodayDone = todayReadings.all { it.isCompletedForPlan }
                Surface(
                    shape = RoundedCornerShape(10.dp),
                    color = if (allTodayDone) {
                        MaterialTheme.colorScheme.tertiaryContainer.copy(alpha = 0.5f)
                    } else {
                        MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.4f)
                    },
                    modifier = Modifier
                        .fillMaxWidth()
                        .desktopPointerHover()
                        .clickable { onToggleReadingCompleted(nextToday) }
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.weight(1f)) {
                            Icon(
                                imageVector = if (allTodayDone) Icons.Default.CheckCircle else Icons.Outlined.Circle,
                                contentDescription = if (allTodayDone) "Lecture du jour cochée" else "Cocher la lecture du jour",
                                tint = if (allTodayDone) MaterialTheme.colorScheme.tertiary else MaterialTheme.colorScheme.primary,
                                modifier = Modifier.size(20.dp)
                            )
                            Spacer(modifier = Modifier.width(8.dp))
                            Text(
                                text = if (allTodayDone) {
                                    "Aujourd'hui lu : ${todayReadings.joinToString(" · ") { "${it.displayBook} ${it.displayChapters}" }}"
                                } else {
                                    "À lire aujourd'hui : ${nextToday.displayBook} ${nextToday.displayChapters}"
                                },
                                style = MaterialTheme.typography.bodySmall,
                                fontWeight = FontWeight.SemiBold,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                        if (todayReadings.size > 1) {
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(
                                text = "${streakStats.todayCompletedPortions}/${streakStats.todayTotalPortions}",
                                style = MaterialTheme.typography.labelSmall,
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.primary
                            )
                        }
                    }
                }
            }
        }
    }
}

private data class ChapterNoteEditorRequest(
    val dateIso: String,
    val dayLabel: String,
    val readingItem: BibleReadingItem?,
    val initialChapterFullLabel: String?
)

@Composable
fun BibleReadingCalendarComponent(
    uiState: BibleReadingUiState,
    initialSelectedDateIso: String? = null,
    onToggleReadingCompleted: (BibleReadingItem) -> Unit,
    onToggleChapterCompleted: (BibleReadingItem, String) -> Unit,
    onMarkAllForDay: (List<BibleReadingItem>, Boolean) -> Unit,
    onOpenNoteEditor: (BibleReadingItem) -> Unit,
    onOpenJwOrg: (BibleReadingItem) -> Unit,
    modifier: Modifier = Modifier,
    onSaveDateNote: (dateIso: String, content: String) -> Unit = { _, _ -> },
    onSaveChapterNote: (dateIso: String, chapterFullLabel: String, content: String) -> Unit = { _, _, _ -> }
) {
    val adaptiveInfo = LocalAdaptiveWindowInfo.current
    val todayCal = remember { Calendar.getInstance() }
    val isoFormat = remember { SimpleDateFormat("yyyy-MM-dd", Locale.US) }
    val todayIso = remember { isoFormat.format(todayCal.time) }
    val monthFormat = remember { SimpleDateFormat("MMMM yyyy", Locale.FRENCH) }
    val fullDayFormat = remember { SimpleDateFormat("EEEE d MMMM yyyy", Locale.FRENCH) }

    val startingDateIso = initialSelectedDateIso ?: todayIso
    val startingCal = remember(startingDateIso) {
        Calendar.getInstance().apply {
            runCatching {
                isoFormat.parse(startingDateIso)?.let { time = it }
            }
        }
    }

    var viewedYear by rememberSaveable(startingDateIso) { mutableIntStateOf(startingCal.get(Calendar.YEAR)) }
    var viewedMonth by rememberSaveable(startingDateIso) { mutableIntStateOf(startingCal.get(Calendar.MONTH)) }
    var selectedDateIso by rememberSaveable(startingDateIso) { mutableStateOf(startingDateIso) }
    var chapterNoteEditorRequest by remember { mutableStateOf<ChapterNoteEditorRequest?>(null) }

    val readingsByDate = remember(uiState.allEnrichedItems) {
        uiState.allEnrichedItems.groupBy { it.scheduledDateIso }
    }

    val monthTitle = remember(viewedYear, viewedMonth) {
        val cal = Calendar.getInstance().apply {
            set(Calendar.YEAR, viewedYear)
            set(Calendar.MONTH, viewedMonth)
            set(Calendar.DAY_OF_MONTH, 1)
        }
        monthFormat.format(cal.time).replaceFirstChar { it.uppercase() }
    }

    val (calendarCells, monthSummary) = remember(
        viewedYear,
        viewedMonth,
        readingsByDate,
        uiState.checkedChapterKeys,
        uiState.calendarNotesByKey,
        todayIso
    ) {
        BibleCalendarHelper.buildMonthGrid(
            year = viewedYear,
            monthZeroIndexed = viewedMonth,
            readingsByDate = readingsByDate,
            checkedChapterKeys = uiState.checkedChapterKeys,
            todayIso = todayIso,
            calendarNotesByKey = uiState.calendarNotesByKey
        )
    }

    val streakStats = remember(readingsByDate, todayIso) {
        BibleCalendarHelper.computeStreakStats(readingsByDate, todayIso)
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

    val onPreviousMonth = {
        if (viewedMonth == 0) {
            viewedMonth = 11
            viewedYear -= 1
        } else {
            viewedMonth -= 1
        }
    }
    val onNextMonth = {
        if (viewedMonth == 11) {
            viewedMonth = 0
            viewedYear += 1
        } else {
            viewedMonth += 1
        }
    }
    val onJumpToToday = {
        viewedYear = todayCal.get(Calendar.YEAR)
        viewedMonth = todayCal.get(Calendar.MONTH)
        selectedDateIso = todayIso
    }

    if (adaptiveInfo.showTwoPane) {
        Box(
            modifier = modifier.fillMaxSize(),
            contentAlignment = Alignment.TopCenter
        ) {
            Row(
                modifier = Modifier
                    .widthIn(max = 1320.dp)
                    .fillMaxSize()
                    .padding(horizontal = 16.dp, vertical = 10.dp)
                    .testTag("bible_reading_calendar"),
                horizontalArrangement = Arrangement.spacedBy(16.dp)
            ) {
                LazyColumn(
                    modifier = Modifier
                        .weight(1.06f)
                        .fillMaxHeight(),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    item {
                        BibleCalendarStreakAndMonthCard(
                            monthSummary = monthSummary,
                            streakStats = streakStats,
                            monthTitle = monthTitle
                        )
                    }
                    item {
                        BibleCalendarMonthGridCard(
                            monthTitle = monthTitle,
                            cells = calendarCells,
                            monthSummary = monthSummary,
                            selectedDateIso = selectedDateIso,
                            cellMinHeight = 62.dp,
                            showMiniPreview = true,
                            onPreviousMonth = onPreviousMonth,
                            onNextMonth = onNextMonth,
                            onJumpToday = onJumpToToday,
                            onSelectDate = { selectedDateIso = it }
                        )
                    }
                    item { Spacer(modifier = Modifier.height(16.dp)) }
                }

                LazyColumn(
                    modifier = Modifier
                        .weight(0.94f)
                        .fillMaxHeight(),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    item {
                        BibleCalendarSelectedDayCard(
                            selectedDayLabel = selectedDayDisplayLabel,
                            selectedDateIso = selectedDateIso,
                            todayIso = todayIso,
                            readings = selectedDayReadings,
                            checkedChapterKeys = uiState.checkedChapterKeys,
                            calendarNotesByKey = uiState.calendarNotesByKey,
                            firstPlanDateStr = uiState.allEnrichedItems.firstOrNull()?.scheduledDateStr,
                            onToggleReadingCompleted = onToggleReadingCompleted,
                            onToggleChapterCompleted = onToggleChapterCompleted,
                            onMarkAllForDay = onMarkAllForDay,
                            onOpenNoteEditor = onOpenNoteEditor,
                            onOpenChapterNoteEditor = { item, initialChapterLabel ->
                                chapterNoteEditorRequest = ChapterNoteEditorRequest(
                                    dateIso = selectedDateIso,
                                    dayLabel = selectedDayDisplayLabel,
                                    readingItem = item,
                                    initialChapterFullLabel = initialChapterLabel
                                )
                            },
                            onSaveDateNote = { content ->
                                onSaveDateNote(selectedDateIso, content)
                            },
                            onOpenJwOrg = onOpenJwOrg
                        )
                    }
                    item { Spacer(modifier = Modifier.height(16.dp)) }
                }
            }
        }
    } else {
        LazyColumn(
            modifier = modifier
                .fillMaxSize()
                .testTag("bible_reading_calendar"),
            contentPadding = PaddingValues(horizontal = 16.dp, vertical = 10.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            item {
                Box(modifier = Modifier.widthIn(max = 760.dp).fillMaxWidth()) {
                    BibleCalendarStreakAndMonthCard(
                        monthSummary = monthSummary,
                        streakStats = streakStats,
                        monthTitle = monthTitle
                    )
                }
            }
            item {
                Box(modifier = Modifier.widthIn(max = 760.dp).fillMaxWidth()) {
                    BibleCalendarMonthGridCard(
                        monthTitle = monthTitle,
                        cells = calendarCells,
                        monthSummary = monthSummary,
                        selectedDateIso = selectedDateIso,
                        cellMinHeight = 52.dp,
                        showMiniPreview = adaptiveInfo.widthDp >= 600,
                        onPreviousMonth = onPreviousMonth,
                        onNextMonth = onNextMonth,
                        onJumpToday = onJumpToToday,
                        onSelectDate = { selectedDateIso = it }
                    )
                }
            }
            item {
                Box(modifier = Modifier.widthIn(max = 760.dp).fillMaxWidth()) {
                    BibleCalendarSelectedDayCard(
                        selectedDayLabel = selectedDayDisplayLabel,
                        selectedDateIso = selectedDateIso,
                        todayIso = todayIso,
                        readings = selectedDayReadings,
                        checkedChapterKeys = uiState.checkedChapterKeys,
                        calendarNotesByKey = uiState.calendarNotesByKey,
                        firstPlanDateStr = uiState.allEnrichedItems.firstOrNull()?.scheduledDateStr,
                        onToggleReadingCompleted = onToggleReadingCompleted,
                        onToggleChapterCompleted = onToggleChapterCompleted,
                        onMarkAllForDay = onMarkAllForDay,
                        onOpenNoteEditor = onOpenNoteEditor,
                        onOpenChapterNoteEditor = { item, initialChapterLabel ->
                            chapterNoteEditorRequest = ChapterNoteEditorRequest(
                                dateIso = selectedDateIso,
                                dayLabel = selectedDayDisplayLabel,
                                readingItem = item,
                                initialChapterFullLabel = initialChapterLabel
                            )
                        },
                        onSaveDateNote = { content ->
                            onSaveDateNote(selectedDateIso, content)
                        },
                        onOpenJwOrg = onOpenJwOrg
                    )
                }
            }
            item { Spacer(modifier = Modifier.height(24.dp)) }
        }
    }

    chapterNoteEditorRequest?.let { req ->
        BibleChapterAndDateNoteDialog(
            request = req,
            calendarNotesByKey = uiState.calendarNotesByKey,
            onDismiss = { chapterNoteEditorRequest = null },
            onSaveDateNote = onSaveDateNote,
            onSaveChapterNote = onSaveChapterNote
        )
    }
}

@Composable
private fun BibleCalendarStreakAndMonthCard(
    monthSummary: BibleCalendarMonthSummary,
    streakStats: BibleStreakStats,
    monthTitle: String
) {
    Card(
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
        modifier = Modifier
            .fillMaxWidth()
            .testTag("bible_calendar_progress_card")
    ) {
        Column(modifier = Modifier.padding(14.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = MaterialTheme.colorScheme.tertiaryContainer.copy(alpha = 0.6f),
                    modifier = Modifier.weight(1f)
                ) {
                    Row(
                        modifier = Modifier.padding(10.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(
                            imageVector = Icons.Default.LocalFireDepartment,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.tertiary,
                            modifier = Modifier.size(22.dp)
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Column {
                            Text(
                                text = "${streakStats.currentStreakDays} jour(s)",
                                style = MaterialTheme.typography.titleSmall,
                                fontWeight = FontWeight.ExtraBold,
                                color = MaterialTheme.colorScheme.onTertiaryContainer
                            )
                            Text(
                                text = "Série · Record ${streakStats.bestStreakDays}j",
                                style = MaterialTheme.typography.labelSmall,
                                fontWeight = FontWeight.SemiBold,
                                color = MaterialTheme.colorScheme.onTertiaryContainer
                            )
                        }
                    }
                }

                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.6f),
                    modifier = Modifier.weight(1f)
                ) {
                    Row(
                        modifier = Modifier.padding(10.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(
                            imageVector = Icons.Default.MenuBook,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.size(22.dp)
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Column {
                            Text(
                                text = "${monthSummary.completedPortions}/${monthSummary.totalPortions}",
                                style = MaterialTheme.typography.titleSmall,
                                fontWeight = FontWeight.ExtraBold,
                                color = MaterialTheme.colorScheme.onPrimaryContainer
                            )
                            Text(
                                text = "$monthTitle (${monthSummary.monthProgressPercent}%)",
                                style = MaterialTheme.typography.labelSmall,
                                fontWeight = FontWeight.SemiBold,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                                color = MaterialTheme.colorScheme.onPrimaryContainer
                            )
                        }
                    }
                }
            }

            Spacer(modifier = Modifier.height(10.dp))

            LinearProgressIndicator(
                progress = { monthSummary.monthProgressPercent / 100f },
                modifier = Modifier
                    .fillMaxWidth()
                    .height(7.dp)
                    .clip(RoundedCornerShape(4.dp)),
                color = MaterialTheme.colorScheme.primary,
                trackColor = MaterialTheme.colorScheme.surfaceVariant
            )
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun BibleCalendarMonthGridCard(
    monthTitle: String,
    cells: List<BibleCalendarDayCell?>,
    monthSummary: BibleCalendarMonthSummary,
    selectedDateIso: String,
    cellMinHeight: Dp,
    showMiniPreview: Boolean,
    onPreviousMonth: () -> Unit,
    onNextMonth: () -> Unit,
    onJumpToday: () -> Unit,
    onSelectDate: (String) -> Unit
) {
    Card(
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
        modifier = Modifier
            .fillMaxWidth()
            .testTag("bible_calendar_month_grid")
    ) {
        Column(modifier = Modifier.padding(12.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                IconButton(
                    onClick = onPreviousMonth,
                    modifier = Modifier
                        .desktopPointerHover()
                        .testTag("bible_cal_prev_month")
                ) {
                    Icon(Icons.AutoMirrored.Filled.KeyboardArrowLeft, contentDescription = "Mois précédent")
                }

                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    Text(
                        text = monthTitle,
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold
                    )
                    Text(
                        text = "${monthSummary.readDays}/${monthSummary.totalScheduledDays} jours terminés",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.primary
                    )
                }

                Row(verticalAlignment = Alignment.CenterVertically) {
                    TextButton(
                        onClick = onJumpToday,
                        contentPadding = PaddingValues(horizontal = 6.dp, vertical = 2.dp),
                        modifier = Modifier
                            .desktopPointerHover()
                            .testTag("bible_cal_jump_today")
                    ) {
                        Icon(Icons.Default.Today, contentDescription = null, modifier = Modifier.size(15.dp))
                        Spacer(modifier = Modifier.width(3.dp))
                        Text("Auj.", fontSize = 11.sp, fontWeight = FontWeight.Bold)
                    }
                    IconButton(
                        onClick = onNextMonth,
                        modifier = Modifier
                            .desktopPointerHover()
                            .testTag("bible_cal_next_month")
                    ) {
                        Icon(Icons.AutoMirrored.Filled.KeyboardArrowRight, contentDescription = "Mois suivant")
                    }
                }
            }

            Spacer(modifier = Modifier.height(6.dp))

            FlowRow(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(6.dp, Alignment.CenterHorizontally),
                verticalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                CalendarStatusLegendBadge(
                    label = "${monthSummary.readDays} lu(s)",
                    dotColor = MaterialTheme.colorScheme.tertiary,
                    bgColor = MaterialTheme.colorScheme.tertiaryContainer,
                    fgColor = MaterialTheme.colorScheme.onTertiaryContainer
                )
                if (monthSummary.partialDays > 0) {
                    CalendarStatusLegendBadge(
                        label = "${monthSummary.partialDays} en cours",
                        dotColor = MaterialTheme.colorScheme.secondary,
                        bgColor = MaterialTheme.colorScheme.secondaryContainer,
                        fgColor = MaterialTheme.colorScheme.onSecondaryContainer
                    )
                }
                CalendarStatusLegendBadge(
                    label = "${monthSummary.missedDays} manqué(s)",
                    dotColor = MaterialTheme.colorScheme.error,
                    bgColor = MaterialTheme.colorScheme.errorContainer,
                    fgColor = MaterialTheme.colorScheme.onErrorContainer
                )
                CalendarStatusLegendBadge(
                    label = "${monthSummary.upcomingDays} à venir",
                    dotColor = MaterialTheme.colorScheme.primary,
                    bgColor = MaterialTheme.colorScheme.primaryContainer,
                    fgColor = MaterialTheme.colorScheme.onPrimaryContainer
                )
                if (monthSummary.notedDays > 0) {
                    CalendarStatusLegendBadge(
                        label = "${monthSummary.notedDays} jour(s) noté(s)",
                        dotColor = MaterialTheme.colorScheme.tertiary,
                        bgColor = MaterialTheme.colorScheme.surfaceVariant,
                        fgColor = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }

            Spacer(modifier = Modifier.height(10.dp))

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

            val weeks = cells.chunked(7)
            Column(verticalArrangement = Arrangement.spacedBy(5.dp)) {
                weeks.forEach { weekCells ->
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(5.dp)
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
                                val bgColor = when (cell.state) {
                                    BibleCalendarDayState.READ -> MaterialTheme.colorScheme.tertiaryContainer
                                    BibleCalendarDayState.PARTIAL -> MaterialTheme.colorScheme.secondaryContainer
                                    BibleCalendarDayState.MISSED -> MaterialTheme.colorScheme.errorContainer
                                    BibleCalendarDayState.TODAY -> MaterialTheme.colorScheme.primaryContainer
                                    BibleCalendarDayState.UPCOMING -> MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.72f)
                                    BibleCalendarDayState.NONE -> Color.Transparent
                                }
                                val fgColor = when (cell.state) {
                                    BibleCalendarDayState.READ -> MaterialTheme.colorScheme.onTertiaryContainer
                                    BibleCalendarDayState.PARTIAL -> MaterialTheme.colorScheme.onSecondaryContainer
                                    BibleCalendarDayState.MISSED -> MaterialTheme.colorScheme.onErrorContainer
                                    BibleCalendarDayState.TODAY -> MaterialTheme.colorScheme.onPrimaryContainer
                                    else -> MaterialTheme.colorScheme.onSurface
                                }
                                val borderMod = when {
                                    isSelected -> Modifier.border(
                                        width = 2.dp,
                                        color = MaterialTheme.colorScheme.primary,
                                        shape = RoundedCornerShape(10.dp)
                                    )
                                    cell.isToday -> Modifier.border(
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
                                        .background(bgColor)
                                        .then(borderMod)
                                        .desktopPointerHover()
                                        .clickable { onSelectDate(cell.isoDate) }
                                        .padding(horizontal = 2.dp, vertical = 4.dp)
                                        .testTag("bible_calendar_day_${cell.isoDate}"),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Column(
                                        horizontalAlignment = Alignment.CenterHorizontally,
                                        verticalArrangement = Arrangement.Center
                                    ) {
                                        Row(
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.Center
                                        ) {
                                            Text(
                                                text = cell.dayOfMonth.toString(),
                                                style = MaterialTheme.typography.bodySmall,
                                                fontWeight = if (isSelected || cell.isToday || cell.totalPortions > 0) FontWeight.Bold else FontWeight.Normal,
                                                color = fgColor
                                            )
                                            if (cell.hasNotes) {
                                                Spacer(modifier = Modifier.width(2.dp))
                                                Icon(
                                                    imageVector = Icons.Default.EditNote,
                                                    contentDescription = "${cell.noteCount} note(s)",
                                                    tint = MaterialTheme.colorScheme.primary,
                                                    modifier = Modifier.size(11.dp)
                                                )
                                            }
                                        }

                                        when (cell.state) {
                                            BibleCalendarDayState.READ -> {
                                                Icon(
                                                    imageVector = Icons.Default.Check,
                                                    contentDescription = "Terminé",
                                                    tint = MaterialTheme.colorScheme.tertiary,
                                                    modifier = Modifier.size(13.dp)
                                                )
                                            }
                                            BibleCalendarDayState.PARTIAL -> {
                                                Text(
                                                    text = "${cell.completedChapters}/${cell.totalChapters}",
                                                    style = MaterialTheme.typography.labelSmall,
                                                    fontSize = 9.sp,
                                                    fontWeight = FontWeight.Bold,
                                                    color = MaterialTheme.colorScheme.secondary
                                                )
                                            }
                                            BibleCalendarDayState.MISSED,
                                            BibleCalendarDayState.TODAY,
                                            BibleCalendarDayState.UPCOMING -> {
                                                val dotColor = when (cell.state) {
                                                    BibleCalendarDayState.MISSED -> MaterialTheme.colorScheme.error
                                                    BibleCalendarDayState.TODAY -> MaterialTheme.colorScheme.primary
                                                    else -> MaterialTheme.colorScheme.primary.copy(alpha = 0.6f)
                                                }
                                                Spacer(modifier = Modifier.height(2.dp))
                                                Box(
                                                    modifier = Modifier
                                                        .size(6.dp)
                                                        .background(dotColor, CircleShape)
                                                )
                                            }
                                            BibleCalendarDayState.NONE -> Unit
                                        }

                                        if (showMiniPreview && cell.previewLabel.isNotBlank()) {
                                            Text(
                                                text = cell.previewLabel,
                                                style = MaterialTheme.typography.labelSmall,
                                                fontSize = 9.5.sp,
                                                fontWeight = FontWeight.Medium,
                                                maxLines = 1,
                                                overflow = TextOverflow.Ellipsis,
                                                color = fgColor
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

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun BibleCalendarSelectedDayCard(
    selectedDayLabel: String,
    selectedDateIso: String,
    todayIso: String,
    readings: List<BibleReadingItem>,
    checkedChapterKeys: Set<String>,
    calendarNotesByKey: Map<String, BibleCalendarNoteEntity>,
    firstPlanDateStr: String?,
    onToggleReadingCompleted: (BibleReadingItem) -> Unit,
    onToggleChapterCompleted: (BibleReadingItem, String) -> Unit,
    onMarkAllForDay: (List<BibleReadingItem>, Boolean) -> Unit,
    onOpenNoteEditor: (BibleReadingItem) -> Unit,
    onOpenChapterNoteEditor: (BibleReadingItem, String?) -> Unit,
    onSaveDateNote: (String) -> Unit,
    onOpenJwOrg: (BibleReadingItem) -> Unit
) {
    val allDayCompleted = readings.isNotEmpty() && readings.all { it.isCompletedForPlan }
    val totalDayChapters = readings.sumOf {
        BibleCalendarHelper.countCheckedChaptersForItem(it, checkedChapterKeys).second
    }
    val completedDayChapters = readings.sumOf {
        BibleCalendarHelper.countCheckedChaptersForItem(it, checkedChapterKeys).first
    }
    val existingDateNote = calendarNotesByKey[BibleCalendarNoteEntity.dateKey(selectedDateIso)]

    Card(
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
        modifier = Modifier
            .fillMaxWidth()
            .testTag("bible_calendar_selected_day_panel")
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
                        text = selectedDayLabel,
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold
                    )
                    if (readings.isNotEmpty()) {
                        Text(
                            text = "$completedDayChapters / $totalDayChapters chapitre(s) coché(s)",
                            style = MaterialTheme.typography.labelMedium,
                            color = if (allDayCompleted) MaterialTheme.colorScheme.tertiary else MaterialTheme.colorScheme.primary,
                            fontWeight = FontWeight.SemiBold
                        )
                    }
                }

                if (selectedDateIso == todayIso) {
                    Surface(
                        shape = RoundedCornerShape(8.dp),
                        color = MaterialTheme.colorScheme.primaryContainer
                    ) {
                        Text(
                            text = "Aujourd'hui",
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp),
                            style = MaterialTheme.typography.labelSmall,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.onPrimaryContainer
                        )
                    }
                }
            }

            // Composant dédié aux notes textuelles associées à la date du calendrier
            BibleCalendarDateNoteCard(
                selectedDateIso = selectedDateIso,
                selectedDayLabel = selectedDayLabel,
                savedNote = existingDateNote,
                onSaveDateNote = onSaveDateNote
            )

            if (readings.isEmpty()) {
                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.45f),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier.padding(16.dp),
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        Icon(
                            imageVector = Icons.Default.MenuBook,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.size(28.dp)
                        )
                        Spacer(modifier = Modifier.height(6.dp))
                        Text(
                            text = "Aucune lecture planifiée à cette date",
                            style = MaterialTheme.typography.bodyMedium,
                            fontWeight = FontWeight.SemiBold
                        )
                        Text(
                            text = "Cycle démarré le ${firstPlanDateStr ?: "début du plan"}. Vous pouvez tout de même enregistrer une note pour cette date ci-dessus.",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            textAlign = TextAlign.Center
                        )
                    }
                }
            } else {
                val dayFraction = if (totalDayChapters > 0) {
                    completedDayChapters.toFloat() / totalDayChapters.toFloat()
                } else {
                    0f
                }
                LinearProgressIndicator(
                    progress = { dayFraction },
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(6.dp)
                        .clip(RoundedCornerShape(3.dp)),
                    color = if (allDayCompleted) MaterialTheme.colorScheme.tertiary else MaterialTheme.colorScheme.primary,
                    trackColor = MaterialTheme.colorScheme.surfaceVariant
                )

                Button(
                    onClick = { onMarkAllForDay(readings, !allDayCompleted) },
                    shape = RoundedCornerShape(10.dp),
                    colors = if (allDayCompleted) {
                        ButtonDefaults.buttonColors(
                            containerColor = MaterialTheme.colorScheme.surfaceVariant,
                            contentColor = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    } else {
                        ButtonDefaults.buttonColors(
                            containerColor = MaterialTheme.colorScheme.primary,
                            contentColor = MaterialTheme.colorScheme.onPrimary
                        )
                    },
                    modifier = Modifier
                        .fillMaxWidth()
                        .desktopPointerHover()
                        .testTag("bible_calendar_mark_day_button")
                ) {
                    Icon(
                        imageVector = if (allDayCompleted) Icons.Default.CheckCircle else Icons.Default.DoneAll,
                        contentDescription = null,
                        modifier = Modifier.size(18.dp)
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(
                        text = if (allDayCompleted) {
                            "Journée terminée (appuyer pour décocher)"
                        } else {
                            "Tout cocher pour ce jour"
                        },
                        fontWeight = FontWeight.Bold
                    )
                }

                HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)

                readings.forEach { item ->
                    val isDone = item.isCompletedForPlan
                    val chapters = remember(item.displayBook, item.displayChapters) {
                        BibleCalendarHelper.extractChapters(item.displayBook, item.displayChapters)
                    }
                    val (checkedChCount, totalChCount) = remember(item, checkedChapterKeys) {
                        BibleCalendarHelper.countCheckedChaptersForItem(item, checkedChapterKeys)
                    }
                    val chapterNotesForReading = remember(chapters, calendarNotesByKey) {
                        chapters.mapNotNull { unit ->
                            calendarNotesByKey[BibleCalendarNoteEntity.chapterKey(unit.fullLabel)]?.let { note ->
                                unit to note
                            }
                        }
                    }

                    Surface(
                        shape = RoundedCornerShape(12.dp),
                        color = if (isDone) {
                            MaterialTheme.colorScheme.tertiaryContainer.copy(alpha = 0.35f)
                        } else {
                            MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.45f)
                        },
                        border = BorderStroke(
                            1.dp,
                            if (isDone) MaterialTheme.colorScheme.tertiary.copy(alpha = 0.45f) else MaterialTheme.colorScheme.outlineVariant
                        ),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(
                            modifier = Modifier.padding(12.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                IconButton(
                                    onClick = { onToggleReadingCompleted(item) },
                                    modifier = Modifier
                                        .minimumInteractiveComponentSize()
                                        .desktopPointerHover()
                                        .testTag("bible_calendar_checkbox_${item.portionKey}")
                                ) {
                                    Icon(
                                        imageVector = if (isDone) Icons.Default.CheckCircle else Icons.Outlined.Circle,
                                        contentDescription = if (isDone) "Marquer comme non lu" else "Marquer comme lu",
                                        tint = if (isDone) MaterialTheme.colorScheme.tertiary else MaterialTheme.colorScheme.primary,
                                        modifier = Modifier.size(28.dp)
                                    )
                                }

                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = "${item.displayBook} ${item.displayChapters}",
                                        style = MaterialTheme.typography.titleSmall,
                                        fontWeight = FontWeight.Bold,
                                        textDecoration = if (isDone) TextDecoration.LineThrough else TextDecoration.None
                                    )
                                    Text(
                                        text = "${item.themeGroupLabel} · $checkedChCount/$totalChCount chap.",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }
                            }

                            if (chapters.size > 1) {
                                Text(
                                    text = "Cocher chapitre par chapitre :",
                                    style = MaterialTheme.typography.labelSmall,
                                    fontWeight = FontWeight.SemiBold,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                                FlowRow(
                                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                                    verticalArrangement = Arrangement.spacedBy(6.dp)
                                ) {
                                    chapters.forEach { chapter ->
                                        val chapterDone = BibleCalendarHelper.isChapterChecked(
                                            item = item,
                                            chapterKeySuffix = chapter.keySuffix,
                                            checkedChapterKeys = checkedChapterKeys
                                        )
                                        FilterChip(
                                            selected = chapterDone,
                                            onClick = { onToggleChapterCompleted(item, chapter.keySuffix) },
                                            label = {
                                                Text(
                                                    text = chapter.shortChipLabel,
                                                    fontSize = 12.sp,
                                                    fontWeight = FontWeight.SemiBold
                                                )
                                            },
                                            leadingIcon = {
                                                Icon(
                                                    imageVector = if (chapterDone) Icons.Default.Check else Icons.Outlined.Circle,
                                                    contentDescription = null,
                                                    modifier = Modifier.size(15.dp)
                                                )
                                            },
                                            colors = FilterChipDefaults.filterChipColors(
                                                selectedContainerColor = MaterialTheme.colorScheme.tertiaryContainer,
                                                selectedLabelColor = MaterialTheme.colorScheme.onTertiaryContainer,
                                                selectedLeadingIconColor = MaterialTheme.colorScheme.tertiary
                                            ),
                                            modifier = Modifier
                                                .desktopPointerHover()
                                                .testTag("bible_chapter_chip_${item.portionKey}_${chapter.keySuffix}")
                                        )
                                    }
                                }
                            }

                            // Notes textuelles associées à chaque chapitre
                            Text(
                                text = "Notes par chapitre :",
                                style = MaterialTheme.typography.labelSmall,
                                fontWeight = FontWeight.SemiBold,
                                color = MaterialTheme.colorScheme.primary
                            )
                            FlowRow(
                                horizontalArrangement = Arrangement.spacedBy(6.dp),
                                verticalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                chapters.forEach { chapter ->
                                    val savedChapNote = calendarNotesByKey[BibleCalendarNoteEntity.chapterKey(chapter.fullLabel)]
                                    val hasChapNote = savedChapNote != null
                                    FilterChip(
                                        selected = hasChapNote,
                                        onClick = { onOpenChapterNoteEditor(item, chapter.fullLabel) },
                                        label = {
                                            Text(
                                                text = if (hasChapNote) "${chapter.shortChipLabel} · Note" else "+ ${chapter.shortChipLabel}",
                                                fontSize = 11.5.sp,
                                                fontWeight = FontWeight.SemiBold
                                            )
                                        },
                                        leadingIcon = {
                                            Icon(
                                                imageVector = Icons.Default.EditNote,
                                                contentDescription = null,
                                                modifier = Modifier.size(15.dp)
                                            )
                                        },
                                        colors = FilterChipDefaults.filterChipColors(
                                            selectedContainerColor = MaterialTheme.colorScheme.primaryContainer,
                                            selectedLabelColor = MaterialTheme.colorScheme.onPrimaryContainer,
                                            selectedLeadingIconColor = MaterialTheme.colorScheme.primary
                                        ),
                                        modifier = Modifier
                                            .desktopPointerHover()
                                            .testTag("bible_chapter_note_chip_${item.portionKey}_${chapter.keySuffix}")
                                    )
                                }
                            }

                            if (chapterNotesForReading.isNotEmpty()) {
                                Column(verticalArrangement = Arrangement.spacedBy(5.dp)) {
                                    chapterNotesForReading.forEach { (unit, chapNote) ->
                                        Surface(
                                            shape = RoundedCornerShape(8.dp),
                                            color = MaterialTheme.colorScheme.surface,
                                            border = BorderStroke(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.25f)),
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .desktopPointerHover()
                                                .clickable { onOpenChapterNoteEditor(item, unit.fullLabel) }
                                        ) {
                                            Column(modifier = Modifier.padding(horizontal = 10.dp, vertical = 7.dp)) {
                                                Text(
                                                    text = unit.fullLabel,
                                                    style = MaterialTheme.typography.labelSmall,
                                                    fontWeight = FontWeight.Bold,
                                                    color = MaterialTheme.colorScheme.primary
                                                )
                                                Text(
                                                    text = chapNote.content,
                                                    style = MaterialTheme.typography.bodySmall,
                                                    color = MaterialTheme.colorScheme.onSurface,
                                                    maxLines = 3,
                                                    overflow = TextOverflow.Ellipsis
                                                )
                                            }
                                        }
                                    }
                                }
                            }

                            AnimatedVisibility(visible = !item.entity.notes.isNullOrBlank()) {
                                Surface(
                                    shape = RoundedCornerShape(8.dp),
                                    color = MaterialTheme.colorScheme.surface,
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .clickable { onOpenNoteEditor(item) }
                                ) {
                                    Text(
                                        text = "📝 Note globale de portion : ${item.entity.notes.orEmpty()}",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                        maxLines = 2,
                                        overflow = TextOverflow.Ellipsis,
                                        modifier = Modifier.padding(8.dp)
                                    )
                                }
                            }

                            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                OutlinedButton(
                                    onClick = { onOpenChapterNoteEditor(item, chapters.firstOrNull()?.fullLabel) },
                                    shape = RoundedCornerShape(10.dp),
                                    contentPadding = PaddingValues(horizontal = 10.dp, vertical = 6.dp),
                                    modifier = Modifier
                                        .desktopPointerHover()
                                        .testTag("bible_cal_open_chapter_note_${item.portionKey}")
                                ) {
                                    Icon(Icons.Default.EditNote, contentDescription = null, modifier = Modifier.size(16.dp))
                                    Spacer(modifier = Modifier.width(4.dp))
                                    Text(
                                        text = if (chapterNotesForReading.isEmpty()) "Note chapitre" else "Notes (${chapterNotesForReading.size})",
                                        fontSize = 12.sp
                                    )
                                }
                                OutlinedButton(
                                    onClick = { onOpenJwOrg(item) },
                                    shape = RoundedCornerShape(10.dp),
                                    contentPadding = PaddingValues(horizontal = 10.dp, vertical = 6.dp),
                                    modifier = Modifier.desktopPointerHover()
                                ) {
                                    Icon(Icons.Default.OpenInBrowser, contentDescription = null, modifier = Modifier.size(16.dp))
                                    Spacer(modifier = Modifier.width(4.dp))
                                    Text("Lire sur jw.org", fontSize = 12.sp)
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
private fun BibleCalendarDateNoteCard(
    selectedDateIso: String,
    selectedDayLabel: String,
    savedNote: BibleCalendarNoteEntity?,
    onSaveDateNote: (String) -> Unit
) {
    val context = LocalContext.current
    var isEditing by remember(selectedDateIso) { mutableStateOf(false) }
    var draftText by remember(selectedDateIso, savedNote?.content) {
        mutableStateOf(savedNote?.content.orEmpty())
    }

    Surface(
        shape = RoundedCornerShape(12.dp),
        color = if (savedNote != null) {
            MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.28f)
        } else {
            MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.4f)
        },
        border = BorderStroke(
            1.dp,
            if (savedNote != null) MaterialTheme.colorScheme.primary.copy(alpha = 0.35f) else MaterialTheme.colorScheme.outlineVariant
        ),
        modifier = Modifier
            .fillMaxWidth()
            .testTag("bible_date_note_card")
    ) {
        Column(
            modifier = Modifier.padding(11.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier.weight(1f)
                ) {
                    Icon(
                        imageVector = Icons.Default.EditNote,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.size(18.dp)
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(
                        text = "Note de cette date",
                        style = MaterialTheme.typography.labelLarge,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                }
                TextButton(
                    onClick = { isEditing = !isEditing },
                    contentPadding = PaddingValues(horizontal = 8.dp, vertical = 2.dp),
                    modifier = Modifier
                        .desktopPointerHover()
                        .testTag("bible_date_note_toggle_button")
                ) {
                    Text(
                        text = when {
                            isEditing -> "Réduire"
                            savedNote != null -> "Modifier"
                            else -> "Ajouter"
                        },
                        fontSize = 12.sp,
                        fontWeight = FontWeight.Bold
                    )
                }
            }

            if (!isEditing) {
                if (savedNote != null) {
                    Text(
                        text = savedNote.content,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurface,
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable { isEditing = true }
                    )
                } else {
                    Text(
                        text = "Enregistrez un point marquant, une prière ou un rappel personnel pour le $selectedDayLabel.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable { isEditing = true }
                    )
                }
            } else {
                OutlinedTextField(
                    value = draftText,
                    onValueChange = { draftText = it },
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("bible_date_note_input"),
                    label = { Text("Note pour le $selectedDateIso") },
                    placeholder = {
                        Text(
                            "Ex : Point principal retenu aujourd'hui et application personnelle…",
                            fontSize = 12.sp
                        )
                    },
                    minLines = 2,
                    maxLines = 5,
                    shape = RoundedCornerShape(10.dp)
                )
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    if (savedNote != null) {
                        TextButton(
                            onClick = {
                                draftText = ""
                                onSaveDateNote("")
                                isEditing = false
                                Toast.makeText(context, "Note de la date supprimée", Toast.LENGTH_SHORT).show()
                            },
                            modifier = Modifier.testTag("bible_date_note_delete_button")
                        ) {
                            Icon(
                                imageVector = Icons.Default.Delete,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.error,
                                modifier = Modifier.size(16.dp)
                            )
                            Spacer(modifier = Modifier.width(4.dp))
                            Text("Effacer", color = MaterialTheme.colorScheme.error, fontSize = 12.sp)
                        }
                    } else {
                        Spacer(modifier = Modifier.width(1.dp))
                    }

                    Button(
                        onClick = {
                            onSaveDateNote(draftText)
                            isEditing = false
                            Toast.makeText(context, "Note de la date enregistrée", Toast.LENGTH_SHORT).show()
                        },
                        shape = RoundedCornerShape(10.dp),
                        contentPadding = PaddingValues(horizontal = 14.dp, vertical = 6.dp),
                        modifier = Modifier
                            .desktopPointerHover()
                            .testTag("bible_date_note_save_button")
                    ) {
                        Text("Enregistrer", fontSize = 12.sp, fontWeight = FontWeight.Bold)
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun BibleChapterAndDateNoteDialog(
    request: ChapterNoteEditorRequest,
    calendarNotesByKey: Map<String, BibleCalendarNoteEntity>,
    onDismiss: () -> Unit,
    onSaveDateNote: (dateIso: String, content: String) -> Unit,
    onSaveChapterNote: (dateIso: String, chapterFullLabel: String, content: String) -> Unit
) {
    val context = LocalContext.current
    val chapters = remember(request.readingItem) {
        request.readingItem?.let {
            BibleCalendarHelper.extractChapters(it.displayBook, it.displayChapters)
        }.orEmpty()
    }

    // "" représente la note de la date ; sinon fullLabel d'un chapitre (ex: "Genèse 2")
    var activeTargetLabel by remember(request) {
        mutableStateOf(request.initialChapterFullLabel ?: chapters.firstOrNull()?.fullLabel.orEmpty())
    }
    val activeKey = remember(activeTargetLabel, request.dateIso) {
        if (activeTargetLabel.isBlank()) {
            BibleCalendarNoteEntity.dateKey(request.dateIso)
        } else {
            BibleCalendarNoteEntity.chapterKey(activeTargetLabel)
        }
    }
    var noteContent by remember(activeKey, calendarNotesByKey[activeKey]?.content) {
        mutableStateOf(calendarNotesByKey[activeKey]?.content.orEmpty())
    }

    AlertDialog(
        onDismissRequest = onDismiss,
        modifier = Modifier
            .widthIn(max = 560.dp)
            .testTag("bible_chapter_note_dialog"),
        icon = {
            Icon(
                imageVector = Icons.Default.EditNote,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.primary,
                modifier = Modifier.size(28.dp)
            )
        },
        title = {
            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                Text(
                    text = if (activeTargetLabel.isBlank()) {
                        "Note du ${request.dayLabel}"
                    } else {
                        "Note — $activeTargetLabel"
                    },
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold,
                    textAlign = TextAlign.Center
                )
                Text(
                    text = "Enregistrée localement dans Room et incluse dans l'export",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        },
        text = {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(max = 400.dp)
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Text(
                    text = "Sélectionner le chapitre ou la date :",
                    style = MaterialTheme.typography.labelMedium,
                    fontWeight = FontWeight.SemiBold,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )

                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    chapters.forEach { unit ->
                        val hasSaved = calendarNotesByKey.containsKey(BibleCalendarNoteEntity.chapterKey(unit.fullLabel))
                        FilterChip(
                            selected = activeTargetLabel == unit.fullLabel,
                            onClick = { activeTargetLabel = unit.fullLabel },
                            label = {
                                Text(
                                    text = if (hasSaved) "${unit.shortChipLabel} ✓" else unit.shortChipLabel,
                                    fontSize = 12.sp,
                                    fontWeight = FontWeight.SemiBold
                                )
                            },
                            modifier = Modifier.testTag("dialog_target_chapter_${unit.keySuffix}")
                        )
                    }

                    val hasDateSaved = calendarNotesByKey.containsKey(BibleCalendarNoteEntity.dateKey(request.dateIso))
                    FilterChip(
                        selected = activeTargetLabel.isBlank(),
                        onClick = { activeTargetLabel = "" },
                        label = {
                            Text(
                                text = if (hasDateSaved) "Date (${request.dateIso}) ✓" else "Date (${request.dateIso})",
                                fontSize = 12.sp,
                                fontWeight = FontWeight.SemiBold
                            )
                        },
                        modifier = Modifier.testTag("dialog_target_date")
                    )
                }

                OutlinedTextField(
                    value = noteContent,
                    onValueChange = { noteContent = it },
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(min = 130.dp)
                        .testTag("bible_chapter_note_input"),
                    label = {
                        Text(
                            if (activeTargetLabel.isBlank()) {
                                "Réflexion pour le ${request.dateIso}"
                            } else {
                                "Notes sur $activeTargetLabel"
                            }
                        )
                    },
                    placeholder = {
                        Text(
                            "Versets clés, qualités de Jéhovah, leçons pratiques à appliquer…",
                            style = MaterialTheme.typography.bodySmall
                        )
                    },
                    minLines = 4,
                    maxLines = 8,
                    shape = RoundedCornerShape(10.dp)
                )

                if (calendarNotesByKey.containsKey(activeKey)) {
                    TextButton(
                        onClick = {
                            if (activeTargetLabel.isBlank()) {
                                onSaveDateNote(request.dateIso, "")
                            } else {
                                onSaveChapterNote(request.dateIso, activeTargetLabel, "")
                            }
                            noteContent = ""
                            Toast.makeText(context, "Note supprimée", Toast.LENGTH_SHORT).show()
                        },
                        modifier = Modifier.align(Alignment.End)
                    ) {
                        Icon(
                            imageVector = Icons.Default.Delete,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.error,
                            modifier = Modifier.size(16.dp)
                        )
                        Spacer(modifier = Modifier.width(4.dp))
                        Text("Supprimer cette note", color = MaterialTheme.colorScheme.error, fontSize = 12.sp)
                    }
                }
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    if (activeTargetLabel.isBlank()) {
                        onSaveDateNote(request.dateIso, noteContent)
                    } else {
                        onSaveChapterNote(request.dateIso, activeTargetLabel, noteContent)
                    }
                    Toast.makeText(context, "Note enregistrée", Toast.LENGTH_SHORT).show()
                    onDismiss()
                },
                modifier = Modifier.testTag("bible_chapter_note_save_button")
            ) {
                Text("Enregistrer")
            }
        },
        dismissButton = {
            OutlinedButton(onClick = onDismiss) {
                Text("Fermer")
            }
        }
    )
}

@Composable
private fun CalendarStatusLegendBadge(
    label: String,
    dotColor: Color,
    bgColor: Color,
    fgColor: Color
) {
    Surface(
        shape = RoundedCornerShape(10.dp),
        color = bgColor
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Box(
                modifier = Modifier
                    .size(7.dp)
                    .background(dotColor, CircleShape)
            )
            Spacer(modifier = Modifier.width(4.dp))
            Text(
                text = label,
                style = MaterialTheme.typography.labelSmall,
                fontWeight = FontWeight.Bold,
                color = fgColor
            )
        }
    }
}
