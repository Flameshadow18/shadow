package com.example.ui.agent

import android.content.Intent
import android.net.Uri
import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedVisibility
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
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.ArrowForward
import androidx.compose.material.icons.automirrored.filled.OpenInNew
import androidx.compose.material.icons.automirrored.filled.Send
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.CalendarMonth
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.DeleteSweep
import androidx.compose.material.icons.filled.ErrorOutline
import androidx.compose.material.icons.filled.EventAvailable
import androidx.compose.material.icons.filled.ExpandLess
import androidx.compose.material.icons.filled.ExpandMore
import androidx.compose.material.icons.filled.FamilyRestroom
import androidx.compose.material.icons.filled.LibraryAdd
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.Public
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Share
import androidx.compose.material.icons.filled.VerifiedUser
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.AssistChip
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Checkbox
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilledIconButton
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.IconButtonDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.minimumInteractiveComponentSize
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
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.data.local.CustomStudyThemeEntity
import com.example.data.local.StudyProgramSeedData
import com.example.data.local.StudySessionEntity
import com.example.data.local.StudyThemeCategory
import com.example.data.local.StudyThemeIdea
import com.example.data.remote.JwAgentStudyMode
import com.example.data.remote.JwOrgAgentSearchService
import com.example.data.remote.JwOrgVerifiedSource
import com.example.ui.adaptive.desktopPointerHover
import com.example.ui.study.FamilyCalendarHelper
import com.example.ui.theme.ForestGreenContainer
import com.example.ui.theme.ForestGreenOnContainer
import com.example.ui.theme.warmHeaderBackgroundBrush
import com.example.ui.theme.warmScreenBackgroundBrush
import java.util.Calendar
import java.util.Locale

private val STARTER_PROMPTS = listOf(
    "Trouve 3 thèmes d'étude ≥ 1 h sur jw.org et wol.jw.org pour notre culte en famille",
    "Des idées de culte familial (1 h minimum) avec activités pour enfants",
    "Propose 3 thèmes d'étude individuelle ≥ 1 h sur la foi et la prière (jw.org / WOL)",
    "Sujets sur jw.org et wol.jw.org pour adolescents face aux pressions scolaires",
    "Thèmes sur jw.org et wol.jw.org concernant la patience et la paix dans le couple"
)

private data class PlanningPickerRequest(
    val themes: List<JwAgentProposedTheme>,
    val selectedIndex: Int,
    val initialTargetProfile: String,
    val initialUseCustomDate: Boolean = true
)

private sealed interface AgentBannerFeedback {
    data class Planned(
        val themeTitle: String,
        val targetProfile: String,
        val dateLabel: String
    ) : AgentBannerFeedback

    data class SavedToLibrary(
        val themeTitle: String,
        val categoryLabel: String
    ) : AgentBannerFeedback
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun JwOrgAgentScreen(
    viewModel: JwOrgAgentViewModel,
    onClose: () -> Unit,
    onApplyToFamily: (StudyThemeIdea) -> Unit = {},
    onApplyToPersonal: (StudyThemeIdea) -> Unit = {},
    familySessions: List<StudySessionEntity> = emptyList(),
    personalSessions: List<StudySessionEntity> = emptyList(),
    onInsertIntoSession: (targetProfile: String, session: StudySessionEntity, idea: StudyThemeIdea) -> Unit = { _, _, _ -> },
    onInsertOnNewDate: (targetProfile: String, year: Int, monthZeroIndexed: Int, dayOfMonth: Int, idea: StudyThemeIdea) -> Unit = { _, _, _, _, _ -> },
    onSaveThemeToExistingLibrary: (idea: StudyThemeIdea, category: StudyThemeCategory, targetAudience: String) -> Unit = { idea, category, targetAudience ->
        viewModel.addThemeToExistingLibrary(idea, category, targetAudience)
    },
    onNavigateToPlanning: (targetProfile: String) -> Unit = {},
    onNavigateToThemes: () -> Unit = {},
    modifier: Modifier = Modifier
) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    val context = LocalContext.current
    var inputDraft by rememberSaveable { mutableStateOf("") }
    val listState = rememberLazyListState()
    var planningRequest by remember { mutableStateOf<PlanningPickerRequest?>(null) }
    var saveToThemesTarget by remember { mutableStateOf<StudyThemeIdea?>(null) }
    var bannerFeedback by remember { mutableStateOf<AgentBannerFeedback?>(null) }
    val hasPlanningData = familySessions.isNotEmpty() || personalSessions.isNotEmpty()

    BackHandler {
        onClose()
    }

    LaunchedEffect(uiState.messages.size, uiState.messages.lastOrNull()?.text?.length) {
        if (uiState.messages.isNotEmpty()) {
            listState.animateScrollToItem(uiState.messages.lastIndex)
        }
    }

