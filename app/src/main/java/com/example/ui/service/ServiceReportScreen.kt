package com.example.ui.service

import android.widget.Toast
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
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
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowLeft
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material.icons.filled.AccessTime
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.CloudDone
import androidx.compose.material.icons.filled.ContentCopy
import androidx.compose.material.icons.filled.DeleteOutline
import androidx.compose.material.icons.filled.History
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Remove
import androidx.compose.material.icons.filled.Share
import androidx.compose.material.icons.filled.Tune
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.data.local.ServiceReportDraftEntity
import com.example.data.remote.ServiceActivityType
import com.example.data.remote.ServiceLogDoc
import com.example.data.remote.ServiceProfile
import com.example.i18n.L
import com.example.i18n.LocalAppLanguage
import com.example.i18n.txt
import com.example.ui.adaptive.AdaptiveWidthClass
import com.example.ui.adaptive.LocalAdaptiveWindowInfo
import com.example.ui.adaptive.desktopPointerHover
import com.example.ui.theme.warmHeaderBackgroundBrush
import com.example.ui.theme.warmScreenBackgroundBrush
import com.example.utils.NotesExportAndShareHelper
import kotlinx.coroutines.delay

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun ServiceReportScreen(
    viewModel: ServiceReportViewModel,
    modifier: Modifier = Modifier
) {
    val appLanguage = LocalAppLanguage.current
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    val context = LocalContext.current
    val adaptiveInfo = LocalAdaptiveWindowInfo.current

    var showAddHourDialog by remember { mutableStateOf(false) }
    var wasRestoredFromInterruption by remember { mutableStateOf(false) }
    var autoRestoredOnce by remember { mutableStateOf(false) }
    var showProfilePickerDialog by remember { mutableStateOf(false) }
    var showReportPreviewDialog by remember { mutableStateOf(false) }

    // Restauration automatique si l'application a été interrompue alors qu'une saisie était ouverte
    LaunchedEffect(uiState.hasLoadedDraft, uiState.activeDraft) {
        if (uiState.hasLoadedDraft && !autoRestoredOnce) {
            autoRestoredOnce = true
            val draft = uiState.activeDraft
            if (draft != null && draft.hasUserEdits && draft.isComposerOpen) {
                viewModel.selectYearMonth(draft.selectedYear, draft.selectedMonthZero)
                wasRestoredFromInterruption = true
                showAddHourDialog = true
            }
        }
    }

    LaunchedEffect(uiState.toastMessage) {
        val msg = uiState.toastMessage
        if (!msg.isNullOrBlank()) {
            Toast.makeText(context, msg, Toast.LENGTH_SHORT).show()
            viewModel.clearToast()
        }
    }

    Scaffold(
        modifier = modifier
            .fillMaxSize()
            .background(warmScreenBackgroundBrush()),
        containerColor = Color.Transparent,
        floatingActionButton = {
            FloatingActionButton(
                onClick = {
                    val draft = uiState.activeDraft
                    wasRestoredFromInterruption = draft != null && draft.hasUserEdits
                    showAddHourDialog = true
                },
                containerColor = MaterialTheme.colorScheme.primary,
                contentColor = MaterialTheme.colorScheme.onPrimary,
                modifier = Modifier
                    .desktopPointerHover()
                    .testTag("add_service_hours_fab")
            ) {
                Icon(
                    Icons.Default.Add,
                    contentDescription = L("Ajouter des heures", "Add hours", "Añadir horas")
                )
            }
        }
    ) { innerPadding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            // En-tête Service privé + sélecteur de profil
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
                            .widthIn(max = 1360.dp)
                            .fillMaxWidth()
                            .padding(horizontal = 16.dp, vertical = 12.dp)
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
                                    modifier = Modifier.size(38.dp)
                                ) {
                                    Box(contentAlignment = Alignment.Center) {
                                        Icon(
                                            imageVector = Icons.Default.AccessTime,
                                            contentDescription = null,
                                            tint = MaterialTheme.colorScheme.primary,
                                            modifier = Modifier.size(21.dp)
                                        )
                                    }
                                }
                                Spacer(modifier = Modifier.width(10.dp))
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = L("Rapport de service", "Field Service Report", "Informe de servicio"),
                                        style = MaterialTheme.typography.titleLarge,
                                        fontWeight = FontWeight.ExtraBold
                                    )
                                    Row(verticalAlignment = Alignment.CenterVertically) {
                                        Icon(
                                            imageVector = Icons.Default.Lock,
                                            contentDescription = null,
                                            tint = MaterialTheme.colorScheme.tertiary,
                                            modifier = Modifier.size(13.dp)
                                        )
                                        Spacer(modifier = Modifier.width(4.dp))
                                        Text(
                                            text = L(
                                                "Strictement privé • Visible uniquement par vous",
                                                "Strictly private • Visible only to you",
                                                "Estrictamente privado • Solo visible para ti"
                                            ),
                                            style = MaterialTheme.typography.labelSmall,
                                            color = MaterialTheme.colorScheme.tertiary,
                                            fontWeight = FontWeight.SemiBold
                                        )
                                    }
                                }
                            }

                            OutlinedButton(
                                onClick = { showProfilePickerDialog = true },
                                shape = RoundedCornerShape(10.dp),
                                contentPadding = PaddingValues(horizontal = 10.dp, vertical = 6.dp),
                                modifier = Modifier
                                    .desktopPointerHover()
                                    .testTag("service_profile_selector_button")
                            ) {
                                Icon(Icons.Default.Tune, contentDescription = null, modifier = Modifier.size(16.dp))
                                Spacer(modifier = Modifier.width(4.dp))
                                Text(L("Profil", "Profile", "Perfil"), fontSize = 12.sp, fontWeight = FontWeight.SemiBold)
                            }
                        }

                        Spacer(modifier = Modifier.height(10.dp))

                        // Sélecteur de mois + bouton partager rapport
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                IconButton(
                                    onClick = { viewModel.previousMonth() },
                                    modifier = Modifier.desktopPointerHover()
                                ) {
                                    Icon(
                                        Icons.AutoMirrored.Filled.KeyboardArrowLeft,
                                        contentDescription = L("Mois précédent", "Previous month", "Mes anterior")
                                    )
                                }
                                Text(
                                    text = uiState.monthLabelFr,
                                    style = MaterialTheme.typography.titleMedium,
                                    fontWeight = FontWeight.Bold
                                )
                                IconButton(
                                    onClick = { viewModel.nextMonth() },
                                    modifier = Modifier.desktopPointerHover()
                                ) {
                                    Icon(
                                        Icons.AutoMirrored.Filled.KeyboardArrowRight,
                                        contentDescription = L("Mois suivant", "Next month", "Mes siguiente")
                                    )
                                }
                            }

                            OutlinedButton(
                                onClick = { showReportPreviewDialog = true },
                                shape = RoundedCornerShape(10.dp),
                                contentPadding = PaddingValues(horizontal = 10.dp, vertical = 6.dp),
                                modifier = Modifier
                                    .desktopPointerHover()
                                    .testTag("share_service_report_button")
                            ) {
                                Icon(Icons.Default.Share, contentDescription = null, modifier = Modifier.size(15.dp))
                                Spacer(modifier = Modifier.width(4.dp))
                                Text(L("Envoyer", "Send", "Enviar"), fontSize = 12.sp)
                            }
                        }
                    }
                }
            }

            if (adaptiveInfo.showTwoPane) {
                // Tablette paysage / PC : Tableau de bord à gauche + Historique du mois à droite
                Row(
                    modifier = Modifier
                        .widthIn(max = 1360.dp)
                        .fillMaxSize()
                        .padding(horizontal = 16.dp, vertical = 14.dp),
                    horizontalArrangement = Arrangement.spacedBy(16.dp)
                ) {
                    LazyColumn(
                        modifier = Modifier
                            .weight(1.15f)
                            .fillMaxHeight(),
                        verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        val draft = uiState.activeDraft
                        if (!showAddHourDialog && draft != null && draft.hasUserEdits) {
                            item {
                                ServiceDraftRecoveryBanner(
                                    draft = draft,
                                    onResume = {
                                        viewModel.selectYearMonth(draft.selectedYear, draft.selectedMonthZero)
                                        wasRestoredFromInterruption = true
                                        showAddHourDialog = true
                                    },
                                    onDiscard = { viewModel.clearDraft() }
                                )
                            }
                        }
                        if (uiState.pendingSyncCount > 0) {
                            item {
                                ServicePendingSyncBanner(
                                    pendingCount = uiState.pendingSyncCount,
                                    onRetrySync = { viewModel.syncPendingReports() }
                                )
                            }
                        }
                        item {
                            ServiceMonthlyDashboardCard(
                                uiState = uiState,
                                onAddHoursClick = {
                                    wasRestoredFromInterruption = draft != null && draft.hasUserEdits
                                    showAddHourDialog = true
                                },
                                onOpenProfilePicker = { showProfilePickerDialog = true },
                                onUpdateBibleStudiesCount = { viewModel.updateBibleStudiesCount(it) },
                                onShareReportClick = { showReportPreviewDialog = true }
                            )
                        }
                        item { Spacer(modifier = Modifier.height(64.dp)) }
                    }

                    LazyColumn(
                        modifier = Modifier
                            .weight(0.85f)
                            .fillMaxHeight()
                            .testTag("service_logs_list"),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        item {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    text = L(
                                        "Historique du mois (${uiState.monthLogs.size})",
                                        "Monthly History (${uiState.monthLogs.size})",
                                        "Historial del mes (${uiState.monthLogs.size})"
                                    ),
                                    style = MaterialTheme.typography.titleMedium,
                                    fontWeight = FontWeight.Bold
                                )
                                TextButton(
                                    onClick = {
                                        val draft = uiState.activeDraft
                                        wasRestoredFromInterruption = draft != null && draft.hasUserEdits
                                        showAddHourDialog = true
                                    },
                                    modifier = Modifier.desktopPointerHover()
                                ) {
                                    Icon(Icons.Default.Add, contentDescription = null, modifier = Modifier.size(16.dp))
                                    Spacer(modifier = Modifier.width(4.dp))
                                    Text(L("Ajouter", "Add", "Añadir"))
                                }
                            }
                        }

                        if (uiState.monthLogs.isEmpty()) {
                            item {
                                ServiceMonthEmptyCard(monthLabelFr = uiState.monthLabelFr)
                            }
                        } else {
                            items(uiState.monthLogs, key = { it.id }) { log ->
                                ServiceLogRow(
                                    log = log,
                                    onDelete = { viewModel.deleteServiceLog(log.id) }
                                )
                            }
                        }

                        item { Spacer(modifier = Modifier.height(64.dp)) }
                    }
                }
            } else {
                val singleColMod = if (adaptiveInfo.widthClass != AdaptiveWidthClass.COMPACT) {
                    Modifier.widthIn(max = 760.dp).fillMaxSize()
                } else {
                    Modifier.fillMaxSize()
                }
                LazyColumn(
                    modifier = singleColMod.testTag("service_logs_list"),
                    contentPadding = PaddingValues(14.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    val draft = uiState.activeDraft
                    if (!showAddHourDialog && draft != null && draft.hasUserEdits) {
                        item {
                            ServiceDraftRecoveryBanner(
                                draft = draft,
                                onResume = {
                                    viewModel.selectYearMonth(draft.selectedYear, draft.selectedMonthZero)
                                    wasRestoredFromInterruption = true
                                    showAddHourDialog = true
                                },
                                onDiscard = { viewModel.clearDraft() }
                            )
                        }
                    }

                    if (uiState.pendingSyncCount > 0) {
                        item {
                            ServicePendingSyncBanner(
                                pendingCount = uiState.pendingSyncCount,
                                onRetrySync = { viewModel.syncPendingReports() }
                            )
                        }
                    }

                    // Tableau de bord récapitulatif avec graphiques circulaires
                    item {
                        ServiceMonthlyDashboardCard(
                            uiState = uiState,
                            onAddHoursClick = {
                                wasRestoredFromInterruption = draft != null && draft.hasUserEdits
                                showAddHourDialog = true
                            },
                            onOpenProfilePicker = { showProfilePickerDialog = true },
                            onUpdateBibleStudiesCount = { viewModel.updateBibleStudiesCount(it) },
                            onShareReportClick = { showReportPreviewDialog = true }
                        )
                    }

                    // Liste des entrées du mois
                    item {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = L(
                                    "Historique du mois (${uiState.monthLogs.size})",
                                    "Monthly History (${uiState.monthLogs.size})",
                                    "Historial del mes (${uiState.monthLogs.size})"
                                ),
                                style = MaterialTheme.typography.titleSmall,
                                fontWeight = FontWeight.Bold
                            )
                            TextButton(
                                onClick = {
                                    wasRestoredFromInterruption = draft != null && draft.hasUserEdits
                                    showAddHourDialog = true
                                },
                                modifier = Modifier.desktopPointerHover()
                            ) {
                                Icon(Icons.Default.Add, contentDescription = null, modifier = Modifier.size(16.dp))
                                Spacer(modifier = Modifier.width(4.dp))
                                Text(L("Ajouter", "Add", "Añadir"))
                            }
                        }
                    }

                    if (uiState.monthLogs.isEmpty()) {
                        item {
                            ServiceMonthEmptyCard(monthLabelFr = uiState.monthLabelFr)
                        }
                    } else {
                        items(uiState.monthLogs, key = { it.id }) { log ->
                            ServiceLogRow(
                                log = log,
                                onDelete = { viewModel.deleteServiceLog(log.id) }
                            )
                        }
                    }

                    item { Spacer(modifier = Modifier.height(64.dp)) }
                }
            }
        }
    }

    if (showAddHourDialog) {
        val seedDraft = remember(showAddHourDialog) { uiState.activeDraft }
        AddServiceHourDialog(
            initialDateIso = viewModel.defaultDateForSelectedMonth(),
            initialDraft = seedDraft,
            wasRestoredFromInterruption = wasRestoredFromInterruption,
            isDraftPersistedInRoom = uiState.activeDraft?.hasUserEdits == true,
            onAutoSaveDraft = { dateIso, activity, hours, mins, note, isOpen, hasEdits ->
                viewModel.saveDraft(
                    dateIso = dateIso,
                    activityType = activity,
                    hours = hours,
                    minutes = mins,
                    note = note,
                    isComposerOpen = isOpen,
                    hasUserEdits = hasEdits
                )
            },
            onSoftDismiss = { hasEdits ->
                if (!hasEdits) {
                    viewModel.clearDraft()
                }
                wasRestoredFromInterruption = false
                showAddHourDialog = false
            },
            onCancelAndDiscard = {
                viewModel.clearDraft()
                wasRestoredFromInterruption = false
                showAddHourDialog = false
            },
            onResetDraft = {
                viewModel.clearDraft()
                wasRestoredFromInterruption = false
            },
            onSave = { dateIso, activity, hours, mins, note ->
                viewModel.addServiceLog(dateIso, activity, hours, mins, note)
                wasRestoredFromInterruption = false
                showAddHourDialog = false
            }
        )
    }

    if (showProfilePickerDialog) {
        ServiceProfilePickerDialog(
            currentProfile = uiState.serviceProfile,
            onDismiss = { showProfilePickerDialog = false },
            onSelectProfile = { profile ->
                viewModel.changeServiceProfile(profile)
                showProfilePickerDialog = false
            }
        )
    }

    if (showReportPreviewDialog) {
        MonthlyReportPreviewDialog(
            uiState = uiState,
            reportTextBuilder = { studies -> viewModel.buildMonthlyReportText(studies, appLanguage) },
            onUpdateBibleStudiesCount = { viewModel.updateBibleStudiesCount(it) },
            onCopy = { text ->
                NotesExportAndShareHelper.copyToClipboard(
                    context,
                    txt("Rapport de prédication", "Field Service Report", "Informe de servicio", appLanguage),
                    text
                )
            },
            onShare = { text ->
                NotesExportAndShareHelper.shareTextMessage(context, text, null)
            },
            onDismiss = { showReportPreviewDialog = false }
        )
    }
}

