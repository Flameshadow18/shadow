package com.example.ui.study

import android.content.Intent
import android.net.Uri
import android.widget.Toast
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.MenuBook
import androidx.compose.material.icons.filled.AdminPanelSettings
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.Autorenew
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.ContentCopy
import androidx.compose.material.icons.filled.Description
import androidx.compose.material.icons.filled.Download
import androidx.compose.material.icons.filled.EditNote
import androidx.compose.material.icons.filled.History
import androidx.compose.material.icons.filled.OpenInBrowser
import androidx.compose.material.icons.filled.PictureAsPdf
import androidx.compose.material.icons.filled.Print
import androidx.compose.material.icons.filled.Public
import androidx.compose.material.icons.filled.RestartAlt
import androidx.compose.material.icons.filled.Share
import androidx.compose.material.icons.filled.Sms
import androidx.compose.material.icons.filled.Verified
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Checkbox
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.ScrollableTabRow
import androidx.compose.material3.Surface
import androidx.compose.material3.Tab
import androidx.compose.material3.TabRowDefaults
import androidx.compose.material3.TabRowDefaults.tabIndicatorOffset
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.local.BibleCalendarNoteEntity
import com.example.data.local.BibleReadingEntity
import com.example.data.local.JwArticleCacheEntity
import com.example.data.local.StudyMaterialsCatalog
import com.example.data.local.StudyProgramSeedData
import com.example.data.local.StudySessionEntity
import com.example.data.local.StudyThemeIdea
import com.example.data.local.StudyThemePoolSource
import com.example.data.local.ThemeMaterialNoteEntity
import com.example.data.remote.CommunityThemeDoc
import com.example.data.remote.FamilyProgramTailor
import com.example.data.remote.JwOrgContentService
import com.example.ui.adaptive.desktopPointerHover
import com.example.utils.NotesExportAndShareHelper
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun ThemeEditorDialog(
    session: StudySessionEntity,
    cachedArticles: List<JwArticleCacheEntity>,
    tailoredSuggestions: List<StudyThemeIdea> = emptyList(),
    approvedCommunityThemes: List<CommunityThemeDoc> = emptyList(),
    familyTypeCode: String = "couple",
    childrenAges: List<Int> = emptyList(),
    onDismiss: () -> Unit,
    onSaveTheme: (
        newTheme: String,
        newReferences: String,
        material: String,
        targetAudience: String,
        offerCommunityShare: Boolean
    ) -> Unit
) {
    val context = LocalContext.current
    var selectedTab by remember { mutableIntStateOf(0) } // 0 = Libre, 1 = Adaptés/Idées, 2 = Communauté, 3 = jw.org
    var themeText by remember(session.id) { mutableStateOf(session.theme) }
    var refsText by remember(session.id) { mutableStateOf(session.references) }
    var materialText by remember(session.id) { mutableStateOf("") }
    var targetAudience by remember { mutableStateOf("all") }
    var pickedFromCommunity by remember { mutableStateOf(false) }
    var filterOnlyMatchingFamily by remember { mutableStateOf(false) }

    val audiences = listOf(
        "all" to "Tous",
        "couple" to "Couple seul",
        "couple_with_children" to "Avec enfants",
        "kids_under_6" to "Tout-petits (< 6 ans)",
        "kids_6_11" to "Enfants (6-11 ans)",
        "teens_12_plus" to "Ados (12+ ans)",
        "single" to "Célibataire"
    )

    AlertDialog(
        onDismissRequest = onDismiss,
        title = {
            Text(
                text = "Thème — S${session.week} (${session.monthName})",
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold
            )
        },
        text = {
            Column(modifier = Modifier.fillMaxWidth()) {
                ScrollableTabRow(
                    selectedTabIndex = selectedTab,
                    edgePadding = 0.dp,
                    containerColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.45f),
                    contentColor = MaterialTheme.colorScheme.primary,
                    indicator = { tabPositions ->
                        if (selectedTab < tabPositions.size) {
                            TabRowDefaults.SecondaryIndicator(
                                modifier = Modifier.tabIndicatorOffset(tabPositions[selectedTab]),
                                color = MaterialTheme.colorScheme.primary
                            )
                        }
                    }
                ) {
                    Tab(
                        selected = selectedTab == 0,
                        onClick = { selectedTab = 0 },
                        icon = { Icon(Icons.Default.EditNote, contentDescription = null, modifier = Modifier.size(18.dp)) },
                        text = { Text("Libre", fontSize = 12.sp) }
                    )
                    Tab(
                        selected = selectedTab == 1,
                        onClick = { selectedTab = 1 },
                        icon = { Icon(Icons.Default.AutoAwesome, contentDescription = null, modifier = Modifier.size(18.dp)) },
                        text = { Text("Idées variées", fontSize = 12.sp) }
                    )
                    Tab(
                        selected = selectedTab == 2,
                        onClick = { selectedTab = 2 },
                        icon = { Icon(Icons.Default.Public, contentDescription = null, modifier = Modifier.size(18.dp)) },
                        text = { Text("Communauté (${approvedCommunityThemes.size})", fontSize = 12.sp) }
                    )
                    Tab(
                        selected = selectedTab == 3,
                        onClick = { selectedTab = 3 },
                        icon = { Icon(Icons.AutoMirrored.Filled.MenuBook, contentDescription = null, modifier = Modifier.size(18.dp)) },
                        text = { Text("jw.org (${cachedArticles.size})", fontSize = 12.sp) }
                    )
                }

                Spacer(modifier = Modifier.height(10.dp))

                when (selectedTab) {
                    0 -> {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .heightIn(max = 310.dp)
                                .verticalScroll(rememberScrollState()),
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            OutlinedTextField(
                                value = themeText,
                                onValueChange = {
                                    themeText = it
                                    pickedFromCommunity = false
                                },
                                label = { Text("Thème d'étude") },
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .testTag("edit_theme_title_input"),
                                shape = RoundedCornerShape(10.dp)
                            )
                            OutlinedTextField(
                                value = refsText,
                                onValueChange = { refsText = it },
                                label = { Text("Références bibliques (ex: Ps 25:14 ; Mat 6:33)") },
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .testTag("edit_theme_refs_input"),
                                shape = RoundedCornerShape(10.dp)
                            )
                            OutlinedTextField(
                                value = materialText,
                                onValueChange = { materialText = it },
                                label = { Text("Matière / Plan ou notes d'étude") },
                                placeholder = { Text("Ajoutez des questions, idées ou références pour étudier ce thème…", fontSize = 12.sp) },
                                minLines = 2,
                                maxLines = 4,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .testTag("edit_theme_material_input"),
                                shape = RoundedCornerShape(10.dp)
                            )
                            Text(
                                text = "Public adapté :",
                                style = MaterialTheme.typography.labelMedium,
                                fontWeight = FontWeight.SemiBold
                            )
                            FlowRow(
                                horizontalArrangement = Arrangement.spacedBy(6.dp),
                                verticalArrangement = Arrangement.spacedBy(4.dp)
                            ) {
                                audiences.forEach { (code, label) ->
                                    FilterChip(
                                        selected = targetAudience == code,
                                        onClick = { targetAudience = code },
                                        label = { Text(label, fontSize = 11.sp) }
                                    )
                                }
                            }
                        }
                    }
                    1 -> {
                        var showFullLibraryFromEditor by remember { mutableStateOf(false) }
                        val curatedFiltered = FamilyProgramTailor.filterCuratedBankForFamily(
                            bank = StudyProgramSeedData.CURATED_THEME_BANK,
                            familyTypeCode = familyTypeCode,
                            childrenAges = childrenAges,
                            onlyMatching = filterOnlyMatchingFamily
                        )
                        val combinedIdeas = (tailoredSuggestions + curatedFiltered)
                            .distinctBy { it.title }
                        Column(modifier = Modifier.fillMaxWidth()) {
                            OutlinedButton(
                                onClick = { showFullLibraryFromEditor = true },
                                shape = RoundedCornerShape(10.dp),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .testTag("editor_open_materials_library")
                            ) {
                                Text(
                                    text = "Parcourir les ${StudyMaterialsCatalog.ALL_ENTRIES.size} matières & ${StudyMaterialsCatalog.REFERENCE_BOOKS.size} ressources (①②③)",
                                    fontSize = 12.sp,
                                    fontWeight = FontWeight.SemiBold
                                )
                            }
                            Spacer(modifier = Modifier.height(6.dp))
                            FilterChip(
                                selected = filterOnlyMatchingFamily,
                                onClick = { filterOnlyMatchingFamily = !filterOnlyMatchingFamily },
                                label = { Text("Ciblé foyer uniquement (sinon tous thèmes variés)", fontSize = 11.sp) }
                            )
                            Spacer(modifier = Modifier.height(6.dp))
                            LazyColumn(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .heightIn(max = 220.dp),
                                verticalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                items(combinedIdeas) { idea ->
                                    val isTailored = tailoredSuggestions.any { it.title == idea.title }
                                    Card(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .clickable {
                                                themeText = idea.title
                                                refsText = idea.references
                                                val planWithLinks = buildString {
                                                    if (idea.studyPlan.isNotBlank()) append(idea.studyPlan)
                                                    if (idea.sourceUrl.isNotBlank()) {
                                                        if (isNotEmpty()) append("\n\n")
                                                        append("Lien direct : ${idea.sourceUrl}")
                                                    }
                                                }
                                                if (planWithLinks.isNotBlank()) {
                                                    materialText = planWithLinks
                                                }
                                                if (idea.targetAudience.isNotBlank()) {
                                                    targetAudience = idea.targetAudience
                                                }
                                                pickedFromCommunity = false
                                                selectedTab = 0
                                            },
                                        colors = CardDefaults.cardColors(
                                            containerColor = if (isTailored) {
                                                MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.45f)
                                            } else {
                                                MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.6f)
                                            }
                                        )
                                    ) {
                                        Column(modifier = Modifier.padding(10.dp)) {
                                            Text(
                                                text = idea.title,
                                                style = MaterialTheme.typography.bodyMedium,
                                                fontWeight = FontWeight.Bold
                                            )
                                            Text(
                                                text = "${if (isTailored) "Adapté · " else ""}${idea.category} · ${idea.references}",
                                                style = MaterialTheme.typography.bodySmall,
                                                color = MaterialTheme.colorScheme.onSurfaceVariant
                                            )
                                            if (idea.studyPlan.isNotBlank()) {
                                                Spacer(modifier = Modifier.height(2.dp))
                                                Text(
                                                    text = idea.studyPlan,
                                                    style = MaterialTheme.typography.labelSmall,
                                                    color = MaterialTheme.colorScheme.primary,
                                                    maxLines = 2,
                                                    overflow = TextOverflow.Ellipsis
                                                )
                                            }
                                            if (idea.sourceUrl.isNotBlank()) {
                                                Spacer(modifier = Modifier.height(4.dp))
                                                Row(
                                                    verticalAlignment = Alignment.CenterVertically,
                                                    modifier = Modifier.clickable {
                                                        runCatching {
                                                            context.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(idea.sourceUrl)))
                                                        }
                                                    }
                                                ) {
                                                    Icon(
                                                        imageVector = Icons.Default.OpenInBrowser,
                                                        contentDescription = "Ouvrir la matière",
                                                        tint = MaterialTheme.colorScheme.primary,
                                                        modifier = Modifier.size(14.dp)
                                                    )
                                                    Spacer(modifier = Modifier.width(4.dp))
                                                    Text(
                                                        text = "Accéder directement à la matière",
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

                        if (showFullLibraryFromEditor) {
                            StudyMaterialsLibraryDialog(
                                applyButtonLabel = "Sélectionner pour cette séance",
                                onDismiss = { showFullLibraryFromEditor = false },
                                onApplyTheme = { picked ->
                                    themeText = picked.title
                                    refsText = picked.references
                                    materialText = if (picked.sourceUrl.isNotBlank()) {
                                        "${picked.studyPlan}\n\nLien direct : ${picked.sourceUrl}".trim()
                                    } else {
                                        picked.studyPlan
                                    }
                                    if (picked.targetAudience.isNotBlank()) {
                                        targetAudience = picked.targetAudience
                                    }
                                    pickedFromCommunity = false
                                    showFullLibraryFromEditor = false
                                    selectedTab = 0
                                }
                            )
                        }
                    }
                    2 -> {
                        val filteredCommunity = FamilyProgramTailor.filterAndSortCommunityThemes(
                            themes = approvedCommunityThemes,
                            familyTypeCode = familyTypeCode,
                            childrenAges = childrenAges,
                            onlyMatching = filterOnlyMatchingFamily
                        )
                        Column(modifier = Modifier.fillMaxWidth()) {
                            FilterChip(
                                selected = filterOnlyMatchingFamily,
                                onClick = { filterOnlyMatchingFamily = !filterOnlyMatchingFamily },
                                label = { Text("Ciblé foyer uniquement (sinon tous thèmes)", fontSize = 11.sp) }
                            )
                            Spacer(modifier = Modifier.height(6.dp))
                            if (filteredCommunity.isEmpty()) {
                                Text(
                                    text = "Aucun thème communautaire correspondant pour le moment.",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            } else {
                                LazyColumn(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .heightIn(max = 240.dp),
                                    verticalArrangement = Arrangement.spacedBy(6.dp)
                                ) {
                                    items(filteredCommunity, key = { it.id }) { doc ->
                                        Card(
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .clickable {
                                                    themeText = doc.title
                                                    refsText = doc.references
                                                    materialText = doc.material
                                                    pickedFromCommunity = true
                                                    selectedTab = 0
                                                },
                                            colors = CardDefaults.cardColors(
                                                containerColor = MaterialTheme.colorScheme.tertiaryContainer.copy(alpha = 0.4f)
                                            )
                                        ) {
                                            Column(modifier = Modifier.padding(10.dp)) {
                                                Text(
                                                    text = doc.title,
                                                    style = MaterialTheme.typography.bodyMedium,
                                                    fontWeight = FontWeight.Bold
                                                )
                                                if (doc.references.isNotBlank()) {
                                                    Text(
                                                        text = doc.references,
                                                        style = MaterialTheme.typography.labelSmall,
                                                        color = MaterialTheme.colorScheme.primary
                                                    )
                                                }
                                                if (doc.material.isNotBlank()) {
                                                    Text(
                                                        text = doc.material,
                                                        style = MaterialTheme.typography.bodySmall,
                                                        maxLines = 2,
                                                        overflow = TextOverflow.Ellipsis
                                                    )
                                                }
                                                Text(
                                                    text = "Partagé par ${doc.authorName}",
                                                    style = MaterialTheme.typography.labelSmall,
                                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                                )
                                            }
                                        }
                                    }
                                }
                            }
                        }
                    }
                    3 -> {
                        if (cachedArticles.isEmpty()) {
                            Text(
                                text = "Aucun article en cache. Appuyez sur « jw.org » en haut de l'écran lorsque vous êtes connecté.",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        } else {
                            LazyColumn(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .heightIn(max = 270.dp),
                                verticalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                items(cachedArticles) { article ->
                                    Card(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .clickable {
                                                themeText = article.title
                                                refsText = article.url
                                                pickedFromCommunity = false
                                                selectedTab = 0
                                            },
                                        colors = CardDefaults.cardColors(
                                            containerColor = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.45f)
                                        )
                                    ) {
                                        Column(modifier = Modifier.padding(10.dp)) {
                                            Text(
                                                text = article.title,
                                                style = MaterialTheme.typography.bodyMedium,
                                                fontWeight = FontWeight.Bold
                                            )
                                            Text(
                                                text = article.category,
                                                style = MaterialTheme.typography.labelSmall,
                                                color = MaterialTheme.colorScheme.primary
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    if (themeText.isNotBlank()) {
                        val hasNewMaterial = materialText.isNotBlank() ||
                            (themeText.trim() != session.theme && refsText.isNotBlank())
                        onSaveTheme(
                            themeText,
                            refsText,
                            materialText,
                            targetAudience,
                            !pickedFromCommunity && hasNewMaterial
                        )
                    }
                },
                modifier = Modifier.testTag("save_custom_theme_button")
            ) {
                Icon(Icons.Default.Check, contentDescription = null, modifier = Modifier.size(16.dp))
                Spacer(modifier = Modifier.width(4.dp))
                Text("Enregistrer")
            }
        },
        dismissButton = {
            OutlinedButton(onClick = onDismiss) {
                Text("Annuler")
            }
        }
    )
}

@Composable
fun JwOrgArticlesPickerDialog(
    articles: List<JwArticleCacheEntity>,
    onDismiss: () -> Unit,
    onSelectArticle: (JwArticleCacheEntity) -> Unit
) {
    val context = LocalContext.current
    AlertDialog(
        onDismissRequest = onDismiss,
        title = {
            Text(
                text = "Ressources récentes jw.org",
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold
            )
        },
        text = {
            if (articles.isEmpty()) {
                Column {
                    Text(
                        text = "Aucun article jw.org n'est encore dans le cache local Room.",
                        style = MaterialTheme.typography.bodyMedium
                    )
                    Spacer(modifier = Modifier.height(8.dp))
                    TextButton(
                        onClick = {
                            val intent = Intent(Intent.ACTION_VIEW, Uri.parse(JwOrgContentService.JW_FR_LIBRARY_URL))
                            runCatching { context.startActivity(intent) }
                        }
                    ) {
                        Icon(Icons.Default.OpenInBrowser, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("Ouvrir jw.org/fr/bibliotheque")
                    }
                }
            } else {
                LazyColumn(
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(max = 320.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    items(articles) { art ->
                        Card(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable { onSelectArticle(art) },
                            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant)
                        ) {
                            Column(modifier = Modifier.padding(12.dp)) {
                                Surface(
                                    shape = RoundedCornerShape(6.dp),
                                    color = MaterialTheme.colorScheme.primaryContainer
                                ) {
                                    Text(
                                        text = art.category,
                                        modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp),
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MaterialTheme.colorScheme.onPrimaryContainer
                                    )
                                }
                                Spacer(modifier = Modifier.height(4.dp))
                                Text(
                                    text = art.title,
                                    style = MaterialTheme.typography.bodyMedium,
                                    fontWeight = FontWeight.Bold
                                )
                                if (art.summary.isNotBlank()) {
                                    Text(
                                        text = art.summary,
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                        maxLines = 2,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }
                            }
                        }
                    }
                }
            }
        },
        confirmButton = {
            TextButton(onClick = onDismiss) {
                Text("Fermer")
            }
        }
    )
}

@Composable
fun SpouseQuickShareDialog(
    title: String,
    formattedMessage: String,
    onDismiss: () -> Unit
) {
    val context = LocalContext.current
    var editableMessage by remember(formattedMessage) { mutableStateOf(formattedMessage) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(
                    imageVector = Icons.Default.Share,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.size(22.dp)
                )
                Spacer(modifier = Modifier.width(8.dp))
                Text(
                    text = title,
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold
                )
            }
        },
        text = {
            Column(modifier = Modifier.fillMaxWidth()) {
                Text(
                    text = "Envoyez ce programme d'étude à votre conjoint(e) via votre messagerie préférée :",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Spacer(modifier = Modifier.height(8.dp))

                OutlinedTextField(
                    value = editableMessage,
                    onValueChange = { editableMessage = it },
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(min = 120.dp, max = 200.dp)
                        .testTag("spouse_share_message_preview"),
                    shape = RoundedCornerShape(10.dp)
                )

                Spacer(modifier = Modifier.height(12.dp))

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    OutlinedButton(
                        onClick = {
                            NotesExportAndShareHelper.shareTextMessage(context, editableMessage, "com.whatsapp")
                            onDismiss()
                        },
                        modifier = Modifier
                            .weight(1f)
                            .testTag("share_whatsapp_button")
                    ) {
                        Text("WhatsApp", fontSize = 12.sp)
                    }

                    OutlinedButton(
                        onClick = {
                            NotesExportAndShareHelper.sendSmsToSpouse(context, editableMessage)
                            onDismiss()
                        },
                        modifier = Modifier
                            .weight(1f)
                            .testTag("share_sms_button")
                    ) {
                        Icon(Icons.Default.Sms, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(modifier = Modifier.width(4.dp))
                        Text("SMS", fontSize = 12.sp)
                    }
                }

                Spacer(modifier = Modifier.height(6.dp))

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    OutlinedButton(
                        onClick = {
                            NotesExportAndShareHelper.copyToClipboard(context, "Programme d'étude", editableMessage)
                        },
                        modifier = Modifier
                            .weight(1f)
                            .testTag("share_copy_button")
                    ) {
                        Icon(Icons.Default.ContentCopy, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(modifier = Modifier.width(4.dp))
                        Text("Copier", fontSize = 12.sp)
                    }

                    Button(
                        onClick = {
                            NotesExportAndShareHelper.shareTextMessage(context, editableMessage, null)
                            onDismiss()
                        },
                        modifier = Modifier
                            .weight(1f)
                            .testTag("share_chooser_button")
                    ) {
                        Icon(Icons.Default.Share, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(modifier = Modifier.width(4.dp))
                        Text("Partager", fontSize = 12.sp)
                    }
                }
            }
        },
        confirmButton = {},
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text("Fermer")
            }
        }
    )
}

@Composable
fun NotesExportDialog(
    bibleNotes: List<BibleReadingEntity>,
    familyNotes: List<StudySessionEntity>,
    personalNotes: List<StudySessionEntity>,
    calendarNotes: List<BibleCalendarNoteEntity> = emptyList(),
    themeMaterialNotes: List<ThemeMaterialNoteEntity> = emptyList(),
    onDismiss: () -> Unit
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    var isExporting by remember { mutableStateOf(false) }

    val totalNotesCount =
        bibleNotes.size + calendarNotes.size + familyNotes.size + personalNotes.size + themeMaterialNotes.size

    val stamp = remember {
        SimpleDateFormat("yyyyMMdd_HHmm", Locale.US).format(Date())
    }

    val savePdfLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.CreateDocument("application/pdf")
    ) { targetUri ->
        if (targetUri != null) {
            scope.launch {
                isExporting = true
                val ok = withContext(Dispatchers.IO) {
                    NotesExportAndShareHelper.writePdfExportToUri(
                        context = context,
                        targetUri = targetUri,
                        bibleNotes = bibleNotes,
                        familyNotes = familyNotes,
                        personalNotes = personalNotes,
                        calendarNotes = calendarNotes,
                        themeMaterialNotes = themeMaterialNotes
                    )
                }
                isExporting = false
                Toast.makeText(
                    context,
                    if (ok) "PDF enregistré avec succès." else "Impossible d'enregistrer le fichier PDF.",
                    Toast.LENGTH_SHORT
                ).show()
                if (ok) onDismiss()
            }
        }
    }

    val saveTxtLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.CreateDocument("text/plain")
    ) { targetUri ->
        if (targetUri != null) {
            scope.launch {
                isExporting = true
                val ok = withContext(Dispatchers.IO) {
                    NotesExportAndShareHelper.writeTextExportToUri(
                        context = context,
                        targetUri = targetUri,
                        bibleNotes = bibleNotes,
                        familyNotes = familyNotes,
                        personalNotes = personalNotes,
                        calendarNotes = calendarNotes,
                        themeMaterialNotes = themeMaterialNotes
                    )
                }
                isExporting = false
                Toast.makeText(
                    context,
                    if (ok) "Fichier texte enregistré avec succès." else "Impossible d'enregistrer le fichier texte.",
                    Toast.LENGTH_SHORT
                ).show()
                if (ok) onDismiss()
            }
        }
    }

    AlertDialog(
        onDismissRequest = onDismiss,
        modifier = Modifier.testTag("notes_export_dialog"),
        title = {
            Text(
                text = "Exporter mes notes personnelles",
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold
            )
        },
        text = {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(max = 420.dp)
                    .verticalScroll(rememberScrollState())
            ) {
                Text(
                    text = "$totalNotesCount note(s) prête(s) à être exportée(s) :",
                    style = MaterialTheme.typography.bodyMedium,
                    fontWeight = FontWeight.SemiBold
                )
                Spacer(modifier = Modifier.height(6.dp))
                Text(
                    text = "• Lecture biblique : ${bibleNotes.size} note(s)\n" +
                        "• Chapitres & dates calendrier : ${calendarNotes.size} note(s)\n" +
                        "• Culte familial : ${familyNotes.size} note(s)\n" +
                        "• Étude individuelle : ${personalNotes.size} note(s)\n" +
                        "• Thèmes & Matières : ${themeMaterialNotes.size} note(s)",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )

                Spacer(modifier = Modifier.height(14.dp))
                HorizontalDivider()
                Spacer(modifier = Modifier.height(12.dp))

                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Button(
                        enabled = !isExporting,
                        onClick = {
                            scope.launch {
                                isExporting = true
                                val file = withContext(Dispatchers.IO) {
                                    NotesExportAndShareHelper.createPdfExportFile(
                                        context, bibleNotes, familyNotes, personalNotes, calendarNotes, themeMaterialNotes
                                    )
                                }
                                isExporting = false
                                NotesExportAndShareHelper.shareFile(
                                    context, file, "application/pdf", "Exporter & partager en PDF"
                                )
                                onDismiss()
                            }
                        },
                        modifier = Modifier
                            .fillMaxWidth()
                            .minimumInteractiveComponentSize()
                            .desktopPointerHover()
                            .testTag("export_pdf_button")
                    ) {
                        Icon(Icons.Default.PictureAsPdf, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(modifier = Modifier.width(8.dp))
                        Text("Partager en PDF")
                    }

                    OutlinedButton(
                        enabled = !isExporting,
                        onClick = { savePdfLauncher.launch("Mes_Notes_Culte_Etude_$stamp.pdf") },
                        modifier = Modifier
                            .fillMaxWidth()
                            .minimumInteractiveComponentSize()
                            .desktopPointerHover()
                            .testTag("save_pdf_device_button")
                    ) {
                        Icon(Icons.Default.Download, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(modifier = Modifier.width(8.dp))
                        Text("Enregistrer en PDF sur l'appareil")
                    }

                    Button(
                        enabled = !isExporting,
                        onClick = {
                            scope.launch {
                                isExporting = true
                                val file = withContext(Dispatchers.IO) {
                                    NotesExportAndShareHelper.createTextExportFile(
                                        context, bibleNotes, familyNotes, personalNotes, calendarNotes, themeMaterialNotes
                                    )
                                }
                                isExporting = false
                                NotesExportAndShareHelper.shareFile(
                                    context, file, "text/plain", "Exporter & partager en Texte (.txt)"
                                )
                                onDismiss()
                            }
                        },
                        colors = ButtonDefaults.buttonColors(
                            containerColor = MaterialTheme.colorScheme.secondary,
                            contentColor = MaterialTheme.colorScheme.onSecondary
                        ),
                        modifier = Modifier
                            .fillMaxWidth()
                            .minimumInteractiveComponentSize()
                            .desktopPointerHover()
                            .testTag("export_txt_button")
                    ) {
                        Icon(Icons.Default.Description, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(modifier = Modifier.width(8.dp))
                        Text("Partager en Texte (.txt)")
                    }

                    OutlinedButton(
                        enabled = !isExporting,
                        onClick = { saveTxtLauncher.launch("Mes_Notes_Culte_Etude_$stamp.txt") },
                        modifier = Modifier
                            .fillMaxWidth()
                            .minimumInteractiveComponentSize()
                            .desktopPointerHover()
                            .testTag("save_txt_device_button")
                    ) {
                        Icon(Icons.Default.Download, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(modifier = Modifier.width(8.dp))
                        Text("Enregistrer en Texte (.txt) sur l'appareil")
                    }

                    OutlinedButton(
                        enabled = !isExporting,
                        onClick = {
                            val formatted = NotesExportAndShareHelper.buildFormattedNotesText(
                                bibleNotes = bibleNotes,
                                familyNotes = familyNotes,
                                personalNotes = personalNotes,
                                calendarNotes = calendarNotes,
                                themeMaterialNotes = themeMaterialNotes
                            )
                            NotesExportAndShareHelper.copyToClipboard(
                                context = context,
                                label = "Mes notes Culte et Étude",
                                text = formatted
                            )
                            onDismiss()
                        },
                        modifier = Modifier
                            .fillMaxWidth()
                            .minimumInteractiveComponentSize()
                            .desktopPointerHover()
                            .testTag("copy_all_notes_button")
                    ) {
                        Icon(Icons.Default.ContentCopy, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(modifier = Modifier.width(8.dp))
                        Text("Copier tout le texte")
                    }

                    OutlinedButton(
                        enabled = !isExporting,
                        onClick = {
                            scope.launch {
                                isExporting = true
                                val file = withContext(Dispatchers.IO) {
                                    NotesExportAndShareHelper.createPdfExportFile(
                                        context, bibleNotes, familyNotes, personalNotes, calendarNotes, themeMaterialNotes
                                    )
                                }
                                isExporting = false
                                NotesExportAndShareHelper.printPdfFile(context, file)
                                onDismiss()
                            }
                        },
                        modifier = Modifier
                            .fillMaxWidth()
                            .minimumInteractiveComponentSize()
                            .desktopPointerHover()
                            .testTag("print_notes_pdf_button")
                    ) {
                        Icon(Icons.Default.Print, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(modifier = Modifier.width(8.dp))
                        Text("Imprimer directement")
                    }
                }
            }
        },
        confirmButton = {},
        dismissButton = {
            TextButton(
                onClick = onDismiss,
                modifier = Modifier.minimumInteractiveComponentSize()
            ) {
                Text("Fermer")
            }
        }
    )
}

@Composable
fun ProposeCommunityShareDialog(
    draft: CommunityThemeDraft,
    onConfirmShare: () -> Unit,
    onDecline: () -> Unit
) {
    AlertDialog(
        onDismissRequest = onDecline,
        title = {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(
                    imageVector = Icons.Default.Public,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.primary
                )
                Spacer(modifier = Modifier.width(8.dp))
                Text(
                    text = "Partager ce thème ?",
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold
                )
            }
        },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text(
                    text = "Souhaitez-vous que d'autres personnes puissent bénéficier de ce thème d'étude et de sa matière ?",
                    style = MaterialTheme.typography.bodyMedium
                )
                Surface(
                    shape = RoundedCornerShape(10.dp),
                    color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.65f),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(modifier = Modifier.padding(10.dp)) {
                        Text(
                            text = draft.title,
                            style = MaterialTheme.typography.bodyMedium,
                            fontWeight = FontWeight.Bold
                        )
                        if (draft.references.isNotBlank()) {
                            Text(
                                text = draft.references,
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.primary
                            )
                        }
                        if (draft.material.isNotBlank()) {
                            Spacer(modifier = Modifier.height(4.dp))
                            Text(
                                text = draft.material,
                                style = MaterialTheme.typography.bodySmall,
                                maxLines = 4,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }
                }
                Text(
                    text = "Si vous répondez Oui, seul l'administrateur devra valider l'ajout de ce thème avant qu'il soit visible aux autres utilisateurs.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        },
        confirmButton = {
            Button(
                onClick = onConfirmShare,
                modifier = Modifier.testTag("confirm_propose_community_button")
            ) {
                Text("Oui, partager")
            }
        },
        dismissButton = {
            OutlinedButton(
                onClick = onDecline,
                modifier = Modifier.testTag("decline_propose_community_button")
            ) {
                Text("Non, garder privé")
            }
        }
    )
}

@Composable
fun CommunityThemesAndAdminDialog(
    approvedThemes: List<CommunityThemeDoc>,
    mySubmissions: List<CommunityThemeDoc>,
    pendingAdminThemes: List<CommunityThemeDoc>,
    isAdmin: Boolean,
    initialTab: Int = 0,
    onDismiss: () -> Unit,
    onModerateTheme: (themeId: String, approve: Boolean) -> Unit
) {
    var selectedTab by remember(initialTab, isAdmin) {
        mutableIntStateOf(if (initialTab == 2 && isAdmin) 2 else initialTab.coerceIn(0, 1))
    }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(
                    imageVector = if (isAdmin) Icons.Default.AdminPanelSettings else Icons.Default.Public,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.primary
                )
                Spacer(modifier = Modifier.width(8.dp))
                Text(
                    text = "Thèmes communautaires",
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold
                )
            }
        },
        text = {
            Column(modifier = Modifier.fillMaxWidth()) {
                ScrollableTabRow(
                    selectedTabIndex = selectedTab,
                    edgePadding = 0.dp,
                    containerColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.45f),
                    contentColor = MaterialTheme.colorScheme.primary,
                    indicator = { tabPositions ->
                        if (selectedTab < tabPositions.size) {
                            TabRowDefaults.SecondaryIndicator(
                                modifier = Modifier.tabIndicatorOffset(tabPositions[selectedTab]),
                                color = MaterialTheme.colorScheme.primary
                            )
                        }
                    }
                ) {
                    Tab(
                        selected = selectedTab == 0,
                        onClick = { selectedTab = 0 },
                        icon = { Icon(Icons.Default.Verified, contentDescription = null, modifier = Modifier.size(18.dp)) },
                        text = { Text("Validés (${approvedThemes.size})", fontSize = 12.sp) }
                    )
                    Tab(
                        selected = selectedTab == 1,
                        onClick = { selectedTab = 1 },
                        icon = { Icon(Icons.Default.History, contentDescription = null, modifier = Modifier.size(18.dp)) },
                        text = { Text("Mes envois (${mySubmissions.size})", fontSize = 12.sp) }
                    )
                    if (isAdmin) {
                        Tab(
                            selected = selectedTab == 2,
                            onClick = { selectedTab = 2 },
                            icon = { Icon(Icons.Default.AdminPanelSettings, contentDescription = null, modifier = Modifier.size(18.dp)) },
                            text = { Text("Admin (${pendingAdminThemes.size})", fontSize = 12.sp) }
                        )
                    }
                }

                Spacer(modifier = Modifier.height(10.dp))

                when (selectedTab) {
                    0 -> {
                        if (approvedThemes.isEmpty()) {
                            Text(
                                text = "Aucun thème communautaire validé pour l'instant.",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        } else {
                            LazyColumn(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .heightIn(max = 310.dp),
                                verticalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                items(approvedThemes, key = { it.id }) { doc ->
                                    CommunityThemeCard(doc = doc, showStatus = false)
                                }
                            }
                        }
                    }
                    1 -> {
                        if (mySubmissions.isEmpty()) {
                            Text(
                                text = "Vous n'avez encore proposé aucun thème. Ajoutez un thème avec de la matière via « Changer le thème » pour le proposer.",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        } else {
                            LazyColumn(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .heightIn(max = 310.dp),
                                verticalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                items(mySubmissions, key = { it.id }) { doc ->
                                    CommunityThemeCard(doc = doc, showStatus = true)
                                }
                            }
                        }
                    }
                    2 -> if (isAdmin) {
                        if (pendingAdminThemes.isEmpty()) {
                            Text(
                                text = "Aucun thème en attente de validation.",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        } else {
                            LazyColumn(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .heightIn(max = 320.dp),
                                verticalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                items(pendingAdminThemes, key = { it.id }) { doc ->
                                    Card(
                                        shape = RoundedCornerShape(12.dp),
                                        colors = CardDefaults.cardColors(
                                            containerColor = MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.45f)
                                        ),
                                        modifier = Modifier.fillMaxWidth()
                                    ) {
                                        Column(modifier = Modifier.padding(12.dp)) {
                                            Text(
                                                text = doc.title,
                                                style = MaterialTheme.typography.bodyMedium,
                                                fontWeight = FontWeight.Bold
                                            )
                                            if (doc.references.isNotBlank()) {
                                                Text(
                                                    text = doc.references,
                                                    style = MaterialTheme.typography.labelSmall,
                                                    color = MaterialTheme.colorScheme.primary
                                                )
                                            }
                                            if (doc.material.isNotBlank()) {
                                                Spacer(modifier = Modifier.height(4.dp))
                                                Text(
                                                    text = doc.material,
                                                    style = MaterialTheme.typography.bodySmall
                                                )
                                            }
                                            Spacer(modifier = Modifier.height(4.dp))
                                            Text(
                                                text = "Proposé par : ${doc.authorName} · Public : ${doc.targetAudience}",
                                                style = MaterialTheme.typography.labelSmall,
                                                color = MaterialTheme.colorScheme.onSurfaceVariant
                                            )
                                            Spacer(modifier = Modifier.height(8.dp))
                                            Row(
                                                modifier = Modifier.fillMaxWidth(),
                                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                                            ) {
                                                OutlinedButton(
                                                    onClick = { onModerateTheme(doc.id, false) },
                                                    colors = ButtonDefaults.outlinedButtonColors(
                                                        contentColor = MaterialTheme.colorScheme.error
                                                    ),
                                                    modifier = Modifier
                                                        .weight(1f)
                                                        .testTag("admin_reject_theme_${doc.id}")
                                                ) {
                                                    Icon(Icons.Default.Close, contentDescription = null, modifier = Modifier.size(16.dp))
                                                    Spacer(modifier = Modifier.width(4.dp))
                                                    Text("Refuser", fontSize = 12.sp)
                                                }
                                                Button(
                                                    onClick = { onModerateTheme(doc.id, true) },
                                                    modifier = Modifier
                                                        .weight(1f)
                                                        .testTag("admin_approve_theme_${doc.id}")
                                                ) {
                                                    Icon(Icons.Default.Check, contentDescription = null, modifier = Modifier.size(16.dp))
                                                    Spacer(modifier = Modifier.width(4.dp))
                                                    Text("Valider", fontSize = 12.sp)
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
        },
        confirmButton = {},
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text("Fermer")
            }
        }
    )
}

@Composable
private fun CommunityThemeCard(
    doc: CommunityThemeDoc,
    showStatus: Boolean
) {
    val statusLabel = when (doc.status) {
        "approved" -> "Validé et publié"
        "rejected" -> "Refusé par l'admin"
        else -> "En attente de validation"
    }
    Card(
        shape = RoundedCornerShape(10.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.55f)),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(modifier = Modifier.padding(10.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = doc.title,
                    style = MaterialTheme.typography.bodyMedium,
                    fontWeight = FontWeight.Bold,
                    modifier = Modifier.weight(1f)
                )
                if (showStatus) {
                    Surface(
                        shape = RoundedCornerShape(6.dp),
                        color = when (doc.status) {
                            "approved" -> MaterialTheme.colorScheme.tertiaryContainer
                            "rejected" -> MaterialTheme.colorScheme.errorContainer
                            else -> MaterialTheme.colorScheme.secondaryContainer
                        }
                    ) {
                        Text(
                            text = statusLabel,
                            modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp),
                            style = MaterialTheme.typography.labelSmall,
                            fontSize = 10.sp
                        )
                    }
                }
            }
            if (doc.references.isNotBlank()) {
                Text(
                    text = doc.references,
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.primary
                )
            }
            if (doc.material.isNotBlank()) {
                Spacer(modifier = Modifier.height(3.dp))
                Text(
                    text = doc.material,
                    style = MaterialTheme.typography.bodySmall
                )
            }
            Text(
                text = "Auteur : ${doc.authorName}",
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
    }
}

private enum class ThemeResetOrReloadMode {
    LOAD_NEW,
    RESET_INITIAL
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun ResetAndReloadThemesDialog(
    isFamily: Boolean,
    initialFamilyProfileLabel: String,
    onDismiss: () -> Unit,
    onLoadNewThemes: (
        source: StudyThemePoolSource,
        includePastAndCompleted: Boolean,
        keepExistingNotes: Boolean
    ) -> Unit,
    onResetToInitial: (
        includePastAndCompleted: Boolean,
        keepExistingNotes: Boolean
    ) -> Unit
) {
    var mode by remember { mutableStateOf(ThemeResetOrReloadMode.LOAD_NEW) }
    var selectedSource by remember { mutableStateOf(StudyThemePoolSource.ALL_VARIED) }
    var includePastAndCompleted by remember { mutableStateOf(false) }
    var keepExistingNotes by remember { mutableStateOf(true) }

    val programLabel = if (isFamily) "Culte familial" else "Étude individuelle"

    AlertDialog(
        onDismissRequest = onDismiss,
        modifier = Modifier.testTag("reset_reload_themes_dialog"),
        title = {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Icon(
                    imageVector = if (mode == ThemeResetOrReloadMode.LOAD_NEW) {
                        Icons.Default.Autorenew
                    } else {
                        Icons.Default.RestartAlt
                    },
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.primary
                )
                Text(
                    text = "Renouveler / Réinitialiser · $programLabel",
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold
                )
            }
        },
        text = {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Text(
                    text = "Choisissez entre charger de nouveaux thèmes variés (différents du programme de base) ou réinitialiser aux thèmes initiaux.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )

                Text(
                    text = "Action souhaitée",
                    style = MaterialTheme.typography.labelLarge,
                    fontWeight = FontWeight.Bold
                )
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    FilterChip(
                        selected = mode == ThemeResetOrReloadMode.LOAD_NEW,
                        onClick = { mode = ThemeResetOrReloadMode.LOAD_NEW },
                        label = {
                            Text("Charger de nouveaux thèmes", fontSize = 12.sp, fontWeight = FontWeight.SemiBold)
                        },
                        leadingIcon = {
                            Icon(
                                imageVector = Icons.Default.Autorenew,
                                contentDescription = null,
                                modifier = Modifier.size(16.dp)
                            )
                        },
                        modifier = Modifier
                            .desktopPointerHover()
                            .testTag("mode_load_new_themes_chip")
                    )
                    FilterChip(
                        selected = mode == ThemeResetOrReloadMode.RESET_INITIAL,
                        onClick = { mode = ThemeResetOrReloadMode.RESET_INITIAL },
                        label = {
                            Text("Réinitialiser à l'initial", fontSize = 12.sp, fontWeight = FontWeight.SemiBold)
                        },
                        leadingIcon = {
                            Icon(
                                imageVector = Icons.Default.RestartAlt,
                                contentDescription = null,
                                modifier = Modifier.size(16.dp)
                            )
                        },
                        modifier = Modifier
                            .desktopPointerHover()
                            .testTag("mode_reset_initial_themes_chip")
                    )
                }

                if (mode == ThemeResetOrReloadMode.LOAD_NEW) {
                    Text(
                        text = "Source des nouveaux thèmes (plans ①②③ ≥ 1 h)",
                        style = MaterialTheme.typography.labelLarge,
                        fontWeight = FontWeight.Bold
                    )
                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        StudyThemePoolSource.entries.forEach { source ->
                            val chipLabel = when (source) {
                                StudyThemePoolSource.ALL_VARIED -> "Tous variés ①②③"
                                StudyThemePoolSource.PROPHETIC_AND_RESEARCH -> "Isaïe, Daniel & Perspicace"
                                StudyThemePoolSource.JW_ORG_LIVE -> "jw.org & WOL en direct"
                            }
                            FilterChip(
                                selected = selectedSource == source,
                                onClick = { selectedSource = source },
                                label = { Text(chipLabel, fontSize = 12.sp) },
                                modifier = Modifier
                                    .desktopPointerHover()
                                    .testTag("source_${source.name}_chip")
                            )
                        }
                    }

                    Surface(
                        shape = RoundedCornerShape(10.dp),
                        color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.45f)
                    ) {
                        Text(
                            text = when (selectedSource) {
                                StudyThemePoolSource.ALL_VARIED ->
                                    "Sélectionne des thèmes entièrement différents du programme initial (catalogue complet, publications de recherche et ajouts de l'agent), renouvelés à chaque chargement."
                                StudyThemePoolSource.PROPHETIC_AND_RESEARCH ->
                                    "Priorise les prophéties d'Isaïe & Daniel, La recherche de Dieu, Perspicace et l'Index des sujets (différents de l'initial)."
                                StudyThemePoolSource.JW_ORG_LIVE ->
                                    "Actualise d'abord les articles récents sur jw.org et wol.jw.org (si connecté), puis complète avec le catalogue sans reprendre les thèmes initiaux."
                            },
                            modifier = Modifier.padding(10.dp),
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onPrimaryContainer
                        )
                    }
                } else {
                    Surface(
                        shape = RoundedCornerShape(10.dp),
                        color = MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.55f)
                    ) {
                        Text(
                            text = if (isFamily) {
                                "Restaure les thèmes d'origine du Culte familial (adaptés au profil actuel : $initialFamilyProfileLabel pour la semaine 3)."
                            } else {
                                "Restaure les thèmes d'origine de votre Étude individuelle."
                            },
                            modifier = Modifier.padding(10.dp),
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSecondaryContainer
                        )
                    }
                }

                HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)

                Text(
                    text = "Séances concernées",
                    style = MaterialTheme.typography.labelLarge,
                    fontWeight = FontWeight.Bold
                )
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    FilterChip(
                        selected = !includePastAndCompleted,
                        onClick = { includePastAndCompleted = false },
                        label = { Text("Séances à venir", fontSize = 12.sp) },
                        modifier = Modifier
                            .desktopPointerHover()
                            .testTag("scope_upcoming_only_chip")
                    )
                    FilterChip(
                        selected = includePastAndCompleted,
                        onClick = { includePastAndCompleted = true },
                        label = { Text("Tout le programme", fontSize = 12.sp) },
                        modifier = Modifier
                            .desktopPointerHover()
                            .testTag("scope_all_sessions_chip")
                    )
                }

                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .minimumInteractiveComponentSize()
                        .clickable { keepExistingNotes = !keepExistingNotes },
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Checkbox(
                        checked = keepExistingNotes,
                        onCheckedChange = { keepExistingNotes = it },
                        modifier = Modifier.testTag("keep_existing_notes_checkbox")
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(
                        text = "Conserver mes notes personnelles existantes",
                        style = MaterialTheme.typography.bodySmall,
                        fontWeight = FontWeight.Medium
                    )
                }
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    if (mode == ThemeResetOrReloadMode.LOAD_NEW) {
                        onLoadNewThemes(selectedSource, includePastAndCompleted, keepExistingNotes)
                    } else {
                        onResetToInitial(includePastAndCompleted, keepExistingNotes)
                    }
                },
                modifier = Modifier
                    .minimumInteractiveComponentSize()
                    .testTag("confirm_reset_reload_themes_button")
            ) {
                Text(
                    text = if (mode == ThemeResetOrReloadMode.LOAD_NEW) {
                        "Charger de nouveaux thèmes"
                    } else {
                        "Réinitialiser"
                    },
                    fontWeight = FontWeight.Bold
                )
            }
        },
        dismissButton = {
            TextButton(
                onClick = onDismiss,
                modifier = Modifier
                    .minimumInteractiveComponentSize()
                    .testTag("cancel_reset_reload_themes_button")
            ) {
                Text("Annuler")
            }
        }
    )
}