    Column(
        modifier = modifier
            .fillMaxSize()
            .background(warmScreenBackgroundBrush())
            .testTag("jw_org_agent_screen")
    ) {
        // En-tête éditorial avec badge strict jw.org
        Surface(
            modifier = Modifier.fillMaxWidth(),
            color = MaterialTheme.colorScheme.surface,
            tonalElevation = 2.dp,
            shadowElevation = 2.dp
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(warmHeaderBackgroundBrush())
                    .windowInsetsPadding(WindowInsets.statusBars)
                    .padding(horizontal = 12.dp, vertical = 10.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier.weight(1f)
                    ) {
                        IconButton(
                            onClick = onClose,
                            modifier = Modifier
                                .minimumInteractiveComponentSize()
                                .desktopPointerHover()
                                .testTag("jw_agent_back_button")
                        ) {
                            Icon(
                                imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                                contentDescription = "Retour",
                                tint = MaterialTheme.colorScheme.onSurface
                            )
                        }
                        Spacer(modifier = Modifier.width(4.dp))
                        Surface(
                            shape = RoundedCornerShape(10.dp),
                            color = MaterialTheme.colorScheme.primaryContainer,
                            modifier = Modifier.size(34.dp)
                        ) {
                            Box(contentAlignment = Alignment.Center) {
                                Icon(
                                    imageVector = Icons.Default.AutoAwesome,
                                    contentDescription = null,
                                    tint = MaterialTheme.colorScheme.primary,
                                    modifier = Modifier.size(19.dp)
                                )
                            }
                        }
                        Spacer(modifier = Modifier.width(8.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = "Agent jw.org & WOL",
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.ExtraBold,
                                color = MaterialTheme.colorScheme.onSurface,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            Text(
                                text = "jw.org & wol.jw.org · Séances ≥ 1 h",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.primary,
                                fontWeight = FontWeight.SemiBold,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }

                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        Surface(
                            shape = RoundedCornerShape(20.dp),
                            color = ForestGreenContainer,
                            border = BorderStroke(1.dp, ForestGreenOnContainer.copy(alpha = 0.28f))
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Icon(
                                    imageVector = Icons.Default.VerifiedUser,
                                    contentDescription = null,
                                    tint = ForestGreenOnContainer,
                                    modifier = Modifier.size(13.dp)
                                )
                                Spacer(modifier = Modifier.width(4.dp))
                                Text(
                                    text = "jw.org · wol",
                                    style = MaterialTheme.typography.labelSmall,
                                    fontWeight = FontWeight.Bold,
                                    color = ForestGreenOnContainer
                                )
                            }
                        }

                        if (uiState.messages.isNotEmpty()) {
                            IconButton(
                                onClick = { viewModel.resetConversation() },
                                modifier = Modifier
                                    .minimumInteractiveComponentSize()
                                    .desktopPointerHover()
                                    .testTag("jw_agent_reset_button")
                            ) {
                                Icon(
                                    imageVector = Icons.Default.DeleteSweep,
                                    contentDescription = "Nouvelle conversation",
                                    tint = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }
                    }
                }

                Spacer(modifier = Modifier.height(6.dp))

                // Sélecteur de mode & contexte foyer
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalArrangement = Arrangement.spacedBy(4.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    JwAgentStudyMode.entries.forEach { mode ->
                        val selected = uiState.selectedMode == mode
                        FilterChip(
                            selected = selected,
                            onClick = { viewModel.setMode(mode) },
                            label = {
                                Text(
                                    text = mode.labelFr,
                                    fontSize = 11.5.sp,
                                    fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium
                                )
                            },
                            colors = FilterChipDefaults.filterChipColors(
                                selectedContainerColor = MaterialTheme.colorScheme.primaryContainer,
                                selectedLabelColor = MaterialTheme.colorScheme.onPrimaryContainer
                            ),
                            modifier = Modifier.testTag("jw_agent_mode_${mode.code}")
                        )
                    }

                    Surface(
                        shape = RoundedCornerShape(16.dp),
                        color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.7f),
                        modifier = Modifier.align(Alignment.CenterVertically)
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 9.dp, vertical = 6.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Icon(
                                imageVector = Icons.Default.FamilyRestroom,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.primary,
                                modifier = Modifier.size(13.dp)
                            )
                            Spacer(modifier = Modifier.width(5.dp))
                            Text(
                                text = uiState.familySummaryLabel,
                                style = MaterialTheme.typography.labelSmall,
                                fontSize = 11.sp,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }
                }
            }
        }

        // Zone de conversation centrée (adaptative tablette / bureau)
        Box(
            modifier = Modifier
                .weight(1f)
                .fillMaxWidth(),
            contentAlignment = Alignment.TopCenter
        ) {
            if (uiState.messages.isEmpty()) {
                LazyColumn(
                    modifier = Modifier
                        .widthIn(max = 860.dp)
                        .fillMaxSize(),
                    contentPadding = PaddingValues(horizontal = 16.dp, vertical = 16.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    item {
                        AgentWelcomeCard(
                            familySummary = uiState.familySummaryLabel,
                            isOnline = uiState.isOnline,
                            onOpenWolHome = {
                                runCatching {
                                    context.startActivity(
                                        Intent(Intent.ACTION_VIEW, Uri.parse(JwOrgAgentSearchService.WOL_FR_HOME_URL))
                                    )
                                }
                            }
                        )
                    }

                    item {
                        Text(
                            text = "Exemples de demandes rapides",
                            style = MaterialTheme.typography.labelLarge,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.padding(top = 4.dp)
                        )
                    }

                    items(STARTER_PROMPTS) { prompt ->
                        Surface(
                            shape = RoundedCornerShape(14.dp),
                            color = MaterialTheme.colorScheme.surface,
                            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                            modifier = Modifier
                                .fillMaxWidth()
                                .desktopPointerHover()
                                .clickable { viewModel.sendMessage(prompt) }
                                .testTag("jw_agent_starter_prompt")
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 14.dp, vertical = 12.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Icon(
                                    imageVector = Icons.Default.AutoAwesome,
                                    contentDescription = null,
                                    tint = MaterialTheme.colorScheme.primary,
                                    modifier = Modifier.size(18.dp)
                                )
                                Spacer(modifier = Modifier.width(10.dp))
                                Text(
                                    text = prompt,
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = MaterialTheme.colorScheme.onSurface,
                                    modifier = Modifier.weight(1f)
                                )
                            }
                        }
                    }
                }
            } else {
                LazyColumn(
                    state = listState,
                    modifier = Modifier
                        .widthIn(max = 860.dp)
                        .fillMaxSize()
                        .testTag("jw_agent_chat_list"),
                    contentPadding = PaddingValues(horizontal = 14.dp, vertical = 14.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    items(
                        items = uiState.messages,
                        key = { it.id }
                    ) { msg ->
                        if (msg.isUser) {
                            UserMessageBubble(message = msg)
                        } else {
                            AssistantMessageCard(
                                message = msg,
                                savedCustomThemes = uiState.savedCustomThemes,
                                isSearchingJwOrg = uiState.isSearchingJwOrg && msg.isStreaming && msg.text.isBlank(),
                                onRetry = { viewModel.retryLastMessage() },
                                onOpenUrl = { url ->
                                    if (JwOrgAgentSearchService.isStrictlyJwOrgUrl(url)) {
                                        runCatching {
                                            context.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(url)))
                                        }
                                    }
                                },
                                onSaveToExistingThemes = { idea ->
                                    saveToThemesTarget = idea
                                },
                                onOpenPlanningPicker = { themes, selectedIdx, preferredProfile, startWithCustomDate ->
                                    if (hasPlanningData) {
                                        planningRequest = PlanningPickerRequest(
                                            themes = themes,
                                            selectedIndex = selectedIdx,
                                            initialTargetProfile = preferredProfile,
                                            initialUseCustomDate = startWithCustomDate
                                        )
                                    } else {
                                        val idea = themes.getOrNull(selectedIdx)?.idea ?: return@AssistantMessageCard
                                        if (preferredProfile == StudyProgramSeedData.PROFILE_PERSONAL) {
                                            onApplyToPersonal(idea)
                                        } else {
                                            onApplyToFamily(idea)
                                        }
                                    }
                                },
                                onShareText = { textToShare ->
                                    val shareIntent = Intent(Intent.ACTION_SEND).apply {
                                        type = "text/plain"
                                        putExtra(Intent.EXTRA_SUBJECT, "Thèmes d'étude jw.org")
                                        putExtra(Intent.EXTRA_TEXT, textToShare)
                                    }
                                    runCatching {
                                        context.startActivity(Intent.createChooser(shareIntent, "Partager les thèmes jw.org"))
                                    }
                                }
                            )
                        }
                    }
                }
            }
        }

        AnimatedVisibility(visible = bannerFeedback != null) {
            bannerFeedback?.let { fb ->
                val bannerText = when (fb) {
                    is AgentBannerFeedback.Planned -> {
                        val profileLabel = if (fb.targetProfile == StudyProgramSeedData.PROFILE_PERSONAL) {
                            "Étude individuelle"
                        } else {
                            "Culte familial"
                        }
                        "« ${fb.themeTitle} » planifié ($profileLabel · ${fb.dateLabel})"
                    }
                    is AgentBannerFeedback.SavedToLibrary ->
                        "« ${fb.themeTitle} » ajouté aux thèmes d'étude (${fb.categoryLabel})"
                }
                Surface(
                    color = ForestGreenContainer,
                    border = BorderStroke(1.dp, ForestGreenOnContainer.copy(alpha = 0.25f)),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("jw_agent_inserted_banner")
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 12.dp, vertical = 8.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Default.CheckCircle,
                            contentDescription = null,
                            tint = ForestGreenOnContainer,
                            modifier = Modifier.size(18.dp)
                        )
                        Text(
                            text = bannerText,
                            style = MaterialTheme.typography.labelMedium,
                            color = ForestGreenOnContainer,
                            fontWeight = FontWeight.SemiBold,
                            maxLines = 2,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.weight(1f)
                        )
                        when (fb) {
                            is AgentBannerFeedback.Planned -> {
                                TextButton(
                                    onClick = {
                                        bannerFeedback = null
                                        onNavigateToPlanning(fb.targetProfile)
                                    },
                                    contentPadding = PaddingValues(horizontal = 8.dp, vertical = 4.dp),
                                    modifier = Modifier.testTag("jw_agent_view_planning_button")
                                ) {
                                    Text(
                                        text = "Voir le planning",
                                        fontSize = 11.5.sp,
                                        fontWeight = FontWeight.Bold,
                                        color = ForestGreenOnContainer
                                    )
                                }
                            }
                            is AgentBannerFeedback.SavedToLibrary -> {
                                TextButton(
                                    onClick = {
                                        bannerFeedback = null
                                        onNavigateToThemes()
                                    },
                                    contentPadding = PaddingValues(horizontal = 8.dp, vertical = 4.dp),
                                    modifier = Modifier.testTag("jw_agent_view_themes_button")
                                ) {
                                    Text(
                                        text = "Voir les thèmes",
                                        fontSize = 11.5.sp,
                                        fontWeight = FontWeight.Bold,
                                        color = ForestGreenOnContainer
                                    )
                                }
                            }
                        }
                        IconButton(
                            onClick = { bannerFeedback = null },
                            modifier = Modifier.size(28.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Default.Close,
                                contentDescription = "Fermer",
                                tint = ForestGreenOnContainer,
                                modifier = Modifier.size(16.dp)
                            )
                        }
                    }
                }
            }
        }

        // Barre de saisie inférieure avec safe area clavier + navigation
        Surface(
            color = MaterialTheme.colorScheme.surface,
            tonalElevation = 4.dp,
            shadowElevation = 6.dp,
            modifier = Modifier.fillMaxWidth()
        ) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .windowInsetsPadding(WindowInsets.navigationBars)
                    .imePadding(),
                contentAlignment = Alignment.Center
            ) {
                Row(
                    modifier = Modifier
                        .widthIn(max = 860.dp)
                        .fillMaxWidth()
                        .padding(horizontal = 12.dp, vertical = 10.dp),
                    verticalAlignment = Alignment.Bottom,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    OutlinedTextField(
                        value = inputDraft,
                        onValueChange = { inputDraft = it },
                        placeholder = {
                            Text(
                                text = "Thème ≥ 1 h sur jw.org ou wol.jw.org (ex. patience, couple…)",
                                fontSize = 13.sp,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        },
                        maxLines = 4,
                        shape = RoundedCornerShape(18.dp),
                        colors = OutlinedTextFieldDefaults.colors(
                            focusedBorderColor = MaterialTheme.colorScheme.primary,
                            unfocusedBorderColor = MaterialTheme.colorScheme.outlineVariant
                        ),
                        keyboardOptions = KeyboardOptions(imeAction = ImeAction.Send),
                        keyboardActions = KeyboardActions(
                            onSend = {
                                if (inputDraft.isNotBlank() && !uiState.isGenerating) {
                                    val prompt = inputDraft
                                    inputDraft = ""
                                    viewModel.sendMessage(prompt)
                                }
                            }
                        ),
                        modifier = Modifier
                            .weight(1f)
                            .testTag("jw_agent_input_field")
                    )

                    FilledIconButton(
                        onClick = {
                            if (inputDraft.isNotBlank() && !uiState.isGenerating) {
                                val prompt = inputDraft
                                inputDraft = ""
                                viewModel.sendMessage(prompt)
                            }
                        },
                        enabled = inputDraft.isNotBlank() && !uiState.isGenerating,
                        colors = IconButtonDefaults.filledIconButtonColors(
                            containerColor = MaterialTheme.colorScheme.primary,
                            contentColor = MaterialTheme.colorScheme.onPrimary
                        ),
                        modifier = Modifier
                            .size(48.dp)
                            .desktopPointerHover()
                            .testTag("jw_agent_send_button")
                    ) {
                        if (uiState.isGenerating) {
                            CircularProgressIndicator(
                                modifier = Modifier.size(20.dp),
                                strokeWidth = 2.dp,
                                color = MaterialTheme.colorScheme.onPrimary
                            )
                        } else {
                            Icon(
                                imageVector = Icons.AutoMirrored.Filled.Send,
                                contentDescription = "Envoyer la demande"
                            )
                        }
                    }
                }
            }
        }
    }

    planningRequest?.let { req ->
        JwAgentInsertPlanningDialog(
            themes = req.themes,
            initialSelectedIndex = req.selectedIndex,
            initialTargetProfile = req.initialTargetProfile,
            initialUseCustomDate = req.initialUseCustomDate,
            familySessions = familySessions,
            personalSessions = personalSessions,
            onDismiss = { planningRequest = null },
            onAlsoSaveToThemes = { savedIdea ->
                onSaveThemeToExistingLibrary(
                    savedIdea,
                    CustomStudyThemeEntity.inferCategory(savedIdea),
                    savedIdea.targetAudience.ifBlank { "all" }
                )
            },
            onConfirmExistingSession = { targetProfile, session, idea ->
                onInsertIntoSession(targetProfile, session, idea)
                bannerFeedback = AgentBannerFeedback.Planned(
                    themeTitle = idea.title,
                    targetProfile = targetProfile,
                    dateLabel = session.mondayDateShortFr
                )
                planningRequest = null
            },
            onConfirmNewDate = { targetProfile, year, monthZero, day, idea ->
                onInsertOnNewDate(targetProfile, year, monthZero, day, idea)
                val monthsShort = listOf(
                    "janv.", "févr.", "mars", "avr.", "mai", "juin",
                    "juil.", "août", "sept.", "oct.", "nov.", "déc."
                )
                bannerFeedback = AgentBannerFeedback.Planned(
                    themeTitle = idea.title,
                    targetProfile = targetProfile,
                    dateLabel = "$day ${monthsShort.getOrElse(monthZero) { "" }}"
                )
                planningRequest = null
            }
        )
    }

    saveToThemesTarget?.let { targetIdea ->
        JwAgentSaveToThemesDialog(
            idea = targetIdea,
            onDismiss = { saveToThemesTarget = null },
            onConfirmSave = { editedIdea, chosenCategory, chosenAudience ->
                onSaveThemeToExistingLibrary(editedIdea, chosenCategory, chosenAudience)
                bannerFeedback = AgentBannerFeedback.SavedToLibrary(
                    themeTitle = editedIdea.title,
                    categoryLabel = chosenCategory.labelFr
                )
                saveToThemesTarget = null
            }
        )
    }
}