@Composable
private fun ServiceDraftRecoveryBanner(
    draft: ServiceReportDraftEntity,
    onResume: () -> Unit,
    onDiscard: () -> Unit
) {
    val appLanguage = LocalAppLanguage.current
    val activity = remember(draft.activityTypeName) {
        ServiceActivityType.entries.firstOrNull { it.name == draft.activityTypeName }
            ?: ServiceActivityType.PREDICATION
    }
    val totalMinutes = draft.hours * 60 + draft.minutes
    val notePreview = draft.note.trim()

    Card(
        shape = RoundedCornerShape(14.dp),
        colors = CardDefaults.cardColors(
            containerColor = MaterialTheme.colorScheme.tertiaryContainer.copy(alpha = 0.65f)
        ),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.tertiary.copy(alpha = 0.5f)),
        modifier = Modifier
            .fillMaxWidth()
            .testTag("service_draft_recovery_banner")
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(12.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Icon(
                    imageVector = Icons.Default.History,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.tertiary,
                    modifier = Modifier.size(20.dp)
                )
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = L(
                            "Saisie en cours sauvegardée automatiquement",
                            "In-progress entry saved automatically",
                            "Entrada en curso guardada automáticamente"
                        ),
                        style = MaterialTheme.typography.labelLarge,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    Text(
                        text = buildString {
                            append("${activity.localizedLabel(appLanguage)} · ${ServiceReportViewModel.formatMinutes(totalMinutes, appLanguage)} · ${draft.dateIso}")
                            if (notePreview.isNotBlank()) {
                                append(" — « $notePreview »")
                            }
                        },
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.End,
                verticalAlignment = Alignment.CenterVertically
            ) {
                TextButton(
                    onClick = onDiscard,
                    modifier = Modifier.testTag("discard_service_draft_button")
                ) {
                    Text(L("Ignorer", "Discard", "Descartar"))
                }
                Spacer(modifier = Modifier.width(6.dp))
                Button(
                    onClick = onResume,
                    shape = RoundedCornerShape(10.dp),
                    contentPadding = PaddingValues(horizontal = 12.dp, vertical = 6.dp),
                    modifier = Modifier.testTag("resume_service_draft_button")
                ) {
                    Text(L("Reprendre", "Resume", "Reanudar"), fontSize = 12.sp, fontWeight = FontWeight.Bold)
                }
            }
        }
    }
}

