package com.example.ui.bible

import android.speech.tts.TextToSpeech
import android.speech.tts.UtteranceProgressListener
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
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
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.VolumeUp
import androidx.compose.material.icons.filled.AccessibilityNew
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.AutoStories
import androidx.compose.material.icons.filled.BookmarkAdd
import androidx.compose.material.icons.filled.ChildCare
import androidx.compose.material.icons.filled.FormatSize
import androidx.compose.material.icons.filled.Lightbulb
import androidx.compose.material.icons.filled.OpenInBrowser
import androidx.compose.material.icons.filled.QuestionAnswer
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Schedule
import androidx.compose.material.icons.filled.Stop
import androidx.compose.material.icons.filled.Videocam
import androidx.compose.material.icons.filled.VolunteerActivism
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.SuggestionChip
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.remote.AdaptedBibleStory
import com.example.data.remote.BibleStorySuggestion
import com.example.data.remote.StoryAgeAudience
import com.example.data.remote.StoryTone
import com.example.i18n.L
import com.example.i18n.LocalAppLanguage
import com.example.ui.adaptive.desktopPointerHover
import com.example.ui.theme.dyslexiaSyllableColors

@Composable
fun BibleStoryModeView(
    state: BibleStoryModeUiState,
    childrenAges: List<Int>,
    onTopicChange: (String) -> Unit,
    onPreferencesChange: (StoryAgeAudience, StoryTone) -> Unit,
    onSuggestStories: (passageOrTheme: String, audience: StoryAgeAudience) -> Unit,
    onAdaptStory: (title: String, bibleReference: String, audience: StoryAgeAudience, tone: StoryTone, extraInstruction: String) -> Unit,
    onCloseStoryReader: () -> Unit,
    onSaveStoryToNotes: (AdaptedBibleStory) -> Unit,
    onOpenJwOrg: (query: String) -> Unit,
    onOpenWol: (query: String) -> Unit = {},
    onOpenStudyBible: () -> Unit = {},
    onToggleDyslexiaMode: () -> Unit = {},
    onRequestSimplifiedStory: () -> Unit = {},
    onOpenSignLanguageVideos: () -> Unit = {},
    modifier: Modifier = Modifier
) {
    val isReaderOpen = state.isAdaptingStory || state.adaptedStory != null || !state.adaptError.isNullOrBlank()

    BackHandler(enabled = isReaderOpen) {
        onCloseStoryReader()
    }

    if (isReaderOpen) {
        BibleStoryReaderView(
            state = state,
            childrenAges = childrenAges,
            onBack = onCloseStoryReader,
            onReAdapt = { audience, tone, extra ->
                val title = state.adaptedStory?.title ?: state.adaptedStoryTitle.orEmpty()
                val ref = state.adaptedStory?.bibleReference ?: state.adaptedStoryRef.orEmpty()
                onAdaptStory(title, ref, audience, tone, extra)
            },
            onSaveToNotes = onSaveStoryToNotes,
            onOpenJwOrg = onOpenJwOrg,
            onOpenWol = onOpenWol,
            onOpenStudyBible = onOpenStudyBible,
            onToggleDyslexiaMode = onToggleDyslexiaMode,
            onRequestSimplifiedStory = onRequestSimplifiedStory,
            onOpenSignLanguageVideos = onOpenSignLanguageVideos,
            modifier = modifier
        )
    } else {
        BibleStoryDiscoveryView(
            state = state,
            childrenAges = childrenAges,
            onTopicChange = onTopicChange,
            onPreferencesChange = onPreferencesChange,
            onSuggestStories = onSuggestStories,
            onAdaptStory = onAdaptStory,
            onToggleDyslexiaMode = onToggleDyslexiaMode,
            onOpenSignLanguageVideos = onOpenSignLanguageVideos,
            modifier = modifier
        )
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun BibleStoryDiscoveryView(
    state: BibleStoryModeUiState,
    childrenAges: List<Int>,
    onTopicChange: (String) -> Unit,
    onPreferencesChange: (StoryAgeAudience, StoryTone) -> Unit,
    onSuggestStories: (String, StoryAgeAudience) -> Unit,
    onAdaptStory: (String, String, StoryAgeAudience, StoryTone, String) -> Unit,
    onToggleDyslexiaMode: () -> Unit,
    onOpenSignLanguageVideos: () -> Unit,
    modifier: Modifier = Modifier
) {
    val appLanguage = LocalAppLanguage.current
    val starterTopics = listOf(
        L("David et Goliath", "David and Goliath", "David y Goliat"),
        L("L'arche de Noé", "Noah's Ark", "El arca de Noé"),
        L("Le bon Samaritain", "The Good Samaritan", "El buen samaritano"),
        L("Daniel et les lions", "Daniel and the lions", "Daniel y los leones"),
        L("Courage et foi", "Courage and faith", "Valor y fe"),
        L("Pardon et gentillesse", "Forgiveness and kindness", "Perdón y bondad")
    )

    Column(
        modifier = modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 16.dp, vertical = 12.dp)
            .testTag("bible_story_discovery_view"),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Column(
            modifier = Modifier
                .widthIn(max = 760.dp)
                .fillMaxWidth(),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            // Hero storybook card
            Card(
                shape = RoundedCornerShape(20.dp),
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.25f)),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                modifier = Modifier.fillMaxWidth()
            ) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .background(
                            Brush.linearGradient(
                                listOf(
                                    MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.65f),
                                    MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.45f)
                                )
                            )
                        )
                        .padding(16.dp)
                ) {
                    Row(
                        verticalAlignment = Alignment.Top,
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Surface(
                            shape = RoundedCornerShape(14.dp),
                            color = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.size(44.dp)
                        ) {
                            Box(contentAlignment = Alignment.Center) {
                                Icon(
                                    imageVector = Icons.Default.AutoStories,
                                    contentDescription = null,
                                    tint = MaterialTheme.colorScheme.onPrimary,
                                    modifier = Modifier.size(24.dp)
                                )
                            }
                        }
                        Column(
                            modifier = Modifier.weight(1f),
                            verticalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            Text(
                                text = L(
                                    "Mode Histoires bibliques",
                                    "Bible Story Mode",
                                    "Modo Historias bíblicas"
                                ),
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.ExtraBold,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                            Text(
                                text = L(
                                    "Demandez à l'IA des histoires fidèles à la Bible et adaptez-les avec douceur pour la lecture à voix haute avec votre enfant.",
                                    "Ask AI for faithful Bible stories and gently adapt them for reading aloud to your child.",
                                    "Pide a la IA historias fieles a la Biblia y adáptalas con cariño para leer en voz alta a tu hijo."
                                ),
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                            Surface(
                                shape = RoundedCornerShape(8.dp),
                                color = MaterialTheme.colorScheme.surface.copy(alpha = 0.85f),
                                modifier = Modifier
                                    .padding(top = 4.dp)
                                    .testTag("story_discovery_source_badge")
                            ) {
                                Text(
                                    text = L(
                                        "Sources : jw.org · wol.jw.org · Traduction du monde nouveau (édition d’étude)",
                                        "Sources: jw.org · wol.jw.org · New World Translation (Study Edition)",
                                        "Fuentes: jw.org · wol.jw.org · Traducción del Nuevo Mundo (edición de estudio)"
                                    ),
                                    style = MaterialTheme.typography.labelSmall,
                                    fontWeight = FontWeight.SemiBold,
                                    color = MaterialTheme.colorScheme.primary,
                                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                                )
                            }
                        }
                    }
                }
            }

            // Audience & Tone selectors
            Card(
                shape = RoundedCornerShape(16.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(
                    modifier = Modifier.padding(14.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Text(
                        text = L(
                            "Adapter la lecture pour :",
                            "Tailor reading for:",
                            "Adaptar la lectura para:"
                        ),
                        style = MaterialTheme.typography.labelLarge,
                        fontWeight = FontWeight.Bold
                    )

                    FlowRow(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                        verticalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        StoryAgeAudience.entries.forEach { audience ->
                            FilterChip(
                                selected = state.selectedAudience == audience,
                                onClick = { onPreferencesChange(audience, state.selectedTone) },
                                label = {
                                    Text(
                                        text = audience.localizedLabel(appLanguage),
                                        fontSize = 12.sp,
                                        fontWeight = FontWeight.SemiBold
                                    )
                                },
                                leadingIcon = if (
                                    audience == StoryAgeAudience.TODDLERS_2_4 ||
                                    audience == StoryAgeAudience.YOUNG_KIDS_5_7 ||
                                    audience == StoryAgeAudience.OLDER_KIDS_8_11
                                ) {
                                    {
                                        Icon(
                                            imageVector = Icons.Default.ChildCare,
                                            contentDescription = null,
                                            modifier = Modifier.size(15.dp)
                                        )
                                    }
                                } else null,
                                modifier = Modifier
                                    .desktopPointerHover()
                                    .testTag("story_audience_${audience.name}")
                            )
                        }
                    }

                    if (state.selectedAudience == StoryAgeAudience.AUTO && childrenAges.isNotEmpty()) {
                        Surface(
                            shape = RoundedCornerShape(10.dp),
                            color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.5f),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Default.ChildCare,
                                    contentDescription = null,
                                    tint = MaterialTheme.colorScheme.primary,
                                    modifier = Modifier.size(16.dp)
                                )
                                Text(
                                    text = L(
                                        "Adapté aux âges enregistrés : ${childrenAges.joinToString(", ")} ans",
                                        "Tailored to saved ages: ${childrenAges.joinToString(", ")} yrs",
                                        "Adaptado a las edades guardadas: ${childrenAges.joinToString(", ")} años"
                                    ),
                                    style = MaterialTheme.typography.labelSmall,
                                    fontWeight = FontWeight.SemiBold,
                                    color = MaterialTheme.colorScheme.onPrimaryContainer
                                )
                            }
                        }
                    }

                    Text(
                        text = L("Ton de la lecture :", "Reading tone:", "Tono de lectura:"),
                        style = MaterialTheme.typography.labelMedium,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )

                    FlowRow(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                        verticalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        StoryTone.entries.forEach { tone ->
                            FilterChip(
                                selected = state.selectedTone == tone,
                                onClick = { onPreferencesChange(state.selectedAudience, tone) },
                                label = {
                                    Text(
                                        text = tone.localizedLabel(appLanguage),
                                        fontSize = 12.sp,
                                        fontWeight = FontWeight.Medium
                                    )
                                },
                                modifier = Modifier
                                    .desktopPointerHover()
                                    .testTag("story_tone_${tone.name}")
                            )
                        }
                    }

                    val (sylBlue, sylRed) = dyslexiaSyllableColors()
                    val appLangForSample = LocalAppLanguage.current
                    val sampleLabel = remember(state.isDyslexiaMode, sylBlue, sylRed, appLangForSample) {
                        SyllableColorizer.colorizeText(
                            text = when (appLangForSample) {
                                com.example.i18n.AppLanguage.FRENCH -> "Syllabes bleu / rouge (Dyslexie)"
                                com.example.i18n.AppLanguage.ENGLISH -> "Blue / red syllables (Dyslexia)"
                                com.example.i18n.AppLanguage.SPANISH -> "Sílabas azul / rojo (Dislexia)"
                            },
                            blueColor = sylBlue,
                            redColor = sylRed,
                            punctuationColor = sylBlue,
                            boldSyllables = true
                        )
                    }
                    FilterChip(
                        selected = state.isDyslexiaMode,
                        onClick = onToggleDyslexiaMode,
                        leadingIcon = {
                            Icon(
                                imageVector = Icons.Default.AccessibilityNew,
                                contentDescription = null,
                                modifier = Modifier.size(16.dp)
                            )
                        },
                        label = {
                            if (state.isDyslexiaMode) {
                                Text(text = sampleLabel, fontSize = 12.sp)
                            } else {
                                Text(
                                    text = L(
                                        "Mode dyslexie (version simplifiée + syllabes bleu/rouge)",
                                        "Dyslexia mode (simplified + blue/red syllables)",
                                        "Modo dislexia (simplificado + sílabas azul/rojo)"
                                    ),
                                    fontSize = 12.sp,
                                    fontWeight = FontWeight.SemiBold
                                )
                            }
                        },
                        modifier = Modifier
                            .desktopPointerHover()
                            .testTag("story_discovery_dyslexia_chip")
                    )

                    OutlinedTextField(
                        value = state.topicOrPassage,
                        onValueChange = onTopicChange,
                        label = {
                            Text(
                                L(
                                    "Passage, personnage ou thème (optionnel)",
                                    "Passage, character, or theme (optional)",
                                    "Pasaje, personaje o tema (opcional)"
                                ),
                                fontSize = 12.5.sp
                            )
                        },
                        placeholder = {
                            Text(
                                L(
                                    "Ex. : L'arche de Noé, le courage, Genèse 6…",
                                    "E.g. Noah's ark, courage, Genesis 6…",
                                    "Ej.: El arca de Noé, valentía, Génesis 6…"
                                ),
                                fontSize = 12.5.sp
                            )
                        },
                        singleLine = true,
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("story_topic_input")
                    )

                    FlowRow(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                        verticalArrangement = Arrangement.spacedBy(2.dp)
                    ) {
                        starterTopics.forEach { promptIdea ->
                            SuggestionChip(
                                onClick = { onTopicChange(promptIdea) },
                                label = { Text(promptIdea, fontSize = 11.5.sp) },
                                modifier = Modifier.desktopPointerHover()
                            )
                        }
                    }

                    FlowRow(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Button(
                            onClick = {
                                onSuggestStories(state.topicOrPassage.trim(), state.selectedAudience)
                            },
                            enabled = !state.isSuggestingStories,
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier
                                .minimumInteractiveComponentSize()
                                .desktopPointerHover()
                                .testTag("story_suggest_button")
                        ) {
                            if (state.isSuggestingStories) {
                                CircularProgressIndicator(
                                    modifier = Modifier.size(16.dp),
                                    strokeWidth = 2.dp,
                                    color = MaterialTheme.colorScheme.onPrimary
                                )
                            } else {
                                Icon(
                                    imageVector = if (state.suggestions.isEmpty()) Icons.Default.AutoAwesome else Icons.Default.Refresh,
                                    contentDescription = null,
                                    modifier = Modifier.size(17.dp)
                                )
                            }
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(
                                text = when {
                                    state.isSuggestingStories -> L("Recherche IA…", "Finding stories…", "Buscando…")
                                    state.suggestions.isEmpty() -> L("Proposer des histoires (IA)", "Suggest stories (AI)", "Sugerir historias (IA)")
                                    else -> L("Autres histoires", "More stories", "Otras historias")
                                },
                                fontWeight = FontWeight.Bold,
                                fontSize = 13.sp
                            )
                        }

                        if (state.topicOrPassage.isNotBlank()) {
                            OutlinedButton(
                                onClick = {
                                    onAdaptStory(
                                        state.topicOrPassage.trim(),
                                        state.topicOrPassage.trim(),
                                        state.selectedAudience,
                                        state.selectedTone,
                                        ""
                                    )
                                },
                                enabled = !state.isSuggestingStories,
                                shape = RoundedCornerShape(12.dp),
                                modifier = Modifier
                                    .minimumInteractiveComponentSize()
                                    .desktopPointerHover()
                                    .testTag("story_direct_adapt_button")
                            ) {
                                Icon(
                                    imageVector = Icons.Default.AutoStories,
                                    contentDescription = null,
                                    modifier = Modifier.size(17.dp)
                                )
                                Spacer(modifier = Modifier.width(6.dp))
                                Text(
                                    text = L("Lire ce récit", "Read this story", "Leer esta historia"),
                                    fontWeight = FontWeight.SemiBold,
                                    fontSize = 13.sp
                                )
                            }
                        }
                    }
                }
            }

            if (state.isSuggestingStories) {
                Surface(
                    shape = RoundedCornerShape(16.dp),
                    color = MaterialTheme.colorScheme.surfaceContainerLow,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier.padding(24.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        CircularProgressIndicator()
                        Text(
                            text = L(
                                "L'IA prépare 4 histoires bibliques adaptées…",
                                "AI is choosing 4 tailored Bible stories…",
                                "La IA está eligiendo 4 historias bíblicas adaptadas…"
                            ),
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            }

            if (!state.suggestionsError.isNullOrBlank()) {
                Surface(
                    shape = RoundedCornerShape(14.dp),
                    color = MaterialTheme.colorScheme.errorContainer,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("story_suggestions_error_banner")
                ) {
                    Column(
                        modifier = Modifier.padding(14.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Text(
                            text = state.suggestionsError,
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onErrorContainer,
                            fontWeight = FontWeight.Medium
                        )
                        TextButton(
                            onClick = { onSuggestStories(state.topicOrPassage.trim(), state.selectedAudience) },
                            modifier = Modifier.minimumInteractiveComponentSize()
                        ) {
                            Text(L("Réessayer", "Retry", "Reintentar"))
                        }
                    }
                }
            }

            if (state.suggestions.isNotEmpty()) {
                Text(
                    text = L(
                        "Histoires proposées par l'IA",
                        "AI-suggested stories",
                        "Historias sugeridas por la IA"
                    ),
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.onSurface
                )

                state.suggestions.forEachIndexed { idx, suggestion ->
                    BibleStorySuggestionCard(
                        index = idx,
                        suggestion = suggestion,
                        onReadStory = {
                            onAdaptStory(
                                suggestion.title,
                                suggestion.bibleReference,
                                state.selectedAudience,
                                state.selectedTone,
                                ""
                            )
                        }
                    )
                }
            } else if (!state.isSuggestingStories && state.suggestionsError.isNullOrBlank()) {
                Surface(
                    shape = RoundedCornerShape(16.dp),
                    color = MaterialTheme.colorScheme.surfaceContainerLow,
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.6f)),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier.padding(22.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Default.AutoStories,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.primary.copy(alpha = 0.7f),
                            modifier = Modifier.size(34.dp)
                        )
                        Text(
                            text = L(
                                "Prêt pour un beau moment de lecture",
                                "Ready for a warm reading moment",
                                "Listo para un hermoso momento de lectura"
                            ),
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.Bold
                        )
                        Text(
                            text = L(
                                "Appuyez sur « Proposer des histoires (IA) » ou choisissez un thème ci-dessus pour générer un récit adapté à votre enfant.",
                                "Tap \"Suggest stories (AI)\" or pick a topic above to generate a story tailored for your child.",
                                "Toca «Sugerir historias (IA)» o elige un tema arriba para crear un relato adaptado a tu hijo."
                            ),
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            }

            // Accessibilité enfants sourds (LSF) — information transparente & lien officiel jw.org
            Surface(
                shape = RoundedCornerShape(16.dp),
                color = MaterialTheme.colorScheme.surfaceContainerLow,
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("story_lsf_info_card")
            ) {
                Column(
                    modifier = Modifier.padding(14.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Default.Videocam,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.size(18.dp)
                        )
                        Text(
                            text = L(
                                "Enfants sourds — Vidéos en LSF",
                                "Deaf children — Sign language videos",
                                "Niños sordos — Vídeos en lengua de señas"
                            ),
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.Bold
                        )
                    }
                    Text(
                        text = L(
                            "La génération automatique d'une vidéo en langue des signes (LSF) par l'IA n'est pas encore possible de manière fiable. Pour des vidéos authentiques et vérifiées en LSF, accédez directement à la bibliothèque officielle sur jw.org.",
                            "Automatic AI generation of authentic sign language video isn't reliably available yet. For verified sign language Bible story videos, open the official library on jw.org.",
                            "La generación automática de vídeos auténticos en lengua de señas por IA aún no es fiable. Para vídeos oficiales y verificados, accede a la biblioteca en jw.org."
                        ),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    OutlinedButton(
                        onClick = onOpenSignLanguageVideos,
                        shape = RoundedCornerShape(10.dp),
                        modifier = Modifier
                            .minimumInteractiveComponentSize()
                            .desktopPointerHover()
                            .testTag("story_open_lsf_button")
                    ) {
                        Icon(
                            imageVector = Icons.Default.OpenInBrowser,
                            contentDescription = null,
                            modifier = Modifier.size(16.dp)
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(
                            text = L(
                                "Ouvrir les vidéos LSF (jw.org)",
                                "Open sign language videos (jw.org)",
                                "Abrir vídeos en señas (jw.org)"
                            ),
                            fontSize = 12.5.sp,
                            fontWeight = FontWeight.SemiBold
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.height(12.dp))
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun BibleStorySuggestionCard(
    index: Int,
    suggestion: BibleStorySuggestion,
    onReadStory: () -> Unit
) {
    Card(
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
        modifier = Modifier
            .fillMaxWidth()
            .testTag("story_suggestion_card_$index")
    ) {
        Column(
            modifier = Modifier.padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(6.dp),
                verticalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                if (suggestion.bibleReference.isNotBlank()) {
                    Surface(
                        shape = RoundedCornerShape(8.dp),
                        color = MaterialTheme.colorScheme.primaryContainer
                    ) {
                        Text(
                            text = suggestion.bibleReference,
                            style = MaterialTheme.typography.labelSmall,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.onPrimaryContainer,
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                        )
                    }
                }
                Surface(
                    shape = RoundedCornerShape(8.dp),
                    color = MaterialTheme.colorScheme.secondaryContainer
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(3.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Default.Schedule,
                            contentDescription = null,
                            modifier = Modifier.size(12.dp),
                            tint = MaterialTheme.colorScheme.onSecondaryContainer
                        )
                        Text(
                            text = "${suggestion.estimatedMinutes} min",
                            style = MaterialTheme.typography.labelSmall,
                            fontWeight = FontWeight.SemiBold,
                            color = MaterialTheme.colorScheme.onSecondaryContainer
                        )
                    }
                }
            }

            Text(
                text = suggestion.title,
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.onSurface
            )

            if (suggestion.summary.isNotBlank()) {
                Text(
                    text = suggestion.summary,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }

            if (suggestion.lesson.isNotBlank()) {
                Row(
                    verticalAlignment = Alignment.Top,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Icon(
                        imageVector = Icons.Default.Lightbulb,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.size(15.dp)
                    )
                    Text(
                        text = suggestion.lesson,
                        style = MaterialTheme.typography.bodySmall,
                        fontWeight = FontWeight.SemiBold,
                        color = MaterialTheme.colorScheme.primary
                    )
                }
            }

            if (suggestion.sourceReference.isNotBlank()) {
                Text(
                    text = L(
                        "Source : ${suggestion.sourceReference}",
                        "Source: ${suggestion.sourceReference}",
                        "Fuente: ${suggestion.sourceReference}"
                    ),
                    style = MaterialTheme.typography.labelSmall,
                    fontStyle = FontStyle.Italic,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.testTag("story_suggestion_source_$index")
                )
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.End
            ) {
                Button(
                    onClick = onReadStory,
                    shape = RoundedCornerShape(10.dp),
                    contentPadding = PaddingValues(horizontal = 14.dp, vertical = 6.dp),
                    modifier = Modifier
                        .minimumInteractiveComponentSize()
                        .desktopPointerHover()
                        .testTag("story_read_button_$index")
                ) {
                    Icon(
                        imageVector = Icons.Default.AutoStories,
                        contentDescription = null,
                        modifier = Modifier.size(16.dp)
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(
                        text = L("Lire à mon enfant", "Read to my child", "Leer a mi hijo"),
                        fontSize = 12.5.sp,
                        fontWeight = FontWeight.Bold
                    )
                }
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun BibleStoryReaderView(
    state: BibleStoryModeUiState,
    childrenAges: List<Int>,
    onBack: () -> Unit,
    onReAdapt: (StoryAgeAudience, StoryTone, String) -> Unit,
    onSaveToNotes: (AdaptedBibleStory) -> Unit,
    onOpenJwOrg: (String) -> Unit,
    onOpenWol: (String) -> Unit,
    onOpenStudyBible: () -> Unit,
    onToggleDyslexiaMode: () -> Unit,
    onRequestSimplifiedStory: () -> Unit,
    onOpenSignLanguageVideos: () -> Unit,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val appLanguage = LocalAppLanguage.current
    var fontSizeSp by rememberSaveable { mutableFloatStateOf(18f) }
    var showAdaptBar by rememberSaveable { mutableStateOf(false) }
    var extraAdjust by rememberSaveable { mutableStateOf("") }
    var isSpeaking by remember { mutableStateOf(false) }
    var ttsReady by remember { mutableStateOf(false) }

    val tts = remember(context) {
        var instance: TextToSpeech? = null
        try {
            instance = TextToSpeech(context.applicationContext) { status ->
                ttsReady = status == TextToSpeech.SUCCESS
            }
            instance.setOnUtteranceProgressListener(object : UtteranceProgressListener() {
                override fun onStart(utteranceId: String?) {
                    isSpeaking = true
                }

                override fun onDone(utteranceId: String?) {
                    isSpeaking = false
                }

                @Deprecated("Deprecated in Java")
                override fun onError(utteranceId: String?) {
                    isSpeaking = false
                }
            })
        } catch (_: Exception) {
            instance = null
        }
        instance
    }

    DisposableEffect(tts) {
        onDispose {
            try {
                tts?.stop()
                tts?.shutdown()
            } catch (_: Exception) {
            }
        }
    }

    Column(
        modifier = modifier
            .fillMaxSize()
            .testTag("bible_story_reader_view"),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        // Top reading toolbar
        Surface(
            color = MaterialTheme.colorScheme.surfaceContainerLow,
            tonalElevation = 1.dp,
            modifier = Modifier.fillMaxWidth()
        ) {
            Row(
                modifier = Modifier
                    .widthIn(max = 780.dp)
                    .fillMaxWidth()
                    .padding(horizontal = 8.dp, vertical = 4.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier.weight(1f)
                ) {
                    IconButton(
                        onClick = {
                            try { tts?.stop() } catch (_: Exception) {}
                            isSpeaking = false
                            onBack()
                        },
                        modifier = Modifier
                            .minimumInteractiveComponentSize()
                            .desktopPointerHover()
                            .testTag("story_reader_back_button")
                    ) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                            contentDescription = L("Retour aux histoires", "Back to stories", "Volver a historias")
                        )
                    }
                    Text(
                        text = state.adaptedStory?.title ?: state.adaptedStoryTitle ?: L("Histoire", "Story", "Historia"),
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.Bold,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1f)
                    )
                }

                // Font size controls + audio narration
                Row(verticalAlignment = Alignment.CenterVertically) {
                    IconButton(
                        onClick = { fontSizeSp = (fontSizeSp - 2f).coerceAtLeast(14f) },
                        modifier = Modifier
                            .minimumInteractiveComponentSize()
                            .testTag("story_font_decrease_button")
                    ) {
                        Text("A-", fontWeight = FontWeight.Bold, fontSize = 14.sp)
                    }
                    IconButton(
                        onClick = { fontSizeSp = (fontSizeSp + 2f).coerceAtLeast(14f).coerceAtMost(28f) },
                        modifier = Modifier
                            .minimumInteractiveComponentSize()
                            .testTag("story_font_increase_button")
                    ) {
                        Icon(
                            imageVector = Icons.Default.FormatSize,
                            contentDescription = L("Agrandir le texte", "Increase text size", "Aumentar texto"),
                            modifier = Modifier.size(20.dp)
                        )
                    }
                    if (state.adaptedStory != null && tts != null) {
                        IconButton(
                            onClick = {
                                if (isSpeaking) {
                                    tts.stop()
                                    isSpeaking = false
                                } else {
                                    if (ttsReady) {
                                        tts.language = appLanguage.locale
                                        tts.setSpeechRate(0.92f)
                                        tts.speak(
                                            state.adaptedStory.fullNarrationText(appLanguage),
                                            TextToSpeech.QUEUE_FLUSH,
                                            null,
                                            "bible_story_utterance"
                                        )
                                        isSpeaking = true
                                    }
                                }
                            },
                            modifier = Modifier
                                .minimumInteractiveComponentSize()
                                .testTag("story_tts_toggle_button")
                        ) {
                            Icon(
                                imageVector = if (isSpeaking) Icons.Default.Stop else Icons.AutoMirrored.Filled.VolumeUp,
                                contentDescription = if (isSpeaking) {
                                    L("Arrêter la lecture audio", "Stop audio reading", "Detener lectura")
                                } else {
                                    L("Écouter l'histoire", "Listen to story", "Escuchar la historia")
                                },
                                tint = MaterialTheme.colorScheme.primary
                            )
                        }
                    }
                }
            }
        }

        Column(
            modifier = Modifier
                .weight(1f)
                .widthIn(max = 760.dp)
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 20.dp, vertical = 16.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            when {
                state.isAdaptingStory -> {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(vertical = 48.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        CircularProgressIndicator()
                        Text(
                            text = L(
                                "L'IA adapte « ${state.adaptedStoryTitle.orEmpty()} » pour une belle lecture à voix haute…",
                                "AI is adapting \"${state.adaptedStoryTitle.orEmpty()}\" for reading aloud…",
                                "La IA está adaptando «${state.adaptedStoryTitle.orEmpty()}» para leer en voz alta…"
                            ),
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
                !state.adaptError.isNullOrBlank() -> {
                    Surface(
                        shape = RoundedCornerShape(16.dp),
                        color = MaterialTheme.colorScheme.errorContainer,
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("story_adapt_error_banner")
                    ) {
                        Column(
                            modifier = Modifier.padding(16.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Text(
                                text = state.adaptError,
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onErrorContainer,
                                fontWeight = FontWeight.Medium
                            )
                            Button(
                                onClick = {
                                    onReAdapt(state.selectedAudience, state.selectedTone, extraAdjust)
                                },
                                modifier = Modifier.minimumInteractiveComponentSize()
                            ) {
                                Text(L("Réessayer", "Retry", "Reintentar"))
                            }
                        }
                    }
                }
                state.adaptedStory != null -> {
                    val story = state.adaptedStory
                    // Badges
                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        if (story.bibleReference.isNotBlank()) {
                            Surface(
                                shape = RoundedCornerShape(8.dp),
                                color = MaterialTheme.colorScheme.primaryContainer
                            ) {
                                Text(
                                    text = story.bibleReference,
                                    style = MaterialTheme.typography.labelMedium,
                                    fontWeight = FontWeight.Bold,
                                    color = MaterialTheme.colorScheme.onPrimaryContainer,
                                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                                )
                            }
                        }
                        Surface(
                            shape = RoundedCornerShape(8.dp),
                            color = MaterialTheme.colorScheme.tertiaryContainer
                        ) {
                            Text(
                                text = story.ageLabel,
                                style = MaterialTheme.typography.labelMedium,
                                fontWeight = FontWeight.SemiBold,
                                color = MaterialTheme.colorScheme.onTertiaryContainer,
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                            )
                        }
                        Surface(
                            shape = RoundedCornerShape(8.dp),
                            color = MaterialTheme.colorScheme.secondaryContainer
                        ) {
                            Text(
                                text = "${story.readAloudMinutes} min",
                                style = MaterialTheme.typography.labelMedium,
                                fontWeight = FontWeight.SemiBold,
                                color = MaterialTheme.colorScheme.onSecondaryContainer,
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                            )
                        }
                    }

                    // Mention officielle de la source et de la version de la Bible
                    Surface(
                        shape = RoundedCornerShape(10.dp),
                        color = MaterialTheme.colorScheme.surfaceContainerLow,
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.7f)),
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("story_reader_source_badge")
                    ) {
                        Text(
                            text = if (story.sourceReference.isNotBlank()) {
                                L(
                                    "Source : ${story.sourceReference} · La Bible. Traduction du monde nouveau (édition d’étude)",
                                    "Source: ${story.sourceReference} · New World Translation (Study Edition)",
                                    "Fuente: ${story.sourceReference} · Traducción del Nuevo Mundo (edición de estudio)"
                                )
                            } else {
                                L(
                                    "Source : jw.org · wol.jw.org · La Bible. Traduction du monde nouveau (édition d’étude)",
                                    "Source: jw.org · wol.jw.org · New World Translation (Study Edition)",
                                    "Fuente: jw.org · wol.jw.org · Traducción del Nuevo Mundo (edición de estudio)"
                                )
                            },
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp)
                        )
                    }

                    val (syllableBlue, syllableRed) = dyslexiaSyllableColors()
                    val onSurfaceColor = MaterialTheme.colorScheme.onSurface
                    val colorizedTitle = remember(story.title, state.isDyslexiaMode, syllableBlue, syllableRed, onSurfaceColor) {
                        if (state.isDyslexiaMode) {
                            SyllableColorizer.colorizeText(
                                text = story.title,
                                blueColor = syllableBlue,
                                redColor = syllableRed,
                                punctuationColor = onSurfaceColor,
                                boldSyllables = true
                            )
                        } else null
                    }

                    // Barre rapide d'accessibilité lecture (Dyslexie syllabes bleu/rouge + version simplifiée IA)
                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        FilterChip(
                            selected = state.isDyslexiaMode,
                            onClick = onToggleDyslexiaMode,
                            leadingIcon = {
                                Icon(
                                    imageVector = Icons.Default.AccessibilityNew,
                                    contentDescription = null,
                                    modifier = Modifier.size(16.dp)
                                )
                            },
                            label = {
                                Text(
                                    text = L(
                                        "Syllabes bleu / rouge",
                                        "Blue / red syllables",
                                        "Sílabas azul / rojo"
                                    ),
                                    fontSize = 12.sp,
                                    fontWeight = FontWeight.SemiBold
                                )
                            },
                            modifier = Modifier
                                .desktopPointerHover()
                                .testTag("story_reader_dyslexia_toggle")
                        )

                        if (state.isDyslexiaMode && !state.isSimplifiedStory) {
                            OutlinedButton(
                                onClick = onRequestSimplifiedStory,
                                shape = RoundedCornerShape(10.dp),
                                contentPadding = PaddingValues(horizontal = 10.dp, vertical = 4.dp),
                                modifier = Modifier
                                    .minimumInteractiveComponentSize()
                                    .desktopPointerHover()
                                    .testTag("story_request_simplified_button")
                            ) {
                                Icon(
                                    imageVector = Icons.Default.AutoAwesome,
                                    contentDescription = null,
                                    modifier = Modifier.size(15.dp)
                                )
                                Spacer(modifier = Modifier.width(5.dp))
                                Text(
                                    text = L(
                                        "Simplifier le texte (IA)",
                                        "Simplify text (AI)",
                                        "Simplificar texto (IA)"
                                    ),
                                    fontSize = 12.sp,
                                    fontWeight = FontWeight.SemiBold
                                )
                            }
                        }

                        if (state.isSimplifiedStory) {
                            Surface(
                                shape = RoundedCornerShape(8.dp),
                                color = MaterialTheme.colorScheme.secondaryContainer
                            ) {
                                Text(
                                    text = L("Version simplifiée", "Simplified version", "Versión simplificada"),
                                    style = MaterialTheme.typography.labelSmall,
                                    fontWeight = FontWeight.Bold,
                                    color = MaterialTheme.colorScheme.onSecondaryContainer,
                                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 6.dp)
                                )
                            }
                        }
                    }

                    if (colorizedTitle != null) {
                        Text(
                            text = colorizedTitle,
                            style = MaterialTheme.typography.headlineSmall,
                            fontWeight = FontWeight.ExtraBold,
                            letterSpacing = 0.6.sp,
                            modifier = Modifier.testTag("story_reader_colored_title")
                        )
                    } else {
                        Text(
                            text = story.title,
                            style = MaterialTheme.typography.headlineSmall,
                            fontWeight = FontWeight.ExtraBold,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                    }

                    if (story.parentTip.isNotBlank()) {
                        Surface(
                            shape = RoundedCornerShape(14.dp),
                            color = MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.55f),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Row(
                                modifier = Modifier.padding(12.dp),
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                                verticalAlignment = Alignment.Top
                            ) {
                                Icon(
                                    imageVector = Icons.Default.ChildCare,
                                    contentDescription = null,
                                    tint = MaterialTheme.colorScheme.secondary,
                                    modifier = Modifier.size(18.dp)
                                )
                                Column {
                                    Text(
                                        text = L("Astuce pour le parent", "Tip for the parent", "Consejo para los padres"),
                                        style = MaterialTheme.typography.labelSmall,
                                        fontWeight = FontWeight.Bold,
                                        color = MaterialTheme.colorScheme.secondary
                                    )
                                    Text(
                                        text = story.parentTip,
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurface
                                    )
                                }
                            }
                        }
                    }

                    // Comfortable storybook body (white background + wide spacing & blue/red syllables when dyslexia mode active)
                    val effectiveFontSize = if (state.isDyslexiaMode) (fontSizeSp + 1f).coerceAtMost(30f) else fontSizeSp
                    val effectiveLineHeight = if (state.isDyslexiaMode) effectiveFontSize * 1.9f else effectiveFontSize * 1.58f
                    val effectiveLetterSpacing = if (state.isDyslexiaMode) 0.6.sp else 0.sp

                    Surface(
                        shape = RoundedCornerShape(20.dp),
                        color = MaterialTheme.colorScheme.surface,
                        border = BorderStroke(
                            if (state.isDyslexiaMode) 1.5.dp else 1.dp,
                            if (state.isDyslexiaMode) syllableBlue.copy(alpha = 0.35f)
                            else MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.7f)
                        ),
                        tonalElevation = if (state.isDyslexiaMode) 0.dp else 1.dp,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(
                            modifier = Modifier.padding(horizontal = 20.dp, vertical = 22.dp),
                            verticalArrangement = Arrangement.spacedBy(if (state.isDyslexiaMode) 22.dp else 16.dp)
                        ) {
                            story.paragraphs.forEachIndexed { pIdx, paragraph ->
                                if (state.isDyslexiaMode) {
                                    val colored = remember(paragraph, syllableBlue, syllableRed, onSurfaceColor) {
                                        SyllableColorizer.colorizeText(
                                            text = paragraph,
                                            blueColor = syllableBlue,
                                            redColor = syllableRed,
                                            punctuationColor = onSurfaceColor,
                                            boldSyllables = true
                                        )
                                    }
                                    Text(
                                        text = colored,
                                        fontSize = effectiveFontSize.sp,
                                        lineHeight = effectiveLineHeight.sp,
                                        letterSpacing = effectiveLetterSpacing,
                                        modifier = Modifier.testTag("story_paragraph_colored_$pIdx")
                                    )
                                } else {
                                    Text(
                                        text = paragraph,
                                        fontSize = effectiveFontSize.sp,
                                        lineHeight = effectiveLineHeight.sp,
                                        color = MaterialTheme.colorScheme.onSurface
                                    )
                                }
                            }
                        }
                    }

                    if (story.spiritualLesson.isNotBlank()) {
                        Surface(
                            shape = RoundedCornerShape(16.dp),
                            color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.5f),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Row(
                                modifier = Modifier.padding(14.dp),
                                horizontalArrangement = Arrangement.spacedBy(10.dp),
                                verticalAlignment = Alignment.Top
                            ) {
                                Icon(
                                    imageVector = Icons.Default.Lightbulb,
                                    contentDescription = null,
                                    tint = MaterialTheme.colorScheme.primary,
                                    modifier = Modifier.size(20.dp)
                                )
                                Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                                    Text(
                                        text = L("Ce que nous retenons", "What we learn", "Lo que aprendemos"),
                                        style = MaterialTheme.typography.labelMedium,
                                        fontWeight = FontWeight.Bold,
                                        color = MaterialTheme.colorScheme.primary
                                    )
                                    Text(
                                        text = story.spiritualLesson,
                                        style = MaterialTheme.typography.bodyMedium,
                                        fontWeight = FontWeight.SemiBold,
                                        color = MaterialTheme.colorScheme.onPrimaryContainer
                                    )
                                }
                            }
                        }
                    }

                    if (story.discussionQuestions.isNotEmpty()) {
                        Surface(
                            shape = RoundedCornerShape(16.dp),
                            color = MaterialTheme.colorScheme.surfaceContainerLow,
                            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Column(
                                modifier = Modifier.padding(14.dp),
                                verticalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                                ) {
                                    Icon(
                                        imageVector = Icons.Default.QuestionAnswer,
                                        contentDescription = null,
                                        tint = MaterialTheme.colorScheme.primary,
                                        modifier = Modifier.size(18.dp)
                                    )
                                    Text(
                                        text = L(
                                            "Questions pour échanger",
                                            "Questions to talk about",
                                            "Preguntas para conversar"
                                        ),
                                        style = MaterialTheme.typography.titleSmall,
                                        fontWeight = FontWeight.Bold
                                    )
                                }
                                story.discussionQuestions.forEachIndexed { idx, question ->
                                    Text(
                                        text = "${idx + 1}. $question",
                                        style = MaterialTheme.typography.bodyMedium,
                                        color = MaterialTheme.colorScheme.onSurface
                                    )
                                }
                            }
                        }
                    }

                    if (story.closingThought.isNotBlank()) {
                        Surface(
                            shape = RoundedCornerShape(16.dp),
                            color = MaterialTheme.colorScheme.tertiaryContainer.copy(alpha = 0.55f),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Row(
                                modifier = Modifier.padding(14.dp),
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                                verticalAlignment = Alignment.Top
                            ) {
                                Icon(
                                    imageVector = Icons.Default.VolunteerActivism,
                                    contentDescription = null,
                                    tint = MaterialTheme.colorScheme.tertiary,
                                    modifier = Modifier.size(18.dp)
                                )
                                Text(
                                    text = story.closingThought,
                                    style = MaterialTheme.typography.bodyMedium,
                                    fontStyle = FontStyle.Italic,
                                    color = MaterialTheme.colorScheme.onTertiaryContainer
                                )
                            }
                        }
                    }

                    if (!state.noteSavedMessage.isNullOrBlank()) {
                        Surface(
                            shape = RoundedCornerShape(12.dp),
                            color = MaterialTheme.colorScheme.primaryContainer,
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Text(
                                text = state.noteSavedMessage,
                                style = MaterialTheme.typography.labelMedium,
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.onPrimaryContainer,
                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp)
                            )
                        }
                    }

                    HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)

                    // Action bar
                    FlowRow(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Button(
                            onClick = { onSaveToNotes(story) },
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier
                                .minimumInteractiveComponentSize()
                                .desktopPointerHover()
                                .testTag("story_save_note_button")
                        ) {
                            Icon(Icons.Default.BookmarkAdd, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(L("Enregistrer en note", "Save to notes", "Guardar en notas"), fontSize = 12.5.sp)
                        }

                        OutlinedButton(
                            onClick = { showAdaptBar = !showAdaptBar },
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier
                                .minimumInteractiveComponentSize()
                                .desktopPointerHover()
                                .testTag("story_toggle_readapt_button")
                        ) {
                            Icon(Icons.Default.ChildCare, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(
                                L("Réadapter l'âge / ton", "Re-adapt age / tone", "Readaptar edad / tono"),
                                fontSize = 12.5.sp
                            )
                        }

                        if (story.bibleReference.isNotBlank()) {
                            OutlinedButton(
                                onClick = { onOpenJwOrg(story.bibleReference) },
                                shape = RoundedCornerShape(12.dp),
                                modifier = Modifier
                                    .minimumInteractiveComponentSize()
                                    .desktopPointerHover()
                                    .testTag("story_reader_jw_button")
                            ) {
                                Icon(Icons.Default.OpenInBrowser, contentDescription = null, modifier = Modifier.size(16.dp))
                                Spacer(modifier = Modifier.width(6.dp))
                                Text("jw.org", fontSize = 12.5.sp)
                            }
                            OutlinedButton(
                                onClick = { onOpenWol(story.bibleReference) },
                                shape = RoundedCornerShape(12.dp),
                                modifier = Modifier
                                    .minimumInteractiveComponentSize()
                                    .desktopPointerHover()
                                    .testTag("story_reader_wol_button")
                            ) {
                                Icon(Icons.Default.OpenInBrowser, contentDescription = null, modifier = Modifier.size(16.dp))
                                Spacer(modifier = Modifier.width(6.dp))
                                Text("wol.jw.org", fontSize = 12.5.sp)
                            }
                        }

                        OutlinedButton(
                            onClick = onOpenStudyBible,
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier
                                .minimumInteractiveComponentSize()
                                .desktopPointerHover()
                                .testTag("story_reader_nwt_button")
                        ) {
                            Icon(Icons.Default.AutoStories, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(
                                L("Bible (TMN étude)", "NWT Study Bible", "Biblia (TNM estudio)"),
                                fontSize = 12.5.sp
                            )
                        }

                        OutlinedButton(
                            onClick = onOpenSignLanguageVideos,
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier
                                .minimumInteractiveComponentSize()
                                .desktopPointerHover()
                                .testTag("story_reader_lsf_button")
                        ) {
                            Icon(Icons.Default.Videocam, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(
                                L("Vidéos LSF", "Sign language", "Vídeos señas"),
                                fontSize = 12.5.sp
                            )
                        }
                    }

                    if (showAdaptBar) {
                        var targetAudience by remember { mutableStateOf(state.selectedAudience) }
                        var targetTone by remember { mutableStateOf(state.selectedTone) }
                        Surface(
                            shape = RoundedCornerShape(14.dp),
                            color = MaterialTheme.colorScheme.surfaceContainerLow,
                            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Column(
                                modifier = Modifier.padding(12.dp),
                                verticalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                FlowRow(
                                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                                    verticalArrangement = Arrangement.spacedBy(4.dp)
                                ) {
                                    StoryAgeAudience.entries.forEach { aud ->
                                        FilterChip(
                                            selected = targetAudience == aud,
                                            onClick = { targetAudience = aud },
                                            label = { Text(aud.localizedLabel(appLanguage), fontSize = 11.5.sp) }
                                        )
                                    }
                                }
                                FlowRow(
                                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                                    verticalArrangement = Arrangement.spacedBy(4.dp)
                                ) {
                                    StoryTone.entries.forEach { t ->
                                        FilterChip(
                                            selected = targetTone == t,
                                            onClick = { targetTone = t },
                                            label = { Text(t.localizedLabel(appLanguage), fontSize = 11.5.sp) }
                                        )
                                    }
                                }
                                OutlinedTextField(
                                    value = extraAdjust,
                                    onValueChange = { extraAdjust = it },
                                    singleLine = true,
                                    label = {
                                        Text(
                                            L(
                                                "Précision (ex. plus court, 4 ans, vocabulaire simple)",
                                                "Hint (e.g. shorter, age 4, simpler words)",
                                                "Detalle (ej. más corto, 4 años, palabras simples)"
                                            ),
                                            fontSize = 12.sp
                                        )
                                    },
                                    modifier = Modifier.fillMaxWidth()
                                )
                                Button(
                                    onClick = {
                                        showAdaptBar = false
                                        onReAdapt(targetAudience, targetTone, extraAdjust.trim())
                                    },
                                    shape = RoundedCornerShape(10.dp),
                                    modifier = Modifier
                                        .minimumInteractiveComponentSize()
                                        .align(Alignment.End)
                                ) {
                                    Icon(Icons.Default.AutoAwesome, contentDescription = null, modifier = Modifier.size(16.dp))
                                    Spacer(modifier = Modifier.width(6.dp))
                                    Text(
                                        text = if (targetAudience == StoryAgeAudience.AUTO && childrenAges.isNotEmpty()) {
                                            L("Réadapter (${childrenAges.joinToString(", ")} ans)", "Re-adapt (${childrenAges.joinToString(", ")} yrs)", "Readaptar (${childrenAges.joinToString(", ")} años)")
                                        } else {
                                            L("Réadapter cette histoire", "Re-adapt this story", "Readaptar historia")
                                        }
                                    )
                                }
                            }
                        }
                    }

                    Spacer(modifier = Modifier.height(18.dp))
                }
            }
        }
    }
}
