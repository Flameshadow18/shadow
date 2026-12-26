package com.example.ui.bible

import androidx.activity.compose.BackHandler
import com.example.ui.common.InAppLinkBrowserDialog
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
import androidx.compose.material.icons.filled.AutoStories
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
import com.example.i18n.AppLanguage
import com.example.i18n.BibleLocalization
import com.example.i18n.L
import com.example.i18n.LocalAppLanguage
import com.example.i18n.txt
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
    childrenAges: List<Int> = emptyList(),
    userProfile: com.example.data.remote.UserProfileDoc? = null,
    modifier: Modifier = Modifier
) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    val storyModeState by viewModel.storyModeState.collectAsStateWithLifecycle()
    val context = LocalContext.current
    val appLanguage = LocalAppLanguage.current
    val adaptiveInfo = LocalAdaptiveWindowInfo.current
    val reminderManager = remember { BibleReminderManager(context) }
    var showReminderDialog by remember { mutableStateOf(false) }
    var showExportDialog by remember { mutableStateOf(false) }
    var showPlanConfigDialog by remember { mutableStateOf(false) }
    var isPlanConfigExpanded by rememberSaveable { mutableStateOf(true) }
    var showBibleControls by rememberSaveable { mutableStateOf(false) }
    var itemToEditNote by remember { mutableStateOf<BibleReadingItem?>(null) }
    var showCalendarView by rememberSaveable { mutableStateOf(false) }
    var showStoryMode by rememberSaveable { mutableStateOf(false) }
    var showDailyTextMode by rememberSaveable { mutableStateOf(false) }
    var calendarTargetDateIso by rememberSaveable { mutableStateOf<String?>(null) }

    BackHandler(enabled = showCalendarView && !showStoryMode && !showDailyTextMode) {
        showCalendarView = false
    }
    BackHandler(enabled = showDailyTextMode) {
        showDailyTextMode = false
    }
    val isStoryReaderOpen = storyModeState.isAdaptingStory ||
        storyModeState.adaptedStory != null ||
        !storyModeState.adaptError.isNullOrBlank()
    BackHandler(enabled = showStoryMode && !isStoryReaderOpen) {
        showStoryMode = false
    }

    val defaultReminderText = L(
        "Définir l'heure de lecture quotidienne (rappel exact, 1h & 30min)",
        "Set daily reading time (exact, 1hr & 30min alerts)",
        "Definir hora de lectura diaria (aviso exacto, 1 h y 30 min)"
    )

    val reminderSummaryText by produceState(
        initialValue = defaultReminderText,
        showReminderDialog,
        appLanguage
    ) {
        value = withContext(Dispatchers.IO) {
            if (reminderManager.isReminderEnabled()) {
                val h = reminderManager.getReminderHour()
                val m = reminderManager.getReminderMinute()
                val t = BibleReminderManager.formatTime(h, m, appLanguage)
                val tags = buildList {
                    if (reminderManager.isRemindAtExactTimeEnabled()) {
                        add(txt("à l'heure", "on time", "a la hora", appLanguage))
                    }
                    if (reminderManager.isRemind1HourBeforeEnabled()) {
                        add(txt("1h avant", "1hr before", "1 h antes", appLanguage))
                    }
                    if (reminderManager.isRemind30MinBeforeEnabled()) {
                        add(txt("30min avant", "30min before", "30 min antes", appLanguage))
                    }
                }.joinToString(" · ")
                if (tags.isNotEmpty()) {
                    txt("Lecture à $t ($tags)", "Reading at $t ($tags)", "Lectura a las $t ($tags)", appLanguage)
                } else {
                    txt("Lecture prévue à $t", "Reading scheduled at $t", "Lectura prevista a las $t", appLanguage)
                }
            } else {
                txt(
                    "Définir l'heure de lecture quotidienne (rappel exact, 1h & 30min)",
                    "Set daily reading time (exact, 1hr & 30min alerts)",
                    "Definir hora de lectura diaria (aviso exacto, 1 h y 30 min)",
                    appLanguage
                )
            }
        }
    }

    var inAppBrowserTarget by remember { mutableStateOf<Pair<String, String>?>(null) }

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
                                text = L("Plan de Lecture", "Reading Plan", "Plan de Lectura"),
                                style = MaterialTheme.typography.titleLarge,
                                fontWeight = FontWeight.ExtraBold,
                                color = MaterialTheme.colorScheme.onSurface,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                                modifier = Modifier.fillMaxWidth()
                            )
                            Text(
                                text = "${uiState.planConfig.duration.localizedShortLabel(appLanguage)} · ${uiState.planConfig.order.localizedLabel(appLanguage)} · ${uiState.completedCount}/${uiState.totalCount}",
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
                            contentDescription = if (showBibleControls) {
                                L("Masquer les paramètres", "Hide settings", "Ocultar ajustes")
                            } else {
                                L("Afficher les paramètres", "Show settings", "Mostrar ajustes")
                            },
                            tint = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.size(16.dp)
                        )
                        Spacer(modifier = Modifier.width(4.dp))
                        Text(
                            text = if (showBibleControls) {
                                L("Masquer", "Hide", "Ocultar")
                            } else if (activeBibleBadgeCount > 0) {
                                L("Options ($activeBibleBadgeCount)", "Options ($activeBibleBadgeCount)", "Opciones ($activeBibleBadgeCount)")
                            } else {
                                L("Options", "Options", "Opciones")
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

                Spacer(modifier = Modifier.height(6.dp))

                // Mode principal en 1 clic : Liste | Calendrier | Histoires (IA)
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    FilterChip(
                        selected = !showCalendarView && !showStoryMode && !showDailyTextMode,
                        onClick = {
                            showStoryMode = false
                            showDailyTextMode = false
                            showCalendarView = false
                        },
                        label = {
                            Text(
                                L("Liste", "List", "Lista"),
                                fontWeight = FontWeight.SemiBold,
                                maxLines = 1
                            )
                        },
                        leadingIcon = {
                            Icon(
                                imageVector = Icons.AutoMirrored.Filled.MenuBook,
                                contentDescription = null,
                                modifier = Modifier.size(16.dp)
                            )
                        },
                        modifier = Modifier
                            .desktopPointerHover()
                            .testTag("bible_mode_list_chip")
                    )

                    FilterChip(
                        selected = showDailyTextMode,
                        onClick = {
                            showDailyTextMode = true
                            showStoryMode = false
                            showCalendarView = false
                            showBibleControls = false
                        },
                        label = {
                            Text(
                                L("Texte du jour", "Daily Text", "Texto diario"),
                                fontWeight = FontWeight.Bold,
                                maxLines = 1
                            )
                        },
                        leadingIcon = {
                            Icon(
                                imageVector = Icons.Default.AutoStories,
                                contentDescription = null,
                                modifier = Modifier.size(16.dp)
                            )
                        },
                        modifier = Modifier
                            .desktopPointerHover()
                            .testTag("bible_mode_daily_text_chip")
                    )

                    FilterChip(
                        selected = showCalendarView && !showStoryMode && !showDailyTextMode,
                        onClick = {
                            showStoryMode = false
                            showDailyTextMode = false
                            showCalendarView = true
                        },
                        label = {
                            Text(
                                L("Calendrier", "Calendar", "Calendario"),
                                fontWeight = FontWeight.SemiBold,
                                maxLines = 1
                            )
                        },
                        leadingIcon = {
                            Icon(
                                imageVector = Icons.Default.CalendarMonth,
                                contentDescription = null,
                                modifier = Modifier.size(16.dp)
                            )
                        },
                        modifier = Modifier
                            .desktopPointerHover()
                            .testTag("bible_mode_calendar_chip")
                    )

                    FilterChip(
                        selected = showStoryMode,
                        onClick = {
                            showStoryMode = true
                            showDailyTextMode = false
                            showCalendarView = false
                            showBibleControls = false
                        },
                        label = {
                            Text(
                                L("Histoires (IA)", "Stories (AI)", "Historias (IA)"),
                                fontWeight = FontWeight.Bold,
                                maxLines = 1
                            )
                        },
                        leadingIcon = {
                            Icon(
                                imageVector = Icons.Default.AutoStories,
                                contentDescription = null,
                                modifier = Modifier.size(16.dp)
                            )
                        },
                        modifier = Modifier
                            .desktopPointerHover()
                            .testTag("bible_mode_stories_chip")
                    )
                }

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
                                        contentDescription = L(
                                            "Plan enregistré localement dans Room",
                                            "Plan saved locally in Room",
                                            "Plan guardado localmente en Room"
                                        ),
                                        tint = MaterialTheme.colorScheme.primary,
                                        modifier = Modifier.size(13.dp)
                                    )
                                    Spacer(modifier = Modifier.width(6.dp))
                                    Text(
                                        text = L(
                                            "${uiState.totalCount} portions · Fin estimée : ${uiState.evolutionStats.estimatedEndDateStr}",
                                            "${uiState.totalCount} portions · Est. end: ${uiState.evolutionStats.estimatedEndDateStr}",
                                            "${uiState.totalCount} porciones · Fin est.: ${uiState.evolutionStats.estimatedEndDateStr}"
                                        ),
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
                                    contentDescription = L(
                                        "Exporter mes notes en PDF ou Texte",
                                        "Export my notes to PDF or Text",
                                        "Exportar mis notas en PDF o Texto"
                                    ),
                                    tint = MaterialTheme.colorScheme.primary
                                )
                            }

                            IconButton(
                                onClick = { showReminderDialog = true },
                                modifier = Modifier.testTag("open_reminder_dialog_button")
                            ) {
                                Icon(
                                    imageVector = Icons.Default.Notifications,
                                    contentDescription = L(
                                        "Configurer les rappels quotidiens",
                                        "Configure daily reminders",
                                        "Configurar recordatorios diarios"
                                    ),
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
                                    text = L("Heure", "Time", "Hora"),
                                    style = MaterialTheme.typography.labelSmall,
                                    fontWeight = FontWeight.Bold,
                                    color = MaterialTheme.colorScheme.primary
                                )
                            }
                        }

                        if (!showCalendarView && !showStoryMode) {
                            OutlinedTextField(
                                value = uiState.searchQuery,
                                onValueChange = { viewModel.onSearchQueryChanged(it) },
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .testTag("bible_search_input"),
                                placeholder = {
                                    Text(
                                        L(
                                            "Rechercher un livre, chapitre (ex : Genèse 12) ou note…",
                                            "Search a book, chapter (e.g. Genesis 12) or note…",
                                            "Buscar un libro, capítulo (ej.: Génesis 12) o nota…"
                                        ),
                                        style = MaterialTheme.typography.bodyMedium
                                    )
                                },
                                leadingIcon = {
                                    Icon(
                                        imageVector = Icons.Default.Search,
                                        contentDescription = L(
                                            "Rechercher dans le plan de lecture",
                                            "Search in reading plan",
                                            "Buscar en el plan de lectura"
                                        ),
                                        tint = MaterialTheme.colorScheme.primary
                                    )
                                },
                                trailingIcon = {
                                    if (uiState.searchQuery.isNotEmpty()) {
                                        IconButton(onClick = { viewModel.onSearchQueryChanged("") }) {
                                            Icon(
                                                imageVector = Icons.Default.Clear,
                                                contentDescription = L(
                                                    "Effacer la recherche",
                                                    "Clear search",
                                                    "Borrar búsqueda"
                                                ),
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
                                    label = { Text(L("À lire", "To read", "Por leer"), fontSize = 12.sp) },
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
                                            if (uiState.notesCount > 0) {
                                                L("Notes (${uiState.notesCount})", "Notes (${uiState.notesCount})", "Notas (${uiState.notesCount})")
                                            } else {
                                                L("Notes", "Notes", "Notas")
                                            },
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
                                    text = L(
                                        "${uiState.items.size} affichés",
                                        "${uiState.items.size} shown",
                                        "${uiState.items.size} mostrados"
                                    ),
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }

                            val sections = listOf(
                                null to L("Toutes", "All", "Todas"),
                                1 to L("Écrits de Moïse", "Writings of Moses", "Escritos de Moisés"),
                                2 to L("Terre promise", "Promised Land", "Tierra Prometida"),
                                3 to L("Rois d'Israël", "Israel's Kings", "Reyes de Israel"),
                                4 to L("Retour d'exil", "Return From Exile", "Regreso del exilio"),
                                5 to L("Chants & Sagesse", "Songs & Wisdom", "Cánticos y Sabiduría"),
                                6 to L("Prophètes", "Prophets", "Profetas"),
                                7 to L("Vie de Jésus", "Jesus' Life", "Vida de Jesús"),
                                8 to L("Assemblée chrétienne", "Christian Congregation", "Congregación cristiana"),
                                9 to L("Lettres de Paul", "Paul's Letters", "Cartas de Pablo"),
                                10 to L("Autres apôtres", "Other Apostles", "Otros apóstoles")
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

        if (showDailyTextMode) {
            DailyTextModeView(
                userProfile = userProfile,
                childrenAges = childrenAges,
                onOpenUrl = { url, title -> inAppBrowserTarget = url to title },
                onOpenStudyBible = {
                    val url = BibleLocalization.bibleRootUrl(appLanguage)
                    val label = txt(
                        "La Bible. Traduction du monde nouveau (édition d’étude)",
                        "New World Translation (Study Edition)",
                        "Traducción del Nuevo Mundo (edición de estudio)",
                        appLanguage
                    )
                    inAppBrowserTarget = url to label
                }
            )
        } else if (showStoryMode) {
            BibleStoryModeView(
                state = storyModeState,
                childrenAges = childrenAges,
                onTopicChange = { viewModel.updateStoryTopicInput(it) },
                onPreferencesChange = { audience, tone ->
                    viewModel.updateStoryPreferences(audience, tone)
                },
                onSuggestStories = { passageOrTheme, audience ->
                    viewModel.suggestBibleStories(passageOrTheme, audience, childrenAges)
                },
                onAdaptStory = { title, ref, audience, tone, extra ->
                    viewModel.adaptBibleStory(title, ref, audience, tone, childrenAges, extra)
                },
                onCloseStoryReader = { viewModel.clearAdaptedStory() },
                onSaveStoryToNotes = { story -> viewModel.saveStoryToTodayNotes(story) },
                onOpenJwOrg = { query ->
                    val url = JwOrgContentService.buildSearchUrl(query, appLanguage)
                    inAppBrowserTarget = url to query
                },
                onOpenWol = { query ->
                    val url = JwOrgContentService.buildWolSearchUrl(query, appLanguage)
                    inAppBrowserTarget = url to "wol.jw.org · $query"
                },
                onOpenStudyBible = {
                    val url = BibleLocalization.bibleRootUrl(appLanguage)
                    val label = txt(
                        "La Bible. Traduction du monde nouveau (édition d’étude)",
                        "New World Translation (Study Edition)",
                        "Traducción del Nuevo Mundo (edición de estudio)",
                        appLanguage
                    )
                    inAppBrowserTarget = url to label
                },
                onToggleDyslexiaMode = {
                    viewModel.toggleDyslexiaMode()
                },
                onRequestSimplifiedStory = {
                    val title = storyModeState.adaptedStory?.title ?: storyModeState.adaptedStoryTitle.orEmpty()
                    val ref = storyModeState.adaptedStory?.bibleReference ?: storyModeState.adaptedStoryRef.orEmpty()
                    viewModel.adaptBibleStory(
                        title = title,
                        bibleReference = ref,
                        audience = storyModeState.selectedAudience,
                        tone = storyModeState.selectedTone,
                        childrenAges = childrenAges,
                        simplifiedForDyslexia = true
                    )
                },
                onOpenSignLanguageVideos = {
                    val url = JwOrgContentService.signLanguageUrl(appLanguage)
                    val label = txt("Vidéos LSF (jw.org)", "Sign language (jw.org)", "Vídeos en señas (jw.org)", appLanguage)
                    inAppBrowserTarget = url to label
                },
                modifier = Modifier.weight(1f)
            )
        } else if (uiState.isLoading) {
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
                    val url = JwOrgContentService.buildSearchUrl(query, appLanguage)
                    inAppBrowserTarget = url to query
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
                        text = L("Aucune lecture trouvée", "No readings found", "No se encontraron lecturas"),
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    Text(
                        text = L(
                            "Modifiez vos filtres ou votre recherche pour afficher d'autres chapitres.",
                            "Adjust your filters or search to display other chapters.",
                            "Modifica tus filtros o tu búsqueda para mostrar otros capítulos."
                        ),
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
                            val url = JwOrgContentService.buildSearchUrl(query, appLanguage)
                            inAppBrowserTarget = url to query
                        },
                        onReadAsStory = {
                            val passage = "${item.displayBook} ${item.displayChapters}"
                            showStoryMode = true
                            showCalendarView = false
                            viewModel.adaptBibleStory(
                                title = passage,
                                bibleReference = passage,
                                audience = storyModeState.selectedAudience,
                                tone = storyModeState.selectedTone,
                                childrenAges = childrenAges
                            )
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
                            val url = JwOrgContentService.buildSearchUrl(query, appLanguage)
                            inAppBrowserTarget = url to query
                        },
                        onReadAsStory = {
                            val passage = "${item.displayBook} ${item.displayChapters}"
                            showStoryMode = true
                            showCalendarView = false
                            viewModel.adaptBibleStory(
                                title = passage,
                                bibleReference = passage,
                                audience = storyModeState.selectedAudience,
                                tone = storyModeState.selectedTone,
                                childrenAges = childrenAges
                            )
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

        inAppBrowserTarget?.let { (url, title) ->
            InAppLinkBrowserDialog(
                url = url,
                title = title,
                onDismiss = { inAppBrowserTarget = null }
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
    onToggleChapterCompleted: ((String) -> Unit)? = null,
    onReadAsStory: (() -> Unit)? = null
) {
    val appLanguage = LocalAppLanguage.current
    val isCompleted = item.isCompletedForPlan
    val chapters = remember(item.canonicalBook, item.canonicalChapters, appLanguage) {
        BibleCalendarHelper.extractChapters(item.canonicalBook, item.canonicalChapters, appLanguage)
    }
    val chapterNotesForCard = remember(chapters, calendarNotesByKey) {
        chapters.mapNotNull { ch ->
            calendarNotesByKey[BibleCalendarNoteEntity.chapterKey(ch.storageFullLabel)]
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
                            contentDescription = L("Complété", "Completed", "Completado"),
                            tint = MaterialTheme.colorScheme.tertiary,
                            modifier = Modifier.size(26.dp)
                        )
                    } else {
                        Icon(
                            imageVector = Icons.Outlined.Circle,
                            contentDescription = L("Marquer comme lu", "Mark as read", "Marcar como leído"),
                            tint = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.size(26.dp)
                        )
                    }
                }

                Spacer(modifier = Modifier.width(6.dp))

                Column(modifier = Modifier.weight(1f)) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        val posText = if (item.totalPartsForEntity > 1) {
                            L(
                                "Lecture #${item.planPosition} (${item.partIndex}/${item.totalPartsForEntity})",
                                "Reading #${item.planPosition} (${item.partIndex}/${item.totalPartsForEntity})",
                                "Lectura #${item.planPosition} (${item.partIndex}/${item.totalPartsForEntity})"
                            )
                        } else {
                            L(
                                "Lecture #${item.planPosition}",
                                "Reading #${item.planPosition}",
                                "Lectura #${item.planPosition}"
                            )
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
                                    text = L("Aujourd'hui", "Today", "Hoy"),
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
                                    text = L("Manqué", "Missed", "Pendiente"),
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
                        contentDescription = L(
                            "Ajouter ou modifier des notes",
                            "Add or edit notes",
                            "Añadir o editar notas"
                        ),
                        tint = if (hasNotes) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }

                // Bouton lecture adaptée en histoire (IA)
                if (onReadAsStory != null) {
                    IconButton(
                        onClick = onReadAsStory,
                        modifier = Modifier
                            .size(48.dp)
                            .testTag("reading_story_button_${item.entity.id}")
                    ) {
                        Icon(
                            imageVector = Icons.Default.AutoStories,
                            contentDescription = L(
                                "Raconter en histoire adaptée",
                                "Read as child-friendly story",
                                "Contar como historia adaptada"
                            ),
                            tint = MaterialTheme.colorScheme.secondary
                        )
                    }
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
                        contentDescription = L("Lire sur jw.org", "Read on jw.org", "Leer en jw.org"),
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
                            val displayChLabel = chapters.firstOrNull {
                                it.storageFullLabel == note.chapterLabel
                            }?.fullLabel ?: note.chapterLabel
                            Text(
                                text = "• $displayChLabel : ${note.content}",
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
                text = L("Notes & Réflexions", "Notes & Reflections", "Notas y Reflexiones"),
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
                    text = L(
                        "Vos notes sont sauvegardées localement dans la base Room et exportables en PDF/Texte :",
                        "Your notes are saved locally in the Room database and can be exported to PDF/Text:",
                        "Tus notas se guardan localmente en la base Room y se pueden exportar a PDF/Texto:"
                    ),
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
                            L(
                                "Ex : Ce passage m'enseigne la patience envers autrui...",
                                "E.g.: This passage teaches me patience toward others...",
                                "Ej.: Este pasaje me enseña a tener paciencia con los demás..."
                            ),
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
                        Text(
                            L("Effacer la note", "Clear note", "Borrar nota"),
                            color = MaterialTheme.colorScheme.error,
                            fontSize = 12.sp
                        )
                    }
                }
            }
        },
        confirmButton = {
            Button(
                onClick = { onSaveNotes(notesText.trim()) },
                modifier = Modifier.testTag("save_reading_note_button")
            ) {
                Text(L("Enregistrer", "Save", "Guardar"))
            }
        },
        dismissButton = {
            OutlinedButton(onClick = onDismiss) {
                Text(L("Fermer", "Close", "Cerrar"))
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
    val appLanguage = LocalAppLanguage.current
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
                        text = L(
                            "Configuration du plan · ${currentDuration.localizedLabel(appLanguage)} · ${currentOrder.localizedLabel(appLanguage)}",
                            "Plan settings · ${currentDuration.localizedLabel(appLanguage)} · ${currentOrder.localizedLabel(appLanguage)}",
                            "Configuración del plan · ${currentDuration.localizedLabel(appLanguage)} · ${currentOrder.localizedLabel(appLanguage)}"
                        ),
                        style = MaterialTheme.typography.labelLarge,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.onSurface,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Text(
                        text = currentDuration.localizedPaceHint(appLanguage),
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
                        Text(L("Options", "Options", "Opciones"), fontSize = 12.sp, fontWeight = FontWeight.Bold)
                    }

                    IconButton(
                        onClick = onToggleExpanded,
                        modifier = Modifier.testTag("toggle_bible_plan_config_button")
                    ) {
                        Icon(
                            imageVector = if (expanded) Icons.Default.ExpandLess else Icons.Default.ExpandMore,
                            contentDescription = if (expanded) {
                                L(
                                    "Masquer la configuration du plan",
                                    "Hide plan settings",
                                    "Ocultar configuración del plan"
                                )
                            } else {
                                L(
                                    "Afficher la configuration du plan",
                                    "Show plan settings",
                                    "Mostrar configuración del plan"
                                )
                            },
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
                            text = L("Durée :", "Duration:", "Duración:"),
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
                                        text = dur.localizedLabel(appLanguage),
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
                            text = L("Méthode :", "Method:", "Método:"),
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
                                        text = order.localizedLabel(appLanguage),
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
    val appLanguage = LocalAppLanguage.current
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
                text = L("Configurer le plan biblique", "Configure Bible Plan", "Configurar el plan bíblico"),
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
                    text = L(
                        "Lisez toute la Bible à votre rythme sans perdre vos coches ni vos notes.",
                        "Read the entire Bible at your own pace without losing your checkmarks or notes.",
                        "Lee toda la Biblia a tu ritmo sin perder tus marcas ni tus notas."
                    ),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )

                Text(
                    text = L("1. Durée totale du plan", "1. Total plan duration", "1. Duración total del plan"),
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
                            label = { Text(dur.localizedLabel(appLanguage), fontWeight = FontWeight.SemiBold) },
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
                        text = selectedDuration.localizedPaceHint(appLanguage),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurface,
                        fontWeight = FontWeight.Medium,
                        modifier = Modifier.padding(10.dp)
                    )
                }

                Text(
                    text = L("2. Méthode de lecture", "2. Reading method", "2. Método de lectura"),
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
                                    text = order.localizedLabel(appLanguage),
                                    style = MaterialTheme.typography.bodyMedium,
                                    fontWeight = FontWeight.Bold
                                )
                                Text(
                                    text = order.localizedDescription(appLanguage),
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
                        text = L(
                            "Recalculer le calendrier à partir d'aujourd'hui",
                            "Recalculate calendar starting today",
                            "Recalcular el calendario a partir de hoy"
                        ),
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
                Text(L("Appliquer ce plan", "Apply this plan", "Aplicar este plan"))
            }
        },
        dismissButton = {
            OutlinedButton(onClick = onDismiss) {
                Text(L("Annuler", "Cancel", "Cancelar"))
            }
        }
    )
}