@Composable
private fun ServicePendingSyncBanner(
    pendingCount: Int,
    onRetrySync: () -> Unit
) {
    Surface(
        shape = RoundedCornerShape(12.dp),
        color = MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.55f),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.secondary.copy(alpha = 0.4f)),
        modifier = Modifier
            .fillMaxWidth()
            .testTag("pending_room_sync_banner")
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 12.dp, vertical = 8.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier.weight(1f)
            ) {
                Icon(
                    imageVector = Icons.Default.CloudDone,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.secondary,
                    modifier = Modifier.size(18.dp)
                )
                Spacer(modifier = Modifier.width(8.dp))
                Text(
                    text = L(
                        "$pendingCount saisie(s) en sécurité dans Room (synchro cloud en attente)",
                        "$pendingCount entry/entries safely stored locally (cloud sync pending)",
                        "$pendingCount registro(s) guardado(s) localmente (sincronización pendiente)"
                    ),
                    style = MaterialTheme.typography.labelSmall,
                    fontWeight = FontWeight.SemiBold,
                    color = MaterialTheme.colorScheme.onSurface
                )
            }
            TextButton(
                onClick = onRetrySync,
                modifier = Modifier.testTag("retry_room_sync_button")
            ) {
                Icon(Icons.Default.Refresh, contentDescription = null, modifier = Modifier.size(15.dp))
                Spacer(modifier = Modifier.width(4.dp))
                Text(L("Synchroniser", "Sync", "Sincronizar"), fontSize = 11.sp, fontWeight = FontWeight.Bold)
            }
        }
    }
}

