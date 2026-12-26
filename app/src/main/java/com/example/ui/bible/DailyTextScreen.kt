package com.example.ui.bible

import android.speech.tts.TextToSpeech
import android.speech.tts.UtteranceProgressListener
import android.util.Log
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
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
import androidx.compose.material.icons.automirrored.filled.MenuBook
import androidx.compose.material.icons.automirrored.filled.VolumeUp
import androidx.compose.material.icons.filled.AccessibilityNew
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.ChevronLeft
import androidx.compose.material.icons.filled.ChevronRight
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.Lightbulb
import androidx.compose.material.icons.filled.NightsStay
import androidx.compose.material.icons.filled.OpenInBrowser
import androidx.compose.material.icons.filled.Psychology
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Stop
import androidx.compose.material.icons.filled.WbSunny
import androidx.compose.material.icons.filled.WbTwilight
import androidx.compose.material.icons.outlined.Circle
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
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.remote.AiBibleStoryService
import com.example.data.remote.AiDailyTextReflectionService
import com.example.data.remote.DailyTextCheckIns
import com.example.data.remote.DailyTextEntry
import com.example.data.remote.DailyTextMaskHelper
import com.example.data.remote.DailyTextPreferences
import com.example.data.remote.DailyTextProfileContext
import com.example.data.remote.DailyTextReflection
import com.example.data.remote.DailyTextReflectionAudience
import com.example.data.remote.DailyTextService
import com.example.data.remote.ScriptureMaskMode
import com.example.data.remote.UserProfileDoc
import com.example.i18n.AppDateLocalization
import com.example.i18n.L
import com.example.i18n.LocalAppLanguage
import com.example.i18n.txt
import com.example.ui.adaptive.desktopPointerHover
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.launch
import java.util.UUID

private const val DAILY_TEXT_TAG = "DailyTextScreen"