@Composable
private fun AgentWelcomeCard(
    familySummary: String,
    isOnline: Boolean,
    onOpenWolHome: () -> Unit
) {
    Surface(
        shape = RoundedCornerShape(18.dp),
        color = MaterialTheme.colorScheme.surface,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
        tonalElevation = 1.dp,
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(modifier = Modifier.padding(16.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Surface(
                    shape = CircleShape,
                    color = MaterialTheme.colorScheme.primaryContainer,
                    modifier = Modifier.size(40.dp)
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Icon(
                            imageVector = Icons.Default.Public,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.size(22.dp)
                        )
                    }
                }
                Spacer(modifier = Modifier.width(12.dp))
                Column {
                    Text(
                        text = "Recherche sur jw.org & wol.jw.org (≥ 1 h)",
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.ExtraBold,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    Text(
                        text = if (isOnline) {
                            "Exploration en direct sur jw.org + wol.jw.org/fr/wol/h/r30/lp-f"
                        } else {
                            "Mode hors-ligne : bibliothèque jw.org & WOL en cache Room"
                        },
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.primary
                    )
                }
            }

            Spacer(modifier = Modifier.height(10.dp))

            Text(
                text = "Posez une question ou choisissez un sujet : l'agent interroge jw.org et wol.jw.org (Bibliothèque en ligne Watchtower) et structure chaque thème avec un programme complet d'au moins 1 heure (60 min minimum) adapté à votre foyer ($familySummary).",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                lineHeight = 18.sp
            )

            Spacer(modifier = Modifier.height(10.dp))

            OutlinedButton(
                onClick = onOpenWolHome,
                shape = RoundedCornerShape(10.dp),
                contentPadding = PaddingValues(horizontal = 12.dp, vertical = 6.dp),
                modifier = Modifier
                    .desktopPointerHover()
                    .testTag("jw_agent_open_wol_home_button")
            ) {
                Icon(
                    imageVector = Icons.AutoMirrored.Filled.OpenInNew,
                    contentDescription = null,
                    modifier = Modifier.size(14.dp)
                )
                Spacer(modifier = Modifier.width(6.dp))
                Text(
                    text = "Ouvrir wol.jw.org/fr/wol/h/r30/lp-f",
                    fontSize = 11.5.sp,
                    fontWeight = FontWeight.SemiBold
                )
            }
        }
    }
}

