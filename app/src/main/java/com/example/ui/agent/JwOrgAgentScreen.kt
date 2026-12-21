package com.example.ui.agent

import android.content.Intent
import androidx.activity.compose.BackHandler
import com.example.ui.common.InAppLinkBrowserDialog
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
import com.example.data.remote.JwOrgContentService
import com.example.data.remote.JwOrgVerifiedSource
import com.example.i18n.AppDateLocalization
import com.example.i18n.AppLanguage
import com.example.i18n.L
import com.example.i18n.LocalAppLanguage
import com.example.i18n.StudyContentLocalization
import com.example.i18n.txt
import com.example.ui.adaptive.desktopPointerHover
import com.example.ui.study.FamilyCalendarHelper
import com.example.ui.theme.ForestGreenContainer
import com.example.ui.theme.ForestGreenOnContainer
import com.example.ui.theme.warmHeaderBackgroundBrush
import com.example.ui.theme.warmScreenBackgroundBrush
import java.util.Calendar
import java.util.Locale

private fun starterPrompts(lang: AppLanguage): List<String> = when (lang) {
    AppLanguage.FRENCH -> listOf(
        "Trouve 3 thèmes d'étude ≥ 1 h sur jw.org et wol.jw.org pour notre culte en famille",
        "Des idées de culte familial (1 h minimum) avec activités pour enfants",
        "Propose 3 thèmes d'étude individuelle ≥ 1 h sur la foi et la prière (jw.org / WOL)",
        "Sujets sur jw.org et wol.jw.org pour adolescents face aux pressions scolaires",
        "Thèmes sur jw.org et wol.jw.org concernant la patience et la paix dans le couple"
    )
    AppLanguage.ENGLISH -> listOf(
        "Find 3 study themes ≥ 1 hr on jw.org and wol.jw.org for our family worship",
        "Family worship ideas (at least 1 hr) with interactive activities for children",
        "Suggest 3 personal study themes ≥ 1 hr on faith and prayer (jw.org / WOL)",
        "Topics on jw.org and wol.jw.org for teenagers facing peer pressure at school",
        "Themes on jw.org and wol.jw.org about patience and peace in marriage"
    )
    AppLanguage.SPANISH -> listOf(
        "Encuentra 3 temas de estudio ≥ 1 h en jw.org y wol.jw.org para nuestra adoración en familia",
        "Ideas para la adoración en familia (mínimo 1 h) con actividades para niños",
        "Propón 3 temas de estudio personal ≥ 1 h sobre la fe y la oración (jw.org / WOL)",
        "Temas en jw.org y wol.jw.org para jóvenes ante las presiones escolares",
        "Temas en jw.org y wol.jw.org sobre la paciencia y la paz en el matrimonio"
    )
}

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
    modifier: Modifier = Modifier
) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    val context = LocalContext.current
    val appLanguage = LocalAppLanguage.current
    var inputDraft by rememberSaveable { mutableStateOf("") }
    val listState = rememberLazyListState()
    var planningRequest by remember { mutableStateOf<PlanningPickerRequest?>(null) }
    var saveToThemesTarget by remember { mutableStateOf<StudyThemeIdea?>(null) }
    var bannerFeedback by remember { mutableStateOf<AgentBannerFeedback?>(null) }
    var inAppBrowserTarget by remember { mutableStateOf<Pair<String, String>?>(null) }
    val hasPlanningData = familySessions.isNotEmpty() || personalSessions.isNotEmpty()
    val prompts = remember(appLanguage) { starterPrompts(appLanguage) }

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
                                contentDescription = L("Retour", "Back", "Volver"),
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
                                text = L("Agent jw.org & WOL", "jw.org & WOL Assistant", "Asistente jw.org y WOL"),
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.ExtraBold,
                                color = MaterialTheme.colorScheme.onSurface,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            Text(
                                text = L(
                                    "jw.org & wol.jw.org · Séances ≥ 1 h",
                                    "jw.org & wol.jw.org · Sessions ≥ 1 hr",
                                    "jw.org y wol.jw.org · Sesiones ≥ 1 h"
                                ),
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
                                    contentDescription = L("Nouvelle conversation", "New conversation", "Nueva conversación"),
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
                                    text = mode.localizedLabel(appLanguage),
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
                                text = StudyContentLocalization.translateObjective(uiState.familySummaryLabel, appLanguage),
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
                            familySummary = StudyContentLocalization.translateObjective(uiState.familySummaryLabel, appLanguage),
                            isOnline = uiState.isOnline,
                            appLanguage = appLanguage,
                            onOpenWolHome = {
                                val wolUrl = JwOrgContentService.wolHomeUrl(appLanguage)
                                inAppBrowserTarget = wolUrl to "wol.jw.org"
                            }
                        )
                    }

                    item {
                        Text(
                            text = L("Exemples de demandes rapides", "Quick prompt ideas", "Ejemplos de consultas rápidas"),
                            style = MaterialTheme.typography.labelLarge,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.padding(top = 4.dp)
                        )
                    }

                    items(prompts) { prompt ->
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
                                appLanguage = appLanguage,
                                savedCustomThemes = uiState.savedCustomThemes,
                                isSearchingJwOrg = uiState.isSearchingJwOrg && msg.isStreaming && msg.text.isBlank(),
                                onRetry = { viewModel.retryLastMessage() },
                                onOpenUrl = { url ->
                                    if (JwOrgAgentSearchService.isStrictlyJwOrgUrl(url)) {
                                        inAppBrowserTarget = url to txt("Ressource jw.org", "jw.org resource", "Recurso jw.org", appLanguage)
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
                                        putExtra(
                                            Intent.EXTRA_SUBJECT,
                                            txt("Thèmes d'étude jw.org", "jw.org Study Themes", "Temas de estudio jw.org", appLanguage)
                                        )
                                        putExtra(Intent.EXTRA_TEXT, textToShare)
                                    }
                                    runCatching {
                                        context.startActivity(
                                            Intent.createChooser(
                                                shareIntent,
                                                txt("Partager les thèmes jw.org", "Share jw.org themes", "Compartir temas de jw.org", appLanguage)
                                            )
                                        )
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
                            L("Étude individuelle", "Personal Study", "Estudio personal")
                        } else {
                            L("Culte familial", "Family Worship", "Adoración en familia")
                        }
                        L(
                            "« ${fb.themeTitle} » planifié ($profileLabel · ${fb.dateLabel})",
                            "\"${fb.themeTitle}\" scheduled ($profileLabel · ${fb.dateLabel})",
                            "«${fb.themeTitle}» programado ($profileLabel · ${fb.dateLabel})"
                        )
                    }
                    is AgentBannerFeedback.SavedToLibrary ->
                        L(
                            "« ${fb.themeTitle} » ajouté aux thèmes d'étude (${fb.categoryLabel})",
                            "\"${fb.themeTitle}\" added to study themes (${fb.categoryLabel})",
                            "«${fb.themeTitle}» añadido a los temas de estudio (${fb.categoryLabel})"
                        )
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
                                        text = L("Voir le planning", "View schedule", "Ver programa"),
                                        fontSize = 11.5.sp,
                                        fontWeight = FontWeight.Bold,
                                        color = ForestGreenOnContainer
                                    )
                                }
                            }
                            is AgentBannerFeedback.SavedToLibrary -> Unit
                        }
                        IconButton(
                            onClick = { bannerFeedback = null },
                            modifier = Modifier.size(28.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Default.Close,
                                contentDescription = L("Fermer", "Close", "Cerrar"),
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
                                text = L(
                                    "Thème ≥ 1 h sur jw.org ou wol.jw.org (ex. patience, couple…)",
                                    "Theme ≥ 1 hr on jw.org or wol.jw.org (e.g., patience, marriage…)",
                                    "Tema ≥ 1 h en jw.org o wol.jw.org (ej. paciencia, pareja…)"
                                ),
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
                                contentDescription = L("Envoyer la demande", "Send request", "Enviar consulta")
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
                    dateLabel = AppDateLocalization.formatShortDateFromIso(
                        session.mondayDateIso,
                        session.mondayDateShortFr,
                        appLanguage
                    )
                )
                planningRequest = null
            },
            onConfirmNewDate = { targetProfile, year, monthZero, day, idea ->
                onInsertOnNewDate(targetProfile, year, monthZero, day, idea)
                val shortM = AppDateLocalization.monthShort(monthZero, appLanguage)
                val formattedDate = if (appLanguage == AppLanguage.ENGLISH) "$shortM $day" else "$day $shortM"
                bannerFeedback = AgentBannerFeedback.Planned(
                    themeTitle = idea.title,
                    targetProfile = targetProfile,
                    dateLabel = formattedDate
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
                    categoryLabel = chosenCategory.localizedLabel(appLanguage)
                )
                saveToThemesTarget = null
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
private fun AgentWelcomeCard(
    familySummary: String,
    isOnline: Boolean,
    appLanguage: AppLanguage,
    onOpenWolHome: () -> Unit
) {
    val wolHome = JwOrgContentService.wolHomeUrl(appLanguage)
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
                        text = L(
                            "Recherche sur jw.org & wol.jw.org (≥ 1 h)",
                            "Search on jw.org & wol.jw.org (≥ 1 hr)",
                            "Búsqueda en jw.org y wol.jw.org (≥ 1 h)"
                        ),
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.ExtraBold,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    Text(
                        text = if (isOnline) {
                            L(
                                "Exploration en direct sur jw.org + $wolHome",
                                "Live browsing on jw.org + $wolHome",
                                "Exploración en vivo en jw.org + $wolHome"
                            )
                        } else {
                            L(
                                "Mode hors-ligne : bibliothèque jw.org & WOL en cache Room",
                                "Offline mode: jw.org & WOL library from Room cache",
                                "Modo sin conexión: biblioteca jw.org y WOL en caché Room"
                            )
                        },
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.primary
                    )
                }
            }

            Spacer(modifier = Modifier.height(10.dp))

            Text(
                text = L(
                    "Posez une question ou choisissez un sujet : l'agent interroge jw.org et wol.jw.org (Bibliothèque en ligne Watchtower) et structure chaque thème avec un programme complet d'au moins 1 heure (60 min minimum) adapté à votre foyer ($familySummary).",
                    "Ask a question or pick a topic: the assistant queries jw.org and wol.jw.org (Watchtower Online Library) and builds each theme with a full study plan of at least 1 hour (60 min minimum) tailored to your household ($familySummary).",
                    "Haga una pregunta o elija un tema: el asistente consulta jw.org y wol.jw.org (Biblioteca en Línea Watchtower) y organiza cada tema con un programa completo de al menos 1 hora (60 min mínimo) adaptado a su hogar ($familySummary)."
                ),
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
                    text = L(
                        "Ouvrir ${wolHome.removePrefix("https://")}",
                        "Open ${wolHome.removePrefix("https://")}",
                        "Abrir ${wolHome.removePrefix("https://")}"
                    ),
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
    appLanguage: AppLanguage,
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
    val proposedThemes = remember(message.id, message.text, message.verifiedSources, message.isStreaming, message.isError, appLanguage) {
        if (!message.isStreaming && !message.isError) {
            JwOrgAgentViewModel.extractThemesForPlanning(message, appLanguage)
        } else {
            emptyList()
        }
    }
    val defaultProfile = if (message.mode == JwAgentStudyMode.PERSONAL_STUDY) {
        StudyProgramSeedData.PROFILE_PERSONAL
    } else {
        StudyProgramSeedData.PROFILE_FAMILY
    }
    val wolHome = JwOrgContentService.wolHomeUrl(appLanguage)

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
                            isSearchingJwOrg -> L(
                                "Recherche sur jw.org et wol.jw.org…",
                                "Searching jw.org and wol.jw.org…",
                                "Buscando en jw.org y wol.jw.org…"
                            )
                            message.isStreaming -> L(
                                "Rédaction (séances ≥ 1 h)…",
                                "Writing (sessions ≥ 1 hr)…",
                                "Redactando (sesiones ≥ 1 h)…"
                            )
                            message.isError -> L("Erreur de génération", "Generation error", "Error de generación")
                            else -> L(
                                "Agent jw.org & WOL · ${message.mode.localizedShortLabel(appLanguage)}",
                                "jw.org & WOL · ${message.mode.localizedShortLabel(appLanguage)}",
                                "jw.org y WOL · ${message.mode.localizedShortLabel(appLanguage)}"
                            )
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
                            contentDescription = L("Partager ces thèmes", "Share these themes", "Compartir estos temas"),
                            tint = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.size(17.dp)
                        )
                    }
                }
            }

            if (message.queriesExecuted.isNotEmpty()) {
                Spacer(modifier = Modifier.height(6.dp))
                Text(
                    text = L(
                        "Requêtes : ${message.queriesExecuted.joinToString(" · ")}",
                        "Queries: ${message.queriesExecuted.joinToString(" · ")}",
                        "Búsquedas: ${message.queriesExecuted.joinToString(" · ")}"
                    ),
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
                        text = L(
                            "Consultation de jw.org et ${wolHome.removePrefix("https://")}…",
                            "Checking jw.org and ${wolHome.removePrefix("https://")}…",
                            "Consultando jw.org y ${wolHome.removePrefix("https://")}…"
                        ),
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
                    Text(L("Réessayer", "Retry", "Reintentar"), fontSize = 12.sp)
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
                        text = L(
                            "Thèmes trouvés (${proposedThemes.size}) — Ajouter ou planifier",
                            "Found themes (${proposedThemes.size}) — Save or schedule",
                            "Temas encontrados (${proposedThemes.size}) — Guardar o programar"
                        ),
                        style = MaterialTheme.typography.labelMedium,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.primary
                    )
                    Icon(
                        imageVector = if (showFoundThemes) Icons.Default.ExpandLess else Icons.Default.ExpandMore,
                        contentDescription = if (showFoundThemes) {
                            L("Masquer les thèmes trouvés", "Hide found themes", "Ocultar temas encontrados")
                        } else {
                            L("Afficher les thèmes trouvés", "Show found themes", "Mostrar temas encontrados")
                        },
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
                                appLanguage = appLanguage,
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
                            L(
                                "Insérer ce thème dans le planning",
                                "Insert this theme into schedule",
                                "Insertar este tema en el programa"
                            )
                        } else {
                            L(
                                "Choisir parmi les ${proposedThemes.size} thèmes pour le planning",
                                "Choose among ${proposedThemes.size} themes for schedule",
                                "Elegir entre los ${proposedThemes.size} temas para el programa"
                            )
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
                        text = L(
                            "Sources jw.org vérifiées (${message.verifiedSources.size})",
                            "Verified jw.org sources (${message.verifiedSources.size})",
                            "Fuentes verificadas de jw.org (${message.verifiedSources.size})"
                        ),
                        style = MaterialTheme.typography.labelMedium,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.primary
                    )
                    Icon(
                        imageVector = if (showSources) Icons.Default.ExpandLess else Icons.Default.ExpandMore,
                        contentDescription = if (showSources) {
                            L("Masquer les sources", "Hide sources", "Ocultar fuentes")
                        } else {
                            L("Afficher les sources", "Show sources", "Mostrar fuentes")
                        },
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
                                        idea = JwOrgAgentViewModel.toStudyThemeIdea(source, message.mode, appLanguage),
                                        summaryPreview = source.snippet
                                    )
                                ) to 0
                            }
                            val matchedIdea = fallbackThemes.first[fallbackThemes.second].idea
                            VerifiedJwSourceCard(
                                source = source,
                                index = idx,
                                appLanguage = appLanguage,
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
    appLanguage: AppLanguage,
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
                        text = "≥ ${JwOrgAgentViewModel.formatDurationLabel(proposed.idea.estimatedDurationMinutes, appLanguage)}",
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
                    text = L(
                        "Références : ${proposed.idea.references}",
                        "References: ${proposed.idea.references}",
                        "Referencias: ${proposed.idea.references}"
                    ),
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
                            text = L(
                                "Ajouté aux thèmes d'étude",
                                "Added to study themes",
                                "Añadido a los temas de estudio"
                            ),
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
                        text = if (isSavedInThemes) {
                            L("Modifier dans Thèmes", "Edit in Themes", "Editar en Temas")
                        } else {
                            L("+ Thèmes d'étude", "+ Study Themes", "+ Temas de estudio")
                        },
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
                        text = L("Planning · Date", "Schedule · Date", "Programa · Fecha"),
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
    appLanguage: AppLanguage,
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
                            text = "≥ ${JwOrgAgentViewModel.formatDurationLabel(safeDurationMinutes, appLanguage)}",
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
                            source.isLiveVerified && isWol -> L("En ligne · wol.jw.org", "Online · wol.jw.org", "En línea · wol.jw.org")
                            source.isLiveVerified -> L("En ligne · jw.org", "Online · jw.org", "En línea · jw.org")
                            isWol -> L("Cache wol.jw.org", "wol.jw.org cache", "Caché wol.jw.org")
                            else -> L("Cache jw.org", "jw.org cache", "Caché jw.org")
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
                    text = L(
                        "Versets : ${source.citedVerses.joinToString(", ")}",
                        "Scriptures: ${source.citedVerses.joinToString(", ")}",
                        "Textos: ${source.citedVerses.joinToString(", ")}"
                    ),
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
                    Text(
                        if (isWol) {
                            L("Ouvrir wol.jw.org", "Open wol.jw.org", "Abrir wol.jw.org")
                        } else {
                            L("Ouvrir jw.org", "Open jw.org", "Abrir jw.org")
                        },
                        fontSize = 11.sp
                    )
                }

                AssistChip(
                    onClick = onAddToThemes,
                    label = {
                        Text(
                            if (isSavedInThemes) {
                                L("Ajouté ✓", "Added ✓", "Añadido ✓")
                            } else {
                                L("+ Thèmes", "+ Themes", "+ Temas")
                            },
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
                    Text(
                        L("Planifier · Famille", "Schedule · Family", "Programar · Familia"),
                        fontSize = 11.sp,
                        fontWeight = FontWeight.SemiBold
                    )
                }

                AssistChip(
                    onClick = onApplyToPersonal,
                    label = {
                        Text(
                            L("Planifier · Perso", "Schedule · Personal", "Programar · Personal"),
                            fontSize = 11.sp
                        )
                    },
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
    val appLanguage = LocalAppLanguage.current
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
                    text = L("Insérer dans le planning", "Schedule in Study Plan", "Insertar en la planificación"),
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
                        text = L("Thème trouvé à insérer :", "Found topic to schedule:", "Tema encontrado para insertar:"),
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
                    label = {
                        Text(
                            L(
                                "Titre du thème dans le planning",
                                "Topic title in schedule",
                                "Título del tema en la planificación"
                            )
                        )
                    },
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
                        val durationText = JwOrgAgentViewModel.formatDurationLabel(
                            currentProposed.idea.estimatedDurationMinutes,
                            appLanguage
                        )
                        Text(
                            text = L(
                                "Durée minimale d'étude : $durationText",
                                "Minimum study duration: $durationText",
                                "Duración mínima de estudio: $durationText"
                            ),
                            style = MaterialTheme.typography.labelSmall,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.primary
                        )
                        Text(
                            text = L(
                                "Versets : ${currentProposed.idea.references}",
                                "Scriptures: ${currentProposed.idea.references}",
                                "Textos bíblicos: ${currentProposed.idea.references}"
                            ),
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
                    text = L("Programme cible :", "Target program:", "Programa de destino:"),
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
                        label = {
                            Text(
                                L("Culte familial", "Family Worship", "Adoración en familia"),
                                fontSize = 12.sp
                            )
                        },
                        modifier = Modifier.testTag("plan_target_family")
                    )
                    FilterChip(
                        selected = targetProfile == StudyProgramSeedData.PROFILE_PERSONAL,
                        onClick = { targetProfile = StudyProgramSeedData.PROFILE_PERSONAL },
                        enabled = personalSessions.isNotEmpty(),
                        leadingIcon = {
                            Icon(Icons.Default.Person, contentDescription = null, modifier = Modifier.size(16.dp))
                        },
                        label = {
                            Text(
                                L("Étude individuelle", "Personal Study", "Estudio personal"),
                                fontSize = 12.sp
                            )
                        },
                        modifier = Modifier.testTag("plan_target_personal")
                    )
                }

                Text(
                    text = L("Emplacement dans le planning :", "Schedule slot:", "Ubicación en la planificación:"),
                    style = MaterialTheme.typography.labelMedium,
                    fontWeight = FontWeight.Bold
                )
                FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    FilterChip(
                        selected = !useCustomDate,
                        onClick = { useCustomDate = false },
                        label = {
                            Text(
                                L("Séance du programme", "Program session", "Sesión del programa"),
                                fontSize = 12.sp
                            )
                        },
                        modifier = Modifier.testTag("plan_mode_existing")
                    )
                    FilterChip(
                        selected = useCustomDate,
                        onClick = { useCustomDate = true },
                        label = {
                            Text(
                                L("Choisir une date", "Pick a date", "Elegir una fecha"),
                                fontSize = 12.sp
                            )
                        },
                        modifier = Modifier.testTag("plan_mode_date")
                    )
                }

                if (!useCustomDate) {
                    if (targetSessions.isEmpty()) {
                        Text(
                            text = L(
                                "Aucune séance disponible — utilisez « Choisir une date ».",
                                "No session available — use \"Pick a date\".",
                                "No hay sesiones disponibles — usa «Elegir una fecha»."
                            ),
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
                                val localizedDateShort = AppDateLocalization.formatShortDateFromIso(
                                    session.mondayDateIso,
                                    session.mondayDateShortFr,
                                    appLanguage
                                )
                                val localizedMonthName = AppDateLocalization.monthName(session.month, appLanguage)
                                val weekLabel = L("S${session.week}", "W${session.week}", "Sem ${session.week}")
                                val localizedCurrentTheme = StudyContentLocalization.translateTheme(session.theme, appLanguage)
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
                                                    text = "$localizedDateShort · $localizedMonthName ($weekLabel)",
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
                                                            text = L("Prochaine", "Next", "Siguiente"),
                                                            fontSize = 9.5.sp,
                                                            color = MaterialTheme.colorScheme.onPrimary,
                                                            fontWeight = FontWeight.Bold,
                                                            modifier = Modifier.padding(horizontal = 5.dp, vertical = 1.dp)
                                                        )
                                                    }
                                                }
                                            }
                                            Text(
                                                text = L(
                                                    "Actuel : $localizedCurrentTheme",
                                                    "Current: $localizedCurrentTheme",
                                                    "Actual: $localizedCurrentTheme"
                                                ),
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
                                                contentDescription = L("Sélectionnée", "Selected", "Seleccionada"),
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
                                pickDay = 1
                            }) {
                                Icon(
                                    Icons.AutoMirrored.Filled.ArrowForward,
                                    contentDescription = L("Mois suivant", "Next month", "Mes siguiente")
                                )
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
                        text = L(
                            "Enregistrer aussi ce thème dans « Thèmes d'étude »",
                            "Also save this topic in \"Study Topics\"",
                            "Guardar también este tema en «Temas de estudio»"
                        ),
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
                Text(
                    if (useCustomDate) {
                        L("Planifier à cette date", "Schedule on this date", "Programar en esta fecha")
                    } else {
                        L("Insérer dans le planning", "Schedule in Plan", "Insertar en la planificación")
                    }
                )
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text(L("Annuler", "Cancel", "Cancelar"))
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
    val appLanguage = LocalAppLanguage.current
    var editableTitle by remember(idea) { mutableStateOf(idea.title) }
    var selectedCategory by remember(idea) {
        mutableStateOf(CustomStudyThemeEntity.inferCategory(idea))
    }
    var selectedAudience by remember(idea) {
        mutableStateOf(idea.targetAudience.ifBlank { "all" })
    }

    val audienceOptions = remember(appLanguage) {
        listOf(
            "all" to txt("Tous", "All", "Todos", appLanguage),
            "couple" to txt("Couple", "Couple", "Matrimonio", appLanguage),
            "couple_with_children" to txt("Avec enfants", "With children", "Con hijos", appLanguage),
            "personal" to txt("Étude perso", "Personal study", "Estudio personal", appLanguage)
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
                    text = L("Ajouter aux thèmes d'étude", "Add to Study Topics", "Añadir a Temas de estudio"),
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
                    label = { Text(L("Nom du thème", "Topic name", "Nombre del tema")) },
                    singleLine = true,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("save_theme_title_input")
                )

                Text(
                    text = L(
                        "Catégorie des thèmes existants :",
                        "Existing topics category:",
                        "Categoría de temas existentes:"
                    ),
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
                                    text = category.localizedLabel(appLanguage),
                                    fontSize = 11.5.sp
                                )
                            },
                            modifier = Modifier.testTag("save_theme_category_${category.name}")
                        )
                    }
                }

                Text(
                    text = L(
                        "Public cible (suggestions) :",
                        "Target audience (suggestions):",
                        "Público objetivo (sugerencias):"
                    ),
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
                        val guaranteedDuration = JwOrgAgentViewModel.formatDurationLabel(
                            idea.estimatedDurationMinutes,
                            appLanguage
                        )
                        Text(
                            text = L(
                                "Durée garantie : $guaranteedDuration",
                                "Guaranteed duration: $guaranteedDuration",
                                "Duración garantizada: $guaranteedDuration"
                            ),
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
                Text(L("Ajouter aux thèmes", "Add to Topics", "Añadir a los temas"))
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text(L("Annuler", "Cancel", "Cancelar"))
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