@Composable
fun DailyTextModeView(
    userProfile: UserProfileDoc? = null,
    childrenAges: List<Int> = emptyList(),
    onOpenUrl: (url: String, title: String) -> Unit,
    onOpenStudyBible: () -> Unit,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val appLanguage = LocalAppLanguage.current
    val scope = rememberCoroutineScope()

    val service = remember { DailyTextService() }
    val reflectionService = remember { AiDailyTextReflectionService() }
    val prefs = remember(context) { DailyTextPreferences(context) }

    val todayIso = remember { DailyTextService.todayIso() }
    var selectedDateIso by rememberSaveable { mutableStateOf(todayIso) }

    var entry by remember { mutableStateOf<DailyTextEntry?>(null) }
    var isLoadingEntry by remember { mutableStateOf(false) }
    var entryError by remember { mutableStateOf<String?>(null) }

    var reflection by remember { mutableStateOf<DailyTextReflection?>(null) }
    var isGeneratingReflection by remember { mutableStateOf(false) }
    var reflectionError by remember { mutableStateOf<String?>(null) }

    var checkIns by remember { mutableStateOf(DailyTextCheckIns()) }
    var personalNote by remember { mutableStateOf("") }

    var maskMode by rememberSaveable { mutableStateOf(ScriptureMaskMode.FULL) }
    var dyslexiaColors by rememberSaveable { mutableStateOf(false) }
    var selectedAudience by rememberSaveable { mutableStateOf(DailyTextReflectionAudience.AUTO) }
    var showManualEditor by rememberSaveable { mutableStateOf(false) }
    var manualScripture by remember(selectedDateIso) { mutableStateOf("") }
    var manualReference by remember(selectedDateIso) { mutableStateOf("") }
    var manualComment by remember(selectedDateIso) { mutableStateOf("") }
    var noteSavedToast by remember { mutableStateOf(false) }

    val profileContext = remember(userProfile, childrenAges, selectedAudience) {
        DailyTextProfileContext.fromUserProfile(
            profile = userProfile,
            fallbackChildrenAges = childrenAges,
            audience = selectedAudience
        )
    }
    val profileSignature = profileContext.cacheSignature()
    val profileSummary = profileContext.summaryLabel(appLanguage)

    // Text-to-Speech (TTS)
    var isTtsReady by remember { mutableStateOf(false) }
    var isSpeaking by remember { mutableStateOf(false) }
    val tts = remember(context) {
        var instance: TextToSpeech? = null
        instance = TextToSpeech(context.applicationContext) { status ->
            isTtsReady = status == TextToSpeech.SUCCESS
        }
        instance.setOnUtteranceProgressListener(object : UtteranceProgressListener() {
            override fun onStart(utteranceId: String?) { isSpeaking = true }
            override fun onDone(utteranceId: String?) { isSpeaking = false }
            @Deprecated("Deprecated in Java")
            override fun onError(utteranceId: String?) { isSpeaking = false }
        })
        instance
    }
    DisposableEffect(Unit) {
        onDispose {
            runCatching { tts.stop(); tts.shutdown() }
        }
    }

    fun loadFromNetwork(dateIso: String) {
        scope.launch {
            isLoadingEntry = true
            entryError = null
            val res = service.fetchDailyText(dateIso, appLanguage)
            isLoadingEntry = false
            res.onSuccess { fetched ->
                entry = fetched
                prefs.saveEntry(fetched, appLanguage)
                manualScripture = fetched.scripture
                manualReference = fetched.reference
                manualComment = fetched.comment
                showManualEditor = false
            }.onFailure { err ->
                entryError = err.localizedMessage ?: txt(
                    "Impossible de récupérer le texte du jour sur wol.jw.org.",
                    "Unable to fetch the daily text from wol.jw.org.",
                    "No se pudo obtener el texto diario de wol.jw.org.",
                    appLanguage
                )
            }
        }
    }

    // Charger depuis le cache local lors d'un changement de date ou de langue
    LaunchedEffect(selectedDateIso, appLanguage) {
        tts.stop()
        isSpeaking = false
        reflectionError = null
        entryError = null
        noteSavedToast = false

        val cached = prefs.loadEntry(selectedDateIso, appLanguage)
        entry = cached
        if (cached != null) {
            manualScripture = cached.scripture
            manualReference = cached.reference
            manualComment = cached.comment
            showManualEditor = false
        } else {
            manualScripture = ""
            manualReference = ""
            manualComment = ""
        }
        reflection = prefs.loadReflection(selectedDateIso, appLanguage, profileSignature)
        checkIns = prefs.loadCheckIns(selectedDateIso)
        personalNote = prefs.loadNote(selectedDateIso)

        if (cached == null) {
            loadFromNetwork(selectedDateIso)
        }
    }

    LaunchedEffect(selectedDateIso, appLanguage, profileSignature) {
        reflection = prefs.loadReflection(selectedDateIso, appLanguage, profileSignature)
        reflectionError = null
    }

    fun generateAiReflections(targetEntry: DailyTextEntry) {
        scope.launch {
            isGeneratingReflection = true
            reflectionError = null
            try {
                val result = reflectionService.generateReflections(
                    entry = targetEntry,
                    profileContext = profileContext,
                    lang = appLanguage
                )
                reflection = result
                prefs.saveReflection(targetEntry.dateIso, appLanguage, result, profileSignature)
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                Log.e(DAILY_TEXT_TAG, "Failed to generate daily text reflections", e)
                reflectionError = e.localizedMessage ?: txt(
                    "Erreur lors de la génération des questions.",
                    "Error while generating reflection questions.",
                    "Error al generar las preguntas de reflexión.",
                    appLanguage
                )
            } finally {
                isGeneratingReflection = false
            }
        }
    }

    val wolUrl = DailyTextService.buildWolDailyTextUrl(selectedDateIso, appLanguage)
    val isToday = selectedDateIso == todayIso
    val niceDate = AppDateLocalization.formatIsoDateNice(selectedDateIso, appLanguage)

    Box(
        modifier = modifier.fillMaxSize(),
        contentAlignment = Alignment.TopCenter
    ) {
        Column(
            modifier = Modifier
                .widthIn(max = 860.dp)
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 14.dp, vertical = 12.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            // 1. Barre de date (< | Date | Aujourd'hui | >)
            Card(
                shape = RoundedCornerShape(18.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 8.dp, vertical = 6.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    IconButton(
                        onClick = { selectedDateIso = DailyTextService.shiftDateIso(selectedDateIso, -1) },
                        modifier = Modifier.testTag("daily_text_prev_day")
                    ) {
                        Icon(
                            imageVector = Icons.Default.ChevronLeft,
                            contentDescription = L("Jour précédent", "Previous day", "Día anterior")
                        )
                    }

                    Column(
                        modifier = Modifier.weight(1f),
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        Text(
                            text = if (isToday) {
                                L("Texte du jour · $niceDate", "Daily Text · $niceDate", "Texto diario · $niceDate")
                            } else {
                                niceDate
                            },
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.ExtraBold,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        Text(
                            text = "${checkIns.completedCount}/3 " + L(
                                "rappels médités aujourd’hui",
                                "check-ins completed today",
                                "repasos hechos hoy"
                            ),
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }

                    Row(verticalAlignment = Alignment.CenterVertically) {
                        if (!isToday) {
                            TextButton(onClick = { selectedDateIso = todayIso }) {
                                Text(L("Auj.", "Today", "Hoy"), fontWeight = FontWeight.Bold)
                            }
                        }
                        IconButton(
                            onClick = { selectedDateIso = DailyTextService.shiftDateIso(selectedDateIso, 1) },
                            modifier = Modifier.testTag("daily_text_next_day")
                        ) {
                            Icon(
                                imageVector = Icons.Default.ChevronRight,
                                contentDescription = L("Jour suivant", "Next day", "Día siguiente")
                            )
                        }
                    }
                }
            }

            // 2. Carte principale : Texte du jour + Mémorisation (masquer les mots)
            Card(
                shape = RoundedCornerShape(20.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.25f))
            ) {
                Column(
                    modifier = Modifier.padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Surface(
                            shape = RoundedCornerShape(999.dp),
                            color = MaterialTheme.colorScheme.primaryContainer
                        ) {
                            Text(
                                text = entry?.dateLabel?.takeIf { it.isNotBlank() } ?: niceDate,
                                style = MaterialTheme.typography.labelSmall,
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.onPrimaryContainer,
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp)
                            )
                        }

                        Row(verticalAlignment = Alignment.CenterVertically) {
                            IconButton(
                                onClick = { loadFromNetwork(selectedDateIso) },
                                enabled = !isLoadingEntry,
                                modifier = Modifier.testTag("daily_text_refresh_button")
                            ) {
                                if (isLoadingEntry) {
                                    CircularProgressIndicator(
                                        modifier = Modifier.size(18.dp),
                                        strokeWidth = 2.dp
                                    )
                                } else {
                                    Icon(
                                        imageVector = Icons.Default.Refresh,
                                        contentDescription = L("Actualiser depuis wol.jw.org", "Refresh from wol.jw.org", "Actualizar desde wol.jw.org"),
                                        tint = MaterialTheme.colorScheme.primary
                                    )
                                }
                            }
                            IconButton(
                                onClick = { showManualEditor = !showManualEditor },
                                modifier = Modifier.testTag("daily_text_edit_button")
                            ) {
                                Icon(
                                    imageVector = Icons.Default.Edit,
                                    contentDescription = L("Saisir ou coller le texte du jour", "Enter or paste daily text", "Escribir o pegar el texto diario"),
                                    tint = MaterialTheme.colorScheme.primary
                                )
                            }
                        }
                    }

                    val currentEntry = entry
                    if (currentEntry != null) {
                        val displayScripture = remember(currentEntry.scripture, maskMode) {
                            DailyTextMaskHelper.maskScriptureText(currentEntry.scripture, maskMode)
                        }

                        Surface(
                            shape = RoundedCornerShape(14.dp),
                            color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.45f),
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable(enabled = maskMode != ScriptureMaskMode.FULL) {
                                    maskMode = ScriptureMaskMode.FULL
                                }
                                .testTag("daily_text_verse_card")
                        ) {
                            Column(modifier = Modifier.padding(14.dp)) {
                                if (dyslexiaColors && maskMode == ScriptureMaskMode.FULL) {
                                    Text(
                                        text = SyllableColorizer.colorizeText(
                                            text = "« $displayScripture »",
                                            blueColor = Color(0xFF1D4ED8),
                                            redColor = Color(0xFFC62828),
                                            punctuationColor = MaterialTheme.colorScheme.onSurface
                                        ),
                                        fontSize = 18.sp,
                                        lineHeight = 30.sp,
                                        letterSpacing = 0.4.sp
                                    )
                                } else {
                                    Text(
                                        text = "« $displayScripture »",
                                        style = MaterialTheme.typography.titleMedium,
                                        fontWeight = FontWeight.Bold,
                                        fontStyle = if (maskMode == ScriptureMaskMode.FULL) FontStyle.Italic else FontStyle.Normal,
                                        lineHeight = 25.sp,
                                        color = MaterialTheme.colorScheme.onSurface
                                    )
                                }
                                if (currentEntry.reference.isNotBlank()) {
                                    Spacer(modifier = Modifier.height(6.dp))
                                    Text(
                                        text = "${currentEntry.reference} · ${AiBibleStoryService.bibleEditionName(appLanguage)}",
                                        style = MaterialTheme.typography.labelMedium,
                                        fontWeight = FontWeight.Bold,
                                        color = MaterialTheme.colorScheme.primary
                                    )
                                }
                                if (maskMode != ScriptureMaskMode.FULL) {
                                    Spacer(modifier = Modifier.height(4.dp))
                                    Text(
                                        text = L(
                                            "Appuyez sur le verset pour tout révéler.",
                                            "Tap the verse to reveal everything.",
                                            "Toca el versículo para revelarlo todo."
                                        ),
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                            }
                        }

                        // Outils de mémorisation active + dyslexie + TTS
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .horizontalScroll(rememberScrollState()),
                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            ScriptureMaskMode.entries.forEach { mode ->
                                FilterChip(
                                    selected = maskMode == mode,
                                    onClick = { maskMode = mode },
                                    label = { Text(mode.localizedLabel(appLanguage), fontSize = 12.sp) },
                                    modifier = Modifier
                                        .desktopPointerHover()
                                        .testTag("daily_text_mask_${mode.name.lowercase()}")
                                )
                            }

                            FilterChip(
                                selected = dyslexiaColors,
                                onClick = {
                                    dyslexiaColors = !dyslexiaColors
                                    if (dyslexiaColors) maskMode = ScriptureMaskMode.FULL
                                },
                                leadingIcon = {
                                    Icon(
                                        imageVector = Icons.Default.AccessibilityNew,
                                        contentDescription = null,
                                        modifier = Modifier.size(16.dp)
                                    )
                                },
                                label = { Text(L("Syllabes", "Syllables", "Sílabas"), fontSize = 12.sp) }
                            )
                        }

                        if (currentEntry.comment.isNotBlank()) {
                            HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.6f))
                            Text(
                                text = currentEntry.comment,
                                style = MaterialTheme.typography.bodyMedium,
                                lineHeight = 22.sp,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }

                        // Actions : Écouter | wol.jw.org | Bible TMN étude
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .horizontalScroll(rememberScrollState()),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            OutlinedButton(
                                onClick = {
                                    if (isSpeaking) {
                                        tts.stop()
                                        isSpeaking = false
                                    } else if (isTtsReady) {
                                        tts.language = appLanguage.locale
                                        tts.setSpeechRate(0.95f)
                                        val speech = buildString {
                                            append(currentEntry.scripture)
                                            if (currentEntry.reference.isNotBlank()) append(". ").append(currentEntry.reference)
                                            reflection?.keyPhrase?.takeIf { it.isNotBlank() }?.let {
                                                append(". ").append(txt("À retenir : ", "Remember: ", "Para recordar: ", appLanguage)).append(it)
                                            }
                                        }
                                        tts.speak(speech, TextToSpeech.QUEUE_FLUSH, null, UUID.randomUUID().toString())
                                    }
                                },
                                shape = RoundedCornerShape(12.dp),
                                contentPadding = PaddingValues(horizontal = 12.dp, vertical = 8.dp)
                            ) {
                                Icon(
                                    imageVector = if (isSpeaking) Icons.Default.Stop else Icons.AutoMirrored.Filled.VolumeUp,
                                    contentDescription = null,
                                    modifier = Modifier.size(16.dp)
                                )
                                Spacer(modifier = Modifier.width(6.dp))
                                Text(
                                    if (isSpeaking) L("Arrêter", "Stop", "Detener") else L("Écouter", "Listen", "Escuchar"),
                                    fontSize = 12.sp,
                                    fontWeight = FontWeight.Bold
                                )
                            }

                            OutlinedButton(
                                onClick = { onOpenUrl(wolUrl, "wol.jw.org · $niceDate") },
                                shape = RoundedCornerShape(12.dp),
                                contentPadding = PaddingValues(horizontal = 12.dp, vertical = 8.dp)
                            ) {
                                Icon(Icons.Default.OpenInBrowser, contentDescription = null, modifier = Modifier.size(16.dp))
                                Spacer(modifier = Modifier.width(6.dp))
                                Text("wol.jw.org", fontSize = 12.sp, fontWeight = FontWeight.Bold)
                            }

                            OutlinedButton(
                                onClick = onOpenStudyBible,
                                shape = RoundedCornerShape(12.dp),
                                contentPadding = PaddingValues(horizontal = 12.dp, vertical = 8.dp)
                            ) {
                                Icon(Icons.AutoMirrored.Filled.MenuBook, contentDescription = null, modifier = Modifier.size(16.dp))
                                Spacer(modifier = Modifier.width(6.dp))
                                Text(L("TMN étude", "NWT Study", "TNM estudio"), fontSize = 12.sp, fontWeight = FontWeight.Bold)
                            }
                        }
                    } else if (isLoadingEntry) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(vertical = 20.dp),
                            horizontalArrangement = Arrangement.Center,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            CircularProgressIndicator(modifier = Modifier.size(20.dp), strokeWidth = 2.dp)
                            Spacer(modifier = Modifier.width(10.dp))
                            Text(
                                L("Chargement depuis wol.jw.org…", "Loading from wol.jw.org…", "Cargando desde wol.jw.org…"),
                                style = MaterialTheme.typography.bodyMedium
                            )
                        }
                    } else {
                        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            Text(
                                text = entryError ?: L(
                                    "Aucun texte du jour enregistré pour cette date. Ouvrez wol.jw.org ou collez-le ci-dessous.",
                                    "No daily text saved for this date. Open wol.jw.org or paste it below.",
                                    "No hay texto diario guardado para esta fecha. Abre wol.jw.org o pégalo abajo."
                                ),
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                Button(
                                    onClick = { onOpenUrl(wolUrl, "wol.jw.org · $niceDate") },
                                    shape = RoundedCornerShape(12.dp)
                                ) {
                                    Icon(Icons.Default.OpenInBrowser, contentDescription = null, modifier = Modifier.size(16.dp))
                                    Spacer(modifier = Modifier.width(6.dp))
                                    Text(L("Ouvrir wol.jw.org", "Open wol.jw.org", "Abrir wol.jw.org"))
                                }
                                OutlinedButton(
                                    onClick = { showManualEditor = true },
                                    shape = RoundedCornerShape(12.dp)
                                ) {
                                    Icon(Icons.Default.Edit, contentDescription = null, modifier = Modifier.size(16.dp))
                                    Spacer(modifier = Modifier.width(6.dp))
                                    Text(L("Coller", "Paste", "Pegar"))
                                }
                            }
                        }
                    }

                    // Éditeur manuel (coller / corriger le texte du jour)
                    AnimatedVisibility(visible = showManualEditor) {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(top = 6.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            OutlinedTextField(
                                value = manualScripture,
                                onValueChange = { manualScripture = it },
                                label = { Text(L("Verset du jour (TMN étude)", "Daily verse (NWT Study)", "Versículo del día (TNM estudio)")) },
                                modifier = Modifier.fillMaxWidth().testTag("daily_text_manual_scripture"),
                                minLines = 2
                            )
                            OutlinedTextField(
                                value = manualReference,
                                onValueChange = { manualReference = it },
                                label = { Text(L("Référence biblique (ex. Ps 23:1)", "Bible reference (e.g. Ps 23:1)", "Referencia bíblica (ej. Sal 23:1)")) },
                                modifier = Modifier.fillMaxWidth(),
                                singleLine = true
                            )
                            OutlinedTextField(
                                value = manualComment,
                                onValueChange = { manualComment = it },
                                label = { Text(L("Commentaire (facultatif)", "Commentary (optional)", "Comentario (opcional)")) },
                                modifier = Modifier.fillMaxWidth(),
                                minLines = 3
                            )
                            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                Button(
                                    onClick = {
                                        val clean = manualScripture.trim()
                                        if (clean.isNotEmpty()) {
                                            val saved = DailyTextEntry(
                                                dateIso = selectedDateIso,
                                                dateLabel = niceDate,
                                                scripture = clean,
                                                reference = manualReference.trim(),
                                                comment = manualComment.trim(),
                                                sourceUrl = wolUrl,
                                                isFromOfficialWol = false
                                            )
                                            entry = saved
                                            prefs.saveEntry(saved, appLanguage)
                                            showManualEditor = false
                                            entryError = null
                                        }
                                    },
                                    enabled = manualScripture.isNotBlank(),
                                    shape = RoundedCornerShape(12.dp)
                                ) {
                                    Icon(Icons.Default.Check, contentDescription = null, modifier = Modifier.size(16.dp))
                                    Spacer(modifier = Modifier.width(6.dp))
                                    Text(L("Enregistrer", "Save", "Guardar"))
                                }
                                TextButton(onClick = { showManualEditor = false }) {
                                    Text(L("Annuler", "Cancel", "Cancelar"))
                                }
                            }
                        }
                    }
                }
            }

            // 3. Questions de réflexion & Mémorisation (IA)
            val activeEntry = entry
            if (activeEntry != null) {
                Card(
                    shape = RoundedCornerShape(20.dp),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
                ) {
                    Column(
                        modifier = Modifier.padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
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
                                    imageVector = Icons.Default.Psychology,
                                    contentDescription = null,
                                    tint = MaterialTheme.colorScheme.primary
                                )
                                Spacer(modifier = Modifier.width(8.dp))
                                Text(
                                    text = L(
                                        "Mémoriser & réfléchir toute la journée",
                                        "Memorize & reflect all day",
                                        "Memorizar y reflexionar todo el día"
                                    ),
                                    style = MaterialTheme.typography.titleSmall,
                                    fontWeight = FontWeight.ExtraBold
                                )
                            }

                            Button(
                                onClick = { generateAiReflections(activeEntry) },
                                enabled = !isGeneratingReflection,
                                shape = RoundedCornerShape(12.dp),
                                contentPadding = PaddingValues(horizontal = 12.dp, vertical = 8.dp),
                                modifier = Modifier.testTag("daily_text_generate_ai_button")
                            ) {
                                if (isGeneratingReflection) {
                                    CircularProgressIndicator(
                                        modifier = Modifier.size(16.dp),
                                        strokeWidth = 2.dp,
                                        color = MaterialTheme.colorScheme.onPrimary
                                    )
                                } else {
                                    Icon(Icons.Default.AutoAwesome, contentDescription = null, modifier = Modifier.size(16.dp))
                                }
                                Spacer(modifier = Modifier.width(6.dp))
                                Text(
                                    text = if (reflection == null) {
                                        L("Générer (IA)", "Generate (AI)", "Generar (IA)")
                                    } else {
                                        L("Régénérer", "Regenerate", "Regenerar")
                                    },
                                    fontSize = 12.sp,
                                    fontWeight = FontWeight.Bold
                                )
                            }
                        }

                        // Sélecteur de profil pour adapter les questions
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .horizontalScroll(rememberScrollState()),
                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            DailyTextReflectionAudience.entries.forEach { aud ->
                                FilterChip(
                                    selected = selectedAudience == aud,
                                    onClick = { selectedAudience = aud },
                                    label = { Text(aud.localizedLabel(appLanguage), fontSize = 12.sp) },
                                    modifier = Modifier
                                        .desktopPointerHover()
                                        .testTag("daily_text_audience_${aud.code}")
                                )
                            }
                        }

                        Surface(
                            shape = RoundedCornerShape(10.dp),
                            color = MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.45f),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Text(
                                text = L(
                                    "Profil actif : $profileSummary",
                                    "Active profile: $profileSummary",
                                    "Perfil activo: $profileSummary"
                                ),
                                style = MaterialTheme.typography.labelSmall,
                                fontWeight = FontWeight.SemiBold,
                                color = MaterialTheme.colorScheme.onSecondaryContainer,
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp)
                            )
                        }

                        if (!reflectionError.isNullOrBlank()) {
                            Text(
                                text = reflectionError.orEmpty(),
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.error
                            )
                        }

                        val currentRefl = reflection
                        if (currentRefl != null) {
                            if (currentRefl.adaptedForProfile.isNotBlank()) {
                                Surface(
                                    shape = RoundedCornerShape(999.dp),
                                    color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.6f)
                                ) {
                                    Text(
                                        text = L(
                                            "Adapté à : ${currentRefl.adaptedForProfile}",
                                            "Tailored for: ${currentRefl.adaptedForProfile}",
                                            "Adaptado a: ${currentRefl.adaptedForProfile}"
                                        ),
                                        style = MaterialTheme.typography.labelSmall,
                                        fontWeight = FontWeight.Bold,
                                        color = MaterialTheme.colorScheme.onPrimaryContainer,
                                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                                    )
                                }
                            }
                            // Phrase d'ancrage
                            if (currentRefl.keyPhrase.isNotBlank()) {
                                Surface(
                                    shape = RoundedCornerShape(14.dp),
                                    color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.7f),
                                    modifier = Modifier.fillMaxWidth()
                                ) {
                                    Column(modifier = Modifier.padding(12.dp)) {
                                        Text(
                                            text = L(
                                                "PHRASE D’ANCRAGE À GARDER EN TÊTE",
                                                "ANCHOR PHRASE TO KEEP IN MIND",
                                                "FRASE CLAVE PARA RECORDAR"
                                            ),
                                            style = MaterialTheme.typography.labelSmall,
                                            fontWeight = FontWeight.ExtraBold,
                                            color = MaterialTheme.colorScheme.primary
                                        )
                                        Spacer(modifier = Modifier.height(4.dp))
                                        Text(
                                            text = "« ${currentRefl.keyPhrase} »",
                                            style = MaterialTheme.typography.titleMedium,
                                            fontWeight = FontWeight.Bold,
                                            color = MaterialTheme.colorScheme.onPrimaryContainer
                                        )
                                    }
                                }
                            }

                            // Astuce de mémorisation
                            if (currentRefl.memoryTip.isNotBlank()) {
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .background(
                                            MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.45f),
                                            RoundedCornerShape(12.dp)
                                        )
                                        .padding(12.dp),
                                    verticalAlignment = Alignment.Top
                                ) {
                                    Icon(
                                        imageVector = Icons.Default.Lightbulb,
                                        contentDescription = null,
                                        tint = MaterialTheme.colorScheme.secondary,
                                        modifier = Modifier.size(18.dp)
                                    )
                                    Spacer(modifier = Modifier.width(8.dp))
                                    Column {
                                        Text(
                                            text = L("Astuce de mémorisation", "Memory tip", "Consejo de memoria"),
                                            style = MaterialTheme.typography.labelMedium,
                                            fontWeight = FontWeight.Bold
                                        )
                                        Text(
                                            text = currentRefl.memoryTip,
                                            style = MaterialTheme.typography.bodySmall
                                        )
                                    }
                                }
                            }

                            // 3 rendez-vous : Matin / Midi / Soir
                            DayMomentCard(
                                icon = Icons.Default.WbSunny,
                                title = L("Matin — Bien commencer la journée", "Morning — Start the day", "Mañana — Empezar el día"),
                                question = currentRefl.morningQuestion,
                                checked = checkIns.morning,
                                testTag = "daily_text_check_morning",
                                onToggle = {
                                    val next = checkIns.copy(morning = !checkIns.morning)
                                    checkIns = next
                                    prefs.saveCheckIns(selectedDateIso, next)
                                }
                            )
                            DayMomentCard(
                                icon = Icons.Default.WbTwilight,
                                title = L("Midi — Pause de rappel", "Midday — Recall pause", "Mediodía — Pausa para recordar"),
                                question = currentRefl.middayQuestion,
                                checked = checkIns.midday,
                                testTag = "daily_text_check_midday",
                                onToggle = {
                                    val next = checkIns.copy(midday = !checkIns.midday)
                                    checkIns = next
                                    prefs.saveCheckIns(selectedDateIso, next)
                                }
                            )
                            DayMomentCard(
                                icon = Icons.Default.NightsStay,
                                title = L("Soir — Bilan avec Jéhovah", "Evening — Review with Jehovah", "Noche — Repaso con Jehová"),
                                question = currentRefl.eveningQuestion,
                                checked = checkIns.evening,
                                testTag = "daily_text_check_evening",
                                onToggle = {
                                    val next = checkIns.copy(evening = !checkIns.evening)
                                    checkIns = next
                                    prefs.saveCheckIns(selectedDateIso, next)
                                }
                            )

                            if (currentRefl.reflectionQuestions.isNotEmpty()) {
                                HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.6f))
                                Text(
                                    text = L("Questions de réflexion", "Reflection questions", "Preguntas de reflexión"),
                                    style = MaterialTheme.typography.titleSmall,
                                    fontWeight = FontWeight.Bold
                                )
                                currentRefl.reflectionQuestions.forEachIndexed { idx, q ->
                                    Text(
                                        text = "${idx + 1}. $q",
                                        style = MaterialTheme.typography.bodyMedium,
                                        lineHeight = 21.sp
                                    )
                                }
                            }

                            if (currentRefl.practicalAction.isNotBlank()) {
                                Surface(
                                    shape = RoundedCornerShape(12.dp),
                                    color = MaterialTheme.colorScheme.tertiaryContainer.copy(alpha = 0.65f),
                                    modifier = Modifier.fillMaxWidth()
                                ) {
                                    Column(modifier = Modifier.padding(12.dp)) {
                                        Text(
                                            text = L("Action concrète du jour", "Practical action for today", "Acción práctica de hoy"),
                                            style = MaterialTheme.typography.labelMedium,
                                            fontWeight = FontWeight.Bold,
                                            color = MaterialTheme.colorScheme.onTertiaryContainer
                                        )
                                        Spacer(modifier = Modifier.height(2.dp))
                                        Text(
                                            text = currentRefl.practicalAction,
                                            style = MaterialTheme.typography.bodyMedium,
                                            color = MaterialTheme.colorScheme.onTertiaryContainer
                                        )
                                    }
                                }
                            }

                            if (currentRefl.sourceNote.isNotBlank()) {
                                Text(
                                    text = currentRefl.sourceNote,
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        } else if (!isGeneratingReflection) {
                            Text(
                                text = L(
                                    "Cliquez sur « Générer (IA) » pour obtenir une phrase d’ancrage, une astuce de mémorisation et des questions Matin / Midi / Soir adaptées à votre profil ($profileSummary).",
                                    "Tap “Generate (AI)” for an anchor phrase, memory tip, and Morning / Midday / Evening questions tailored to your profile ($profileSummary).",
                                    "Pulsa “Generar (IA)” para obtener una frase clave, consejo de memoria y preguntas Mañana / Mediodía / Noche adaptadas a tu perfil ($profileSummary)."
                                ),
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                }
            }

            // 4. Journal personnel / réponses de réflexion
            Card(
                shape = RoundedCornerShape(20.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
            ) {
                Column(
                    modifier = Modifier.padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Text(
                        text = L(
                            "Mes pensées & réponses du jour",
                            "My thoughts & reflections today",
                            "Mis pensamientos y respuestas de hoy"
                        ),
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.ExtraBold
                    )
                    OutlinedTextField(
                        value = personalNote,
                        onValueChange = {
                            personalNote = it
                            noteSavedToast = false
                        },
                        placeholder = {
                            Text(
                                L(
                                    "Notez comment ce texte vous aide aujourd’hui…",
                                    "Write how this verse helps you today…",
                                    "Escribe cómo te ayuda este texto hoy…"
                                )
                            )
                        },
                        modifier = Modifier.fillMaxWidth().testTag("daily_text_personal_note"),
                        minLines = 3
                    )
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        OutlinedButton(
                            onClick = {
                                prefs.saveNote(selectedDateIso, personalNote)
                                noteSavedToast = true
                            },
                            shape = RoundedCornerShape(12.dp)
                        ) {
                            Icon(Icons.Default.Check, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(L("Enregistrer la note", "Save note", "Guardar nota"))
                        }
                        if (noteSavedToast) {
                            Text(
                                L("Enregistré !", "Saved!", "¡Guardado!"),
                                style = MaterialTheme.typography.labelMedium,
                                color = MaterialTheme.colorScheme.primary,
                                fontWeight = FontWeight.Bold
                            )
                        }
                    }
                }
            }

            Spacer(modifier = Modifier.height(16.dp))
        }
    }
}

