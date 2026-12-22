package com.example.ui.study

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
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.verticalScroll
import androidx.activity.compose.BackHandler
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.MenuBook
import androidx.compose.material.icons.automirrored.filled.ViewList
import androidx.compose.material.icons.filled.AdminPanelSettings
import androidx.compose.material.icons.filled.ArrowDropDown
import androidx.compose.material.icons.filled.ArrowRight
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.AutoStories
import androidx.compose.material.icons.filled.CalendarMonth
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Clear
import androidx.compose.material.icons.filled.CloudDone
import androidx.compose.material.icons.filled.CloudOff
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.ExpandLess
import androidx.compose.material.icons.filled.ExpandMore
import androidx.compose.material.icons.filled.Extension
import androidx.compose.material.icons.filled.FamilyRestroom
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material.icons.filled.History
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.Notifications
import androidx.compose.material.icons.filled.OpenInBrowser
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.PictureAsPdf
import androidx.compose.material.icons.filled.Public
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Schedule
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.filled.Share
import androidx.compose.material.icons.filled.Today
import androidx.compose.material.icons.filled.Tune
import com.example.reminder.StudyNotificationManager
import com.example.reminder.StudyReminderType
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Checkbox
import androidx.compose.material3.CheckboxDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilterChip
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
import androidx.compose.runtime.LaunchedEffect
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
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.data.local.JwArticleCacheEntity
import com.example.data.local.StudyProgramSeedData
import com.example.data.local.StudySessionEntity
import com.example.data.local.StudyThemeIdea
import com.example.data.remote.JwOrgContentService
import com.example.i18n.AppDateLocalization
import com.example.i18n.L
import com.example.i18n.LocalAppLanguage
import com.example.i18n.StudyContentLocalization
import com.example.i18n.txt
import com.example.ui.adaptive.LocalAdaptiveWindowInfo
import com.example.ui.adaptive.desktopPointerHover
import com.example.ui.common.InAppLinkBrowserDialog
import com.example.ui.theme.warmHeaderBackgroundBrush
import com.example.ui.theme.warmScreenBackgroundBrush
import com.example.utils.NotesExportAndShareHelper
import com.example.utils.SessionLinksHelper

@Composable
fun CulteFamilialScreen(
    viewModel: CulteFamilialViewModel,
    onOpenFamilySettings: () -> Unit = {},
    onOpenNotesExport: () -> Unit = {},
    onOpenJwOrgAgent: () -> Unit = {},
    modifier: Modifier = Modifier
) {
    StudyProgramScreen(
        viewModel = viewModel,
        screenTitle = L("Culte familial", "Family Worship", "Adoración en familia"),
        screenSubtitle = L(
            "Programme partagé avec votre foyer",
            "Program shared with your household",
            "Programa compartido con tu hogar"
        ),
        onOpenFamilySettings = onOpenFamilySettings,
        onOpenNotesExport = onOpenNotesExport,
        onOpenJwOrgAgent = onOpenJwOrgAgent,
        modifier = modifier
    )
}