@Composable
private fun ServiceMonthEmptyCard(monthLabelFr: String) {
    Card(
        shape = RoundedCornerShape(14.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.45f)),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(24.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Icon(
                imageVector = Icons.Default.AccessTime,
                contentDescription = null,
                modifier = Modifier.size(36.dp),
                tint = MaterialTheme.colorScheme.onSurfaceVariant
            )
            Spacer(modifier = Modifier.height(6.dp))
            Text(
                text = L(
                    "Aucune heure enregistrée pour $monthLabelFr",
                    "No hours recorded for $monthLabelFr",
                    "No hay horas registradas para $monthLabelFr"
                ),
                style = MaterialTheme.typography.bodyMedium,
                fontWeight = FontWeight.SemiBold
            )
            Text(
                text = L(
                    "Appuyez sur + pour renseigner vos heures (Prédication, CLH, LDC, Formation ou Autres).",
                    "Tap + to log your hours (Ministry, HLC, LDC, Training, or Other).",
                    "Toca + para registrar tus horas (Predicación, CEH, LDC, Capacitación u Otros)."
                ),
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
    }
}

@Composable
private fun ServiceLogRow(
    log: ServiceLogDoc,
    onDelete: () -> Unit
) {
    val appLanguage = LocalAppLanguage.current
    val activityLabel = remember(log.activityType, appLanguage) {
        ServiceActivityType.fromLabel(log.activityType).localizedLabel(appLanguage)
    }
    Card(
        shape = RoundedCornerShape(12.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
        modifier = Modifier.fillMaxWidth()
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 12.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Surface(
                        shape = RoundedCornerShape(8.dp),
                        color = MaterialTheme.colorScheme.primaryContainer
                    ) {
                        Text(
                            text = activityLabel,
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp),
                            style = MaterialTheme.typography.labelSmall,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.onPrimaryContainer
                        )
                    }
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(
                        text = log.dateIso,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                if (log.note.isNotBlank()) {
                    Spacer(modifier = Modifier.height(4.dp))
                    Text(
                        text = log.note,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                }
            }

            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(
                    text = ServiceReportViewModel.formatMinutes(log.minutes, appLanguage),
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.ExtraBold,
                    color = MaterialTheme.colorScheme.primary
                )
                IconButton(onClick = onDelete) {
                    Icon(
                        imageVector = Icons.Default.DeleteOutline,
                        contentDescription = L("Supprimer cette entrée", "Delete this entry", "Eliminar este registro"),
                        tint = MaterialTheme.colorScheme.error
                    )
                }
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun AddServiceHourDialog(
    initialDateIso: String,
    initialDraft: ServiceReportDraftEntity?,
    wasRestoredFromInterruption: Boolean,
    isDraftPersistedInRoom: Boolean,
    onAutoSaveDraft: (
        dateIso: String,
        activity: ServiceActivityType,
        hours: Int,
        minutes: Int,
        note: String,
        isComposerOpen: Boolean,
        hasUserEdits: Boolean
    ) -> Unit,
    onSoftDismiss: (hasUserEdits: Boolean) -> Unit,
    onCancelAndDiscard: () -> Unit,
    onResetDraft: () -> Unit,
    onSave: (String, ServiceActivityType, Int, Int, String) -> Unit
) {
    val appLanguage = LocalAppLanguage.current
    val usableDraft = remember(initialDraft) {
        initialDraft?.takeIf { it.hasUserEdits }
    }
    var selectedActivity by remember {
        mutableStateOf(
            usableDraft?.let { draft ->
                ServiceActivityType.entries.firstOrNull { it.name == draft.activityTypeName }
            } ?: ServiceActivityType.PREDICATION
        )
    }
    var dateIso by remember { mutableStateOf(usableDraft?.dateIso?.ifBlank { initialDateIso } ?: initialDateIso) }
    var hours by remember { mutableIntStateOf(usableDraft?.hours ?: 2) }
    var minutes by remember { mutableIntStateOf(usableDraft?.minutes ?: 0) }
    var note by remember { mutableStateOf(usableDraft?.note ?: "") }
    var hasUserEdits by remember { mutableStateOf(usableDraft != null) }
    var finalizedAction by remember { mutableStateOf(false) }

    // Sauvegarde automatique dans Room avec léger anti-rebond lors de la saisie texte
    LaunchedEffect(hasUserEdits, selectedActivity, hours, minutes, dateIso, note) {
        if (hasUserEdits && !finalizedAction) {
            delay(180)
            if (!finalizedAction) {
                onAutoSaveDraft(dateIso, selectedActivity, hours, minutes, note, true, true)
            }
        }
    }

    // Flush immédiat si l'app passe en arrière-plan, tourne ou subit une interruption
    val lifecycleOwner = LocalLifecycleOwner.current
    val flushOpenDraftNow by rememberUpdatedState {
        if (hasUserEdits && !finalizedAction) {
            onAutoSaveDraft(dateIso, selectedActivity, hours, minutes, note, true, true)
        }
    }
    DisposableEffect(lifecycleOwner) {
        val observer = LifecycleEventObserver { _, event ->
            if (event == Lifecycle.Event.ON_PAUSE || event == Lifecycle.Event.ON_STOP) {
                flushOpenDraftNow()
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose {
            lifecycleOwner.lifecycle.removeObserver(observer)
            flushOpenDraftNow()
        }
    }

    AlertDialog(
        onDismissRequest = {
            if (!finalizedAction) {
                finalizedAction = true
                if (hasUserEdits) {
                    onAutoSaveDraft(dateIso, selectedActivity, hours, minutes, note, false, true)
                }
                onSoftDismiss(hasUserEdits)
            }
        },
        title = {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = L("Enregistrer mes heures", "Log My Hours", "Registrar mis horas"),
                    fontWeight = FontWeight.Bold,
                    modifier = Modifier.weight(1f)
                )
                IconButton(
                    onClick = {
                        if (!finalizedAction) {
                            finalizedAction = true
                            if (hasUserEdits) {
                                onAutoSaveDraft(dateIso, selectedActivity, hours, minutes, note, false, true)
                            }
                            onSoftDismiss(hasUserEdits)
                        }
                    },
                    modifier = Modifier.testTag("close_keep_service_draft_button")
                ) {
                    Icon(
                        imageVector = Icons.Default.Close,
                        contentDescription = L(
                            "Fermer en conservant le brouillon",
                            "Close and keep draft",
                            "Cerrar y conservar el borrador"
                        )
                    )
                }
            }
        },
        text = {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                // Indicateur de sauvegarde automatique dans Room
                Surface(
                    shape = RoundedCornerShape(10.dp),
                    color = when {
                        wasRestoredFromInterruption && hasUserEdits ->
                            MaterialTheme.colorScheme.tertiaryContainer.copy(alpha = 0.7f)
                        hasUserEdits || isDraftPersistedInRoom ->
                            MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.55f)
                        else -> MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f)
                    },
                    modifier = Modifier
                        .fillMaxWidth()
                        .semantics(mergeDescendants = true) {}
                        .testTag("service_draft_autosave_status")
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 10.dp, vertical = 7.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier.weight(1f)
                        ) {
                            Icon(
                                imageVector = if (wasRestoredFromInterruption && hasUserEdits) {
                                    Icons.Default.History
                                } else {
                                    Icons.Default.CheckCircle
                                },
                                contentDescription = null,
                                tint = if (wasRestoredFromInterruption && hasUserEdits) {
                                    MaterialTheme.colorScheme.tertiary
                                } else {
                                    MaterialTheme.colorScheme.primary
                                },
                                modifier = Modifier.size(16.dp)
                            )
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(
                                text = when {
                                    wasRestoredFromInterruption && hasUserEdits ->
                                        L(
                                            "Brouillon restauré après interruption (Room)",
                                            "Draft restored after interruption (local)",
                                            "Borrador restaurado tras interrupción (local)"
                                        )
                                    hasUserEdits || isDraftPersistedInRoom ->
                                        L(
                                            "Sauvegardé automatiquement dans Room",
                                            "Auto-saved locally",
                                            "Guardado automáticamente en local"
                                        )
                                    else -> L(
                                        "Sauvegarde auto Room active",
                                        "Local auto-save active",
                                        "Guardado automático activo"
                                    )
                                },
                                style = MaterialTheme.typography.labelSmall,
                                fontWeight = FontWeight.SemiBold,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                        }
                        AnimatedVisibility(
                            visible = hasUserEdits,
                            enter = fadeIn() + expandVertically(),
                            exit = fadeOut() + shrinkVertically()
                        ) {
                            TextButton(
                                onClick = {
                                    selectedActivity = ServiceActivityType.PREDICATION
                                    dateIso = initialDateIso
                                    hours = 2
                                    minutes = 0
                                    note = ""
                                    hasUserEdits = false
                                    onResetDraft()
                                },
                                contentPadding = PaddingValues(horizontal = 6.dp, vertical = 2.dp),
                                modifier = Modifier.testTag("reset_service_draft_button")
                            ) {
                                Text(
                                    L("Réinitialiser", "Reset", "Restablecer"),
                                    fontSize = 11.sp,
                                    fontWeight = FontWeight.Bold
                                )
                            }
                        }
                    }
                }

                Text(
                    text = L("Activité :", "Activity:", "Actividad:"),
                    style = MaterialTheme.typography.labelLarge,
                    fontWeight = FontWeight.Bold
                )
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    ServiceActivityType.entries.forEach { act ->
                        FilterChip(
                            selected = selectedActivity == act,
                            onClick = {
                                selectedActivity = act
                                hasUserEdits = true
                                onAutoSaveDraft(dateIso, act, hours, minutes, note, true, true)
                            },
                            label = { Text(act.localizedLabel(appLanguage), fontSize = 12.sp) },
                            modifier = Modifier.testTag("activity_chip_${act.labelFr}")
                        )
                    }
                }

                Text(
                    text = L("Durée :", "Duration:", "Duración:"),
                    style = MaterialTheme.typography.labelLarge,
                    fontWeight = FontWeight.Bold
                )
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    OutlinedTextField(
                        value = hours.toString(),
                        onValueChange = { raw ->
                            val parsed = raw.filter { it.isDigit() }.toIntOrNull()?.coerceIn(0, 24) ?: 0
                            hours = parsed
                            hasUserEdits = true
                        },
                        label = { Text(L("Heures", "Hours", "Horas")) },
                        singleLine = true,
                        modifier = Modifier
                            .weight(1f)
                            .testTag("service_hours_input")
                    )
                    OutlinedTextField(
                        value = minutes.toString(),
                        onValueChange = { raw ->
                            val parsed = raw.filter { it.isDigit() }.toIntOrNull()?.coerceIn(0, 59) ?: 0
                            minutes = parsed
                            hasUserEdits = true
                        },
                        label = { Text(L("Minutes", "Minutes", "Minutos")) },
                        singleLine = true,
                        modifier = Modifier
                            .weight(1f)
                            .testTag("service_minutes_input")
                    )
                }

                FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    listOf(0, 15, 30, 45).forEach { m ->
                        FilterChip(
                            selected = minutes == m,
                            onClick = {
                                minutes = m
                                hasUserEdits = true
                                onAutoSaveDraft(dateIso, selectedActivity, hours, m, note, true, true)
                            },
                            label = {
                                Text(
                                    L("${m}min", "${m}m", "${m}min"),
                                    fontSize = 11.sp
                                )
                            }
                        )
                    }
                }

                OutlinedTextField(
                    value = dateIso,
                    onValueChange = {
                        dateIso = it
                        hasUserEdits = true
                    },
                    label = { Text(L("Date (AAAA-MM-JJ)", "Date (YYYY-MM-DD)", "Fecha (AAAA-MM-DD)")) },
                    singleLine = true,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("service_date_input")
                )

                OutlinedTextField(
                    value = note,
                    onValueChange = {
                        note = it
                        hasUserEdits = true
                    },
                    label = {
                        Text(
                            L(
                                "Note facultative (ex: porte-à-porte, réunion…)",
                                "Optional note (e.g. door-to-door, meeting…)",
                                "Nota opcional (p. ej., de casa en casa, reunión…)"
                            )
                        )
                    },
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("service_note_input")
                )
            }
        },
        confirmButton = {
            Button(
                enabled = (hours > 0 || minutes > 0) && dateIso.matches(Regex("\\d{4}-\\d{2}-\\d{2}")),
                onClick = {
                    finalizedAction = true
                    onSave(dateIso, selectedActivity, hours, minutes, note)
                },
                modifier = Modifier.testTag("save_service_log_button")
            ) {
                Text(L("Enregistrer", "Save", "Guardar"))
            }
        },
        dismissButton = {
            TextButton(
                onClick = {
                    finalizedAction = true
                    onCancelAndDiscard()
                },
                modifier = Modifier.testTag("cancel_service_log_button")
            ) {
                Text(L("Annuler", "Cancel", "Cancelar"))
            }
        }
    )
}