@Composable
private fun DayMomentCard(
    icon: ImageVector,
    title: String,
    question: String,
    checked: Boolean,
    testTag: String,
    onToggle: () -> Unit
) {
    if (question.isBlank()) return
    Surface(
        shape = RoundedCornerShape(14.dp),
        color = if (checked) {
            MaterialTheme.colorScheme.tertiaryContainer.copy(alpha = 0.45f)
        } else {
            MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.35f)
        },
        border = BorderStroke(
            1.dp,
            if (checked) MaterialTheme.colorScheme.tertiary.copy(alpha = 0.4f)
            else MaterialTheme.colorScheme.outlineVariant
        ),
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onToggle)
            .testTag(testTag)
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
            verticalAlignment = Alignment.Top,
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Icon(
                imageVector = if (checked) Icons.Default.CheckCircle else Icons.Outlined.Circle,
                contentDescription = if (checked) {
                    L("Fait", "Done", "Hecho")
                } else {
                    L("À méditer", "To reflect on", "Por meditar")
                },
                tint = if (checked) MaterialTheme.colorScheme.tertiary else MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.padding(top = 2.dp).size(22.dp)
            )
            Column(modifier = Modifier.weight(1f)) {
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    Icon(
                        imageVector = icon,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.size(16.dp)
                    )
                    Text(
                        text = title,
                        style = MaterialTheme.typography.labelMedium,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.primary
                    )
                }
                Spacer(modifier = Modifier.height(3.dp))
                Text(
                    text = question,
                    style = MaterialTheme.typography.bodyMedium,
                    lineHeight = 20.sp
                )
            }
        }
    }
}