@Composable
fun EtudeIndividuelleScreen(
    viewModel: EtudeIndividuelleViewModel,
    onOpenFamilySettings: () -> Unit = {},
    onOpenNotesExport: () -> Unit = {},
    onOpenJwOrgAgent: () -> Unit = {},
    modifier: Modifier = Modifier
) {
    StudyProgramScreen(
        viewModel = viewModel,
        screenTitle = L("Étude individuelle", "Personal Study", "Estudio personal"),
        screenSubtitle = L(
            "Programme personnel strictement privé",
            "Strictly private personal program",
            "Programa personal estrictamente privado"
        ),
        onOpenFamilySettings = onOpenFamilySettings,
        onOpenNotesExport = onOpenNotesExport,
        onOpenJwOrgAgent = onOpenJwOrgAgent,
        modifier = modifier
    )
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun StudyProgramScreen(
    viewModel: BaseStudyProgramViewModel,
    screenTitle: String,
    screenSubtitle: String,
    onOpenFamilySettings: () -> Unit = {},
    onOpenNotesExport: () -> Unit = {},
    onOpenJwOrgAgent: () -> Unit = {},
    modifier: Modifier = Modifier
) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    val funActivitiesState by viewModel.funActivitiesState.collectAsStateWithLifecycle()
    val context = LocalContext.current
    val appLanguage = LocalAppLanguage.current
    val isFamily = uiState.profileType == StudyProgramSeedData.PROFILE_FAMILY

    var sessionForThemeEdit by remember { mutableStateOf<StudySessionEntity?>(null) }
    var sessionForArticlePicker by remember { mutableStateOf<StudySessionEntity?>(null) }
    var sessionForFunActivities by remember { mutableStateOf<StudySessionEntity?>(null) }
    var shareModalTitle by remember { mutableStateOf<String?>(null) }
    var shareModalMessage by remember { mutableStateOf<String?>(null) }
    var showCommunityDialog by remember { mutableStateOf(false) }
    var communityDialogInitialTab by remember { mutableStateOf(0) }
    var showStudyRemindersDialog by remember { mutableStateOf(false) }
    var showPersonalDailyPlannerDialog by remember { mutableStateOf(false) }
    var showAiProgramGeneratorDialog by remember { mutableStateOf(false) }
    var inAppBrowserTarget by remember { mutableStateOf<Pair<String, String>?>(null) }
    var showFamilyCalendarMode by rememberSaveable { mutableStateOf(false) }
    var showStudyControls by rememberSaveable { mutableStateOf(false) }
    val adaptiveInfo = LocalAdaptiveWindowInfo.current
    val personalDailyReminderInfo by produceState(
        initialValue = com.example.reminder.StudyReminderConfig(
            enabled = false,
            daysOfWeek = emptySet(),
            hour = 19,
            minute = 0,
            leadMinutes = 0
        ) to txt("Rappel quotidien désactivé", "Daily reminder off", "Recordatorio diario desactivado", appLanguage),
        showPersonalDailyPlannerDialog,
        showStudyRemindersDialog,
        appLanguage
    ) {
        value = withContext(Dispatchers.IO) {
            val mgr = StudyNotificationManager(context)
            mgr.getConfig(StudyReminderType.PERSONAL_STUDY) to mgr.getPersonalDailySummaryFr(appLanguage)
        }
    }
    val personalDailyConfig = personalDailyReminderInfo.first
    val personalDailySummary = personalDailyReminderInfo.second

    BackHandler(enabled = isFamily && showFamilyCalendarMode) {
        showFamilyCalendarMode = false
    }

    // Synchronisation automatique douce avec jw.org après stabilisation de l'affichage initial
    LaunchedEffect(Unit) {
        kotlinx.coroutines.delay(600L)
        viewModel.syncWithJwOrg(context, force = false)
    }

    LaunchedEffect(uiState.toastMessage) {
        val msg = uiState.toastMessage
        if (!msg.isNullOrBlank()) {
            Toast.makeText(context, msg, Toast.LENGTH_SHORT).show()
            viewModel.clearToast()
        }
    }

    Column(
        modifier = modifier
            .fillMaxSize()
            .background(warmScreenBackgroundBrush())
    ) {
        val activeStudyBadgeCount = remember(
            uiState.searchQuery,
            uiState.showOnlyPending,
            uiState.showPastMonths,
            showFamilyCalendarMode,
            uiState.isAdmin,
            uiState.pendingThemesForAdmin.size
        ) {
            var count = 0
            if (uiState.searchQuery.isNotBlank()) count++
            if (uiState.showOnlyPending) count++
            if (uiState.showPastMonths) count++
            if (isFamily && showFamilyCalendarMode) count++
            if (uiState.isAdmin && uiState.pendingThemesForAdmin.isNotEmpty()) count++
            count
        }

        // En-tête minimaliste par défaut : le programme prend presque tout l'écran ; paramètres & filtres sont masquables en 1 clic
        Surface(
            modifier = Modifier.fillMaxWidth(),
            color = MaterialTheme.colorScheme.surface,
            tonalElevation = 1.dp,
            shadowElevation = 2.dp
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(warmHeaderBackgroundBrush())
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
                                    imageVector = if (isFamily) Icons.Default.FamilyRestroom else Icons.Default.AutoStories,
                                    contentDescription = null,
                                    tint = MaterialTheme.colorScheme.primary,
                                    modifier = Modifier.size(20.dp)
                                )
                            }
                        }
                        Spacer(modifier = Modifier.width(10.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = screenTitle,
                                style = MaterialTheme.typography.titleLarge,
                                fontWeight = FontWeight.ExtraBold,
                                color = MaterialTheme.colorScheme.onSurface,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .testTag("study_header_title_${uiState.profileType}")
                            )
                            val compactSummarySubtitle = if (showStudyControls) {
                                screenSubtitle
                            } else if (isFamily) {
                                "${uiState.activeFamilyViewProfile.localizedLabel(appLanguage)} · ${uiState.completedSessionsCount}/${uiState.totalSessionsCount} (${uiState.progressPercent}%)"
                            } else {
                                "${L("Privé", "Private", "Privado")} · ${uiState.completedSessionsCount}/${uiState.totalSessionsCount} (${uiState.progressPercent}%)"
                            }
                            Text(
                                text = compactSummarySubtitle,
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .testTag("study_header_subtitle_${uiState.profileType}")
                            )
                        }
                    }

                    Spacer(modifier = Modifier.width(8.dp))

                    OutlinedButton(
                        onClick = { showStudyControls = !showStudyControls },
                        shape = RoundedCornerShape(12.dp),
                        contentPadding = PaddingValues(horizontal = 10.dp, vertical = 6.dp),
                        border = BorderStroke(
                            1.dp,
                            if (showStudyControls || activeStudyBadgeCount > 0) {
                                MaterialTheme.colorScheme.primary.copy(alpha = 0.65f)
                            } else {
                                MaterialTheme.colorScheme.outlineVariant
                            }
                        ),
                        modifier = Modifier
                            .desktopPointerHover()
                            .testTag("toggle_study_controls_button_${uiState.profileType}")
                    ) {
                        Icon(
                            imageVector = Icons.Default.Tune,
                            contentDescription = if (showStudyControls) {
                                L("Masquer les paramètres", "Hide options", "Ocultar opciones")
                            } else {
                                L("Afficher les paramètres", "Show options", "Mostrar opciones")
                            },
                            tint = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.size(16.dp)
                        )
                        Spacer(modifier = Modifier.width(4.dp))
                        Text(
                            text = if (showStudyControls) {
                                L("Masquer", "Hide", "Ocultar")
                            } else if (activeStudyBadgeCount > 0) {
                                "${L("Options", "Options", "Opciones")} ($activeStudyBadgeCount)"
                            } else {
                                L("Options", "Options", "Opciones")
                            },
                            fontSize = 12.sp,
                            fontWeight = FontWeight.Bold,
                            maxLines = 1
                        )
                        Spacer(modifier = Modifier.width(2.dp))
                        Icon(
                            imageVector = if (showStudyControls) Icons.Default.ExpandLess else Icons.Default.ExpandMore,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.size(16.dp)
                        )
                    }
                }

                Spacer(modifier = Modifier.height(6.dp))

                LinearProgressIndicator(
                    progress = { uiState.progressPercent / 100f },
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(4.dp)
                        .clip(RoundedCornerShape(2.dp)),
                    color = MaterialTheme.colorScheme.primary,
                    trackColor = MaterialTheme.colorScheme.surfaceVariant
                )

                AnimatedVisibility(
                    visible = showStudyControls,
                    enter = fadeIn() + expandVertically(),
                    exit = fadeOut() + shrinkVertically()
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(max = 380.dp)
                            .verticalScroll(rememberScrollState())
                            .padding(top = 10.dp)
                            .testTag("study_controls_panel_${uiState.profileType}"),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        FlowRow(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                            verticalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            OutlinedButton(
                                onClick = {
                                    communityDialogInitialTab = if (uiState.isAdmin && uiState.pendingThemesForAdmin.isNotEmpty()) 2 else 0
                                    showCommunityDialog = true
                                },
                                shape = RoundedCornerShape(10.dp),
                                contentPadding = PaddingValues(horizontal = 9.dp, vertical = 6.dp),
                                modifier = Modifier.testTag("community_themes_button_${uiState.profileType}")
                            ) {
                                Icon(
                                    imageVector = if (uiState.isAdmin && uiState.pendingThemesForAdmin.isNotEmpty()) {
                                        Icons.Default.AdminPanelSettings
                                    } else {
                                        Icons.Default.Public
                                    },
                                    contentDescription = L("Thèmes communautaires", "Community themes", "Temas de la comunidad"),
                                    modifier = Modifier.size(16.dp)
                                )
                                if (uiState.isAdmin && uiState.pendingThemesForAdmin.isNotEmpty()) {
                                    Spacer(modifier = Modifier.width(4.dp))
                                    Text(
                                        text = "${uiState.pendingThemesForAdmin.size}",
                                        fontSize = 11.sp,
                                        fontWeight = FontWeight.ExtraBold,
                                        color = MaterialTheme.colorScheme.primary
                                    )
                                }
                            }

                            OutlinedButton(
                                onClick = { viewModel.syncWithJwOrg(context, force = true) },
                                enabled = !uiState.isSyncingJw,
                                shape = RoundedCornerShape(10.dp),
                                contentPadding = PaddingValues(horizontal = 10.dp, vertical = 6.dp),
                                modifier = Modifier.testTag("sync_jw_org_button_${uiState.profileType}")
                            ) {
                                if (uiState.isSyncingJw) {
                                    CircularProgressIndicator(
                                        modifier = Modifier.size(16.dp),
                                        strokeWidth = 2.dp
                                    )
                                } else {
                                    Icon(
                                        imageVector = Icons.Default.Refresh,
                                        contentDescription = L("Actualiser depuis jw.org", "Refresh from jw.org", "Actualizar desde jw.org"),
                                        modifier = Modifier.size(16.dp)
                                    )
                                }
                                Spacer(modifier = Modifier.width(4.dp))
                                Text("jw.org", fontSize = 12.sp, fontWeight = FontWeight.SemiBold)
                            }

                            OutlinedButton(
                                onClick = { showAiProgramGeneratorDialog = true },
                                enabled = !uiState.isUpdatingThemes && !uiState.isGeneratingAiProgram,
                                shape = RoundedCornerShape(10.dp),
                                contentPadding = PaddingValues(horizontal = 10.dp, vertical = 6.dp),
                                modifier = Modifier
                                    .desktopPointerHover()
                                    .testTag("ai_generator_button_${uiState.profileType}")
                            ) {
                                if (uiState.isGeneratingAiProgram || uiState.isUpdatingThemes) {
                                    CircularProgressIndicator(
                                        modifier = Modifier.size(16.dp),
                                        strokeWidth = 2.dp
                                    )
                                } else {
                                    Icon(
                                        imageVector = Icons.Default.AutoAwesome,
                                        contentDescription = L(
                                            "Générer le programme avec l'IA",
                                            "Generate schedule with AI",
                                            "Generar programa con IA"
                                        ),
                                        modifier = Modifier.size(16.dp)
                                    )
                                }
                                Spacer(modifier = Modifier.width(4.dp))
                                Text(
                                    text = L(
                                        "Générer IA",
                                        "AI Generate",
                                        "Generar IA"
                                    ),
                                    fontSize = 12.sp,
                                    fontWeight = FontWeight.SemiBold,
                                    maxLines = 1
                                )
                            }

                            IconButton(
                                onClick = onOpenJwOrgAgent,
                                modifier = Modifier
                                    .size(38.dp)
                                    .testTag("open_jw_org_agent_button_${uiState.profileType}")
                            ) {
                                Icon(
                                    imageVector = Icons.Default.Public,
                                    contentDescription = L(
                                        "Ouvrir l'agent de recherche jw.org",
                                        "Open jw.org study assistant",
                                        "Abrir agente de estudio jw.org"
                                    ),
                                    tint = MaterialTheme.colorScheme.primary
                                )
                            }

                            IconButton(
                                onClick = {
                                    if (isFamily) {
                                        showStudyRemindersDialog = true
                                    } else {
                                        showPersonalDailyPlannerDialog = true
                                    }
                                },
                                modifier = Modifier
                                    .size(38.dp)
                                    .testTag("study_reminders_button_${uiState.profileType}")
                            ) {
                                Icon(
                                    imageVector = Icons.Default.Notifications,
                                    contentDescription = L(
                                        "Rappels et notifications locales",
                                        "Reminders & local notifications",
                                        "Recordatorios y notificaciones locales"
                                    ),
                                    tint = MaterialTheme.colorScheme.primary
                                )
                            }

                            IconButton(
                                onClick = onOpenNotesExport,
                                modifier = Modifier
                                    .size(38.dp)
                                    .testTag("study_export_notes_button_${uiState.profileType}")
                            ) {
                                Icon(
                                    imageVector = Icons.Default.PictureAsPdf,
                                    contentDescription = L(
                                        "Exporter toutes les notes personnelles",
                                        "Export all personal notes",
                                        "Exportar todas las notas personales"
                                    ),
                                    tint = MaterialTheme.colorScheme.primary
                                )
                            }

                            IconButton(
                                onClick = onOpenFamilySettings,
                                modifier = Modifier
                                    .size(38.dp)
                                    .testTag("family_settings_button_${uiState.profileType}")
                            ) {
                                Icon(
                                    imageVector = Icons.Default.Settings,
                                    contentDescription = L("Paramètres (4 situations)", "Settings (4 situations)", "Ajustes (4 situaciones)"),
                                    tint = MaterialTheme.colorScheme.primary
                                )
                            }
                        }

                        // Bandeau visibilité : Famille adaptée (Culte familial) OU Privé (Étude individuelle)
                        Surface(
                            shape = RoundedCornerShape(10.dp),
                            color = if (isFamily) {
                                MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.55f)
                            } else {
                                MaterialTheme.colorScheme.tertiaryContainer.copy(alpha = 0.55f)
                            },
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable { if (isFamily) onOpenFamilySettings() }
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    modifier = Modifier.weight(1f)
                                ) {
                                    Icon(
                                        imageVector = if (isFamily) Icons.Default.FamilyRestroom else Icons.Default.Lock,
                                        contentDescription = null,
                                        tint = if (isFamily) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.tertiary,
                                        modifier = Modifier.size(15.dp)
                                    )
                                    Spacer(modifier = Modifier.width(6.dp))
                                    Text(
                                        text = if (isFamily) {
                                            val memberCount = uiState.familyHousehold?.members?.size ?: 1
                                            L(
                                                "Adapté à : ${uiState.familySummaryLabel} · Partagé ($memberCount)",
                                                "Tailored to: ${uiState.familySummaryLabel} · Shared ($memberCount)",
                                                "Adaptado a: ${uiState.familySummaryLabel} · Compartido ($memberCount)"
                                            )
                                        } else {
                                            L(
                                                "Privé : visible uniquement par vous (non partagé à la famille)",
                                                "Private: visible only to you (not shared with family)",
                                                "Privado: visible solo para ti (no compartido)"
                                            )
                                        },
                                        style = MaterialTheme.typography.labelSmall,
                                        fontWeight = FontWeight.SemiBold,
                                        color = MaterialTheme.colorScheme.onSurface,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }
                                if (isFamily) {
                                    Text(
                                        text = L("Modifier", "Edit", "Editar"),
                                        style = MaterialTheme.typography.labelSmall,
                                        fontWeight = FontWeight.Bold,
                                        color = MaterialTheme.colorScheme.primary
                                    )
                                }
                            }
                        }

                        if (isFamily) {
                            FlowRow(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .testTag("culte_familial_profile_selector"),
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                                verticalArrangement = Arrangement.spacedBy(4.dp)
                            ) {
                                QuickFamilyViewProfile.entries.forEach { profile ->
                                    val selected = uiState.activeFamilyViewProfile == profile
                                    val icon = when (profile) {
                                        QuickFamilyViewProfile.COUPLE -> Icons.Default.Favorite
                                        QuickFamilyViewProfile.WITH_CHILDREN -> Icons.Default.FamilyRestroom
                                        QuickFamilyViewProfile.SINGLE -> Icons.Default.Person
                                    }
                                    FilterChip(
                                        selected = selected,
                                        onClick = { viewModel.selectFamilyProfileView(profile) },
                                        label = {
                                            Text(
                                                text = profile.localizedLabel(appLanguage),
                                                fontSize = 12.sp,
                                                fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium
                                            )
                                        },
                                        leadingIcon = {
                                            Icon(
                                                imageVector = icon,
                                                contentDescription = null,
                                                modifier = Modifier.size(15.dp)
                                            )
                                        },
                                        modifier = Modifier
                                            .desktopPointerHover()
                                            .testTag("family_profile_chip_${profile.testTagSuffix}")
                                    )
                                }
                                if (uiState.isQuickFamilyViewOverridden && uiState.userProfile != null) {
                                    FilterChip(
                                        selected = false,
                                        onClick = { viewModel.resetFamilyProfileView() },
                                        label = {
                                            Text(
                                                text = L("Foyer enregistré", "Saved household", "Hogar guardado"),
                                                fontSize = 11.sp
                                            )
                                        },
                                        leadingIcon = {
                                            Icon(
                                                imageVector = Icons.Default.Refresh,
                                                contentDescription = L(
                                                    "Revenir au profil enregistré du foyer",
                                                    "Return to saved household profile",
                                                    "Volver al perfil guardado del hogar"
                                                ),
                                                modifier = Modifier.size(14.dp)
                                            )
                                        },
                                        modifier = Modifier
                                            .desktopPointerHover()
                                            .testTag("family_profile_reset_chip")
                                    )
                                }
                            }
                        }

                        // Ligne statut cache Room + avancement
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Surface(
                                shape = RoundedCornerShape(10.dp),
                                color = if (uiState.isOffline) {
                                    MaterialTheme.colorScheme.secondaryContainer
                                } else {
                                    MaterialTheme.colorScheme.tertiaryContainer
                                }
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Icon(
                                        imageVector = if (uiState.isOffline) Icons.Default.CloudOff else Icons.Default.CloudDone,
                                        contentDescription = null,
                                        tint = if (uiState.isOffline) {
                                            MaterialTheme.colorScheme.onSecondaryContainer
                                        } else {
                                            MaterialTheme.colorScheme.onTertiaryContainer
                                        },
                                        modifier = Modifier.size(13.dp)
                                    )
                                    Spacer(modifier = Modifier.width(4.dp))
                                    Text(
                                        text = uiState.syncStatusMessage,
                                        style = MaterialTheme.typography.labelSmall,
                                        fontSize = 10.5.sp,
                                        color = if (uiState.isOffline) {
                                            MaterialTheme.colorScheme.onSecondaryContainer
                                        } else {
                                            MaterialTheme.colorScheme.onTertiaryContainer
                                        },
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }
                            }

                            Text(
                                text = "${uiState.completedSessionsCount}/${uiState.totalSessionsCount} (${uiState.progressPercent}%)",
                                style = MaterialTheme.typography.labelMedium,
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.primary
                            )
                        }

                        if (isFamily) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                FilterChip(
                                    selected = !showFamilyCalendarMode,
                                    onClick = { showFamilyCalendarMode = false },
                                    label = { Text(L("Programme hebdo", "Weekly program", "Programa semanal"), fontSize = 12.sp, fontWeight = FontWeight.SemiBold) },
                                    leadingIcon = {
                                        Icon(Icons.AutoMirrored.Filled.ViewList, contentDescription = null, modifier = Modifier.size(16.dp))
                                    },
                                    modifier = Modifier.testTag("family_list_mode_chip")
                                )
                                FilterChip(
                                    selected = showFamilyCalendarMode,
                                    onClick = { showFamilyCalendarMode = true },
                                    label = { Text(L("Calendrier & Historique", "Calendar & History", "Calendario e Historial"), fontSize = 12.sp, fontWeight = FontWeight.SemiBold) },
                                    leadingIcon = {
                                        Icon(Icons.Default.CalendarMonth, contentDescription = null, modifier = Modifier.size(16.dp))
                                    },
                                    modifier = Modifier.testTag("family_calendar_mode_chip")
                                )
                            }
                        }

                        // Barre de recherche et filtres rapides
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            OutlinedTextField(
                                value = uiState.searchQuery,
                                onValueChange = { viewModel.onSearchQueryChanged(it) },
                                modifier = Modifier
                                    .weight(1f)
                                    .testTag("study_search_input_${uiState.profileType}"),
                                placeholder = {
                                    Text(
                                        text = if (isFamily && showFamilyCalendarMode) {
                                            L("Filtrer l'historique des thèmes…", "Filter topic history…", "Filtrar historial de temas…")
                                        } else {
                                            L("Rechercher thème, verset, note…", "Search topic, verse, note…", "Buscar tema, texto, nota…")
                                        },
                                        fontSize = 13.sp
                                    )
                                },
                                leadingIcon = {
                                    Icon(Icons.Default.Search, contentDescription = L("Rechercher", "Search", "Buscar"), modifier = Modifier.size(18.dp))
                                },
                                trailingIcon = {
                                    if (uiState.searchQuery.isNotEmpty()) {
                                        IconButton(onClick = { viewModel.onSearchQueryChanged("") }) {
                                            Icon(Icons.Default.Clear, contentDescription = L("Effacer", "Clear", "Borrar"), modifier = Modifier.size(18.dp))
                                        }
                                    }
                                },
                                singleLine = true,
                                shape = RoundedCornerShape(12.dp)
                            )

                            if (!(isFamily && showFamilyCalendarMode)) {
                                FilterChip(
                                    selected = uiState.showOnlyPending,
                                    onClick = { viewModel.toggleShowOnlyPending() },
                                    label = { Text(L("À faire", "To do", "Pendientes"), fontSize = 12.sp) },
                                    leadingIcon = if (uiState.showOnlyPending) {
                                        { Icon(Icons.Default.Check, contentDescription = null, modifier = Modifier.size(15.dp)) }
                                    } else null
                                )

                                FilterChip(
                                    selected = uiState.showPastMonths,
                                    onClick = { viewModel.toggleShowPastMonths() },
                                    label = { Text(L("Passés", "Past", "Pasados"), fontSize = 12.sp) },
                                    leadingIcon = {
                                        Icon(Icons.Default.History, contentDescription = null, modifier = Modifier.size(15.dp))
                                    }
                                )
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
        } else if (isFamily && showFamilyCalendarMode) {
            FamilyWorshipCalendarView(
                allSessions = uiState.allSessions,
                searchQuery = uiState.searchQuery,
                onToggleSessionDone = { session -> viewModel.toggleSessionDone(session) },
                onOpenThemeEditor = { session -> sessionForThemeEdit = session },
                onScheduleNewSession = { y, m, d, obj, theme, refs, art, notes, done ->
                    viewModel.scheduleNewSessionOnDate(y, m, d, obj, theme, refs, art, notes, done)
                },
                onRescheduleSession = { id, y, m, d ->
                    viewModel.rescheduleSessionToDate(id, y, m, d)
                },
                onDeleteCustomSession = { id -> viewModel.deleteCustomSession(id) }
            )
        } else if (uiState.monthGroups.isEmpty()) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(32.dp),
                contentAlignment = Alignment.Center
            ) {
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Filled.MenuBook,
                        contentDescription = null,
                        modifier = Modifier.size(48.dp),
                        tint = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Spacer(modifier = Modifier.height(8.dp))
                    Text(
                        text = L(
                            "Aucune séance ne correspond à ce filtre",
                            "No sessions match this filter",
                            "Ninguna sesión coincide con este filtro"
                        ),
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.Bold
                    )
                    TextButton(onClick = { viewModel.onSearchQueryChanged("") }) {
                        Text(L("Réinitialiser la recherche", "Reset search", "Restablecer búsqueda"))
                    }
                }
            }
        } else if (adaptiveInfo.showTwoPane) {
            Box(
                modifier = Modifier.fillMaxSize(),
                contentAlignment = Alignment.TopCenter
            ) {
                Row(
                    modifier = Modifier
                        .widthIn(max = 1360.dp)
                        .fillMaxSize()
                        .padding(horizontal = 14.dp, vertical = 6.dp),
                    horizontalArrangement = Arrangement.spacedBy(16.dp)
                ) {
                    // Volet principal : Semaine en cours + Programmes à venir
                    LazyColumn(
                        modifier = Modifier
                            .weight(1.32f)
                            .fillMaxHeight()
                            .testTag("study_program_list_${uiState.profileType}"),
                        contentPadding = PaddingValues(bottom = 16.dp),
                        verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        if (uiState.searchQuery.isBlank()) {
                            item(key = "current_week_and_ai_header") {
                                CurrentWeekAndAiSection(
                                    profileType = uiState.profileType,
                                    currentWeekSession = uiState.currentWeekSession,
                                    hasAnyAssignedUpcomingTheme = uiState.hasAnyAssignedUpcomingTheme,
                                    isFamily = isFamily,
                                    onOpenAiGenerator = { showAiProgramGeneratorDialog = true },
                                    onOpenSettings = onOpenFamilySettings,
                                    onOpenThemeEditor = { sessionForThemeEdit = it },
                                    onOpenFunActivities = { sessionForFunActivities = it },
                                    onToggleDone = { viewModel.toggleSessionDone(it) },
                                    onOpenDirectUrl = { url, title ->
                                        inAppBrowserTarget = url to title
                                    }
                                )
                            }
                            item(key = "upcoming_section_header") {
                                UpcomingProgramsHeaderRow(
                                    profileType = uiState.profileType,
                                    showPastMonths = uiState.showPastMonths,
                                    onToggleShowPast = { viewModel.toggleShowPastMonths() }
                                )
                            }
                        }

                        items(
                            items = uiState.monthGroups,
                            key = { "${uiState.profileType}_month_${it.monthIndex}" }
                        ) { group ->
                            val isExpanded = uiState.expandedMonthIndices.contains(group.monthIndex)

                            MonthProgramCard(
                                group = group,
                                isExpanded = isExpanded,
                                isFamily = isFamily,
                                onToggleExpand = { viewModel.toggleMonthExpanded(group.monthIndex) },
                                onShareMonth = {
                                    shareModalTitle = txt("Partager ${group.monthName}", "Share ${group.monthName}", "Compartir ${group.monthName}", appLanguage)
                                    shareModalMessage = NotesExportAndShareHelper.buildMonthSpouseShareMessage(
                                        group.monthName, group.sessions, appLanguage
                                    )
                                },
                                onToggleSessionDone = { session -> viewModel.toggleSessionDone(session) },
                                onArticleChange = { id, text -> viewModel.updateChosenArticle(id, text) },
                                onNotesChange = { id, text -> viewModel.updateNotes(id, text) },
                                onOpenThemeEditor = { session -> sessionForThemeEdit = session },
                                onOpenFunActivities = { session -> sessionForFunActivities = session },
                                onOpenArticlePicker = { session -> sessionForArticlePicker = session },
                                onCopyToPersonal = { session -> viewModel.copyToPersonalStudy(session) },
                                onShareSession = { session ->
                                    shareModalTitle = txt("Partager avec mon conjoint", "Share with spouse", "Compartir con mi cónyuge", appLanguage)
                                    shareModalMessage = NotesExportAndShareHelper.buildSpouseShareMessage(session, appLanguage)
                                },
                                onOpenJwOrg = { query ->
                                    val url = JwOrgContentService.buildSearchUrl(query, appLanguage)
                                    inAppBrowserTarget = url to query
                                },
                                onOpenDirectUrl = { url ->
                                    inAppBrowserTarget = url to "jw.org"
                                }
                            )
                        }
                    }

                    // Volet secondaire tablette / PC : Rappel + Générateur IA + Thèmes enregistrés
                    LazyColumn(
                        modifier = Modifier
                            .weight(0.88f)
                            .widthIn(min = 290.dp, max = 440.dp)
                            .fillMaxHeight(),
                        contentPadding = PaddingValues(bottom = 16.dp),
                        verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        item(key = "ai_generator_side_card") {
                            AiGeneratorQuickCard(
                                profileType = uiState.profileType,
                                isFamily = isFamily,
                                familySummaryLabel = uiState.familySummaryLabel,
                                onOpenAiGenerator = { showAiProgramGeneratorDialog = true },
                                onOpenSettings = onOpenFamilySettings
                            )
                        }

                        if (!isFamily) {
                            item(key = "personal_daily_reminder_card") {
                                PersonalStudyDailyReminderCard(
                                    isEnabled = personalDailyConfig.enabled,
                                    summaryText = personalDailySummary,
                                    onOpenPlanner = { showPersonalDailyPlannerDialog = true }
                                )
                            }
                        }

                        if (uiState.tailoredSuggestions.isNotEmpty()) {
                            item(key = "tailored_family_suggestions") {
                                TailoredFamilySuggestionsCard(
                                    isFamily = isFamily,
                                    familySummaryLabel = uiState.familySummaryLabel,
                                    suggestionCategories = uiState.suggestionCategories,
                                    selectedFilter = uiState.selectedSuggestionFilter,
                                    suggestions = uiState.filteredTailoredSuggestions,
                                    verticalCards = true,
                                    quickReloadTestTag = "quick_ai_generate_button_${uiState.profileType}",
                                    onSelectFilter = { viewModel.setSuggestionFilter(it) },
                                    onApplyTheme = { viewModel.applySuggestedThemeToNextSession(it) },
                                    onOpenAiGenerator = { showAiProgramGeneratorDialog = true },
                                    onConfigureFamily = onOpenFamilySettings,
                                    onOpenInAppUrl = { url, title ->
                                        inAppBrowserTarget = url to title
                                    }
                                )
                            }
                        }
                    }
                }
            }
        } else {
            LazyColumn(
                modifier = Modifier
                    .fillMaxSize()
                    .testTag("study_program_list_${uiState.profileType}"),
                contentPadding = PaddingValues(horizontal = 12.dp, vertical = 6.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                if (uiState.searchQuery.isBlank()) {
                    item(key = "current_week_and_ai_header") {
                        CurrentWeekAndAiSection(
                            profileType = uiState.profileType,
                            currentWeekSession = uiState.currentWeekSession,
                            hasAnyAssignedUpcomingTheme = uiState.hasAnyAssignedUpcomingTheme,
                            isFamily = isFamily,
                            onOpenAiGenerator = { showAiProgramGeneratorDialog = true },
                            onOpenSettings = onOpenFamilySettings,
                            onOpenThemeEditor = { sessionForThemeEdit = it },
                            onOpenFunActivities = { sessionForFunActivities = it },
                            onToggleDone = { viewModel.toggleSessionDone(it) },
                            onOpenDirectUrl = { url, title ->
                                inAppBrowserTarget = url to title
                            }
                        )
                    }
                }

                if (!isFamily && uiState.searchQuery.isBlank()) {
                    item(key = "personal_daily_reminder_card") {
                        PersonalStudyDailyReminderCard(
                            isEnabled = personalDailyConfig.enabled,
                            summaryText = personalDailySummary,
                            onOpenPlanner = { showPersonalDailyPlannerDialog = true }
                        )
                    }
                }

                if (uiState.tailoredSuggestions.isNotEmpty() && uiState.searchQuery.isBlank()) {
                    item(key = "tailored_family_suggestions") {
                        TailoredFamilySuggestionsCard(
                            isFamily = isFamily,
                            familySummaryLabel = uiState.familySummaryLabel,
                            suggestionCategories = uiState.suggestionCategories,
                            selectedFilter = uiState.selectedSuggestionFilter,
                            suggestions = uiState.filteredTailoredSuggestions,
                            verticalCards = false,
                            quickReloadTestTag = "quick_ai_generate_button_${uiState.profileType}",
                            onSelectFilter = { viewModel.setSuggestionFilter(it) },
                            onApplyTheme = { viewModel.applySuggestedThemeToNextSession(it) },
                            onOpenAiGenerator = { showAiProgramGeneratorDialog = true },
                            onConfigureFamily = onOpenFamilySettings,
                            onOpenInAppUrl = { url, title ->
                                inAppBrowserTarget = url to title
                            }
                        )
                    }
                }

                if (uiState.searchQuery.isBlank()) {
                    item(key = "upcoming_section_header") {
                        UpcomingProgramsHeaderRow(
                            profileType = uiState.profileType,
                            showPastMonths = uiState.showPastMonths,
                            onToggleShowPast = { viewModel.toggleShowPastMonths() }
                        )
                    }
                }

                items(
                    items = uiState.monthGroups,
                    key = { "${uiState.profileType}_month_${it.monthIndex}" }
                ) { group ->
                    val isExpanded = uiState.expandedMonthIndices.contains(group.monthIndex)

                    MonthProgramCard(
                        group = group,
                        isExpanded = isExpanded,
                        isFamily = isFamily,
                        onToggleExpand = { viewModel.toggleMonthExpanded(group.monthIndex) },
                        onShareMonth = {
                            shareModalTitle = txt("Partager ${group.monthName}", "Share ${group.monthName}", "Compartir ${group.monthName}", appLanguage)
                            shareModalMessage = NotesExportAndShareHelper.buildMonthSpouseShareMessage(
                                group.monthName, group.sessions, appLanguage
                            )
                        },
                        onToggleSessionDone = { session -> viewModel.toggleSessionDone(session) },
                        onArticleChange = { id, text -> viewModel.updateChosenArticle(id, text) },
                        onNotesChange = { id, text -> viewModel.updateNotes(id, text) },
                        onOpenThemeEditor = { session -> sessionForThemeEdit = session },
                        onOpenFunActivities = { session -> sessionForFunActivities = session },
                        onOpenArticlePicker = { session -> sessionForArticlePicker = session },
                        onCopyToPersonal = { session -> viewModel.copyToPersonalStudy(session) },
                        onShareSession = { session ->
                            shareModalTitle = txt("Partager avec mon conjoint", "Share with spouse", "Compartir con mi cónyuge", appLanguage)
                            shareModalMessage = NotesExportAndShareHelper.buildSpouseShareMessage(session, appLanguage)
                        },
                        onOpenJwOrg = { query ->
                            val url = JwOrgContentService.buildSearchUrl(query, appLanguage)
                            inAppBrowserTarget = url to query
                        },
                        onOpenDirectUrl = { url ->
                            inAppBrowserTarget = url to "jw.org"
                        }
                    )
                }
            }
        }
    }

    sessionForThemeEdit?.let { target ->
        ThemeEditorDialog(
            session = target,
            cachedArticles = uiState.cachedJwArticles,
            tailoredSuggestions = uiState.tailoredSuggestions,
            approvedCommunityThemes = uiState.approvedCommunityThemes,
            familyTypeCode = uiState.effectiveFamilyTypeCode,
            childrenAges = uiState.effectiveChildrenAges,
            onDismiss = { sessionForThemeEdit = null },
            onSaveTheme = { newTheme, newRefs, material, audience, offerShare ->
                viewModel.updateTheme(
                    sessionId = target.id,
                    newTheme = newTheme,
                    newReferences = newRefs,
                    material = material,
                    targetAudience = audience,
                    offerCommunityShare = offerShare
                )
                sessionForThemeEdit = null
            }
        )
    }

    uiState.pendingShareProposal?.let { draft ->
        ProposeCommunityShareDialog(
            draft = draft,
            onConfirmShare = { viewModel.confirmCommunityShareProposal() },
            onDecline = { viewModel.dismissCommunityShareProposal() }
        )
    }

    if (showPersonalDailyPlannerDialog) {
        PersonalStudyDailyPlannerDialog(
            isOpen = true,
            onClose = { showPersonalDailyPlannerDialog = false },
            onOpenAllReminders = { showStudyRemindersDialog = true }
        )
    }

    if (showStudyRemindersDialog) {
        StudyRemindersCenterDialog(
            isOpen = true,
            initialFocusType = if (isFamily) StudyReminderType.FAMILY_WORSHIP else StudyReminderType.PERSONAL_STUDY,
            onClose = { showStudyRemindersDialog = false }
        )
    }

    if (showAiProgramGeneratorDialog) {
        AiProgramGeneratorDialog(
            isFamily = isFamily,
            familySummaryLabel = uiState.familySummaryLabel,
            isGenerating = uiState.isGeneratingAiProgram,
            progressText = uiState.aiGenerationProgressText,
            progressFraction = uiState.aiGenerationProgressFraction,
            errorMessage = uiState.aiGenerationError,
            onOpenSettings = {
                showAiProgramGeneratorDialog = false
                onOpenFamilySettings()
            },
            onClearUpcoming = { keepNotes ->
                viewModel.clearUpcomingThemes(
                    includeCompleted = false,
                    keepExistingNotes = keepNotes
                )
                showAiProgramGeneratorDialog = false
            },
            onDismiss = {
                viewModel.clearAiGenerationError()
                showAiProgramGeneratorDialog = false
            },
            onGenerateProgram = { aiScope, specificNeeds, keepNotes ->
                viewModel.generateProgramWithAi(
                    context = context,
                    scope = aiScope,
                    specificNeeds = specificNeeds,
                    keepExistingNotes = keepNotes,
                    onFinishedSuccess = {
                        showAiProgramGeneratorDialog = false
                    }
                )
            }
        )
    }

    if (showCommunityDialog) {
        CommunityThemesAndAdminDialog(
            approvedThemes = uiState.approvedCommunityThemes,
            mySubmissions = uiState.mySubmittedThemes,
            pendingAdminThemes = uiState.pendingThemesForAdmin,
            isAdmin = uiState.isAdmin,
            initialTab = communityDialogInitialTab,
            onDismiss = { showCommunityDialog = false },
            onModerateTheme = { themeId, approve ->
                viewModel.moderateCommunityTheme(themeId, approve)
            }
        )
    }

    sessionForFunActivities?.let { target ->
        FunActivitiesDialog(
            session = target,
            isFamily = isFamily,
            childrenAges = if (isFamily) uiState.effectiveChildrenAges else emptyList(),
            state = funActivitiesState,
            onGenerate = { audience, extraPreference ->
                viewModel.generateFunActivitiesForSession(target, audience, extraPreference)
            },
            onSaveActivityToSession = { activity ->
                viewModel.saveFunActivityToSession(target, activity)
            },
            onDismiss = {
                sessionForFunActivities = null
                viewModel.clearFunActivitiesState()
            }
        )
    }

    sessionForArticlePicker?.let { target ->
        JwOrgArticlesPickerDialog(
            articles = uiState.cachedJwArticles,
            onDismiss = { sessionForArticlePicker = null },
            onSelectArticle = { article: JwArticleCacheEntity ->
                viewModel.updateChosenArticle(target.id, "${article.title} (${article.url})")
                sessionForArticlePicker = null
            }
        )
    }

    if (shareModalTitle != null && shareModalMessage != null) {
        SpouseQuickShareDialog(
            title = shareModalTitle!!,
            formattedMessage = shareModalMessage!!,
            onDismiss = {
                shareModalTitle = null
                shareModalMessage = null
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
private fun MonthProgramCard(
    group: MonthProgramGroup,
    isExpanded: Boolean,
    isFamily: Boolean,
    onToggleExpand: () -> Unit,
    onShareMonth: () -> Unit,
    onToggleSessionDone: (StudySessionEntity) -> Unit,
    onArticleChange: (String, String) -> Unit,
    onNotesChange: (String, String) -> Unit,
    onOpenThemeEditor: (StudySessionEntity) -> Unit,
    onOpenFunActivities: (StudySessionEntity) -> Unit = {},
    onOpenArticlePicker: (StudySessionEntity) -> Unit,
    onCopyToPersonal: (StudySessionEntity) -> Unit,
    onShareSession: (StudySessionEntity) -> Unit,
    onOpenJwOrg: (String) -> Unit,
    onOpenDirectUrl: (String) -> Unit
) {
    Card(
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
        elevation = CardDefaults.cardElevation(defaultElevation = 1.dp),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(modifier = Modifier.fillMaxWidth()) {
            // En-tête du mois (ex: ▼ Novembre 2026)
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clickable { onToggleExpand() }
                    .padding(horizontal = 12.dp, vertical = 12.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier.weight(1f)
                ) {
                    Icon(
                        imageVector = if (isExpanded) Icons.Default.ArrowDropDown else Icons.Default.ArrowRight,
                        contentDescription = if (isExpanded) {
                            L("Replier le mois", "Collapse month", "Contraer mes")
                        } else {
                            L("Déplier le mois", "Expand month", "Expandir mes")
                        },
                        tint = MaterialTheme.colorScheme.onSurface,
                        modifier = Modifier.size(24.dp)
                    )
                    Spacer(modifier = Modifier.width(4.dp))
                    Text(
                        text = group.monthName,
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    if (group.isCurrentMonth) {
                        Spacer(modifier = Modifier.width(8.dp))
                        Surface(
                            shape = RoundedCornerShape(8.dp),
                            color = MaterialTheme.colorScheme.primary
                        ) {
                            Text(
                                text = L("En cours", "Current", "En curso"),
                                modifier = Modifier.padding(horizontal = 7.dp, vertical = 2.dp),
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onPrimary,
                                fontWeight = FontWeight.Bold
                            )
                        }
                    }
                }

                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text(
                        text = "${group.completedCount}/${group.totalCount}",
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        fontWeight = FontWeight.SemiBold
                    )
                    IconButton(
                        onClick = onShareMonth,
                        modifier = Modifier.size(36.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Default.Share,
                            contentDescription = L("Partager le programme du mois", "Share monthly program", "Compartir programa del mes"),
                            tint = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.size(18.dp)
                        )
                    }
                }
            }

            if (isExpanded) {
                val appLanguage = LocalAppLanguage.current
                Column(modifier = Modifier.fillMaxWidth()) {
                    group.sessions.forEachIndexed { idx, session ->
                        if (idx > 0) {
                            HorizontalDivider(
                                modifier = Modifier.padding(horizontal = 14.dp),
                                color = MaterialTheme.colorScheme.outlineVariant
                            )
                        }
                        StudySessionRow(
                            session = session,
                            isFamily = isFamily,
                            onToggleDone = { onToggleSessionDone(session) },
                            onArticleChange = { text -> onArticleChange(session.id, text) },
                            onNotesChange = { text -> onNotesChange(session.id, text) },
                            onOpenThemeEditor = { onOpenThemeEditor(session) },
                            onOpenFunActivities = { onOpenFunActivities(session) },
                            onOpenArticlePicker = { onOpenArticlePicker(session) },
                            onCopyToPersonal = { onCopyToPersonal(session) },
                            onShareSession = { onShareSession(session) },
                            onOpenJwOrg = {
                                onOpenJwOrg(StudyContentLocalization.translateTheme(session.theme, appLanguage))
                            },
                            onOpenDirectUrl = onOpenDirectUrl
                        )
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun StudySessionRow(
    session: StudySessionEntity,
    isFamily: Boolean,
    onToggleDone: () -> Unit,
    onArticleChange: (String) -> Unit,
    onNotesChange: (String) -> Unit,
    onOpenThemeEditor: () -> Unit,
    onOpenFunActivities: () -> Unit = {},
    onOpenArticlePicker: () -> Unit,
    onCopyToPersonal: () -> Unit,
    onShareSession: () -> Unit,
    onOpenJwOrg: () -> Unit,
    onOpenDirectUrl: (String) -> Unit
) {
    val appLanguage = LocalAppLanguage.current
    val locObjective = remember(session.objective, appLanguage) {
        StudyContentLocalization.translateObjective(session.objective, appLanguage)
    }
    val locTheme = remember(session.theme, appLanguage) {
        StudyContentLocalization.translateTheme(session.theme, appLanguage)
    }
    val locReferences = remember(session.references, appLanguage) {
        StudyContentLocalization.translateReferences(session.references, appLanguage)
    }
    val locDate = remember(session.mondayDateIso, session.mondayDateShortFr, appLanguage) {
        AppDateLocalization.formatShortDateFromIso(session.mondayDateIso, session.mondayDateShortFr, appLanguage)
    }

    // États locaux fluides pour la saisie sans perte de curseur, synchronisés avec Room
    var articleDraft by remember(session.id, session.chosenArticle) {
        mutableStateOf(session.chosenArticle)
    }
    var notesDraft by remember(session.id, session.notes) {
        mutableStateOf(session.notes)
    }

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 10.dp, vertical = 12.dp)
            .testTag("study_session_row_${session.id}"),
        verticalAlignment = Alignment.Top
    ) {
        // Case à cocher à gauche (alignée en haut comme dans l'image jointe)
        Checkbox(
            checked = session.isCompleted,
            onCheckedChange = { onToggleDone() },
            colors = CheckboxDefaults.colors(
                checkedColor = MaterialTheme.colorScheme.primary,
                uncheckedColor = MaterialTheme.colorScheme.outline
            ),
            modifier = Modifier
                .size(40.dp)
                .testTag("study_checkbox_${session.id}")
        )

        Spacer(modifier = Modifier.width(6.dp))

        Column(modifier = Modifier.weight(1f)) {
            // Badge catégorie + Titre du thème en gras
            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalArrangement = Arrangement.Center
            ) {
                if (locObjective.isNotBlank()) {
                    Surface(
                        shape = RoundedCornerShape(12.dp),
                        color = MaterialTheme.colorScheme.primaryContainer
                    ) {
                        Text(
                            text = locObjective,
                            modifier = Modifier.padding(horizontal = 9.dp, vertical = 3.dp),
                            style = MaterialTheme.typography.labelSmall,
                            fontWeight = FontWeight.SemiBold,
                            color = MaterialTheme.colorScheme.onPrimaryContainer
                        )
                    }
                }

                if (session.isCustomTheme) {
                    Surface(
                        shape = RoundedCornerShape(12.dp),
                        color = MaterialTheme.colorScheme.secondaryContainer
                    ) {
                        Text(
                            text = L("Personnalisé", "Custom", "Personalizado"),
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp),
                            style = MaterialTheme.typography.labelSmall,
                            fontWeight = FontWeight.SemiBold,
                            color = MaterialTheme.colorScheme.onSecondaryContainer
                        )
                    }
                }

                if (locTheme.isNotBlank()) {
                    Text(
                        text = locTheme,
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.Bold,
                        textDecoration = if (session.isCompleted) TextDecoration.LineThrough else TextDecoration.None,
                        color = if (session.isCompleted) {
                            MaterialTheme.colorScheme.onSurfaceVariant
                        } else {
                            MaterialTheme.colorScheme.onSurface
                        }
                    )
                } else {
                    Text(
                        text = L("Séance libre (aucun thème)", "Unassigned week (no topic)", "Semana libre (sin tema)"),
                        style = MaterialTheme.typography.titleSmall,
                        fontStyle = FontStyle.Italic,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }

            Spacer(modifier = Modifier.height(4.dp))

            // Date · Références · Chercher sur jw.org (accessible dans l'app)
            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(4.dp),
                verticalArrangement = Arrangement.Center
            ) {
                val metaPrefix = buildString {
                    append(locDate)
                    if (locReferences.isNotBlank()) {
                        append(" · ")
                        append(locReferences)
                    }
                    if (locTheme.isNotBlank()) {
                        append(" · ")
                    }
                }
                Text(
                    text = metaPrefix,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                if (locTheme.isNotBlank()) {
                    Text(
                        text = L("Ouvrir sur jw.org", "Open on jw.org", "Abrir en jw.org"),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.primary,
                        fontWeight = FontWeight.Medium,
                        textDecoration = TextDecoration.Underline,
                        modifier = Modifier
                            .clickable { onOpenJwOrg() }
                            .testTag("jw_org_link_${session.id}")
                    )
                }
            }

            val directLinks = remember(session.id, session.theme, articleDraft, notesDraft, session.jwOrgSuggestedUrl, appLanguage) {
                val resolved = SessionLinksHelper.resolveSessionLinks(
                    themeTitle = session.theme,
                    chosenArticle = articleDraft,
                    notes = notesDraft,
                    jwSuggestedUrl = session.jwOrgSuggestedUrl,
                    lang = appLanguage
                )
                if (resolved.isNotEmpty() || session.theme.isBlank()) {
                    resolved
                } else {
                    listOfNotNull(
                        SessionLinksHelper.fallbackSearchLinkForTheme(
                            themeTitle = session.theme,
                            references = session.references,
                            lang = appLanguage
                        )
                    )
                }
            }
            if (directLinks.isNotEmpty()) {
                Spacer(modifier = Modifier.height(6.dp))
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    directLinks.forEachIndexed { idx, link ->
                        Surface(
                            shape = RoundedCornerShape(8.dp),
                            color = MaterialTheme.colorScheme.primaryContainer,
                            border = BorderStroke(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.45f)),
                            modifier = Modifier
                                .minimumInteractiveComponentSize()
                                .desktopPointerHover()
                                .clickable { onOpenDirectUrl(link.url) }
                                .testTag("session_direct_link_${session.id}_$idx")
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Icon(
                                    imageVector = Icons.Default.OpenInBrowser,
                                    contentDescription = link.label,
                                    tint = MaterialTheme.colorScheme.onPrimaryContainer,
                                    modifier = Modifier.size(13.dp)
                                )
                                Spacer(modifier = Modifier.width(4.dp))
                                Text(
                                    text = link.label,
                                    style = MaterialTheme.typography.labelSmall,
                                    fontWeight = FontWeight.Bold,
                                    color = MaterialTheme.colorScheme.onPrimaryContainer,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                        }
                    }
                }
            }

            // Suggestion automatique issue du flux jw.org si disponible
            if (!session.jwOrgSuggestedTitle.isNullOrBlank() && articleDraft.isBlank()) {
                Spacer(modifier = Modifier.height(6.dp))
                Surface(
                    shape = RoundedCornerShape(8.dp),
                    color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.45f),
                    modifier = Modifier
                        .fillMaxWidth()
                        .clickable {
                            val combined = "${session.jwOrgSuggestedTitle} (${session.jwOrgSuggestedUrl ?: ""})"
                            articleDraft = combined
                            onArticleChange(combined)
                        }
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(
                            imageVector = Icons.Default.AutoAwesome,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.size(14.dp)
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(
                            text = L(
                                "Suggestion jw.org : ${session.jwOrgSuggestedTitle}",
                                "jw.org suggestion: ${session.jwOrgSuggestedTitle}",
                                "Sugerencia de jw.org: ${session.jwOrgSuggestedTitle}"
                            ),
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurface,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.weight(1f)
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.height(8.dp))

            // Champs Article + Notes : côte à côte sur tablette/PC large, empilés sur mobile
            val adaptiveInfo = LocalAdaptiveWindowInfo.current
            val sideBySideInputs = if (adaptiveInfo.showTwoPane) {
                adaptiveInfo.widthDp >= 960
            } else {
                adaptiveInfo.widthDp >= 600
            }
            val articlePlaceholder = L(
                "Article choisi (titre ou lien jw.org)",
                "Chosen article (title or jw.org link)",
                "Artículo elegido (título o enlace jw.org)"
            )
            val pickCachedDesc = L(
                "Choisir un article jw.org en cache",
                "Choose cached jw.org article",
                "Elegir artículo de jw.org en caché"
            )
            val notesPlaceholder = if (isFamily) {
                L("Ce que nous avons appris", "What we learned", "Lo que aprendimos")
            } else {
                L("Ce que j'ai appris", "What I learned", "Lo que aprendí")
            }

            if (sideBySideInputs) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                        verticalAlignment = Alignment.Top
                    ) {
                        SoftWarmTextField(
                            value = articleDraft,
                            onValueChange = {
                                articleDraft = it
                                onArticleChange(it)
                            },
                            placeholder = articlePlaceholder,
                            singleLine = true,
                            trailingContent = {
                                IconButton(
                                    onClick = onOpenArticlePicker,
                                    modifier = Modifier
                                        .size(32.dp)
                                        .desktopPointerHover()
                                ) {
                                    Icon(
                                        imageVector = Icons.Default.AutoAwesome,
                                        contentDescription = pickCachedDesc,
                                        tint = MaterialTheme.colorScheme.primary,
                                        modifier = Modifier.size(16.dp)
                                    )
                                }
                            },
                            modifier = Modifier
                                .weight(1f)
                                .testTag("article_input_${session.id}")
                        )
                        SoftWarmTextField(
                            value = notesDraft,
                            onValueChange = {
                                notesDraft = it
                                onNotesChange(it)
                            },
                            placeholder = notesPlaceholder,
                            singleLine = false,
                            modifier = Modifier
                                .weight(1.25f)
                                .testTag("learned_notes_input_${session.id}")
                        )
                    }
                } else {
                    Column(modifier = Modifier.fillMaxWidth()) {
                        SoftWarmTextField(
                            value = articleDraft,
                            onValueChange = {
                                articleDraft = it
                                onArticleChange(it)
                            },
                            placeholder = articlePlaceholder,
                            singleLine = true,
                            trailingContent = {
                                IconButton(
                                    onClick = onOpenArticlePicker,
                                    modifier = Modifier.size(32.dp)
                                ) {
                                    Icon(
                                        imageVector = Icons.Default.AutoAwesome,
                                        contentDescription = pickCachedDesc,
                                        tint = MaterialTheme.colorScheme.primary,
                                        modifier = Modifier.size(16.dp)
                                    )
                                }
                            },
                            modifier = Modifier.testTag("article_input_${session.id}")
                        )

                        Spacer(modifier = Modifier.height(6.dp))

                        SoftWarmTextField(
                            value = notesDraft,
                            onValueChange = {
                                notesDraft = it
                                onNotesChange(it)
                            },
                            placeholder = notesPlaceholder,
                            singleLine = false,
                            modifier = Modifier.testTag("learned_notes_input_${session.id}")
                        )
                    }
            }

            Spacer(modifier = Modifier.height(10.dp))

            // Boutons d'action arrondis : Changer le thème | Vers mon étude personnelle | Partager
            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                OutlinedButton(
                    onClick = onOpenThemeEditor,
                    shape = RoundedCornerShape(10.dp),
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
                    contentPadding = PaddingValues(horizontal = 12.dp, vertical = 6.dp),
                    modifier = Modifier.testTag("change_theme_button_${session.id}")
                ) {
                    Text(
                        text = if (session.theme.isBlank()) {
                            L("Ajouter un thème", "Add topic", "Añadir tema")
                        } else {
                            L("Changer le thème", "Change topic", "Cambiar tema")
                        },
                        fontSize = 12.5.sp,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                }

                if (session.theme.isNotBlank()) {
                    OutlinedButton(
                        onClick = onOpenFunActivities,
                        shape = RoundedCornerShape(10.dp),
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.secondary.copy(alpha = 0.65f)),
                        contentPadding = PaddingValues(horizontal = 10.dp, vertical = 6.dp),
                        modifier = Modifier
                            .minimumInteractiveComponentSize()
                            .desktopPointerHover()
                            .testTag("fun_activities_button_${session.id}")
                    ) {
                        Icon(
                            imageVector = Icons.Default.Extension,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.secondary,
                            modifier = Modifier.size(15.dp)
                        )
                        Spacer(modifier = Modifier.width(4.dp))
                        Text(
                            text = L("Activités ludiques", "Fun activities", "Actividades lúdicas"),
                            fontSize = 12.5.sp,
                            color = MaterialTheme.colorScheme.secondary,
                            fontWeight = FontWeight.SemiBold
                        )
                    }
                }

                if (isFamily) {
                    OutlinedButton(
                        onClick = onCopyToPersonal,
                        shape = RoundedCornerShape(10.dp),
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
                        contentPadding = PaddingValues(horizontal = 12.dp, vertical = 6.dp),
                        modifier = Modifier.testTag("copy_to_personal_button_${session.id}")
                    ) {
                        Text(
                            text = L("Vers mon étude personnelle", "To personal study", "A mi estudio personal"),
                            fontSize = 12.5.sp,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                    }
                }

                OutlinedButton(
                    onClick = onShareSession,
                    shape = RoundedCornerShape(10.dp),
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.5f)),
                    contentPadding = PaddingValues(horizontal = 10.dp, vertical = 6.dp),
                    modifier = Modifier.testTag("share_session_button_${session.id}")
                ) {
                    Icon(
                        imageVector = Icons.Default.Share,
                        contentDescription = L("Partager avec mon conjoint", "Share with spouse", "Compartir con mi cónyuge"),
                        tint = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.size(14.dp)
                    )
                    Spacer(modifier = Modifier.width(4.dp))
                    Text(
                        text = L("Partager", "Share", "Compartir"),
                        fontSize = 12.5.sp,
                        color = MaterialTheme.colorScheme.primary
                    )
                }
            }
        }
    }
}

@Composable
private fun SoftWarmTextField(
    value: String,
    onValueChange: (String) -> Unit,
    placeholder: String,
    singleLine: Boolean,
    modifier: Modifier = Modifier,
    trailingContent: (@Composable () -> Unit)? = null
) {
    Surface(
        shape = RoundedCornerShape(10.dp),
        color = MaterialTheme.colorScheme.surface,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.7f)),
        modifier = modifier.fillMaxWidth()
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 12.dp, vertical = if (singleLine) 8.dp else 10.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Box(modifier = Modifier.weight(1f)) {
                if (value.isEmpty()) {
                    Text(
                        text = placeholder,
                        style = MaterialTheme.typography.bodySmall,
                        fontSize = 13.sp,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                BasicTextField(
                    value = value,
                    onValueChange = onValueChange,
                    singleLine = singleLine,
                    maxLines = if (singleLine) 1 else 4,
                    textStyle = TextStyle(
                        color = MaterialTheme.colorScheme.onSurface,
                        fontSize = 13.5.sp,
                        fontWeight = FontWeight.Medium
                    ),
                    cursorBrush = SolidColor(MaterialTheme.colorScheme.primary),
                    modifier = Modifier.fillMaxWidth()
                )
            }
            if (trailingContent != null) {
                trailingContent()
            }
        }
    }
}

@Composable
private fun PersonalStudyDailyReminderCard(
    isEnabled: Boolean,
    summaryText: String,
    onOpenPlanner: () -> Unit
) {
    Surface(
        shape = RoundedCornerShape(14.dp),
        color = if (isEnabled) {
            MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.5f)
        } else {
            MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.55f)
        },
        border = BorderStroke(
            width = 1.dp,
            color = if (isEnabled) MaterialTheme.colorScheme.primary.copy(alpha = 0.45f) else MaterialTheme.colorScheme.outlineVariant
        ),
        modifier = Modifier
            .fillMaxWidth()
            .desktopPointerHover()
            .clickable { onOpenPlanner() }
            .testTag("personal_daily_reminder_card")
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 12.dp, vertical = 10.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier.weight(1f)
            ) {
                Icon(
                    imageVector = Icons.Default.Schedule,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.size(20.dp)
                )
                Spacer(modifier = Modifier.width(8.dp))
                Column {
                    Text(
                        text = if (isEnabled) {
                            L("Rappel quotidien actif", "Daily reminder active", "Recordatorio diario activo")
                        } else {
                            L("Planifier l'étude quotidienne", "Plan daily study", "Planificar estudio diario")
                        },
                        style = MaterialTheme.typography.labelLarge,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    Text(
                        text = summaryText,
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }
            Spacer(modifier = Modifier.width(8.dp))
            OutlinedButton(
                onClick = onOpenPlanner,
                shape = RoundedCornerShape(10.dp),
                contentPadding = PaddingValues(horizontal = 10.dp, vertical = 5.dp),
                modifier = Modifier
                    .desktopPointerHover()
                    .testTag("open_personal_daily_planner_button")
            ) {
                Text(
                    text = if (isEnabled) L("Modifier", "Edit", "Editar") else L("Planifier", "Schedule", "Planificar"),
                    fontSize = 12.sp,
                    fontWeight = FontWeight.Bold
                )
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun CurrentWeekAndAiSection(
    profileType: String,
    currentWeekSession: StudySessionEntity?,
    hasAnyAssignedUpcomingTheme: Boolean,
    isFamily: Boolean,
    onOpenAiGenerator: () -> Unit,
    onOpenSettings: () -> Unit,
    onOpenThemeEditor: (StudySessionEntity) -> Unit,
    onOpenFunActivities: (StudySessionEntity) -> Unit = {},
    onToggleDone: (StudySessionEntity) -> Unit,
    onOpenDirectUrl: (url: String, title: String) -> Unit
) {
    val appLanguage = LocalAppLanguage.current
    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
        // 1. Semaine en cours
        Card(
            shape = RoundedCornerShape(16.dp),
            colors = CardDefaults.cardColors(
                containerColor = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.48f)
            ),
            border = BorderStroke(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.35f)),
            modifier = Modifier
                .fillMaxWidth()
                .testTag("current_week_spotlight_$profileType")
        ) {
            Column(
                modifier = Modifier.padding(14.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Surface(
                            shape = RoundedCornerShape(8.dp),
                            color = MaterialTheme.colorScheme.primary
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Icon(
                                    imageVector = Icons.Default.Today,
                                    contentDescription = null,
                                    tint = MaterialTheme.colorScheme.onPrimary,
                                    modifier = Modifier.size(13.dp)
                                )
                                Spacer(modifier = Modifier.width(4.dp))
                                Text(
                                    text = L("Semaine en cours", "Current week", "Semana actual"),
                                    style = MaterialTheme.typography.labelSmall,
                                    fontWeight = FontWeight.Bold,
                                    color = MaterialTheme.colorScheme.onPrimary
                                )
                            }
                        }
                        if (currentWeekSession != null) {
                            Spacer(modifier = Modifier.width(8.dp))
                            Text(
                                text = AppDateLocalization.formatShortDateFromIso(
                                    currentWeekSession.mondayDateIso,
                                    currentWeekSession.mondayDateShortFr,
                                    appLanguage
                                ),
                                style = MaterialTheme.typography.labelMedium,
                                fontWeight = FontWeight.SemiBold,
                                color = MaterialTheme.colorScheme.onPrimaryContainer
                            )
                        }
                    }

                    if (currentWeekSession != null && currentWeekSession.theme.isNotBlank()) {
                        FilterChip(
                            selected = currentWeekSession.isCompleted,
                            onClick = { onToggleDone(currentWeekSession) },
                            label = {
                                Text(
                                    text = if (currentWeekSession.isCompleted) {
                                        L("Terminée", "Done", "Hecha")
                                    } else {
                                        L("À faire", "To do", "Pendiente")
                                    },
                                    fontSize = 11.sp
                                )
                            },
                            leadingIcon = if (currentWeekSession.isCompleted) {
                                { Icon(Icons.Default.Check, contentDescription = null, modifier = Modifier.size(14.dp)) }
                            } else null
                        )
                    }
                }

                if (currentWeekSession != null && currentWeekSession.theme.isNotBlank()) {
                    val locTheme = StudyContentLocalization.translateTheme(currentWeekSession.theme, appLanguage)
                    val locRefs = StudyContentLocalization.translateReferences(currentWeekSession.references, appLanguage)
                    Text(
                        text = locTheme,
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.ExtraBold,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    if (locRefs.isNotBlank()) {
                        Text(
                            text = locRefs,
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.primary,
                            fontWeight = FontWeight.Medium
                        )
                    }

                    val spotlightLinks = remember(currentWeekSession, appLanguage) {
                        val resolved = SessionLinksHelper.resolveSessionLinks(
                            themeTitle = currentWeekSession.theme,
                            chosenArticle = currentWeekSession.chosenArticle,
                            notes = currentWeekSession.notes,
                            jwSuggestedUrl = currentWeekSession.jwOrgSuggestedUrl,
                            lang = appLanguage
                        )
                        if (resolved.isNotEmpty()) resolved
                        else listOfNotNull(
                            SessionLinksHelper.fallbackSearchLinkForTheme(
                                themeTitle = currentWeekSession.theme,
                                references = currentWeekSession.references,
                                lang = appLanguage
                            )
                        )
                    }
                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        spotlightLinks.forEachIndexed { idx, link ->
                            OutlinedButton(
                                onClick = { onOpenDirectUrl(link.url, locTheme) },
                                shape = RoundedCornerShape(10.dp),
                                contentPadding = PaddingValues(horizontal = 10.dp, vertical = 5.dp),
                                modifier = Modifier
                                    .minimumInteractiveComponentSize()
                                    .testTag("current_week_link_${profileType}_$idx")
                            ) {
                                Icon(Icons.Default.OpenInBrowser, contentDescription = null, modifier = Modifier.size(15.dp))
                                Spacer(modifier = Modifier.width(5.dp))
                                Text(link.label, fontSize = 12.sp, fontWeight = FontWeight.SemiBold)
                            }
                        }
                        OutlinedButton(
                            onClick = { onOpenFunActivities(currentWeekSession) },
                            shape = RoundedCornerShape(10.dp),
                            border = BorderStroke(1.dp, MaterialTheme.colorScheme.secondary.copy(alpha = 0.65f)),
                            contentPadding = PaddingValues(horizontal = 10.dp, vertical = 5.dp),
                            modifier = Modifier
                                .minimumInteractiveComponentSize()
                                .desktopPointerHover()
                                .testTag("current_week_fun_activities_button_$profileType")
                        ) {
                            Icon(
                                imageVector = Icons.Default.Extension,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.secondary,
                                modifier = Modifier.size(15.dp)
                            )
                            Spacer(modifier = Modifier.width(5.dp))
                            Text(
                                text = L("Activités ludiques", "Fun activities", "Actividades lúdicas"),
                                fontSize = 12.sp,
                                fontWeight = FontWeight.SemiBold,
                                color = MaterialTheme.colorScheme.secondary
                            )
                        }
                        TextButton(
                            onClick = { onOpenThemeEditor(currentWeekSession) },
                            modifier = Modifier.minimumInteractiveComponentSize()
                        ) {
                            Icon(Icons.Default.Edit, contentDescription = null, modifier = Modifier.size(15.dp))
                            Spacer(modifier = Modifier.width(4.dp))
                            Text(L("Modifier", "Edit", "Editar"), fontSize = 12.sp)
                        }
                    }
                } else {
                    Text(
                        text = if (isFamily) {
                            L(
                                "Votre programme de Culte familial démarre sur cette semaine. Utilisez l'IA pour générer automatiquement 1 semaine, 1, 3 ou 6 mois, ou 1 an selon votre foyer.",
                                "Your Family Worship starts on this week. Use AI to automatically generate 1 week, 1, 3, or 6 months, or 1 year for your household.",
                                "Tu Adoración en familia inicia esta semana. Usa la IA para generar automáticamente 1 semana, 1, 3 o 6 meses, o 1 año."
                            )
                        } else {
                            L(
                                "Votre Étude individuelle démarre sur cette semaine. Générez avec l'IA 1 semaine, 1, 3 ou 6 mois, ou 1 an selon vos besoins.",
                                "Your Personal Study starts on this week. Use AI to generate 1 week, 1, 3, or 6 months, or 1 year around your goals.",
                                "Tu Estudio personal inicia esta semana. Genera con IA 1 semana, 1, 3 o 6 meses, o 1 año según tus objetivos."
                            )
                        },
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Button(
                            onClick = onOpenAiGenerator,
                            shape = RoundedCornerShape(10.dp),
                            modifier = Modifier
                                .minimumInteractiveComponentSize()
                                .testTag("open_ai_program_generator_$profileType")
                        ) {
                            Icon(Icons.Default.AutoAwesome, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(
                                L("Générer avec l'IA", "Generate with AI", "Generar con IA"),
                                fontWeight = FontWeight.Bold,
                                fontSize = 12.5.sp
                            )
                        }
                        if (currentWeekSession != null) {
                            OutlinedButton(
                                onClick = { onOpenThemeEditor(currentWeekSession) },
                                shape = RoundedCornerShape(10.dp),
                                modifier = Modifier.minimumInteractiveComponentSize()
                            ) {
                                Text(L("Saisir un thème", "Enter a topic", "Escribir un tema"), fontSize = 12.5.sp)
                            }
                        }
                        OutlinedButton(
                            onClick = onOpenSettings,
                            shape = RoundedCornerShape(10.dp),
                            modifier = Modifier.minimumInteractiveComponentSize()
                        ) {
                            Icon(Icons.Default.Settings, contentDescription = null, modifier = Modifier.size(15.dp))
                            Spacer(modifier = Modifier.width(4.dp))
                            Text(L("Profil", "Profile", "Perfil"), fontSize = 12.5.sp)
                        }
                    }
                }
            }
        }

        // 2. Barre d'action IA rapide (toujours accessible si un programme existe déjà)
        if (hasAnyAssignedUpcomingTheme) {
            AiGeneratorQuickCard(
                profileType = profileType,
                isFamily = isFamily,
                familySummaryLabel = "",
                onOpenAiGenerator = onOpenAiGenerator,
                onOpenSettings = onOpenSettings,
                compact = true
            )
        }
    }
}

@Composable
private fun AiGeneratorQuickCard(
    profileType: String,
    isFamily: Boolean,
    familySummaryLabel: String,
    onOpenAiGenerator: () -> Unit,
    onOpenSettings: () -> Unit,
    compact: Boolean = false
) {
    Surface(
        shape = RoundedCornerShape(14.dp),
        color = MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.45f),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.secondary.copy(alpha = 0.28f)),
        modifier = Modifier
            .fillMaxWidth()
            .testTag("ai_program_hero_card_$profileType")
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 12.dp, vertical = if (compact) 8.dp else 12.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier.weight(1f)
            ) {
                Icon(
                    imageVector = Icons.Default.AutoAwesome,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.size(18.dp)
                )
                Spacer(modifier = Modifier.width(8.dp))
                Column {
                    Text(
                        text = L(
                            "Générer avec l'IA (1 sem. · 1, 3, 6 mois · 1 an)",
                            "Generate with AI (1 wk · 1, 3, 6 mo · 1 yr)",
                            "Generar con IA (1 sem. · 1, 3, 6 meses · 1 año)"
                        ),
                        style = MaterialTheme.typography.labelLarge,
                        fontWeight = FontWeight.Bold
                    )
                    if (!compact) {
                        val sub = if (isFamily && familySummaryLabel.isNotBlank()) {
                            "$familySummaryLabel · "
                        } else ""
                        Text(
                            text = sub + L(
                                "Créez votre planning sur mesure selon vos besoins et votre profil",
                                "Build a tailored schedule from your situation and specific needs",
                                "Crea un programa a medida según tu perfil y necesidades"
                            ),
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            maxLines = 2,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }
            }
            Spacer(modifier = Modifier.width(8.dp))
            Row(verticalAlignment = Alignment.CenterVertically) {
                IconButton(
                    onClick = onOpenSettings,
                    modifier = Modifier.minimumInteractiveComponentSize()
                ) {
                    Icon(
                        imageVector = Icons.Default.Settings,
                        contentDescription = L("Paramètres", "Settings", "Ajustes"),
                        tint = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.size(18.dp)
                    )
                }
                Button(
                    onClick = onOpenAiGenerator,
                    shape = RoundedCornerShape(10.dp),
                    contentPadding = PaddingValues(horizontal = 12.dp, vertical = 6.dp),
                    modifier = Modifier
                        .minimumInteractiveComponentSize()
                        .testTag("quick_open_ai_generator_$profileType")
                ) {
                    Text(L("Générer", "Generate", "Generar"), fontSize = 12.sp, fontWeight = FontWeight.Bold)
                }
            }
        }
    }
}