@Composable
private fun UserMessageBubble(message: JwAgentChatMessage) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.End
    ) {
        Surface(
            shape = RoundedCornerShape(
                topStart = 18.dp,
                topEnd = 4.dp,
                bottomStart = 18.dp,
                bottomEnd = 18.dp
            ),
            color = MaterialTheme.colorScheme.primaryContainer,
            modifier = Modifier.widthIn(max = 560.dp)
        ) {
            Column(modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp)) {
                Text(
                    text = message.text,
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onPrimaryContainer
                )
            }
        }
    }
}

@Composable
private fun AssistantMessageCard(
    message: JwAgentChatMessage,
    savedCustomThemes: List<CustomStudyThemeEntity> = emptyList(),
    isSearchingJwOrg: Boolean,
    onRetry: () -> Unit,
    onOpenUrl: (String) -> Unit,
    onSaveToExistingThemes: (StudyThemeIdea) -> Unit,
    onOpenPlanningPicker: (themes: List<JwAgentProposedTheme>, selectedIndex: Int, preferredProfile: String, startWithCustomDate: Boolean) -> Unit,
    onShareText: (String) -> Unit
) {
    var showSources by remember(message.id) { mutableStateOf(true) }
    var showFoundThemes by remember(message.id) { mutableStateOf(true) }
    val proposedThemes = remember(message.id, message.text, message.verifiedSources, message.isStreaming, message.isError) {
        if (!message.isStreaming && !message.isError) {
            JwOrgAgentViewModel.extractThemesForPlanning(message)
        } else {
            emptyList()
        }
    }
    val defaultProfile = if (message.mode == JwAgentStudyMode.PERSONAL_STUDY) {
        StudyProgramSeedData.PROFILE_PERSONAL
    } else {
        StudyProgramSeedData.PROFILE_FAMILY
    }

    Surface(
        shape = RoundedCornerShape(
            topStart = 4.dp,
            topEnd = 18.dp,
            bottomStart = 18.dp,
            bottomEnd = 18.dp
        ),
        color = if (message.isError) MaterialTheme.colorScheme.errorContainer.copy(alpha = 0.45f) else MaterialTheme.colorScheme.surface,
        border = BorderStroke(
            1.dp,
            if (message.isError) MaterialTheme.colorScheme.error.copy(alpha = 0.5f) else MaterialTheme.colorScheme.outlineVariant
        ),
        tonalElevation = 1.dp,
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(modifier = Modifier.padding(14.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(
                        imageVector = if (message.isError) Icons.Default.ErrorOutline else Icons.Default.AutoAwesome,
                        contentDescription = null,
                        tint = if (message.isError) MaterialTheme.colorScheme.error else MaterialTheme.colorScheme.primary,
                        modifier = Modifier.size(16.dp)
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(
                        text = when {
                            isSearchingJwOrg -> "Recherche sur jw.org et wol.jw.org…"
                            message.isStreaming -> "Rédaction (séances ≥ 1 h)…"
                            message.isError -> "Erreur de génération"
                            else -> "Agent jw.org & WOL · ${message.mode.shortLabelFr}"
                        },
                        style = MaterialTheme.typography.labelMedium,
                        fontWeight = FontWeight.Bold,
                        color = if (message.isError) MaterialTheme.colorScheme.error else MaterialTheme.colorScheme.primary
                    )
                }

                if (!message.isStreaming && !message.isError && message.text.isNotBlank()) {
                    IconButton(
                        onClick = { onShareText(message.text) },
                        modifier = Modifier
                            .size(34.dp)
                            .desktopPointerHover()
                    ) {
                        Icon(
                            imageVector = Icons.Default.Share,
                            contentDescription = "Partager ces thèmes",
                            tint = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.size(17.dp)
                        )
                    }
                }
            }

            if (message.queriesExecuted.isNotEmpty()) {
                Spacer(modifier = Modifier.height(6.dp))
                Text(
                    text = "Requêtes : ${message.queriesExecuted.joinToString(" · ")}",
                    style = MaterialTheme.typography.labelSmall,
                    fontSize = 10.5.sp,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis
                )
            }

            Spacer(modifier = Modifier.height(8.dp))

            if (isSearchingJwOrg) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    CircularProgressIndicator(modifier = Modifier.size(16.dp), strokeWidth = 2.dp)
                    Text(
                        text = "Consultation de jw.org et wol.jw.org/fr/wol/h/r30/lp-f…",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            } else if (message.isError) {
                Text(
                    text = message.text,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onErrorContainer
                )
                Spacer(modifier = Modifier.height(8.dp))
                OutlinedButton(
                    onClick = onRetry,
                    shape = RoundedCornerShape(10.dp),
                    modifier = Modifier.testTag("jw_agent_retry_button")
                ) {
                    Icon(Icons.Default.Refresh, contentDescription = null, modifier = Modifier.size(15.dp))
                    Spacer(modifier = Modifier.width(6.dp))
                    Text("Réessayer", fontSize = 12.sp)
                }
            } else {
                val formatted = remember(message.text) { formatAgentMarkdown(message.text) }
                Text(
                    text = formatted,
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurface,
                    lineHeight = 20.sp
                )
                if (message.isStreaming) {
                    Spacer(modifier = Modifier.height(6.dp))
                    CircularProgressIndicator(modifier = Modifier.size(14.dp), strokeWidth = 2.dp)
                }
            }

            if (proposedThemes.isNotEmpty() && !isSearchingJwOrg) {
                Spacer(modifier = Modifier.height(10.dp))
                HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                Spacer(modifier = Modifier.height(8.dp))

                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clickable { showFoundThemes = !showFoundThemes }
                        .padding(vertical = 4.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "Thèmes trouvés (${proposedThemes.size}) — Ajouter ou planifier",
                        style = MaterialTheme.typography.labelMedium,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.primary
                    )
                    Icon(
                        imageVector = if (showFoundThemes) Icons.Default.ExpandLess else Icons.Default.ExpandMore,
                        contentDescription = if (showFoundThemes) "Masquer les thèmes trouvés" else "Afficher les thèmes trouvés",
                        tint = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.size(18.dp)
                    )
                }

                AnimatedVisibility(visible = showFoundThemes) {
                    Column(
                        verticalArrangement = Arrangement.spacedBy(8.dp),
                        modifier = Modifier.padding(top = 4.dp)
                    ) {
                        proposedThemes.forEachIndexed { idx, proposed ->
                            val isSavedInThemes = JwOrgAgentViewModel.isThemeSavedInLibrary(
                                idea = proposed.idea,
                                savedThemes = savedCustomThemes
                            )
                            ProposedAgentThemeCard(
                                proposed = proposed,
                                index = idx,
                                isSavedInThemes = isSavedInThemes,
                                onAddToExistingThemes = { onSaveToExistingThemes(proposed.idea) },
                                onPlanAtChosenDate = {
                                    onOpenPlanningPicker(proposedThemes, idx, defaultProfile, true)
                                }
                            )
                        }
                    }
                }

                Spacer(modifier = Modifier.height(8.dp))
                OutlinedButton(
                    onClick = { onOpenPlanningPicker(proposedThemes, 0, defaultProfile, true) },
                    shape = RoundedCornerShape(10.dp),
                    contentPadding = PaddingValues(horizontal = 14.dp, vertical = 8.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("jw_agent_insert_planning_button")
                ) {
                    Icon(
                        imageVector = Icons.Default.EventAvailable,
                        contentDescription = null,
                        modifier = Modifier.size(17.dp)
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(
                        text = if (proposedThemes.size == 1) {
                            "Insérer ce thème dans le planning"
                        } else {
                            "Choisir parmi les ${proposedThemes.size} thèmes pour le planning"
                        },
                        fontSize = 12.sp,
                        fontWeight = FontWeight.Bold
                    )
                }
            }

            // Sources jw.org vérifiées + actions rapides d'insertion au planning et thèmes
            if (message.verifiedSources.isNotEmpty() && !isSearchingJwOrg) {
                Spacer(modifier = Modifier.height(10.dp))
                HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                Spacer(modifier = Modifier.height(6.dp))

                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clickable { showSources = !showSources }
                        .padding(vertical = 4.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "Sources jw.org vérifiées (${message.verifiedSources.size})",
                        style = MaterialTheme.typography.labelMedium,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.primary
                    )
                    Icon(
                        imageVector = if (showSources) Icons.Default.ExpandLess else Icons.Default.ExpandMore,
                        contentDescription = if (showSources) "Masquer les sources" else "Afficher les sources",
                        tint = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.size(18.dp)
                    )
                }

                AnimatedVisibility(visible = showSources) {
                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        message.verifiedSources.forEachIndexed { idx, source ->
                            val matchingIdx = proposedThemes.indexOfFirst {
                                it.idea.sourceUrl.equals(source.url, ignoreCase = true) ||
                                    it.idea.title.equals(source.title, ignoreCase = true)
                            }
                            val fallbackThemes = if (matchingIdx >= 0) {
                                proposedThemes to matchingIdx
                            } else {
                                listOf(
                                    JwAgentProposedTheme(
                                        id = "${message.id}_card_$idx",
                                        idea = JwOrgAgentViewModel.toStudyThemeIdea(source),
                                        summaryPreview = source.snippet
                                    )
                                ) to 0
                            }
                            val matchedIdea = fallbackThemes.first[fallbackThemes.second].idea
                            VerifiedJwSourceCard(
                                source = source,
                                index = idx,
                                isSavedInThemes = JwOrgAgentViewModel.isThemeSavedInLibrary(
                                    idea = matchedIdea,
                                    savedThemes = savedCustomThemes
                                ),
                                onOpenUrl = { onOpenUrl(source.url) },
                                onAddToThemes = { onSaveToExistingThemes(matchedIdea) },
                                onApplyToFamily = {
                                    onOpenPlanningPicker(
                                        fallbackThemes.first,
                                        fallbackThemes.second,
                                        StudyProgramSeedData.PROFILE_FAMILY,
                                        true
                                    )
                                },
                                onApplyToPersonal = {
                                    onOpenPlanningPicker(
                                        fallbackThemes.first,
                                        fallbackThemes.second,
                                        StudyProgramSeedData.PROFILE_PERSONAL,
                                        true
                                    )
                                }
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
private fun ProposedAgentThemeCard(
    proposed: JwAgentProposedTheme,
    index: Int,
    isSavedInThemes: Boolean,
    onAddToExistingThemes: () -> Unit,
    onPlanAtChosenDate: () -> Unit
) {
    Surface(
        shape = RoundedCornerShape(12.dp),
        color = MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.35f),
        border = BorderStroke(
            1.dp,
            if (isSavedInThemes) ForestGreenOnContainer.copy(alpha = 0.4f) else MaterialTheme.colorScheme.outlineVariant
        ),
        modifier = Modifier
            .fillMaxWidth()
            .testTag("jw_agent_found_theme_card_$index")
    ) {
        Column(modifier = Modifier.padding(10.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "${index + 1}. ${proposed.idea.title}",
                    style = MaterialTheme.typography.bodySmall,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.onSurface,
                    modifier = Modifier.weight(1f)
                )
                Spacer(modifier = Modifier.width(6.dp))
                Surface(
                    shape = RoundedCornerShape(8.dp),
                    color = MaterialTheme.colorScheme.tertiaryContainer
                ) {
                    Text(
                        text = "≥ ${JwOrgAgentViewModel.formatDurationLabelFr(proposed.idea.estimatedDurationMinutes)}",
                        style = MaterialTheme.typography.labelSmall,
                        fontSize = 9.5.sp,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.onTertiaryContainer,
                        modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                    )
                }
            }

            if (proposed.idea.references.isNotBlank()) {
                Text(
                    text = "Références : ${proposed.idea.references}",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis
                )
            }

            if (isSavedInThemes) {
                Surface(
                    shape = RoundedCornerShape(8.dp),
                    color = ForestGreenContainer,
                    modifier = Modifier.testTag("jw_agent_theme_saved_badge_$index")
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Default.CheckCircle,
                            contentDescription = null,
                            tint = ForestGreenOnContainer,
                            modifier = Modifier.size(13.dp)
                        )
                        Text(
                            text = "Ajouté aux thèmes d'étude",
                            style = MaterialTheme.typography.labelSmall,
                            fontSize = 10.sp,
                            fontWeight = FontWeight.Bold,
                            color = ForestGreenOnContainer
                        )
                    }
                }
            }

            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(6.dp),
                verticalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                OutlinedButton(
                    onClick = onAddToExistingThemes,
                    shape = RoundedCornerShape(8.dp),
                    contentPadding = PaddingValues(horizontal = 10.dp, vertical = 5.dp),
                    modifier = Modifier
                        .minimumInteractiveComponentSize()
                        .desktopPointerHover()
                        .testTag("jw_agent_add_to_themes_$index")
                ) {
                    Icon(
                        imageVector = Icons.Default.LibraryAdd,
                        contentDescription = null,
                        modifier = Modifier.size(14.dp)
                    )
                    Spacer(modifier = Modifier.width(5.dp))
                    Text(
                        text = if (isSavedInThemes) "Modifier dans Thèmes" else "+ Thèmes d'étude",
                        fontSize = 11.sp,
                        fontWeight = FontWeight.SemiBold
                    )
                }

                Button(
                    onClick = onPlanAtChosenDate,
                    shape = RoundedCornerShape(8.dp),
                    contentPadding = PaddingValues(horizontal = 10.dp, vertical = 5.dp),
                    modifier = Modifier
                        .minimumInteractiveComponentSize()
                        .desktopPointerHover()
                        .testTag("jw_agent_plan_theme_$index")
                ) {
                    Icon(
                        imageVector = Icons.Default.CalendarMonth,
                        contentDescription = null,
                        modifier = Modifier.size(14.dp)
                    )
                    Spacer(modifier = Modifier.width(5.dp))
                    Text(
                        text = "Planning · Date",
                        fontSize = 11.sp,
                        fontWeight = FontWeight.Bold
                    )
                }
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun VerifiedJwSourceCard(
    source: JwOrgVerifiedSource,
    index: Int,
    isSavedInThemes: Boolean = false,
    onOpenUrl: () -> Unit,
    onAddToThemes: () -> Unit = {},
    onApplyToFamily: () -> Unit,
    onApplyToPersonal: () -> Unit
) {
    Surface(
        shape = RoundedCornerShape(12.dp),
        color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.45f),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(modifier = Modifier.padding(10.dp)) {
            val isWol = JwOrgAgentSearchService.isWolJwOrgUrl(source.url)
            val safeDurationMinutes = source.estimatedDurationMinutes
                .coerceAtLeast(JwOrgAgentViewModel.MINIMUM_STUDY_DURATION_MINUTES)

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = source.sectionLabel,
                    style = MaterialTheme.typography.labelSmall,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.primary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f)
                )
                Row(horizontalArrangement = Arrangement.spacedBy(4.dp), verticalAlignment = Alignment.CenterVertically) {
                    Surface(
                        shape = RoundedCornerShape(8.dp),
                        color = MaterialTheme.colorScheme.tertiaryContainer,
                        modifier = Modifier.testTag("jw_agent_source_duration_$index")
                    ) {
                        Text(
                            text = "≥ ${JwOrgAgentViewModel.formatDurationLabelFr(safeDurationMinutes)}",
                            style = MaterialTheme.typography.labelSmall,
                            fontSize = 9.5.sp,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.onTertiaryContainer,
                            modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                        )
                    }
                    Surface(
                        shape = RoundedCornerShape(8.dp),
                        color = if (source.isLiveVerified) ForestGreenContainer else MaterialTheme.colorScheme.secondaryContainer
                    ) {
                        val originBadge = when {
                            source.isLiveVerified && isWol -> "En ligne · wol.jw.org"
                            source.isLiveVerified -> "En ligne · jw.org"
                            isWol -> "Cache wol.jw.org"
                            else -> "Cache jw.org"
                        }
                        Text(
                            text = originBadge,
                            style = MaterialTheme.typography.labelSmall,
                            fontSize = 9.5.sp,
                            fontWeight = FontWeight.SemiBold,
                            color = if (source.isLiveVerified) ForestGreenOnContainer else MaterialTheme.colorScheme.onSecondaryContainer,
                            modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.height(4.dp))

            Text(
                text = source.title,
                style = MaterialTheme.typography.bodySmall,
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.onSurface
            )

            if (source.citedVerses.isNotEmpty()) {
                Spacer(modifier = Modifier.height(2.dp))
                Text(
                    text = "Versets : ${source.citedVerses.joinToString(", ")}",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }

            Spacer(modifier = Modifier.height(6.dp))

            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(6.dp),
                verticalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                OutlinedButton(
                    onClick = onOpenUrl,
                    shape = RoundedCornerShape(8.dp),
                    contentPadding = PaddingValues(horizontal = 10.dp, vertical = 4.dp),
                    modifier = Modifier.testTag("jw_agent_open_source_$index")
                ) {
                    Icon(Icons.AutoMirrored.Filled.OpenInNew, contentDescription = null, modifier = Modifier.size(13.dp))
                    Spacer(modifier = Modifier.width(4.dp))
                    Text(if (isWol) "Ouvrir wol.jw.org" else "Ouvrir jw.org", fontSize = 11.sp)
                }

                AssistChip(
                    onClick = onAddToThemes,
                    label = {
                        Text(
                            if (isSavedInThemes) "Ajouté ✓" else "+ Thèmes",
                            fontSize = 11.sp,
                            fontWeight = FontWeight.SemiBold
                        )
                    },
                    leadingIcon = {
                        Icon(
                            if (isSavedInThemes) Icons.Default.CheckCircle else Icons.Default.LibraryAdd,
                            contentDescription = null,
                            modifier = Modifier.size(13.dp)
                        )
                    },
                    modifier = Modifier.testTag("jw_agent_source_add_themes_$index")
                )

                Button(
                    onClick = onApplyToFamily,
                    shape = RoundedCornerShape(8.dp),
                    contentPadding = PaddingValues(horizontal = 10.dp, vertical = 4.dp),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = MaterialTheme.colorScheme.primaryContainer,
                        contentColor = MaterialTheme.colorScheme.onPrimaryContainer
                    ),
                    modifier = Modifier.testTag("jw_agent_apply_family_$index")
                ) {
                    Icon(Icons.Default.FamilyRestroom, contentDescription = null, modifier = Modifier.size(13.dp))
                    Spacer(modifier = Modifier.width(4.dp))
                    Text("Planifier · Famille", fontSize = 11.sp, fontWeight = FontWeight.SemiBold)
                }

                AssistChip(
                    onClick = onApplyToPersonal,
                    label = { Text("Planifier · Perso", fontSize = 11.sp) },
                    leadingIcon = {
                        Icon(Icons.Default.Person, contentDescription = null, modifier = Modifier.size(13.dp))
                    },
                    modifier = Modifier.testTag("jw_agent_apply_personal_$index")
                )
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun JwAgentInsertPlanningDialog(
    themes: List<JwAgentProposedTheme>,
    initialSelectedIndex: Int = 0,
    initialTargetProfile: String = StudyProgramSeedData.PROFILE_FAMILY,
    initialUseCustomDate: Boolean = false,
    familySessions: List<StudySessionEntity>,
    personalSessions: List<StudySessionEntity>,
    onDismiss: () -> Unit,
    onAlsoSaveToThemes: (StudyThemeIdea) -> Unit = {},
    onConfirmExistingSession: (targetProfile: String, session: StudySessionEntity, idea: StudyThemeIdea) -> Unit,
    onConfirmNewDate: (targetProfile: String, year: Int, monthZeroIndexed: Int, dayOfMonth: Int, idea: StudyThemeIdea) -> Unit
) {
    var selectedThemeIdx by remember(themes, initialSelectedIndex) {
        mutableIntStateOf(initialSelectedIndex.coerceIn(0, (themes.size - 1).coerceAtLeast(0)))
    }
    val currentProposed = themes.getOrNull(selectedThemeIdx) ?: return
    var editableTitle by remember(selectedThemeIdx, themes) {
        mutableStateOf(currentProposed.idea.title)
    }
    var targetProfile by remember(initialTargetProfile, familySessions, personalSessions) {
        mutableStateOf(
            when {
                initialTargetProfile == StudyProgramSeedData.PROFILE_PERSONAL && personalSessions.isNotEmpty() ->
                    StudyProgramSeedData.PROFILE_PERSONAL
                familySessions.isNotEmpty() -> StudyProgramSeedData.PROFILE_FAMILY
                else -> StudyProgramSeedData.PROFILE_PERSONAL
            }
        )
    }
    var useCustomDate by remember(initialUseCustomDate) { mutableStateOf(initialUseCustomDate) }
    var alsoSaveToThemes by remember { mutableStateOf(false) }

    val targetSessions = remember(targetProfile, familySessions, personalSessions) {
        val raw = if (targetProfile == StudyProgramSeedData.PROFILE_PERSONAL) {
            personalSessions
        } else {
            familySessions
        }
        val upcoming = raw.filter { !it.isCompleted }.sortedBy { it.mondayDateIso }
        (upcoming.ifEmpty { raw.sortedBy { it.mondayDateIso } }).take(16)
    }

    var selectedSessionId by remember(targetProfile, targetSessions) {
        mutableStateOf(targetSessions.firstOrNull()?.id)
    }

    val todayCal = remember { Calendar.getInstance() }
    var pickYear by remember { mutableIntStateOf(todayCal.get(Calendar.YEAR)) }
    var pickMonth by remember { mutableIntStateOf(todayCal.get(Calendar.MONTH)) }
    var pickDay by remember { mutableIntStateOf(todayCal.get(Calendar.DAY_OF_MONTH)) }
    val todayIso = remember {
        String.format(
            Locale.US,
            "%04d-%02d-%02d",
            todayCal.get(Calendar.YEAR),
            todayCal.get(Calendar.MONTH) + 1,
            todayCal.get(Calendar.DAY_OF_MONTH)
        )
    }
    val sessionsByDate = remember(targetProfile, familySessions, personalSessions) {
        val raw = if (targetProfile == StudyProgramSeedData.PROFILE_PERSONAL) personalSessions else familySessions
        raw.groupBy { it.mondayDateIso }
    }
    val monthGrid = remember(pickYear, pickMonth, sessionsByDate, todayIso) {
        FamilyCalendarHelper.buildMonthGrid(pickYear, pickMonth, sessionsByDate, todayIso)
    }

    AlertDialog(
        onDismissRequest = onDismiss,
        modifier = Modifier
            .widthIn(max = 560.dp)
            .testTag("jw_agent_insert_planning_dialog"),
        title = {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(
                    imageVector = Icons.Default.CalendarMonth,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.primary
                )
                Spacer(modifier = Modifier.width(8.dp))
                Text(
                    text = "Insérer dans le planning",
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.ExtraBold
                )
            }
        },
        text = {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(max = 460.dp)
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                if (themes.size > 1) {
                    Text(
                        text = "Thème trouvé à insérer :",
                        style = MaterialTheme.typography.labelMedium,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        itemsIndexed(themes) { idx, item ->
                            FilterChip(
                                selected = selectedThemeIdx == idx,
                                onClick = { selectedThemeIdx = idx },
                                label = {
                                    Text(
                                        text = item.idea.title,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis,
                                        modifier = Modifier.widthIn(max = 200.dp),
                                        fontSize = 11.sp
                                    )
                                },
                                modifier = Modifier.testTag("plan_theme_chip_$idx")
                            )
                        }
                    }
                }

                OutlinedTextField(
                    value = editableTitle,
                    onValueChange = { editableTitle = it },
                    label = { Text("Titre du thème dans le planning") },
                    singleLine = true,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("plan_theme_title_input")
                )

                Surface(
                    shape = RoundedCornerShape(10.dp),
                    color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(modifier = Modifier.padding(10.dp), verticalArrangement = Arrangement.spacedBy(3.dp)) {
                        Text(
                            text = "Durée minimale d'étude : ${JwOrgAgentViewModel.formatDurationLabelFr(currentProposed.idea.estimatedDurationMinutes)}",
                            style = MaterialTheme.typography.labelSmall,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.primary
                        )
                        Text(
                            text = "Versets : ${currentProposed.idea.references}",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                        if (currentProposed.idea.sourceUrl.isNotBlank()) {
                            Text(
                                text = currentProposed.idea.sourceUrl,
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.primary,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }
                }

                Text(
                    text = "Programme cible :",
                    style = MaterialTheme.typography.labelMedium,
                    fontWeight = FontWeight.Bold
                )
                FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    FilterChip(
                        selected = targetProfile == StudyProgramSeedData.PROFILE_FAMILY,
                        onClick = { targetProfile = StudyProgramSeedData.PROFILE_FAMILY },
                        enabled = familySessions.isNotEmpty(),
                        leadingIcon = {
                            Icon(Icons.Default.FamilyRestroom, contentDescription = null, modifier = Modifier.size(16.dp))
                        },
                        label = { Text("Culte familial", fontSize = 12.sp) },
                        modifier = Modifier.testTag("plan_target_family")
                    )
                    FilterChip(
                        selected = targetProfile == StudyProgramSeedData.PROFILE_PERSONAL,
                        onClick = { targetProfile = StudyProgramSeedData.PROFILE_PERSONAL },
                        enabled = personalSessions.isNotEmpty(),
                        leadingIcon = {
                            Icon(Icons.Default.Person, contentDescription = null, modifier = Modifier.size(16.dp))
                        },
                        label = { Text("Étude individuelle", fontSize = 12.sp) },
                        modifier = Modifier.testTag("plan_target_personal")
                    )
                }

                Text(
                    text = "Emplacement dans le planning :",
                    style = MaterialTheme.typography.labelMedium,
                    fontWeight = FontWeight.Bold
                )
                FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    FilterChip(
                        selected = !useCustomDate,
                        onClick = { useCustomDate = false },
                        label = { Text("Séance du programme", fontSize = 12.sp) },
                        modifier = Modifier.testTag("plan_mode_existing")
                    )
                    FilterChip(
                        selected = useCustomDate,
                        onClick = { useCustomDate = true },
                        label = { Text("Choisir une date", fontSize = 12.sp) },
                        modifier = Modifier.testTag("plan_mode_date")
                    )
                }

                if (!useCustomDate) {
                    if (targetSessions.isEmpty()) {
                        Text(
                            text = "Aucune séance disponible — utilisez « Choisir une date ».",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    } else {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .heightIn(max = 210.dp)
                                .verticalScroll(rememberScrollState()),
                            verticalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            targetSessions.forEachIndexed { idx, session ->
                                val isSelected = session.id == selectedSessionId
                                Surface(
                                    shape = RoundedCornerShape(10.dp),
                                    color = if (isSelected) {
                                        MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.7f)
                                    } else {
                                        MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.35f)
                                    },
                                    border = BorderStroke(
                                        width = if (isSelected) 1.5.dp else 1.dp,
                                        color = if (isSelected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outlineVariant
                                    ),
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .clip(RoundedCornerShape(10.dp))
                                        .clickable { selectedSessionId = session.id }
                                        .testTag("plan_session_item_${session.id}")
                                ) {
                                    Row(
                                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 8.dp),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                                    ) {
                                        Column(modifier = Modifier.weight(1f)) {
                                            Row(
                                                verticalAlignment = Alignment.CenterVertically,
                                                horizontalArrangement = Arrangement.spacedBy(6.dp)
                                            ) {
                                                Text(
                                                    text = "${session.mondayDateShortFr} · ${session.monthName} (S${session.week})",
                                                    style = MaterialTheme.typography.labelMedium,
                                                    fontWeight = FontWeight.Bold,
                                                    color = MaterialTheme.colorScheme.onSurface
                                                )
                                                if (idx == 0) {
                                                    Surface(
                                                        shape = RoundedCornerShape(6.dp),
                                                        color = MaterialTheme.colorScheme.primary
                                                    ) {
                                                        Text(
                                                            text = "Prochaine",
                                                            fontSize = 9.5.sp,
                                                            color = MaterialTheme.colorScheme.onPrimary,
                                                            fontWeight = FontWeight.Bold,
                                                            modifier = Modifier.padding(horizontal = 5.dp, vertical = 1.dp)
                                                        )
                                                    }
                                                }
                                            }
                                            Text(
                                                text = "Actuel : ${session.theme}",
                                                style = MaterialTheme.typography.bodySmall,
                                                fontSize = 11.sp,
                                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                                maxLines = 1,
                                                overflow = TextOverflow.Ellipsis
                                            )
                                        }
                                        if (isSelected) {
                                            Icon(
                                                imageVector = Icons.Default.CheckCircle,
                                                contentDescription = "Sélectionnée",
                                                tint = MaterialTheme.colorScheme.primary,
                                                modifier = Modifier.size(18.dp)
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }
                } else {
                    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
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
                                pickDay = 1
                            }) {
                                Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Mois précédent")
                            }
                            Text(
                                text = FamilyCalendarHelper.formatMonthTitleFr(pickYear, pickMonth),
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
                                pickDay = 1
                            }) {
                                Icon(Icons.AutoMirrored.Filled.ArrowForward, contentDescription = "Mois suivant")
                            }
                        }

                        monthGrid.chunked(7).forEach { week ->
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(4.dp)
                            ) {
                                week.forEach { cell ->
                                    if (cell == null) {
                                        Spacer(modifier = Modifier.weight(1f).height(34.dp))
                                    } else {
                                        val isChosen = cell.dayOfMonth == pickDay
                                        Surface(
                                            shape = RoundedCornerShape(8.dp),
                                            color = when {
                                                isChosen -> MaterialTheme.colorScheme.primary
                                                cell.sessions.isNotEmpty() -> MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.65f)
                                                else -> MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.4f)
                                            },
                                            modifier = Modifier
                                                .weight(1f)
                                                .height(34.dp)
                                                .clip(RoundedCornerShape(8.dp))
                                                .clickable { pickDay = cell.dayOfMonth }
                                                .testTag("plan_calendar_day_${cell.dayOfMonth}")
                                        ) {
                                            Box(contentAlignment = Alignment.Center) {
                                                Text(
                                                    text = "${cell.dayOfMonth}",
                                                    fontSize = 11.5.sp,
                                                    fontWeight = if (isChosen) FontWeight.ExtraBold else FontWeight.Medium,
                                                    color = if (isChosen) {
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
                }

                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier
                        .fillMaxWidth()
                        .clickable { alsoSaveToThemes = !alsoSaveToThemes }
                        .padding(top = 4.dp)
                        .testTag("plan_also_save_to_themes_row")
                ) {
                    Checkbox(
                        checked = alsoSaveToThemes,
                        onCheckedChange = { alsoSaveToThemes = it },
                        modifier = Modifier.testTag("plan_also_save_to_themes_checkbox")
                    )
                    Spacer(modifier = Modifier.width(4.dp))
                    Text(
                        text = "Enregistrer aussi ce thème dans « Thèmes d'étude »",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                }
            }
        },
        confirmButton = {
            val cleanTitle = editableTitle.trim().ifBlank { currentProposed.idea.title }
            val finalIdea = currentProposed.idea.copy(title = cleanTitle)
            val chosenSession = targetSessions.firstOrNull { it.id == selectedSessionId }
            Button(
                onClick = {
                    if (alsoSaveToThemes) {
                        onAlsoSaveToThemes(finalIdea)
                    }
                    if (useCustomDate) {
                        onConfirmNewDate(targetProfile, pickYear, pickMonth, pickDay, finalIdea)
                    } else if (chosenSession != null) {
                        onConfirmExistingSession(targetProfile, chosenSession, finalIdea)
                    } else {
                        onConfirmNewDate(targetProfile, pickYear, pickMonth, pickDay, finalIdea)
                    }
                },
                enabled = useCustomDate || chosenSession != null,
                modifier = Modifier.testTag("confirm_insert_planning_button")
            ) {
                Text(if (useCustomDate) "Planifier à cette date" else "Insérer dans le planning")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text("Annuler")
            }
        }
    )
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun JwAgentSaveToThemesDialog(
    idea: StudyThemeIdea,
    onDismiss: () -> Unit,
    onConfirmSave: (editedIdea: StudyThemeIdea, category: StudyThemeCategory, targetAudience: String) -> Unit
) {
    var editableTitle by remember(idea) { mutableStateOf(idea.title) }
    var selectedCategory by remember(idea) {
        mutableStateOf(CustomStudyThemeEntity.inferCategory(idea))
    }
    var selectedAudience by remember(idea) {
        mutableStateOf(idea.targetAudience.ifBlank { "all" })
    }

    val audienceOptions = remember {
        listOf(
            "all" to "Tous",
            "couple" to "Couple",
            "couple_with_children" to "Avec enfants",
            "personal" to "Étude perso"
        )
    }

    AlertDialog(
        onDismissRequest = onDismiss,
        modifier = Modifier
            .widthIn(max = 520.dp)
            .testTag("jw_agent_save_to_themes_dialog"),
        title = {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(
                    imageVector = Icons.Default.LibraryAdd,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.primary
                )
                Spacer(modifier = Modifier.width(8.dp))
                Text(
                    text = "Ajouter aux thèmes d'étude",
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.ExtraBold
                )
            }
        },
        text = {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(max = 440.dp)
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                OutlinedTextField(
                    value = editableTitle,
                    onValueChange = { editableTitle = it },
                    label = { Text("Nom du thème") },
                    singleLine = true,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("save_theme_title_input")
                )

                Text(
                    text = "Catégorie des thèmes existants :",
                    style = MaterialTheme.typography.labelMedium,
                    fontWeight = FontWeight.Bold
                )
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    StudyThemeCategory.entries.forEach { category ->
                        FilterChip(
                            selected = selectedCategory == category,
                            onClick = { selectedCategory = category },
                            label = {
                                Text(
                                    text = category.labelFr,
                                    fontSize = 11.5.sp
                                )
                            },
                            modifier = Modifier.testTag("save_theme_category_${category.name}")
                        )
                    }
                }

                Text(
                    text = "Public cible (suggestions) :",
                    style = MaterialTheme.typography.labelMedium,
                    fontWeight = FontWeight.Bold
                )
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    audienceOptions.forEach { (code, label) ->
                        FilterChip(
                            selected = selectedAudience == code,
                            onClick = { selectedAudience = code },
                            label = {
                                Text(
                                    text = label,
                                    fontSize = 11.5.sp
                                )
                            },
                            modifier = Modifier.testTag("save_theme_audience_$code")
                        )
                    }
                }

                Surface(
                    shape = RoundedCornerShape(10.dp),
                    color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(modifier = Modifier.padding(10.dp), verticalArrangement = Arrangement.spacedBy(3.dp)) {
                        Text(
                            text = "Durée garantie : ${JwOrgAgentViewModel.formatDurationLabelFr(idea.estimatedDurationMinutes)}",
                            style = MaterialTheme.typography.labelSmall,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.primary
                        )
                        if (idea.sourceUrl.isNotBlank()) {
                            Text(
                                text = idea.sourceUrl,
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }
                }
            }
        },
        confirmButton = {
            val cleanTitle = editableTitle.trim().ifBlank { idea.title }
            Button(
                onClick = {
                    onConfirmSave(
                        idea.copy(title = cleanTitle, targetAudience = selectedAudience),
                        selectedCategory,
                        selectedAudience
                    )
                },
                modifier = Modifier.testTag("confirm_save_theme_button")
            ) {
                Text("Ajouter aux thèmes")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text("Annuler")
            }
        }
    )
}

private fun formatAgentMarkdown(raw: String): AnnotatedString {
    val lines = raw.lines()
    return buildAnnotatedString {
        lines.forEachIndexed { lineIdx, rawLine ->
            val trimmed = rawLine.trimStart()
            when {
                trimmed.startsWith("### ") -> {
                    withStyle(SpanStyle(fontWeight = FontWeight.ExtraBold, fontSize = 15.sp)) {
                        appendBoldSegments(trimmed.removePrefix("### ").trim())
                    }
                }
                trimmed.startsWith("## ") -> {
                    withStyle(SpanStyle(fontWeight = FontWeight.ExtraBold, fontSize = 16.sp)) {
                        appendBoldSegments(trimmed.removePrefix("## ").trim())
                    }
                }
                trimmed.startsWith("- ") || trimmed.startsWith("* ") -> {
                    append("• ")
                    appendBoldSegments(trimmed.drop(2))
                }
                else -> appendBoldSegments(rawLine)
            }
            if (lineIdx < lines.lastIndex) append('\n')
        }
    }
}

private fun AnnotatedString.Builder.appendBoldSegments(text: String) {
    val parts = text.split("**")
    parts.forEachIndexed { idx, segment ->
        if (idx % 2 == 1) {
            withStyle(SpanStyle(fontWeight = FontWeight.Bold)) {
                append(segment)
            }
        } else {
            append(segment)
        }
    }
}
