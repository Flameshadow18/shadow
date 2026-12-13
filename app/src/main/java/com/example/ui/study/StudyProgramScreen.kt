package com.example.ui.study

import android.content.Intent
import android.net.Uri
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
import androidx.compose.foundation.layout.BoxWithConstraints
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
import androidx.compose.material.icons.automirrored.filled.LibraryBooks
import androidx.compose.material.icons.automirrored.filled.MenuBook
import androidx.compose.material.icons.automirrored.filled.ViewList
import androidx.compose.material.icons.filled.AdminPanelSettings
import androidx.compose.material.icons.filled.ArrowDropDown
import androidx.compose.material.icons.filled.ArrowRight
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.AutoStories
import androidx.compose.material.icons.filled.Autorenew
import androidx.compose.material.icons.filled.CalendarMonth
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Clear
import androidx.compose.material.icons.filled.CloudDone
import androidx.compose.material.icons.filled.CloudOff
import androidx.compose.material.icons.filled.ExpandLess
import androidx.compose.material.icons.filled.ExpandMore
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
import androidx.compose.material.icons.filled.Share
import androidx.compose.material.icons.filled.Tune
import com.example.reminder.StudyNotificationManager
import com.example.reminder.StudyReminderType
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
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.data.local.JwArticleCacheEntity
import com.example.data.local.StudyCatalogSection
import com.example.data.local.StudyMaterialsCatalog
import com.example.data.local.StudyProgramSeedData
import com.example.data.local.StudySessionEntity
import com.example.data.local.StudyThemeIdea
import com.example.data.remote.FamilyType
import com.example.data.remote.JwOrgContentService
import com.example.ui.adaptive.LocalAdaptiveWindowInfo
import com.example.ui.adaptive.desktopPointerHover
import com.example.ui.theme.warmHeaderBackgroundBrush
import com.example.ui.theme.warmScreenBackgroundBrush
import com.example.utils.NotesExportAndShareHelper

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
        screenTitle = "Culte familial",
        screenSubtitle = "Programme partagé avec votre foyer",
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
        screenTitle = "Étude individuelle",
        screenSubtitle = "Programme personnel strictement privé",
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
    val context = LocalContext.current
    val isFamily = uiState.profileType == StudyProgramSeedData.PROFILE_FAMILY

    var sessionForThemeEdit by remember { mutableStateOf<StudySessionEntity?>(null) }
    var sessionForArticlePicker by remember { mutableStateOf<StudySessionEntity?>(null) }
    var shareModalTitle by remember { mutableStateOf<String?>(null) }
    var shareModalMessage by remember { mutableStateOf<String?>(null) }
    var showCommunityDialog by remember { mutableStateOf(false) }
    var communityDialogInitialTab by remember { mutableStateOf(0) }
    var showStudyRemindersDialog by remember { mutableStateOf(false) }
    var showPersonalDailyPlannerDialog by remember { mutableStateOf(false) }
    var showMaterialsLibraryDialog by remember { mutableStateOf(false) }
    var materialsLibrarySection by remember { mutableStateOf<StudyCatalogSection?>(null) }
    var showResetReloadThemesDialog by remember { mutableStateOf(false) }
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
        ) to "Rappel quotidien désactivé",
        showPersonalDailyPlannerDialog,
        showStudyRemindersDialog
    ) {
        value = withContext(Dispatchers.IO) {
            val mgr = StudyNotificationManager(context)
            mgr.getConfig(StudyReminderType.PERSONAL_STUDY) to mgr.getPersonalDailySummaryFr()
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
                                "${uiState.activeFamilyViewProfile.labelFr} · ${uiState.completedSessionsCount}/${uiState.totalSessionsCount} (${uiState.progressPercent}%)"
                            } else {
                                "Privé · ${uiState.completedSessionsCount}/${uiState.totalSessionsCount} (${uiState.progressPercent}%)"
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
                            contentDescription = if (showStudyControls) "Masquer les paramètres" else "Afficher les paramètres",
                            tint = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.size(16.dp)
                        )
                        Spacer(modifier = Modifier.width(4.dp))
                        Text(
                            text = if (showStudyControls) {
                                "Masquer"
                            } else if (activeStudyBadgeCount > 0) {
                                "Options ($activeStudyBadgeCount)"
                            } else {
                                "Options"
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
                                    contentDescription = "Thèmes communautaires",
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
                                        contentDescription = "Actualiser depuis jw.org",
                                        modifier = Modifier.size(16.dp)
                                    )
                                }
                                Spacer(modifier = Modifier.width(4.dp))
                                Text("jw.org", fontSize = 12.sp, fontWeight = FontWeight.SemiBold)
                            }

                            OutlinedButton(
                                onClick = { showResetReloadThemesDialog = true },
                                enabled = !uiState.isUpdatingThemes,
                                shape = RoundedCornerShape(10.dp),
                                contentPadding = PaddingValues(horizontal = 10.dp, vertical = 6.dp),
                                modifier = Modifier
                                    .desktopPointerHover()
                                    .testTag("reset_reload_themes_button_${uiState.profileType}")
                            ) {
                                if (uiState.isUpdatingThemes) {
                                    CircularProgressIndicator(
                                        modifier = Modifier.size(16.dp),
                                        strokeWidth = 2.dp
                                    )
                                } else {
                                    Icon(
                                        imageVector = Icons.Default.Autorenew,
                                        contentDescription = "Charger de nouveaux thèmes ou réinitialiser",
                                        modifier = Modifier.size(16.dp)
                                    )
                                }
                                Spacer(modifier = Modifier.width(4.dp))
                                Text(
                                    text = "Nouveaux thèmes / Réinitialiser",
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
                                    imageVector = Icons.Default.AutoAwesome,
                                    contentDescription = "Ouvrir l'agent de recherche jw.org",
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
                                    contentDescription = "Rappels et notifications locales",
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
                                    contentDescription = "Exporter toutes les notes personnelles",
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
                                    imageVector = Icons.Default.FamilyRestroom,
                                    contentDescription = "Foyer et compte",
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
                                            "Adapté à : ${uiState.familySummaryLabel} · Partagé (${uiState.familyHousehold?.members?.size ?: 1})"
                                        } else {
                                            "Privé : visible uniquement par vous (non partagé à la famille)"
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
                                        text = "Modifier",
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
                                                text = profile.labelFr,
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
                                                text = "Foyer enregistré",
                                                fontSize = 11.sp
                                            )
                                        },
                                        leadingIcon = {
                                            Icon(
                                                imageVector = Icons.Default.Refresh,
                                                contentDescription = "Revenir au profil enregistré du foyer",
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
                                    label = { Text("Programme hebdo", fontSize = 12.sp, fontWeight = FontWeight.SemiBold) },
                                    leadingIcon = {
                                        Icon(Icons.AutoMirrored.Filled.ViewList, contentDescription = null, modifier = Modifier.size(16.dp))
                                    },
                                    modifier = Modifier.testTag("family_list_mode_chip")
                                )
                                FilterChip(
                                    selected = showFamilyCalendarMode,
                                    onClick = { showFamilyCalendarMode = true },
                                    label = { Text("Calendrier & Historique", fontSize = 12.sp, fontWeight = FontWeight.SemiBold) },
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
                                            "Filtrer l'historique des thèmes…"
                                        } else {
                                            "Rechercher thème, verset, note…"
                                        },
                                        fontSize = 13.sp
                                    )
                                },
                                leadingIcon = {
                                    Icon(Icons.Default.Search, contentDescription = "Rechercher", modifier = Modifier.size(18.dp))
                                },
                                trailingIcon = {
                                    if (uiState.searchQuery.isNotEmpty()) {
                                        IconButton(onClick = { viewModel.onSearchQueryChanged("") }) {
                                            Icon(Icons.Default.Clear, contentDescription = "Effacer", modifier = Modifier.size(18.dp))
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
                                    label = { Text("À faire", fontSize = 12.sp) },
                                    leadingIcon = if (uiState.showOnlyPending) {
                                        { Icon(Icons.Default.Check, contentDescription = null, modifier = Modifier.size(15.dp)) }
                                    } else null
                                )

                                FilterChip(
                                    selected = uiState.showPastMonths,
                                    onClick = { viewModel.toggleShowPastMonths() },
                                    label = { Text("Passés", fontSize = 12.sp) },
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
                        text = "Aucune séance ne correspond à ce filtre",
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.Bold
                    )
                    TextButton(onClick = { viewModel.onSearchQueryChanged("") }) {
                        Text("Réinitialiser la recherche")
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
                    // Volet principal : Programme hebdomadaire par mois
                    LazyColumn(
                        modifier = Modifier
                            .weight(1.32f)
                            .fillMaxHeight()
                            .testTag("study_program_list_${uiState.profileType}"),
                        contentPadding = PaddingValues(bottom = 16.dp),
                        verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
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
                                    shareModalTitle = "Partager ${group.monthName}"
                                    shareModalMessage = NotesExportAndShareHelper.buildMonthSpouseShareMessage(
                                        group.monthName, group.sessions
                                    )
                                },
                                onToggleSessionDone = { session -> viewModel.toggleSessionDone(session) },
                                onArticleChange = { id, text -> viewModel.updateChosenArticle(id, text) },
                                onNotesChange = { id, text -> viewModel.updateNotes(id, text) },
                                onOpenThemeEditor = { session -> sessionForThemeEdit = session },
                                onOpenArticlePicker = { session -> sessionForArticlePicker = session },
                                onCopyToPersonal = { session -> viewModel.copyToPersonalStudy(session) },
                                onShareSession = { session ->
                                    shareModalTitle = "Partager avec mon conjoint"
                                    shareModalMessage = NotesExportAndShareHelper.buildSpouseShareMessage(session)
                                },
                                onOpenJwOrg = { query ->
                                    val url = JwOrgContentService.buildSearchUrl(query)
                                    runCatching {
                                        context.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(url)))
                                    }
                                },
                                onOpenDirectUrl = { url ->
                                    runCatching {
                                        context.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(url)))
                                    }
                                }
                            )
                        }
                    }

                    // Volet secondaire tablette / PC : Planification quotidienne + 78 matières & Thèmes suggérés
                    LazyColumn(
                        modifier = Modifier
                            .weight(0.88f)
                            .widthIn(min = 290.dp, max = 440.dp)
                            .fillMaxHeight(),
                        contentPadding = PaddingValues(bottom = 16.dp),
                        verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        if (!isFamily) {
                            item(key = "personal_daily_reminder_card") {
                                PersonalStudyDailyReminderCard(
                                    isEnabled = personalDailyConfig.enabled,
                                    summaryText = personalDailySummary,
                                    onOpenPlanner = { showPersonalDailyPlannerDialog = true }
                                )
                            }
                        }

                        item(key = "materials_library_banner") {
                            MaterialsLibraryShortcutCard(
                                isFamily = isFamily,
                                onOpenSection = { section ->
                                    materialsLibrarySection = section
                                    showMaterialsLibraryDialog = true
                                }
                            )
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
                                    quickReloadTestTag = "quick_reload_themes_button_${uiState.profileType}",
                                    onSelectFilter = { viewModel.setSuggestionFilter(it) },
                                    onApplyTheme = { viewModel.applySuggestedThemeToNextSession(it) },
                                    onOpenResetReloadThemes = { showResetReloadThemesDialog = true },
                                    onConfigureFamily = {
                                        if (isFamily) {
                                            onOpenFamilySettings()
                                        } else {
                                            materialsLibrarySection = StudyCatalogSection.PERSONAL
                                            showMaterialsLibraryDialog = true
                                        }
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
                if (!isFamily && uiState.searchQuery.isBlank()) {
                    item(key = "personal_daily_reminder_card") {
                        PersonalStudyDailyReminderCard(
                            isEnabled = personalDailyConfig.enabled,
                            summaryText = personalDailySummary,
                            onOpenPlanner = { showPersonalDailyPlannerDialog = true }
                        )
                    }
                }

                if (uiState.searchQuery.isBlank()) {
                    item(key = "materials_library_banner") {
                        MaterialsLibraryShortcutCard(
                            isFamily = isFamily,
                            onOpenSection = { section ->
                                materialsLibrarySection = section
                                showMaterialsLibraryDialog = true
                            }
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
                            quickReloadTestTag = "quick_reload_themes_button_${uiState.profileType}",
                            onSelectFilter = { viewModel.setSuggestionFilter(it) },
                            onApplyTheme = { viewModel.applySuggestedThemeToNextSession(it) },
                            onOpenResetReloadThemes = { showResetReloadThemesDialog = true },
                            onConfigureFamily = {
                                if (isFamily) {
                                    onOpenFamilySettings()
                                } else {
                                    materialsLibrarySection = StudyCatalogSection.PERSONAL
                                    showMaterialsLibraryDialog = true
                                }
                            }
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
                            shareModalTitle = "Partager ${group.monthName}"
                            shareModalMessage = NotesExportAndShareHelper.buildMonthSpouseShareMessage(
                                group.monthName, group.sessions
                            )
                        },
                        onToggleSessionDone = { session -> viewModel.toggleSessionDone(session) },
                        onArticleChange = { id, text -> viewModel.updateChosenArticle(id, text) },
                        onNotesChange = { id, text -> viewModel.updateNotes(id, text) },
                        onOpenThemeEditor = { session -> sessionForThemeEdit = session },
                        onOpenArticlePicker = { session -> sessionForArticlePicker = session },
                        onCopyToPersonal = { session -> viewModel.copyToPersonalStudy(session) },
                        onShareSession = { session ->
                            shareModalTitle = "Partager avec mon conjoint"
                            shareModalMessage = NotesExportAndShareHelper.buildSpouseShareMessage(session)
                        },
                        onOpenJwOrg = { query ->
                            val url = JwOrgContentService.buildSearchUrl(query)
                            runCatching {
                                context.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(url)))
                            }
                        },
                        onOpenDirectUrl = { url ->
                            runCatching {
                                context.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(url)))
                            }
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

    if (showMaterialsLibraryDialog) {
        StudyMaterialsLibraryDialog(
            customEntries = uiState.customThemeEntries,
            initialSection = materialsLibrarySection,
            onDismiss = { showMaterialsLibraryDialog = false },
            onApplyTheme = { idea ->
                viewModel.applySuggestedThemeToNextSession(idea)
            }
        )
    }

    if (showResetReloadThemesDialog) {
        ResetAndReloadThemesDialog(
            isFamily = isFamily,
            initialFamilyProfileLabel = uiState.familySummaryLabel,
            onDismiss = { showResetReloadThemesDialog = false },
            onLoadNewThemes = { source, includePastAndCompleted, keepExistingNotes ->
                viewModel.loadNewDifferentThemes(
                    context = context,
                    source = source,
                    includePastAndCompleted = includePastAndCompleted,
                    keepExistingNotes = keepExistingNotes
                )
                showResetReloadThemesDialog = false
            },
            onResetToInitial = { includePastAndCompleted, keepExistingNotes ->
                viewModel.resetThemesToInitial(
                    includePastAndCompleted = includePastAndCompleted,
                    keepExistingNotes = keepExistingNotes
                )
                showResetReloadThemesDialog = false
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
                        contentDescription = if (isExpanded) "Replier le mois" else "Déplier le mois",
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
                                text = "En cours",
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
                            contentDescription = "Partager le programme du mois",
                            tint = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.size(18.dp)
                        )
                    }
                }
            }

            if (isExpanded) {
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
                            onOpenArticlePicker = { onOpenArticlePicker(session) },
                            onCopyToPersonal = { onCopyToPersonal(session) },
                            onShareSession = { onShareSession(session) },
                            onOpenJwOrg = { onOpenJwOrg(session.theme) },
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
    onOpenArticlePicker: () -> Unit,
    onCopyToPersonal: () -> Unit,
    onShareSession: () -> Unit,
    onOpenJwOrg: () -> Unit,
    onOpenDirectUrl: (String) -> Unit
) {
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
            // Badge catégorie + Titre du thème en gras (même flow que l'image)
            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalArrangement = Arrangement.Center
            ) {
                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = MaterialTheme.colorScheme.primaryContainer
                ) {
                    Text(
                        text = session.objective,
                        modifier = Modifier.padding(horizontal = 9.dp, vertical = 3.dp),
                        style = MaterialTheme.typography.labelSmall,
                        fontWeight = FontWeight.SemiBold,
                        color = MaterialTheme.colorScheme.onPrimaryContainer
                    )
                }

                if (session.isCustomTheme) {
                    Surface(
                        shape = RoundedCornerShape(12.dp),
                        color = MaterialTheme.colorScheme.secondaryContainer
                    ) {
                        Text(
                            text = "Personnalisé",
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp),
                            style = MaterialTheme.typography.labelSmall,
                            fontWeight = FontWeight.SemiBold,
                            color = MaterialTheme.colorScheme.onSecondaryContainer
                        )
                    }
                }

                Text(
                    text = session.theme,
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.Bold,
                    textDecoration = if (session.isCompleted) TextDecoration.LineThrough else TextDecoration.None,
                    color = if (session.isCompleted) {
                        MaterialTheme.colorScheme.onSurfaceVariant
                    } else {
                        MaterialTheme.colorScheme.onSurface
                    }
                )
            }

            Spacer(modifier = Modifier.height(4.dp))

            // Date · Références · Chercher sur jw.org (lien bleu souligné)
            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(4.dp),
                verticalArrangement = Arrangement.Center
            ) {
                val metaPrefix = buildString {
                    append(session.mondayDateShortFr)
                    if (session.references.isNotBlank()) {
                        append(" · ")
                        append(session.references)
                    }
                    append(" · ")
                }
                Text(
                    text = metaPrefix,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Text(
                    text = "Chercher sur jw.org",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.primary,
                    fontWeight = FontWeight.Medium,
                    textDecoration = TextDecoration.Underline,
                    modifier = Modifier
                        .clickable { onOpenJwOrg() }
                        .testTag("jw_org_link_${session.id}")
                )
            }

            val directLinks = remember(session.id, session.theme, articleDraft, notesDraft, session.jwOrgSuggestedUrl) {
                StudyMaterialsCatalog.findResourceLinksForSession(
                    themeTitle = session.theme,
                    chosenArticle = articleDraft,
                    notes = notesDraft,
                    jwSuggestedUrl = session.jwOrgSuggestedUrl
                )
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
                            text = "Suggestion jw.org : ${session.jwOrgSuggestedTitle}",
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
                            placeholder = "Article choisi (titre ou lien jw.org)",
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
                                        contentDescription = "Choisir un article jw.org en cache",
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
                            placeholder = if (isFamily) "Ce que nous avons appris" else "Ce que j'ai appris",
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
                            placeholder = "Article choisi (titre ou lien jw.org)",
                            singleLine = true,
                            trailingContent = {
                                IconButton(
                                    onClick = onOpenArticlePicker,
                                    modifier = Modifier.size(32.dp)
                                ) {
                                    Icon(
                                        imageVector = Icons.Default.AutoAwesome,
                                        contentDescription = "Choisir un article jw.org en cache",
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
                            placeholder = if (isFamily) "Ce que nous avons appris" else "Ce que j'ai appris",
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
                        text = "Changer le thème",
                        fontSize = 12.5.sp,
                        color = MaterialTheme.colorScheme.onSurface
                    )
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
                            text = "Vers mon étude personnelle",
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
                        contentDescription = "Partager avec mon conjoint",
                        tint = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.size(14.dp)
                    )
                    Spacer(modifier = Modifier.width(4.dp))
                    Text(
                        text = "Partager",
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
                        text = if (isEnabled) "Rappel quotidien actif" else "Planifier l'étude quotidienne",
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
                    text = if (isEnabled) "Modifier" else "Planifier",
                    fontSize = 12.sp,
                    fontWeight = FontWeight.Bold
                )
            }
        }
    }
}