@Composable
private fun UpcomingProgramsHeaderRow(
    profileType: String,
    showPastMonths: Boolean,
    onToggleShowPast: () -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 2.dp, vertical = 2.dp)
            .testTag("upcoming_programs_header_$profileType"),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(
            text = if (showPastMonths) {
                L("Toutes les semaines (passées et à venir)", "All weeks (past & upcoming)", "Todas las semanas (pasadas y próximas)")
            } else {
                L("Programmes à venir (dès cette semaine)", "Upcoming programs (from this week)", "Programas próximos (desde esta semana)")
            },
            style = MaterialTheme.typography.titleSmall,
            fontWeight = FontWeight.Bold,
            color = MaterialTheme.colorScheme.onSurface
        )
        TextButton(
            onClick = onToggleShowPast,
            modifier = Modifier.minimumInteractiveComponentSize()
        ) {
            Icon(Icons.Default.History, contentDescription = null, modifier = Modifier.size(15.dp))
            Spacer(modifier = Modifier.width(4.dp))
            Text(
                text = if (showPastMonths) {
                    L("À venir seul.", "Upcoming only", "Solo próximos")
                } else {
                    L("Voir passés", "Show past", "Ver pasados")
                },
                fontSize = 11.5.sp
            )
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun TailoredFamilySuggestionsCard(
    isFamily: Boolean,
    familySummaryLabel: String,
    suggestionCategories: List<String>,
    selectedFilter: String?,
    suggestions: List<StudyThemeIdea>,
    verticalCards: Boolean = false,
    quickReloadTestTag: String = "quick_ai_generate_button",
    onSelectFilter: (String?) -> Unit,
    onApplyTheme: (StudyThemeIdea) -> Unit,
    onOpenAiGenerator: () -> Unit = {},
    onConfigureFamily: () -> Unit,
    onOpenInAppUrl: (url: String, title: String) -> Unit = { _, _ -> }
) {
    val appLanguage = LocalAppLanguage.current
    Card(
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(
            containerColor = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.35f)
        ),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.25f)),
        modifier = Modifier
            .fillMaxWidth()
            .testTag("tailored_family_suggestions_card")
    ) {
        Column(
            modifier = Modifier.padding(12.dp),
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
                        imageVector = Icons.Default.AutoAwesome,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.size(16.dp)
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    Column {
                        Text(
                            text = if (isFamily) {
                                L(
                                    "Thèmes enregistrés • $familySummaryLabel",
                                    "Saved topics • $familySummaryLabel",
                                    "Temas guardados • $familySummaryLabel"
                                )
                            } else {
                                L(
                                    "Mes thèmes enregistrés",
                                    "My saved topics",
                                    "Mis temas guardados"
                                )
                            },
                            style = MaterialTheme.typography.labelLarge,
                            fontWeight = FontWeight.Bold,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }
                TextButton(
                    onClick = onConfigureFamily,
                    contentPadding = PaddingValues(horizontal = 8.dp, vertical = 2.dp),
                    modifier = Modifier
                        .desktopPointerHover()
                        .testTag("configure_family_profile_link")
                ) {
                    Text(
                        text = L("Paramètres", "Settings", "Ajustes"),
                        fontSize = 12.sp,
                        fontWeight = FontWeight.Bold,
                        maxLines = 1
                    )
                }
            }

            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                OutlinedButton(
                    onClick = onOpenAiGenerator,
                    shape = RoundedCornerShape(10.dp),
                    contentPadding = PaddingValues(horizontal = 10.dp, vertical = 4.dp),
                    modifier = Modifier
                        .desktopPointerHover()
                        .testTag(quickReloadTestTag)
                ) {
                    Icon(
                        imageVector = Icons.Default.AutoAwesome,
                        contentDescription = null,
                        modifier = Modifier.size(15.dp)
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(
                        text = L("Générer avec l'IA", "Generate with AI", "Generar con IA"),
                        fontSize = 12.sp,
                        fontWeight = FontWeight.SemiBold,
                        maxLines = 1
                    )
                }
            }

            if (suggestionCategories.size > 1) {
                LazyRow(
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    item(key = "filter_all") {
                        FilterChip(
                            selected = selectedFilter == null,
                            onClick = { onSelectFilter(null) },
                            label = { Text(L("Tous", "All", "Todos"), fontSize = 11.sp) },
                            modifier = Modifier.desktopPointerHover()
                        )
                    }
                    items(suggestionCategories, key = { it }) { category ->
                        FilterChip(
                            selected = selectedFilter == category,
                            onClick = { onSelectFilter(category) },
                            label = {
                                Text(
                                    StudyContentLocalization.translateCategoryLabel(category, appLanguage),
                                    fontSize = 11.sp
                                )
                            },
                            modifier = Modifier.desktopPointerHover()
                        )
                    }
                }
            }

            if (verticalCards) {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    suggestions.take(10).forEach { idea ->
                        SuggestedThemeIdeaCard(
                            idea = idea,
                            onApplyTheme = { onApplyTheme(idea) },
                            onOpenUrl = onOpenInAppUrl,
                            modifier = Modifier.fillMaxWidth()
                        )
                    }
                }
            } else {
                LazyRow(
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    items(suggestions, key = { "${it.category}_${it.title}" }) { idea ->
                        SuggestedThemeIdeaCard(
                            idea = idea,
                            onApplyTheme = { onApplyTheme(idea) },
                            onOpenUrl = onOpenInAppUrl,
                            modifier = Modifier.width(245.dp)
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun SuggestedThemeIdeaCard(
    idea: StudyThemeIdea,
    onApplyTheme: () -> Unit,
    onOpenUrl: (url: String, title: String) -> Unit,
    modifier: Modifier = Modifier
) {
    val appLanguage = LocalAppLanguage.current
    val locCategory = remember(idea, appLanguage) { idea.localizedCategory(appLanguage) }
    val locTitle = remember(idea, appLanguage) { idea.localizedTitle(appLanguage) }
    val locRefs = remember(idea, appLanguage) { idea.localizedReferences(appLanguage) }
    val locPlan = remember(idea, appLanguage) { idea.localizedStudyPlan(appLanguage) }
    val locUrl = remember(idea, appLanguage) { idea.localizedSourceUrl(appLanguage) }

    Card(
        shape = RoundedCornerShape(12.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
        modifier = modifier
    ) {
        Column(
            modifier = Modifier.padding(10.dp),
            verticalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            Surface(
                shape = RoundedCornerShape(6.dp),
                color = MaterialTheme.colorScheme.primaryContainer
            ) {
                Text(
                    text = locCategory,
                    modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp),
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onPrimaryContainer,
                    fontSize = 10.sp
                )
            }
            Text(
                text = locTitle,
                style = MaterialTheme.typography.bodySmall,
                fontWeight = FontWeight.Bold,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis
            )
            Text(
                text = locRefs,
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.primary,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            if (locPlan.isNotBlank()) {
                Text(
                    text = locPlan,
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis
                )
            }
            if (locUrl.isNotBlank()) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier
                        .minimumInteractiveComponentSize()
                        .desktopPointerHover()
                        .clickable { onOpenUrl(locUrl, locTitle) }
                ) {
                    Icon(
                        imageVector = Icons.Default.OpenInBrowser,
                        contentDescription = L("Ouvrir dans l'app", "Open in app", "Abrir en la app"),
                        tint = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.size(13.dp)
                    )
                    Spacer(modifier = Modifier.width(4.dp))
                    Text(
                        text = L(
                            "Lire dans l'application",
                            "Read in app",
                            "Leer en la app"
                        ),
                        style = MaterialTheme.typography.labelSmall,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.primary,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }
            OutlinedButton(
                onClick = onApplyTheme,
                shape = RoundedCornerShape(8.dp),
                contentPadding = PaddingValues(horizontal = 8.dp, vertical = 4.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .desktopPointerHover()
                    .testTag("apply_tailored_theme_${idea.title.hashCode()}")
            ) {
                Text(
                    L("Appliquer à la prochaine séance", "Apply to next session", "Aplicar a la próxima sesión"),
                    fontSize = 11.sp
                )
            }
        }
    }
}


