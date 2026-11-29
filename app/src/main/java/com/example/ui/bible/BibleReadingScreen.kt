package com.example.ui.bible

import android.content.Intent
import android.net.Uri
import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.GridItemSpan
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items as gridItems
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.MenuBook
import androidx.compose.material.icons.filled.Book
import androidx.compose.material.icons.filled.CalendarMonth
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Clear
import androidx.compose.material.icons.filled.CloudDone
import androidx.compose.material.icons.filled.EditNote
import androidx.compose.material.icons.filled.ExpandLess
import androidx.compose.material.icons.filled.ExpandMore
import androidx.compose.material.icons.filled.Notifications
import androidx.compose.material.icons.filled.OpenInBrowser
import androidx.compose.material.icons.filled.PictureAsPdf
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Storage
import androidx.compose.material.icons.filled.Tune
import androidx.compose.material.icons.outlined.Circle
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Checkbox
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.data.local.BibleCalendarNoteEntity
import com.example.data.local.BiblePlanDuration
import com.example.data.local.BiblePlanOrder
import com.example.data.remote.JwOrgContentService
import com.example.reminder.BibleReminderManager
import com.example.ui.adaptive.LocalAdaptiveWindowInfo
import com.example.ui.adaptive.desktopPointerHover
import com.example.ui.study.NotesExportDialog
import com.example.ui.theme.warmHeaderBackgroundBrush
import com.example.ui.theme.warmScreenBackgroundBrush

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun BibleReadingScreen(
    viewModel: BibleReadingViewModel,
    modifier: Modifier = Modifier
) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    val context = LocalContext.current
    val adaptiveInfo = LocalAdaptiveWindowInfo.current
    val reminderManager = remember { BibleReminderManager(context) }
    var showReminderDialog by remember { mutableStateOf(false) }
    var showExportDialog by remember { mutableStateOf(false) }
    var showPlanConfigDialog by remember { mutableStateOf(false) }
    var isPlanConfigExpanded by rememberSaveable { mutableStateOf(true) }
    var showBibleControls by rememberSaveable { mutableStateOf(false) }
    var itemToEditNote by remember { mutableStateOf<BibleReadingItem?>(null) }
    var showCalendarView by rememberSaveable { mutableStateOf(false) }
    var calendarTargetDateIso by rememberSaveable { mutableStateOf<String?>(null) }

    BackHandler(enabled = showCalendarView) {
        showCalendarView = false
    }

    val reminderSummaryText by produceState(
        initialValue = "Définir l'heure de lecture quotidienne (rappel exact, 1h & 30min)",
        showReminderDialog
    ) {
        value = withContext(Dispatchers.IO) {
            if (reminderManager.isReminderEnabled()) {
                val h = reminderManager.getReminderHour()
                val m = reminderManager.getReminderMinute()
                val t = BibleReminderManager.formatTimeFr(h, m)
                val tags = buildList {
                    if (reminderManager.isRemindAtExactTimeEnabled()) add("à l'heure")
                    if (reminderManager.isRemind1HourBeforeEnabled()) add("1h avant")
                    if (reminderManager.isRemind30MinBeforeEnabled()) add("30min avant")
                }.joinToString(" · ")
                if (tags.isNotEmpty()) {
                    "Lecture à $t ($tags)"
                } else {
                    "Lecture prévue à $t"
                }
            } else {
                "Définir l'heure de lecture quotidienne (rappel exact, 1h & 30min)"
            }
        }
    }

    Column(
        modifier = modifier
            .fillMaxSize()
            .background(warmScreenBackgroundBrush()),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        val activeBibleBadgeCount = remember(
            uiState.searchQuery,
            uiState.showOnlyPending,
            uiState.showOnlyNotes,
            uiState.selectedSectionId,
            showCalendarView
        ) {
            var count = 0
            if (uiState.searchQuery.isNotBlank()) count++
            if (uiState.showOnlyPending) count++
            if (uiState.showOnlyNotes) count++
            if (uiState.selectedSectionId != null) count++
            if (showCalendarView) count++
            count
        }

        // En-tête minimaliste : progression & accès en 1 clic aux paramètres du plan et filtres
        Surface(
            modifier = Modifier.fillMaxWidth(),
            color = MaterialTheme.colorScheme.surface,
            tonalElevation = 1.dp,
            shadowElevation = 2.dp
        ) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(warmHeaderBackgroundBrush()),
                contentAlignment = Alignment.Center
            ) {
                Column(
                    modifier = Modifier
                        .widthIn(max = 1320.dp)
                        .fillMaxWidth()
                        .padding(horizontal = 14.dp, vertical = 8.dp)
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
                        Surface(
                            shape = RoundedCornerShape(12.dp),
                            color = MaterialTheme.colorScheme.primaryContainer,
                            modifier = Modifier.size(36.dp)
                        ) {
                            Box(contentAlignment = Alignment.Center) {
                                Icon(
                                    imageVector = Icons.AutoMirrored.Filled.MenuBook,
                                    contentDescription = null,
                                    tint = MaterialTheme.colorScheme.primary,
                                    modifier = Modifier.size(20.dp)
                                )
                            }
                        }
                        Spacer(modifier = Modifier.width(10.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = "Plan de Lecture",
                                style = MaterialTheme.typography.titleLarge,
                                fontWeight = FontWeight.ExtraBold,
                                color = MaterialTheme.colorScheme.onSurface,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                                modifier = Modifier.fillMaxWidth()
                            )
                            Text(
                                text = "${uiState.planConfig.duration.shortLabelFr} · ${uiState.planConfig.order.labelFr} · ${uiState.completedCount}/${uiState.totalCount}",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                                modifier = Modifier.fillMaxWidth()
                            )
                        }
                    }

                    Spacer(modifier = Modifier.width(8.dp))

                    OutlinedButton(
                        onClick = { showBibleControls = !showBibleControls },
                        shape = RoundedCornerShape(12.dp),
                        contentPadding = PaddingValues(horizontal = 10.dp, vertical = 6.dp),
                        border = BorderStroke(
                            1.dp,
                            if (showBibleControls || activeBibleBadgeCount > 0) {
                                MaterialTheme.colorScheme.primary.copy(alpha = 0.65f)
                            } else {
                                MaterialTheme.colorScheme.outlineVariant
                            }
                        ),
                        modifier = Modifier
                            .desktopPointerHover()
                            .testTag("toggle_bible_controls_button")
                    ) {
                        Icon(
                            imageVector = Icons.Default.Tune,
                            contentDescription = if (showBibleControls) "Masquer les paramètres" else "Afficher les paramètres",
                            tint = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.size(16.dp)
                        )
                        Spacer(modifier = Modifier.width(4.dp))
                        Text(
                            text = if (showBibleControls) {
                                "Masquer"
                            } else if (activeBibleBadgeCount > 0) {
                                "Options ($activeBibleBadgeCount)"
                            } else {
                                "Options"
                            },
                            fontSize = 12.sp,
                            fontWeight = FontWeight.Bold,
                            maxLines = 1
                        )
                        Spacer(modifier = Modifier.width(2.dp))
                        Icon(
                            imageVector = if (showBibleControls) Icons.Default.ExpandLess else Icons.Default.ExpandMore,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.size(16.dp)
                        )
                    }
                }

                Spacer(modifier = Modifier.height(6.dp))

                val animatedProgress by animateFloatAsState(
                    targetValue = (uiState.progressPercent / 100f).coerceIn(0f, 1f),
                    animationSpec = tween(durationMillis = 450, easing = FastOutSlowInEasing),
                    label = "bible_progress_bar"
                )
                LinearProgressIndicator(
                    progress = { animatedProgress },
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(4.dp)
                        .clip(RoundedCornerShape(2.dp)),
                    color = MaterialTheme.colorScheme.primary,
                    trackColor = MaterialTheme.colorScheme.surfaceVariant
                )

                AnimatedVisibility(
                    visible = showBibleControls,
                    enter = fadeIn(tween(200)) + expandVertically(),
                    exit = fadeOut(tween(180)) + shrinkVertically()
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(max = 420.dp)
                            .verticalScroll(rememberScrollState())
                            .padding(top = 10.dp)
                            .testTag("bible_controls_panel"),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Surface(
                                shape = RoundedCornerShape(10.dp),
                                color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.7f),
                                modifier = Modifier
                                    .weight(1f)
                                    .clickable { showPlanConfigDialog = true }
                                    .testTag("bible_plan_badge_button")
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 9.dp, vertical = 6.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Icon(
                                        imageVector = Icons.Default.Storage,
                                        contentDescription = "Plan enregistré localement dans Room",
                                        tint = MaterialTheme.colorScheme.primary,
                                        modifier = Modifier.size(13.dp)
                                    )
                                    Spacer(modifier = Modifier.width(6.dp))
                                    Text(
                                        text = "${uiState.totalCount} portions · Fin estimée : ${uiState.evolutionStats.estimatedEndDateStr}",
                                        style = MaterialTheme.typography.labelSmall,
                                        fontWeight = FontWeight.SemiBold,
                                        color = MaterialTheme.colorScheme.primary,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }
                            }

                            Spacer(modifier = Modifier.width(6.dp))

                            IconButton(
                                onClick = { showExportDialog = true },
                                modifier = Modifier.testTag("open_notes_export_button")
                            ) {
                                Icon(
                                    imageVector = Icons.Default.PictureAsPdf,
                                    contentDescription = "Exporter mes notes en PDF ou Texte",
                                    tint = MaterialTheme.colorScheme.primary
                                )
                            }

                            IconButton(
                                onClick = { showReminderDialog = true },
                                modifier = Modifier.testTag("open_reminder_dialog_button")
                            ) {
                                Icon(
                                    imageVector = Icons.Default.Notifications,
                                    contentDescription = "Configurer les rappels quotidiens",
                                    tint = MaterialTheme.colorScheme.primary
                                )
                            }
                        }

                        // Panneau de configuration directe du plan (durée : 6 mois, 1 an, 18 mois, 2 ans ; méthode : chronologique, thématique, etc.)
                        BiblePlanInlineConfigCard(
                            currentDuration = uiState.planConfig.duration,
                            currentOrder = uiState.planConfig.order,
                            expanded = isPlanConfigExpanded,
                            onToggleExpanded = { isPlanConfigExpanded = !isPlanConfigExpanded },
                            onSelectDuration = { selectedDur ->
                                viewModel.updatePlanDuration(selectedDur)
                            },
                            onSelectOrder = { selectedOrder ->
                                viewModel.updatePlanOrder(selectedOrder)
                            },
                            onOpenAdvancedDialog = { showPlanConfigDialog = true }
                        )

                        Surface(
                            shape = RoundedCornerShape(10.dp),
                            color = if (reminderManager.isReminderEnabled()) {
                                MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.45f)
                            } else {
                                MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.45f)
                            },
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable { showReminderDialog = true }
                                .testTag("bible_daily_time_shortcut_card")
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 7.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.weight(1f)) {
                                    Icon(
                                        imageVector = Icons.Default.Notifications,
                                        contentDescription = null,
                                        tint = MaterialTheme.colorScheme.primary,
                                        modifier = Modifier.size(15.dp)
                                    )
                                    Spacer(modifier = Modifier.width(6.dp))
                                    Text(
                                        text = reminderSummaryText,
                                        style = MaterialTheme.typography.labelSmall,
                                        fontWeight = FontWeight.SemiBold,
                                        color = MaterialTheme.colorScheme.onSurface,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }
                                Spacer(modifier = Modifier.width(8.dp))
                                Text(
                                    text = "Heure",
                                    style = MaterialTheme.typography.labelSmall,
                                    fontWeight = FontWeight.Bold,
                                    color = MaterialTheme.colorScheme.primary
                                )
                            }
                        }

                        // Bascule rapide entre Liste de lecture et Calendrier interactif
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            FilterChip(
                                selected = !showCalendarView,
                                onClick = { showCalendarView = false },
                                label = { Text("Liste", fontWeight = FontWeight.SemiBold) },
                                leadingIcon = {
                                    Icon(
                                        imageVector = Icons.AutoMirrored.Filled.MenuBook,
                                        contentDescription = null,
                                        modifier = Modifier.size(16.dp)
                                    )
                                },
                                modifier = Modifier
                                    .weight(1f)
                                    .desktopPointerHover()
                                    .testTag("bible_mode_list_chip")
                            )

                            FilterChip(
                                selected = showCalendarView,
                                onClick = { showCalendarView = true },
                                label = { Text("Calendrier", fontWeight = FontWeight.SemiBold) },
                                leadingIcon = {
                                    Icon(
                                        imageVector = Icons.Default.CalendarMonth,
                                        contentDescription = null,
                                        modifier = Modifier.size(16.dp)
                                    )
                                },
                                modifier = Modifier
                                    .weight(1f)
                                    .desktopPointerHover()
                                    .testTag("bible_mode_calendar_chip")
                            )
                        }

                        if (!showCalendarView) {
                            OutlinedTextField(
                                value = uiState.searchQuery,
                                onValueChange = { viewModel.onSearchQueryChanged(it) },
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .testTag("bible_search_input"),
                                placeholder = { Text("Rechercher un livre, chapitre (ex : Genèse 12) ou note…", style = MaterialTheme.typography.bodyMedium) },
                                leadingIcon = {
                                    Icon(
                                        imageVector = Icons.Default.Search,
                                        contentDescription = "Rechercher dans le plan de lecture",
                                        tint = MaterialTheme.colorScheme.primary
                                    )
                                },
                                trailingIcon = {
                                    if (uiState.searchQuery.isNotEmpty()) {
                                        IconButton(onClick = { viewModel.onSearchQueryChanged("") }) {
                                            Icon(
                                                imageVector = Icons.Default.Clear,
                                                contentDescription = "Effacer la recherche",
                                                tint = MaterialTheme.colorScheme.onSurfaceVariant
                                            )
                                        }
                                    }
                                },
                                singleLine = true,
                                shape = RoundedCornerShape(12.dp)
                            )

                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                FilterChip(
                                    selected = uiState.showOnlyPending,
                                    onClick = { viewModel.toggleShowOnlyPending() },
                                    label = { Text("À lire", fontSize = 12.sp) },
                                    leadingIcon = {
                                        if (uiState.showOnlyPending) {
                                            Icon(
                                                imageVector = Icons.Default.Check,
                                                contentDescription = null,
                                                modifier = Modifier.size(16.dp)
                                            )
                                        }
                                    },
                                    modifier = Modifier.testTag("filter_pending_chip")
                                )

                                FilterChip(
                                    selected = uiState.showOnlyNotes,
                                    onClick = { viewModel.toggleShowOnlyNotes() },
                                    label = {
                                        Text(
                                            if (uiState.notesCount > 0) "Notes (${uiState.notesCount})" else "Notes",
                                            fontSize = 12.sp
                                        )
                                    },
                                    leadingIcon = {
                                        Icon(
                                            imageVector = Icons.Default.EditNote,
                                            contentDescription = null,
                                            modifier = Modifier.size(16.dp)
                                        )
                                    },
                                    modifier = Modifier.testTag("filter_notes_chip")
                                )

                                Spacer(modifier = Modifier.weight(1f))

                                Text(
                                    text = "${uiState.items.size} affichés",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }

                            val sections = listOf(
                                null to "Toutes",
                                1 to "Écrits de Moïse",
                                2 to "Terre promise",
                                3 to "Rois d'Israël",
                                4 to "Retour d'exil",
                                5 to "Chants & Sagesse",
                                6 to "Prophètes",
                                7 to "Vie de Jésus",
                                8 to "Assemblée chrétienne",
                                9 to "Lettres de Paul",
                                10 to "Autres apôtres"
                            )

                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .horizontalScroll(rememberScrollState()),
                                horizontalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                sections.forEach { (secId, label) ->
                                    val isSelected = uiState.selectedSectionId == secId
                                    FilterChip(
                                        selected = isSelected,
                                        onClick = { viewModel.onSectionSelected(if (isSelected) null else secId) },
                                        label = { Text(label, fontSize = 12.sp) },
                                        colors = FilterChipDefaults.filterChipColors(
                                            selectedContainerColor = MaterialTheme.colorScheme.primary,
                                            selectedLabelColor = MaterialTheme.colorScheme.onPrimary
                                        )
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }
        }

        if (uiState.isLoading) {
            Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                CircularProgressIndicator()
            }
        } else if (showCalendarView) {
            BibleReadingCalendarComponent(
                uiState = uiState,
                initialSelectedDateIso = calendarTargetDateIso,
                onToggleReadingCompleted = { item ->
                    viewModel.toggleReadingCompleted(item)
                },
                onToggleChapterCompleted = { item, suffix ->
                    viewModel.toggleChapterCompleted(item, suffix)
                },
                onMarkAllForDay = { dayItems, done ->
                    viewModel.markAllReadingsForDay(dayItems, done)
                },
                onOpenNoteEditor = { itemToEditNote = it },
                onSaveDateNote = { dateIso, content ->
                    viewModel.saveDateNote(dateIso, content)
                },
                onSaveChapterNote = { dateIso, chapterLabel, content ->
                    viewModel.saveChapterNote(dateIso, chapterLabel, content)
                },
                onOpenJwOrg = { item ->
                    val query = "${item.displayBook} ${item.displayChapters}"
                    val url = JwOrgContentService.buildSearchUrl(query)
                    val intent = Intent(Intent.ACTION_VIEW, Uri.parse(url))
                    try {
                        context.startActivity(intent)
                    } catch (_: Exception) {}
                },
                modifier = Modifier.weight(1f)
            )
        } else {
        Spacer(modifier = Modifier.height(4.dp))

        // Liste des chapitres quotidiens consultable entièrement hors connexion
        if (uiState.items.isEmpty()) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(32.dp),
                contentAlignment = Alignment.Center
            ) {
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    Icon(
                        imageVector = Icons.Default.Book,
                        contentDescription = null,
                        modifier = Modifier.size(48.dp),
                        tint = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Spacer(modifier = Modifier.height(8.dp))
                    Text(
                        text = "Aucune lecture trouvée",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    Text(
                        text = "Modifiez vos filtres ou votre recherche pour afficher d'autres chapitres.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
        } else if (adaptiveInfo.widthDp >= 720) {
            LazyVerticalGrid(
                columns = GridCells.Adaptive(minSize = 350.dp),
                modifier = Modifier
                    .widthIn(max = 1320.dp)
                    .fillMaxSize()
                    .testTag("bible_reading_list"),
                contentPadding = PaddingValues(horizontal = 16.dp, vertical = 8.dp),
                horizontalArrangement = Arrangement.spacedBy(10.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                item(span = { GridItemSpan(maxLineSpan) }) {
                    BibleWeeklyCalendarStrip(
                        allEnrichedItems = uiState.allEnrichedItems,
                        checkedChapterKeys = uiState.checkedChapterKeys,
                        calendarNotesByKey = uiState.calendarNotesByKey,
                        onOpenFullCalendarForDate = { clickedIso ->
                            calendarTargetDateIso = clickedIso
                            showCalendarView = true
                        },
                        onToggleReadingCompleted = { viewModel.toggleReadingCompleted(it) }
                    )
                }
                gridItems(
                    items = uiState.items,
                    key = { it.portionKey }
                ) { item ->
                    DailyReadingCard(
                        item = item,
                        checkedChapterKeys = uiState.checkedChapterKeys,
                        calendarNotesByKey = uiState.calendarNotesByKey,
                        onToggleChapterCompleted = { suffix ->
                            viewModel.toggleChapterCompleted(item, suffix)
                        },
                        onToggleCompleted = {
                            val wasCompleted = item.isCompletedForPlan
                            viewModel.toggleReadingCompleted(item)
                            if (!wasCompleted && item.entity.notes.isNullOrBlank()) {
                                itemToEditNote = item
                            }
                        },
                        onOpenNoteEditor = {
                            itemToEditNote = item
                        },
                        onOpenJwOrg = {
                            val query = "${item.displayBook} ${item.displayChapters}"
                            val url = JwOrgContentService.buildSearchUrl(query)
                            val intent = Intent(Intent.ACTION_VIEW, Uri.parse(url))
                            try {
                                context.startActivity(intent)
                            } catch (_: Exception) {}
                        }
                    )
                }
            }
        } else {
            LazyColumn(
                modifier = Modifier
                    .widthIn(max = 760.dp)
                    .fillMaxSize()
                    .testTag("bible_reading_list"),
                contentPadding = PaddingValues(horizontal = 16.dp, vertical = 8.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                item {
                    BibleWeeklyCalendarStrip(
                        allEnrichedItems = uiState.allEnrichedItems,
                        checkedChapterKeys = uiState.checkedChapterKeys,
                        calendarNotesByKey = uiState.calendarNotesByKey,
                        onOpenFullCalendarForDate = { clickedIso ->
                            calendarTargetDateIso = clickedIso
                            showCalendarView = true
                        },
                        onToggleReadingCompleted = { viewModel.toggleReadingCompleted(it) }
                    )
                }
                items(
                    items = uiState.items,
                    key = { it.portionKey }
                ) { item ->
                    DailyReadingCard(
                        item = item,
                        checkedChapterKeys = uiState.checkedChapterKeys,
                        calendarNotesByKey = uiState.calendarNotesByKey,
                        onToggleChapterCompleted = { suffix ->
                            viewModel.toggleChapterCompleted(item, suffix)
                        },
                        onToggleCompleted = {
                            val wasCompleted = item.isCompletedForPlan
                            viewModel.toggleReadingCompleted(item)
                            if (!wasCompleted && item.entity.notes.isNullOrBlank()) {
                                itemToEditNote = item
                            }
                        },
                        onOpenNoteEditor = {
                            itemToEditNote = item
                        },
                        onOpenJwOrg = {
                            val query = "${item.displayBook} ${item.displayChapters}"
                            val url = JwOrgContentService.buildSearchUrl(query)
                            val intent = Intent(Intent.ACTION_VIEW, Uri.parse(url))
                            try {
                                context.startActivity(intent)
                            } catch (_: Exception) {}
                        }
                    )
                }
            }
        }
        }

        BibleReminderDialog(
            isOpen = showReminderDialog,
            onClose = { showReminderDialog = false }
        )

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

        itemToEditNote?.let { item ->
            ReadingNoteDialog(
                item = item,
                onDismiss = { itemToEditNote = null },
                onSaveNotes = { newNotes ->
                    viewModel.updateReadingNotes(item.entity.id, newNotes)
                    itemToEditNote = null
                }
            )
        }

        if (showPlanConfigDialog) {
            BiblePlanConfigDialog(
                currentDuration = uiState.planConfig.duration,
                currentOrder = uiState.planConfig.order,
                onDismiss = { showPlanConfigDialog = false },
                onApplyPlan = { duration, order, startToday ->
                    viewModel.updateBiblePlan(duration, order, startToday)
                    showPlanConfigDialog = false
                }
            )
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun DailyReadingCard(
    item: BibleReadingItem,
    onToggleCompleted: () -> Unit,
    onOpenNoteEditor: () -> Unit,
    onOpenJwOrg: () -> Unit,
    modifier: Modifier = Modifier,
    checkedChapterKeys: Set<String> = emptySet(),
    calendarNotesByKey: Map<String, BibleCalendarNoteEntity> = emptyMap(),
    onToggleChapterCompleted: ((String) -> Unit)? = null
) {
    val isCompleted = item.isCompletedForPlan
    val chapters = remember(item.displayBook, item.displayChapters) {
        BibleCalendarHelper.extractChapters(item.displayBook, item.displayChapters)
    }
    val chapterNotesForCard = remember(chapters, calendarNotesByKey) {
        chapters.mapNotNull { ch ->
            calendarNotesByKey[BibleCalendarNoteEntity.chapterKey(ch.fullLabel)]
        }
    }
    val hasNotes = !item.entity.notes.isNullOrBlank() || chapterNotesForCard.isNotEmpty()

    Card(
        modifier = modifier
            .fillMaxWidth()
            .desktopPointerHover()
            .testTag("reading_item_${item.portionKey}")
            .clickable { onToggleCompleted() },
        shape = RoundedCornerShape(12.dp),
        colors = CardDefaults.cardColors(
            containerColor = if (isCompleted) {
                MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.55f)
            } else {
                MaterialTheme.colorScheme.surface
            }
        ),
        elevation = CardDefaults.cardElevation(defaultElevation = if (isCompleted) 0.dp else 1.dp)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(12.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically
            ) {
                // Case à cocher tactile >= 48dp
                IconButton(
                    onClick = onToggleCompleted,
                    modifier = Modifier
                        .size(48.dp)
                        .testTag("reading_checkbox_${item.portionKey}")
                ) {
                    if (isCompleted) {
                        Icon(
                            imageVector = Icons.Default.CheckCircle,
                            contentDescription = "Complété",
                            tint = MaterialTheme.colorScheme.tertiary,
                            modifier = Modifier.size(26.dp)
                        )
                    } else {
                        Icon(
                            imageVector = Icons.Outlined.Circle,
                            contentDescription = "Marquer comme lu",
                            tint = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.size(26.dp)
                        )
                    }
                }

                Spacer(modifier = Modifier.width(6.dp))

                Column(modifier = Modifier.weight(1f)) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        val posText = if (item.totalPartsForEntity > 1) {
                            "Lecture #${item.planPosition} (${item.partIndex}/${item.totalPartsForEntity})"
                        } else {
                            "Lecture #${item.planPosition}"
                        }
                        Text(
                            text = posText,
                            style = MaterialTheme.typography.labelSmall,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )

                        if (item.entity.marker == "red_diamond") {
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(
                                text = "♦",
                                color = Color(0xFFDC2626),
                                fontWeight = FontWeight.Bold,
                                fontSize = 14.sp
                            )
                        } else if (item.entity.marker == "blue_circle") {
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(
                                text = "●",
                                color = Color(0xFF2563EB),
                                fontWeight = FontWeight.Bold,
                                fontSize = 14.sp
                            )
                        }

                        if (item.dayStatus == ReadingDayStatus.TODAY) {
                            Spacer(modifier = Modifier.width(6.dp))
                            Surface(
                                shape = RoundedCornerShape(4.dp),
                                color = MaterialTheme.colorScheme.primaryContainer
                            ) {
                                Text(
                                    text = "Aujourd'hui",
                                    modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp),
                                    style = MaterialTheme.typography.labelSmall,
                                    fontWeight = FontWeight.Bold,
                                    color = MaterialTheme.colorScheme.onPrimaryContainer
                                )
                            }
                        } else if (item.dayStatus == ReadingDayStatus.MISSED) {
                            Spacer(modifier = Modifier.width(6.dp))
                            Surface(
                                shape = RoundedCornerShape(4.dp),
                                color = MaterialTheme.colorScheme.errorContainer
                            ) {
                                Text(
                                    text = "Manqué",
                                    modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp),
                                    style = MaterialTheme.typography.labelSmall,
                                    fontWeight = FontWeight.Bold,
                                    color = MaterialTheme.colorScheme.onErrorContainer
                                )
                            }
                        }
                    }

                    Spacer(modifier = Modifier.height(2.dp))

                    Text(
                        text = "${item.displayBook} ${item.displayChapters}",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold,
                        textDecoration = if (isCompleted) TextDecoration.LineThrough else TextDecoration.None,
                        color = if (isCompleted) MaterialTheme.colorScheme.onSurfaceVariant else MaterialTheme.colorScheme.onSurface,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )

                    Spacer(modifier = Modifier.height(4.dp))

                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Text(
                            text = item.scheduledDateStr,
                            style = MaterialTheme.typography.bodySmall,
                            color = if (item.isToday) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant,
                            fontWeight = if (item.isToday) FontWeight.SemiBold else FontWeight.Normal
                        )

                        Text(
                            text = "•",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )

                        Text(
                            text = item.themeGroupLabel,
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }

                // Bouton Notes & Réflexions
                IconButton(
                    onClick = onOpenNoteEditor,
                    modifier = Modifier
                        .size(48.dp)
                        .testTag("reading_note_button_${item.entity.id}")
                ) {
                    Icon(
                        imageVector = Icons.Default.EditNote,
                        contentDescription = "Ajouter ou modifier des notes",
                        tint = if (hasNotes) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }

                // Bouton lecture sur jw.org
                IconButton(
                    onClick = onOpenJwOrg,
                    modifier = Modifier
                        .size(48.dp)
                        .testTag("jw_search_button_${item.entity.id}")
                ) {
                    Icon(
                        imageVector = Icons.Default.OpenInBrowser,
                        contentDescription = "Lire sur jw.org",
                        tint = MaterialTheme.colorScheme.primary
                    )
                }
            }

            if (onToggleChapterCompleted != null && chapters.size > 1) {
                Spacer(modifier = Modifier.height(6.dp))
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    chapters.forEach { chapter ->
                        val chapterDone = BibleCalendarHelper.isChapterChecked(
                            item = item,
                            chapterKeySuffix = chapter.keySuffix,
                            checkedChapterKeys = checkedChapterKeys
                        )
                        FilterChip(
                            selected = chapterDone,
                            onClick = { onToggleChapterCompleted(chapter.keySuffix) },
                            label = {
                                Text(
                                    text = chapter.shortChipLabel,
                                    fontSize = 11.sp,
                                    fontWeight = FontWeight.SemiBold
                                )
                            },
                            leadingIcon = {
                                Icon(
                                    imageVector = if (chapterDone) Icons.Default.Check else Icons.Outlined.Circle,
                                    contentDescription = null,
                                    modifier = Modifier.size(14.dp)
                                )
                            },
                            colors = FilterChipDefaults.filterChipColors(
                                selectedContainerColor = MaterialTheme.colorScheme.tertiaryContainer,
                                selectedLabelColor = MaterialTheme.colorScheme.onTertiaryContainer,
                                selectedLeadingIconColor = MaterialTheme.colorScheme.tertiary
                            ),
                            modifier = Modifier
                                .desktopPointerHover()
                                .testTag("daily_card_chapter_chip_${item.portionKey}_${chapter.keySuffix}")
                        )
                    }
                }
            }

            if (!item.entity.notes.isNullOrBlank()) {
                Spacer(modifier = Modifier.height(8.dp))
                Surface(
                    shape = RoundedCornerShape(8.dp),
                    color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.7f),
                    modifier = Modifier
                        .fillMaxWidth()
                        .clickable { onOpenNoteEditor() }
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                        verticalAlignment = Alignment.Top
                    ) {
                        Text(text = "📝 ", fontSize = 12.sp)
                        Text(
                            text = item.entity.notes ?: "",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            maxLines = 2,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }
            }

            if (chapterNotesForCard.isNotEmpty()) {
                Spacer(modifier = Modifier.height(6.dp))
                Surface(
                    shape = RoundedCornerShape(8.dp),
                    color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.35f),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                        verticalArrangement = Arrangement.spacedBy(2.dp)
                    ) {
                        chapterNotesForCard.take(2).forEach { note ->
                            Text(
                                text = "• ${note.chapterLabel} : ${note.content}",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurface,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun ReadingNoteDialog(
    item: BibleReadingItem,
    onDismiss: () -> Unit,
    onSaveNotes: (String) -> Unit
) {
    var notesText by remember(item.entity.notes) { mutableStateOf(item.entity.notes ?: "") }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = {
            Text(
                text = "Notes & Réflexions",
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold
            )
        },
        text = {
            Column(modifier = Modifier.fillMaxWidth()) {
                Text(
                    text = "${item.displayBook} ${item.displayChapters}",
                    style = MaterialTheme.typography.bodyMedium,
                    fontWeight = FontWeight.SemiBold,
                    color = MaterialTheme.colorScheme.primary
                )
                Text(
                    text = "Vos notes sont sauvegardées localement dans la base Room et exportables en PDF/Texte :",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.padding(vertical = 6.dp)
                )

                OutlinedTextField(
                    value = notesText,
                    onValueChange = { notesText = it },
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(140.dp)
                        .testTag("reading_note_input"),
                    placeholder = {
                        Text(
                            "Ex : Ce passage m'enseigne la patience envers autrui...",
                            style = MaterialTheme.typography.bodySmall
                        )
                    },
                    shape = RoundedCornerShape(8.dp)
                )

                if (notesText.isNotBlank()) {
                    TextButton(
                        onClick = { notesText = "" },
                        modifier = Modifier.align(Alignment.End)
                    ) {
                        Text("Effacer la note", color = MaterialTheme.colorScheme.error, fontSize = 12.sp)
                    }
                }
            }
        },
        confirmButton = {
            Button(
                onClick = { onSaveNotes(notesText.trim()) },
                modifier = Modifier.testTag("save_reading_note_button")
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
private fun BiblePlanInlineConfigCard(
    currentDuration: BiblePlanDuration,
    currentOrder: BiblePlanOrder,
    expanded: Boolean,
    onToggleExpanded: () -> Unit,
    onSelectDuration: (BiblePlanDuration) -> Unit,
    onSelectOrder: (BiblePlanOrder) -> Unit,
    onOpenAdvancedDialog: () -> Unit
) {
    val orderedMethods = remember {
        listOf(
            BiblePlanOrder.CHRONOLOGICAL,
            BiblePlanOrder.THEMATIC,
            BiblePlanOrder.CANONICAL,
            BiblePlanOrder.BALANCED_MIX
        )
    }

    Surface(
        shape = RoundedCornerShape(12.dp),
        color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.55f),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
        modifier = Modifier
            .fillMaxWidth()
            .testTag("open_bible_plan_selector_card")
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 12.dp, vertical = 8.dp),
            verticalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(
                    modifier = Modifier
                        .weight(1f)
                        .clip(RoundedCornerShape(8.dp))
                        .clickable { onToggleExpanded() }
                ) {
                    Text(
                        text = "Configuration du plan · ${currentDuration.labelFr} · ${currentOrder.labelFr}",
                        style = MaterialTheme.typography.labelLarge,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.onSurface,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Text(
                        text = currentDuration.paceHintFr,
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }

                Spacer(modifier = Modifier.width(6.dp))

                Row(verticalAlignment = Alignment.CenterVertically) {
                    OutlinedButton(
                        onClick = onOpenAdvancedDialog,
                        shape = RoundedCornerShape(10.dp),
                        contentPadding = PaddingValues(horizontal = 10.dp, vertical = 4.dp),
                        modifier = Modifier.testTag("change_bible_plan_button")
                    ) {
                        Icon(Icons.Default.Tune, contentDescription = null, modifier = Modifier.size(15.dp))
                        Spacer(modifier = Modifier.width(4.dp))
                        Text("Options", fontSize = 12.sp, fontWeight = FontWeight.Bold)
                    }

                    IconButton(
                        onClick = onToggleExpanded,
                        modifier = Modifier.testTag("toggle_bible_plan_config_button")
                    ) {
                        Icon(
                            imageVector = if (expanded) Icons.Default.ExpandLess else Icons.Default.ExpandMore,
                            contentDescription = if (expanded) "Masquer la configuration du plan" else "Afficher la configuration du plan",
                            tint = MaterialTheme.colorScheme.primary
                        )
                    }
                }
            }

            AnimatedVisibility(
                visible = expanded,
                enter = fadeIn(tween(200)) + expandVertically(),
                exit = fadeOut(tween(180)) + shrinkVertically()
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("bible_plan_inline_options"),
                    verticalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .horizontalScroll(rememberScrollState()),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Text(
                            text = "Durée :",
                            style = MaterialTheme.typography.labelSmall,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        BiblePlanDuration.entries.forEach { dur ->
                            val selected = currentDuration == dur
                            FilterChip(
                                selected = selected,
                                onClick = { onSelectDuration(dur) },
                                label = {
                                    Text(
                                        text = dur.labelFr,
                                        fontSize = 12.sp,
                                        fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium
                                    )
                                },
                                leadingIcon = if (selected) {
                                    {
                                        Icon(
                                            imageVector = Icons.Default.Check,
                                            contentDescription = null,
                                            modifier = Modifier.size(14.dp)
                                        )
                                    }
                                } else null,
                                colors = FilterChipDefaults.filterChipColors(
                                    selectedContainerColor = MaterialTheme.colorScheme.primaryContainer,
                                    selectedLabelColor = MaterialTheme.colorScheme.onPrimaryContainer,
                                    selectedLeadingIconColor = MaterialTheme.colorScheme.primary
                                ),
                                modifier = Modifier
                                    .desktopPointerHover()
                                    .testTag("inline_plan_duration_${dur.code}")
                            )
                        }
                    }

                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .horizontalScroll(rememberScrollState()),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Text(
                            text = "Méthode :",
                            style = MaterialTheme.typography.labelSmall,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        orderedMethods.forEach { order ->
                            val selected = currentOrder == order
                            FilterChip(
                                selected = selected,
                                onClick = { onSelectOrder(order) },
                                label = {
                                    Text(
                                        text = order.labelFr,
                                        fontSize = 12.sp,
                                        fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium
                                    )
                                },
                                leadingIcon = if (selected) {
                                    {
                                        Icon(
                                            imageVector = Icons.Default.Check,
                                            contentDescription = null,
                                            modifier = Modifier.size(14.dp)
                                        )
                                    }
                                } else null,
                                colors = FilterChipDefaults.filterChipColors(
                                    selectedContainerColor = MaterialTheme.colorScheme.secondaryContainer,
                                    selectedLabelColor = MaterialTheme.colorScheme.onSecondaryContainer,
                                    selectedLeadingIconColor = MaterialTheme.colorScheme.secondary
                                ),
                                modifier = Modifier
                                    .desktopPointerHover()
                                    .testTag("inline_plan_order_${order.code}")
                            )
                        }
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun BiblePlanConfigDialog(
    currentDuration: BiblePlanDuration,
    currentOrder: BiblePlanOrder,
    onDismiss: () -> Unit,
    onApplyPlan: (BiblePlanDuration, BiblePlanOrder, Boolean) -> Unit
) {
    var selectedDuration by remember(currentDuration) { mutableStateOf(currentDuration) }
    var selectedOrder by remember(currentOrder) { mutableStateOf(currentOrder) }
    var startFromToday by remember { mutableStateOf(false) }

    val orderedMethods = remember {
        listOf(
            BiblePlanOrder.CHRONOLOGICAL,
            BiblePlanOrder.THEMATIC,
            BiblePlanOrder.CANONICAL,
            BiblePlanOrder.BALANCED_MIX
        )
    }

    AlertDialog(
        onDismissRequest = onDismiss,
        modifier = Modifier
            .widthIn(max = 600.dp)
            .testTag("bible_plan_config_dialog"),
        icon = {
            Icon(
                imageVector = Icons.Default.CalendarMonth,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.primary,
                modifier = Modifier.size(30.dp)
            )
        },
        title = {
            Text(
                text = "Configurer le plan biblique",
                style = MaterialTheme.typography.titleLarge,
                fontWeight = FontWeight.Bold
            )
        },
        text = {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(max = 440.dp)
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Text(
                    text = "Lisez toute la Bible à votre rythme sans perdre vos coches ni vos notes.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )

                Text(
                    text = "1. Durée totale du plan",
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.Bold
                )

                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    BiblePlanDuration.entries.forEach { dur ->
                        FilterChip(
                            selected = selectedDuration == dur,
                            onClick = { selectedDuration = dur },
                            label = { Text(dur.labelFr, fontWeight = FontWeight.SemiBold) },
                            modifier = Modifier.testTag("plan_duration_${dur.code}")
                        )
                    }
                }

                Surface(
                    shape = RoundedCornerShape(10.dp),
                    color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.4f),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text(
                        text = selectedDuration.paceHintFr,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurface,
                        fontWeight = FontWeight.Medium,
                        modifier = Modifier.padding(10.dp)
                    )
                }

                Text(
                    text = "2. Méthode de lecture",
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.Bold
                )

                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    orderedMethods.forEach { order ->
                        val active = selectedOrder == order
                        Card(
                            shape = RoundedCornerShape(12.dp),
                            colors = CardDefaults.cardColors(
                                containerColor = if (active) {
                                    MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.65f)
                                } else {
                                    MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.45f)
                                }
                            ),
                            border = BorderStroke(
                                width = if (active) 1.5.dp else 1.dp,
                                color = if (active) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outlineVariant
                            ),
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable { selectedOrder = order }
                                .testTag("plan_order_${order.code}")
                        ) {
                            Column(modifier = Modifier.padding(10.dp)) {
                                Text(
                                    text = order.labelFr,
                                    style = MaterialTheme.typography.bodyMedium,
                                    fontWeight = FontWeight.Bold
                                )
                                Text(
                                    text = order.descriptionFr,
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }
                    }
                }

                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clickable { startFromToday = !startFromToday },
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Checkbox(
                        checked = startFromToday,
                        onCheckedChange = { startFromToday = it }
                    )
                    Text(
                        text = "Recalculer le calendrier à partir d'aujourd'hui",
                        style = MaterialTheme.typography.bodySmall
                    )
                }
            }
        },
        confirmButton = {
            Button(
                onClick = { onApplyPlan(selectedDuration, selectedOrder, startFromToday) },
                modifier = Modifier.testTag("apply_bible_plan_button")
            ) {
                Text("Appliquer ce plan")
            }
        },
        dismissButton = {
            OutlinedButton(onClick = onDismiss) {
                Text("Annuler")
            }
        }
    )
}