@Composable
private fun MaterialsLibraryShortcutCard(
    isFamily: Boolean,
    onOpenSection: (StudyCatalogSection?) -> Unit
) {
    Surface(
        shape = RoundedCornerShape(14.dp),
        color = MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.45f),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.secondary.copy(alpha = 0.25f)),
        modifier = Modifier
            .fillMaxWidth()
            .testTag("materials_library_shortcut_card")
    ) {
        Column(
            modifier = Modifier.padding(12.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clickable {
                        onOpenSection(if (isFamily) null else StudyCatalogSection.PERSONAL)
                    },
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier.weight(1f)
                ) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Filled.LibraryBooks,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.size(18.dp)
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Column {
                        Text(
                            text = "Matières & Livres (${StudyMaterialsCatalog.ALL_ENTRIES.size} thèmes ①②③)",
                            style = MaterialTheme.typography.labelLarge,
                            fontWeight = FontWeight.Bold
                        )
                        Text(
                            text = "Isaïe I & II · Daniel · Recherche de Dieu · Perspicace · Index · Marche",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }
                TextButton(
                    onClick = { onOpenSection(if (isFamily) null else StudyCatalogSection.PERSONAL) },
                    contentPadding = PaddingValues(horizontal = 8.dp, vertical = 2.dp),
                    modifier = Modifier.testTag("open_materials_library_button")
                ) {
                    Text("Explorer", fontSize = 12.sp, fontWeight = FontWeight.Bold)
                }
            }

            LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                val quickSections = if (isFamily) {
                    listOf(
                        StudyCatalogSection.ISAIAH,
                        StudyCatalogSection.DANIEL,
                        StudyCatalogSection.RELIGIONS,
                        StudyCatalogSection.INSIGHT_INDEX,
                        StudyCatalogSection.COUPLE,
                        StudyCatalogSection.CHILDREN,
                        StudyCatalogSection.TEENS,
                        StudyCatalogSection.DIFFICULTIES
                    )
                } else {
                    listOf(
                        StudyCatalogSection.ISAIAH,
                        StudyCatalogSection.DANIEL,
                        StudyCatalogSection.RELIGIONS,
                        StudyCatalogSection.INSIGHT_INDEX,
                        StudyCatalogSection.PERSONAL,
                        StudyCatalogSection.DIFFICULTIES,
                        StudyCatalogSection.COUPLE
                    )
                }
                items(quickSections, key = { it.name }) { section ->
                    val count = remember(section) { StudyMaterialsCatalog.countBySection(section) }
                    FilterChip(
                        selected = false,
                        onClick = { onOpenSection(section) },
                        label = { Text("${section.shortLabel} ($count)", fontSize = 11.sp) }
                    )
                }
            }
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
    quickReloadTestTag: String = "quick_reload_themes_button",
    onSelectFilter: (String?) -> Unit,
    onApplyTheme: (StudyThemeIdea) -> Unit,
    onOpenResetReloadThemes: () -> Unit = {},
    onConfigureFamily: () -> Unit
) {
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
                                "Idées de thèmes variés • $familySummaryLabel"
                            } else {
                                "Modules d'étude • Marche, Foi, Royaume, Versets"
                            },
                            style = MaterialTheme.typography.labelLarge,
                            fontWeight = FontWeight.Bold,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        Text(
                            text = if (isFamily) {
                                "Thèmes bibliques, plans ①②③ et idées adaptées au foyer"
                            } else {
                                "Parcours structurés ① Lire · ② Examiner · ③ Appliquer"
                            },
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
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
                        text = if (isFamily) "Configurer" else "Tout voir",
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
                    onClick = onOpenResetReloadThemes,
                    shape = RoundedCornerShape(10.dp),
                    contentPadding = PaddingValues(horizontal = 10.dp, vertical = 4.dp),
                    modifier = Modifier
                        .desktopPointerHover()
                        .testTag(quickReloadTestTag)
                ) {
                    Icon(
                        imageVector = Icons.Default.Autorenew,
                        contentDescription = "Charger de nouveaux thèmes ou réinitialiser",
                        modifier = Modifier.size(15.dp)
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(
                        text = "Nouveaux thèmes / Réinitialiser",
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
                            label = { Text("Tous (variés)", fontSize = 11.sp) },
                            modifier = Modifier.desktopPointerHover()
                        )
                    }
                    items(suggestionCategories, key = { it }) { category ->
                        FilterChip(
                            selected = selectedFilter == category,
                            onClick = { onSelectFilter(category) },
                            label = { Text(category, fontSize = 11.sp) },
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
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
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
                    text = idea.category,
                    modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp),
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onPrimaryContainer,
                    fontSize = 10.sp
                )
            }
            Text(
                text = idea.title,
                style = MaterialTheme.typography.bodySmall,
                fontWeight = FontWeight.Bold,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis
            )
            Text(
                text = idea.references,
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.primary,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            if (idea.studyPlan.isNotBlank()) {
                Text(
                    text = idea.studyPlan,
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis
                )
            }
            if (idea.sourceUrl.isNotBlank()) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier
                        .desktopPointerHover()
                        .clickable {
                            runCatching {
                                context.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(idea.sourceUrl)))
                            }
                        }
                ) {
                    Icon(
                        imageVector = Icons.Default.OpenInBrowser,
                        contentDescription = "Ouvrir la matière",
                        tint = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.size(13.dp)
                    )
                    Spacer(modifier = Modifier.width(4.dp))
                    Text(
                        text = "Accéder directement à la matière",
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
                Text("Appliquer à la prochaine séance", fontSize = 11.sp)
            }
        }
    }
}