@Composable
private fun ServiceProfilePickerDialog(
    currentProfile: ServiceProfile,
    onDismiss: () -> Unit,
    onSelectProfile: (ServiceProfile) -> Unit
) {
    val appLanguage = LocalAppLanguage.current
    AlertDialog(
        onDismissRequest = onDismiss,
        title = {
            Text(
                L("Choisir mon profil de service", "Choose My Service Profile", "Elegir mi perfil de servicio"),
                fontWeight = FontWeight.Bold
            )
        },
        text = {
            LazyColumn(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                items(ServiceProfile.entries) { profile ->
                    val selected = profile == currentProfile
                    Surface(
                        shape = RoundedCornerShape(10.dp),
                        color = if (selected) MaterialTheme.colorScheme.primaryContainer else MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f),
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable { onSelectProfile(profile) }
                    ) {
                        Row(
                            modifier = Modifier.padding(10.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = profile.localizedLabel(appLanguage),
                                    style = MaterialTheme.typography.bodyMedium,
                                    fontWeight = FontWeight.Bold
                                )
                                Text(
                                    text = if (profile.hasAnnualGoal) {
                                        L(
                                            "Mensuel : ${profile.monthlyGoalHours}h · Annuel : ${profile.annualGoalHours}h",
                                            "Monthly: ${profile.monthlyGoalHours}h · Annual: ${profile.annualGoalHours}h",
                                            "Mensual: ${profile.monthlyGoalHours}h · Anual: ${profile.annualGoalHours}h"
                                        )
                                    } else if (profile.monthlyGoalHours > 0) {
                                        L(
                                            "Mensuel : ${profile.monthlyGoalHours}h · Pas d'objectif annuel",
                                            "Monthly: ${profile.monthlyGoalHours}h · No annual goal",
                                            "Mensual: ${profile.monthlyGoalHours}h · Sin meta anual"
                                        )
                                    } else {
                                        L(
                                            "Sans objectif mensuel ou annuel fixe",
                                            "No fixed monthly or annual goal",
                                            "Sin meta mensual ni anual fija"
                                        )
                                    },
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                            if (selected) {
                                Icon(Icons.Default.CheckCircle, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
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

@Composable
private fun MonthlyReportPreviewDialog(
    uiState: ServiceReportUiState,
    reportTextBuilder: (Int) -> String,
    onUpdateBibleStudiesCount: (Int) -> Unit,
    onCopy: (String) -> Unit,
    onShare: (String) -> Unit,
    onDismiss: () -> Unit
) {
    val appLanguage = LocalAppLanguage.current
    val dashboard = uiState.dashboard
    var draftStudies by remember(uiState.bibleStudiesCount) { mutableIntStateOf(uiState.bibleStudiesCount) }
    val previewText = remember(dashboard, draftStudies, uiState.monthLabelFr, appLanguage) {
        reportTextBuilder(draftStudies)
    }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = {
            Text(
                text = L(
                    "Envoyer le rapport · ${uiState.monthLabelFr}",
                    "Send Report · ${uiState.monthLabelFr}",
                    "Enviar informe · ${uiState.monthLabelFr}"
                ),
                fontWeight = FontWeight.Bold
            )
        },
        text = {
            Column(
                modifier = Modifier.fillMaxWidth(),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                // Ajustement des cours bibliques avant envoi
                Surface(
                    shape = RoundedCornerShape(10.dp),
                    color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 10.dp, vertical = 6.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = L(
                                "Cours bibliques donnés",
                                "Bible studies conducted",
                                "Cursos bíblicos dirigidos"
                            ),
                            style = MaterialTheme.typography.labelLarge,
                            fontWeight = FontWeight.SemiBold,
                            modifier = Modifier.weight(1f)
                        )
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            IconButton(
                                onClick = {
                                    val next = (draftStudies - 1).coerceAtLeast(0)
                                    draftStudies = next
                                    onUpdateBibleStudiesCount(next)
                                },
                                enabled = draftStudies > 0,
                                modifier = Modifier.testTag("dialog_bible_studies_decrease")
                            ) {
                                Icon(Icons.Default.Remove, contentDescription = L("Diminuer", "Decrease", "Disminuir"))
                            }
                            Text(
                                text = draftStudies.toString(),
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.ExtraBold,
                                modifier = Modifier.padding(horizontal = 6.dp)
                            )
                            IconButton(
                                onClick = {
                                    val next = (draftStudies + 1).coerceAtMost(200)
                                    draftStudies = next
                                    onUpdateBibleStudiesCount(next)
                                },
                                modifier = Modifier.testTag("dialog_bible_studies_increase")
                            ) {
                                Icon(Icons.Default.Add, contentDescription = L("Augmenter", "Increase", "Aumentar"))
                            }
                        }
                    }
                }

                // Règle des 55 heures si crédit d'heures présent
                if (dashboard.rawCreditMinutes > 0) {
                    val predStr = ServiceReportViewModel.formatReportHours(dashboard.predicationMinutes, appLanguage)
                    val credStr = ServiceReportViewModel.formatReportHours(dashboard.validatedCreditMinutes, appLanguage)
                    val rawCredStr = ServiceReportViewModel.formatReportHours(dashboard.rawCreditMinutes, appLanguage)
                    Text(
                        text = if (dashboard.isCreditCapped) {
                            L(
                                "Règle des 55h appliquée : Prédication ($predStr) + Crédit retenu ($credStr) = 55h max (brut saisi : $rawCredStr).",
                                "55h rule applied: Ministry ($predStr) + Validated credit ($credStr) = 55h max (raw entered: $rawCredStr).",
                                "Regla de 55h aplicada: Predicación ($predStr) + Crédito validado ($credStr) = 55h máx. (bruto: $rawCredStr)."
                            )
                        } else {
                            L(
                                "Crédit d'heures inclus selon la règle max 55h cumulées ($predStr + $credStr).",
                                "Hour credit included under the 55h combined cap ($predStr + $credStr).",
                                "Crédito de horas incluido según el límite acumulado de 55h ($predStr + $credStr)."
                            )
                        },
                        style = MaterialTheme.typography.labelSmall,
                        color = if (dashboard.isCreditCapped) MaterialTheme.colorScheme.secondary else MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }

                HorizontalDivider()

                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.35f),
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("monthly_report_preview_text")
                ) {
                    Text(
                        text = previewText,
                        style = MaterialTheme.typography.bodyMedium,
                        fontWeight = FontWeight.Medium,
                        modifier = Modifier.padding(12.dp)
                    )
                }
            }
        },
        confirmButton = {
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedButton(
                    onClick = { onCopy(previewText) },
                    modifier = Modifier.testTag("copy_monthly_report_button")
                ) {
                    Icon(Icons.Default.ContentCopy, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(modifier = Modifier.width(4.dp))
                    Text(L("Copier", "Copy", "Copiar"))
                }
                Button(
                    onClick = {
                        onShare(previewText)
                        onDismiss()
                    },
                    modifier = Modifier.testTag("confirm_share_monthly_report_button")
                ) {
                    Icon(Icons.Default.Share, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(modifier = Modifier.width(4.dp))
                    Text(L("Partager", "Share", "Compartir"))
                }
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text(L("Fermer", "Close", "Cerrar"))
            }
        }
    )
}
