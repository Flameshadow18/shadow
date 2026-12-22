package com.example.ui.study

import android.widget.Toast
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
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
import androidx.compose.foundation.layout.widthIn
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
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.ContentCopy
import androidx.compose.material.icons.filled.DeleteSweep
import androidx.compose.material.icons.filled.Description
import androidx.compose.material.icons.filled.Download
import androidx.compose.material.icons.filled.EditNote
import androidx.compose.material.icons.filled.History
import androidx.compose.material.icons.filled.OpenInBrowser
import androidx.compose.material.icons.filled.PictureAsPdf
import androidx.compose.material.icons.filled.Print
import androidx.compose.material.icons.filled.Public
import androidx.compose.material.icons.filled.Settings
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
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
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
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.example.data.local.BibleCalendarNoteEntity
import com.example.data.local.BibleReadingEntity
import com.example.data.local.JwArticleCacheEntity
import com.example.data.local.StudyProgramSeedData
import com.example.data.local.StudySessionEntity
import com.example.data.local.StudyThemeIdea
import com.example.data.local.ThemeMaterialNoteEntity
import com.example.data.local.UserSituationPreferences
import com.example.data.remote.AiProgramScope
import com.example.data.remote.CommunityThemeDoc
import com.example.data.remote.FamilyProgramTailor
import com.example.data.remote.JwOrgContentService
import com.example.i18n.AppDateLocalization
import com.example.i18n.L
import com.example.i18n.LocalAppLanguage
import com.example.i18n.txt
import com.example.ui.adaptive.desktopPointerHover
import com.example.ui.common.InAppLinkBrowserDialog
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
    val appLanguage = LocalAppLanguage.current
    var selectedTab by remember { mutableIntStateOf(0) } // 0 = Libre, 1 = Mes thèmes, 2 = Communauté, 3 = jw.org
    var themeText by remember(session.id) { mutableStateOf(session.theme) }
    var refsText by remember(session.id) { mutableStateOf(session.references) }
    var materialText by remember(session.id) { mutableStateOf("") }
    var targetAudience by remember { mutableStateOf("all") }
    var pickedFromCommunity by remember { mutableStateOf(false) }
    var filterOnlyMatchingFamily by remember { mutableStateOf(false) }
    var activeInAppLink by remember { mutableStateOf<Pair<String, String>?>(null) }

    val audiences = listOf(
        "all" to L("Tous", "All", "Todos"),
        "couple" to L("Couple seul", "Couple", "Pareja sin hijos"),
        "couple_with_children" to L("Avec enfants", "With children", "Con hijos"),
        "kids_under_6" to L("Tout-petits (< 6 ans)", "Toddlers (< 6 yrs)", "Pequeños (< 6 años)"),
        "kids_6_11" to L("Enfants (6-11 ans)", "Children (6-11 yrs)", "Niños (6-11 años)"),
        "teens_12_plus" to L("Ados (12+ ans)", "Teens (12+ yrs)", "Jóvenes (12+ años)"),
        "single" to L("Célibataire", "Single", "Soltero/a")
    )

    val monthLabel = AppDateLocalization.formatMonthYear(session.year, session.month, appLanguage)
        .ifBlank { session.monthName }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = {
            Text(
                text = L(
                    "Thème — S${session.week} ($monthLabel)",
                    "Topic — W${session.week} ($monthLabel)",
                    "Tema — S${session.week} ($monthLabel)"
                ),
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
                        text = { Text(L("Libre", "Custom", "Libre"), fontSize = 12.sp) }
                    )
                    Tab(
                        selected = selectedTab == 1,
                        onClick = { selectedTab = 1 },
                        icon = { Icon(Icons.Default.AutoAwesome, contentDescription = null, modifier = Modifier.size(18.dp)) },
                        text = {
                            Text(
                                L(
                                    "Mes thèmes (${tailoredSuggestions.size})",
                                    "My topics (${tailoredSuggestions.size})",
                                    "Mis temas (${tailoredSuggestions.size})"
                                ),
                                fontSize = 12.sp
                            )
                        }
                    )
                    Tab(
                        selected = selectedTab == 2,
                        onClick = { selectedTab = 2 },
                        icon = { Icon(Icons.Default.Public, contentDescription = null, modifier = Modifier.size(18.dp)) },
                        text = {
                            Text(
                                L(
                                    "Communauté (${approvedCommunityThemes.size})",
                                    "Community (${approvedCommunityThemes.size})",
                                    "Comunidad (${approvedCommunityThemes.size})"
                                ),
                                fontSize = 12.sp
                            )
                        }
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
                                label = { Text(L("Thème d'étude", "Study topic", "Tema de estudio")) },
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .testTag("edit_theme_title_input"),
                                shape = RoundedCornerShape(10.dp)
                            )
                            OutlinedTextField(
                                value = refsText,
                                onValueChange = { refsText = it },
                                label = {
                                    Text(
                                        L(
                                            "Références bibliques (ex: Ps 25:14 ; Mat 6:33)",
                                            "Bible references (e.g. Ps 25:14; Matt 6:33)",
                                            "Referencias bíblicas (ej: Sal 25:14; Mat 6:33)"
                                        )
                                    )
                                },
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .testTag("edit_theme_refs_input"),
                                shape = RoundedCornerShape(10.dp)
                            )
                            OutlinedTextField(
                                value = materialText,
                                onValueChange = { materialText = it },
                                label = { Text(L("Matière / Plan ou notes d'étude", "Material / Study plan or notes", "Material / Plan o notas de estudio")) },
                                placeholder = {
                                    Text(
                                        L(
                                            "Ajoutez des questions, idées ou références pour étudier ce thème…",
                                            "Add questions, ideas, or references to study this topic…",
                                            "Añade preguntas, ideas o referencias para estudiar este tema…"
                                        ),
                                        fontSize = 12.sp
                                    )
                                },
                                minLines = 2,
                                maxLines = 4,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .testTag("edit_theme_material_input"),
                                shape = RoundedCornerShape(10.dp)
                            )
                            Text(
                                text = L("Public adapté :", "Target audience:", "Público adecuado:"),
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
                        if (tailoredSuggestions.isEmpty()) {
                            Column(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(vertical = 8.dp),
                                verticalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Text(
                                    text = L(
                                        "Aucun thème pré-enregistré : utilisez l'onglet « Libre », l'Assistant jw.org ou le générateur IA (1 sem. / 1, 3, 6 mois / 1 an) pour créer votre programme sur mesure.",
                                        "No pre-bundled topics: use the \"Custom\" tab, the jw.org Assistant, or the AI generator (1 wk / 1, 3, 6 mo / 1 yr) to build your custom schedule.",
                                        "Sin temas predefinidos: usa la pestaña «Libre», el Asistente jw.org o el generador IA (1 sem. / 1, 3, 6 meses / 1 año) para crear tu programa a medida."
                                    ),
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        } else {
                            LazyColumn(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .heightIn(max = 240.dp),
                                verticalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                items(tailoredSuggestions) { idea ->
                                    val locTitle = idea.localizedTitle(appLanguage)
                                    val locRefs = idea.localizedReferences(appLanguage)
                                    val locCat = idea.localizedCategory(appLanguage)
                                    val locPlan = idea.localizedStudyPlan(appLanguage)
                                    val locUrl = idea.localizedSourceUrl(appLanguage)
                                    Card(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .clickable {
                                                themeText = locTitle
                                                refsText = locRefs
                                                val planWithLinks = buildString {
                                                    if (locPlan.isNotBlank()) append(locPlan)
                                                    if (locUrl.isNotBlank()) {
                                                        if (isNotEmpty()) append("\n\n")
                                                        append("${txt("Lien direct :", "Direct link:", "Enlace directo:", appLanguage)} $locUrl")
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
                                            containerColor = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.45f)
                                        )
                                    ) {
                                        Column(modifier = Modifier.padding(10.dp)) {
                                            Text(
                                                text = locTitle,
                                                style = MaterialTheme.typography.bodyMedium,
                                                fontWeight = FontWeight.Bold
                                            )
                                            Text(
                                                text = "$locCat · $locRefs",
                                                style = MaterialTheme.typography.bodySmall,
                                                color = MaterialTheme.colorScheme.onSurfaceVariant
                                            )
                                            if (locPlan.isNotBlank()) {
                                                Spacer(modifier = Modifier.height(2.dp))
                                                Text(
                                                    text = locPlan,
                                                    style = MaterialTheme.typography.labelSmall,
                                                    color = MaterialTheme.colorScheme.primary,
                                                    maxLines = 2,
                                                    overflow = TextOverflow.Ellipsis
                                                )
                                            }
                                            if (locUrl.isNotBlank()) {
                                                Spacer(modifier = Modifier.height(4.dp))
                                                Row(
                                                    verticalAlignment = Alignment.CenterVertically,
                                                    modifier = Modifier
                                                        .minimumInteractiveComponentSize()
                                                        .clickable {
                                                            activeInAppLink = locUrl to locTitle
                                                        }
                                                ) {
                                                    Icon(
                                                        imageVector = Icons.Default.OpenInBrowser,
                                                        contentDescription = L("Ouvrir la matière", "Open material", "Abrir material"),
                                                        tint = MaterialTheme.colorScheme.primary,
                                                        modifier = Modifier.size(14.dp)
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
                                label = {
                                    Text(
                                        L(
                                            "Ciblé foyer uniquement (sinon tous thèmes)",
                                            "Family profile only (otherwise all topics)",
                                            "Solo perfil familiar (si no, todos)"
                                        ),
                                        fontSize = 11.sp
                                    )
                                }
                            )
                            Spacer(modifier = Modifier.height(6.dp))
                            if (filteredCommunity.isEmpty()) {
                                Text(
                                    text = L(
                                        "Aucun thème communautaire correspondant pour le moment.",
                                        "No matching community topic yet.",
                                        "Ningún tema comunitario coincide por ahora."
                                    ),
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
                                                    text = L(
                                                        "Partagé par ${doc.authorName}",
                                                        "Shared by ${doc.authorName}",
                                                        "Compartido por ${doc.authorName}"
                                                    ),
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
                                text = L(
                                    "Aucun article en cache. Appuyez sur « jw.org » en haut de l'écran lorsque vous êtes connecté.",
                                    "No cached articles yet. Tap \"jw.org\" at the top when online.",
                                    "Ningún artículo en caché. Pulsa «jw.org» arriba cuando tengas conexión."
                                ),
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
                Text(L("Enregistrer", "Save", "Guardar"))
            }
        },
        dismissButton = {
            OutlinedButton(onClick = onDismiss) {
                Text(L("Annuler", "Cancel", "Cancelar"))
            }
        }
    )

    activeInAppLink?.let { (url, title) ->
        InAppLinkBrowserDialog(
            url = url,
            title = title,
            onDismiss = { activeInAppLink = null }
        )
    }
}

@Composable
fun JwOrgArticlesPickerDialog(
    articles: List<JwArticleCacheEntity>,
    onDismiss: () -> Unit,
    onSelectArticle: (JwArticleCacheEntity) -> Unit
) {
    val appLanguage = LocalAppLanguage.current
    var activeInAppUrl by remember { mutableStateOf<Pair<String, String>?>(null) }
    AlertDialog(
        onDismissRequest = onDismiss,
        title = {
            Text(
                text = L("Ressources récentes jw.org", "Recent jw.org resources", "Recursos recientes jw.org"),
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold
            )
        },
        text = {
            if (articles.isEmpty()) {
                Column {
                    Text(
                        text = L(
                            "Aucun article jw.org n'est encore dans le cache local Room.",
                            "No jw.org articles are cached locally yet.",
                            "Aún no hay artículos de jw.org en la caché local."
                        ),
                        style = MaterialTheme.typography.bodyMedium
                    )
                    Spacer(modifier = Modifier.height(8.dp))
                    TextButton(
                        onClick = {
                            activeInAppUrl = JwOrgContentService.libraryUrl(appLanguage) to "jw.org"
                        }
                    ) {
                        Icon(Icons.Default.OpenInBrowser, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(
                            L(
                                "Ouvrir jw.org dans l'app",
                                "Open jw.org in app",
                                "Abrir jw.org en la app"
                            )
                        )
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
                Text(L("Fermer", "Close", "Cerrar"))
            }
        }
    )

    activeInAppUrl?.let { (url, title) ->
        InAppLinkBrowserDialog(
            url = url,
            title = title,
            onDismiss = { activeInAppUrl = null }
        )
    }
}

@Composable
fun SpouseQuickShareDialog(
    title: String,
    formattedMessage: String,
    onDismiss: () -> Unit
) {
    val context = LocalContext.current
    val appLanguage = LocalAppLanguage.current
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
                    text = L(
                        "Envoyez ce programme d'étude à votre conjoint(e) via votre messagerie préférée :",
                        "Send this study schedule to your spouse via your favorite messaging app:",
                        "Envía este programa de estudio a tu cónyuge por tu mensajería preferida:"
                    ),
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
                            NotesExportAndShareHelper.shareTextMessage(context, editableMessage, "com.whatsapp", appLanguage)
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
                            NotesExportAndShareHelper.sendSmsToSpouse(context, editableMessage, appLanguage)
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
                            NotesExportAndShareHelper.copyToClipboard(
                                context,
                                txt("Programme d'étude", "Study schedule", "Programa de estudio", appLanguage),
                                editableMessage,
                                appLanguage
                            )
                        },
                        modifier = Modifier
                            .weight(1f)
                            .testTag("share_copy_button")
                    ) {
                        Icon(Icons.Default.ContentCopy, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(modifier = Modifier.width(4.dp))
                        Text(L("Copier", "Copy", "Copiar"), fontSize = 12.sp)
                    }

                    Button(
                        onClick = {
                            NotesExportAndShareHelper.shareTextMessage(context, editableMessage, null, appLanguage)
                            onDismiss()
                        },
                        modifier = Modifier
                            .weight(1f)
                            .testTag("share_chooser_button")
                    ) {
                        Icon(Icons.Default.Share, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(modifier = Modifier.width(4.dp))
                        Text(L("Partager", "Share", "Compartir"), fontSize = 12.sp)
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
fun NotesExportDialog(
    bibleNotes: List<BibleReadingEntity>,
    familyNotes: List<StudySessionEntity>,
    personalNotes: List<StudySessionEntity>,
    calendarNotes: List<BibleCalendarNoteEntity> = emptyList(),
    themeMaterialNotes: List<ThemeMaterialNoteEntity> = emptyList(),
    onDismiss: () -> Unit
) {
    val context = LocalContext.current
    val appLanguage = LocalAppLanguage.current
    val scope = rememberCoroutineScope()
    var isExporting by remember { mutableStateOf(false) }

    val totalNotesCount =
        bibleNotes.size + calendarNotes.size + familyNotes.size + personalNotes.size + themeMaterialNotes.size

    val stamp = remember {
        SimpleDateFormat("yyyyMMdd_HHmm", Locale.US).format(Date())
    }
    val filePrefix = txt(
        "Mes_Notes_Culte_Etude",
        "My_Notes_Worship_Study",
        "Mis_Notas_Adoracion_Estudio",
        appLanguage
    )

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
                        themeMaterialNotes = themeMaterialNotes,
                        lang = appLanguage
                    )
                }
                isExporting = false
                Toast.makeText(
                    context,
                    if (ok) {
                        txt("PDF enregistré avec succès.", "PDF saved successfully.", "PDF guardado correctamente.", appLanguage)
                    } else {
                        txt("Impossible d'enregistrer le fichier PDF.", "Unable to save PDF file.", "No se pudo guardar el PDF.", appLanguage)
                    },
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
                        themeMaterialNotes = themeMaterialNotes,
                        lang = appLanguage
                    )
                }
                isExporting = false
                Toast.makeText(
                    context,
                    if (ok) {
                        txt("Fichier texte enregistré avec succès.", "Text file saved successfully.", "Archivo de texto guardado.", appLanguage)
                    } else {
                        txt("Impossible d'enregistrer le fichier texte.", "Unable to save text file.", "No se pudo guardar el archivo de texto.", appLanguage)
                    },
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
                text = L("Exporter mes notes personnelles", "Export my personal notes", "Exportar mis notas personales"),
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
                    text = L(
                        "$totalNotesCount note(s) prête(s) à être exportée(s) :",
                        "$totalNotesCount note(s) ready to export:",
                        "$totalNotesCount nota(s) lista(s) para exportar:"
                    ),
                    style = MaterialTheme.typography.bodyMedium,
                    fontWeight = FontWeight.SemiBold
                )
                Spacer(modifier = Modifier.height(6.dp))
                Text(
                    text = L(
                        "• Lecture biblique : ${bibleNotes.size} note(s)\n" +
                            "• Chapitres & dates calendrier : ${calendarNotes.size} note(s)\n" +
                            "• Culte familial : ${familyNotes.size} note(s)\n" +
                            "• Étude individuelle : ${personalNotes.size} note(s)\n" +
                            "• Thèmes & Matières : ${themeMaterialNotes.size} note(s)",
                        "• Bible reading: ${bibleNotes.size} note(s)\n" +
                            "• Chapter & calendar notes: ${calendarNotes.size} note(s)\n" +
                            "• Family worship: ${familyNotes.size} note(s)\n" +
                            "• Personal study: ${personalNotes.size} note(s)\n" +
                            "• Themes & Materials: ${themeMaterialNotes.size} note(s)",
                        "• Lectura bíblica: ${bibleNotes.size} nota(s)\n" +
                            "• Capítulos y fechas del calendario: ${calendarNotes.size} nota(s)\n" +
                            "• Adoración en familia: ${familyNotes.size} nota(s)\n" +
                            "• Estudio personal: ${personalNotes.size} nota(s)\n" +
                            "• Temas y Materiales: ${themeMaterialNotes.size} nota(s)"
                    ),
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
                                        context, bibleNotes, familyNotes, personalNotes, calendarNotes, themeMaterialNotes, appLanguage
                                    )
                                }
                                isExporting = false
                                NotesExportAndShareHelper.shareFile(
                                    context,
                                    file,
                                    "application/pdf",
                                    txt("Exporter & partager en PDF", "Export & share as PDF", "Exportar y compartir PDF", appLanguage),
                                    appLanguage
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
                        Text(L("Partager en PDF", "Share as PDF", "Compartir en PDF"))
                    }

                    OutlinedButton(
                        enabled = !isExporting,
                        onClick = { savePdfLauncher.launch("${filePrefix}_$stamp.pdf") },
                        modifier = Modifier
                            .fillMaxWidth()
                            .minimumInteractiveComponentSize()
                            .desktopPointerHover()
                            .testTag("save_pdf_device_button")
                    ) {
                        Icon(Icons.Default.Download, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(L("Enregistrer en PDF sur l'appareil", "Save PDF to device", "Guardar PDF en el dispositivo"))
                    }

                    Button(
                        enabled = !isExporting,
                        onClick = {
                            scope.launch {
                                isExporting = true
                                val file = withContext(Dispatchers.IO) {
                                    NotesExportAndShareHelper.createTextExportFile(
                                        context, bibleNotes, familyNotes, personalNotes, calendarNotes, themeMaterialNotes, appLanguage
                                    )
                                }
                                isExporting = false
                                NotesExportAndShareHelper.shareFile(
                                    context,
                                    file,
                                    "text/plain",
                                    txt("Exporter & partager en Texte (.txt)", "Export & share as Text (.txt)", "Exportar y compartir texto (.txt)", appLanguage),
                                    appLanguage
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
                        Text(L("Partager en Texte (.txt)", "Share as Text (.txt)", "Compartir en texto (.txt)"))
                    }

                    OutlinedButton(
                        enabled = !isExporting,
                        onClick = { saveTxtLauncher.launch("${filePrefix}_$stamp.txt") },
                        modifier = Modifier
                            .fillMaxWidth()
                            .minimumInteractiveComponentSize()
                            .desktopPointerHover()
                            .testTag("save_txt_device_button")
                    ) {
                        Icon(Icons.Default.Download, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(L("Enregistrer en Texte (.txt) sur l'appareil", "Save Text (.txt) to device", "Guardar texto (.txt) en el dispositivo"))
                    }

                    OutlinedButton(
                        enabled = !isExporting,
                        onClick = {
                            val formatted = NotesExportAndShareHelper.buildFormattedNotesText(
                                bibleNotes = bibleNotes,
                                familyNotes = familyNotes,
                                personalNotes = personalNotes,
                                calendarNotes = calendarNotes,
                                themeMaterialNotes = themeMaterialNotes,
                                lang = appLanguage
                            )
                            NotesExportAndShareHelper.copyToClipboard(
                                context = context,
                                label = txt("Mes notes Culte et Étude", "My Worship & Study Notes", "Mis notas de Adoración y Estudio", appLanguage),
                                text = formatted,
                                lang = appLanguage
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
                        Text(L("Copier tout le texte", "Copy all text", "Copiar todo el texto"))
                    }

                    OutlinedButton(
                        enabled = !isExporting,
                        onClick = {
                            scope.launch {
                                isExporting = true
                                val file = withContext(Dispatchers.IO) {
                                    NotesExportAndShareHelper.createPdfExportFile(
                                        context, bibleNotes, familyNotes, personalNotes, calendarNotes, themeMaterialNotes, appLanguage
                                    )
                                }
                                isExporting = false
                                NotesExportAndShareHelper.printPdfFile(context, file, appLanguage)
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
                        Text(L("Imprimer directement", "Print directly", "Imprimir directamente"))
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
                Text(L("Fermer", "Close", "Cerrar"))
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
                    text = L("Partager ce thème ?", "Share this theme?", "¿Compartir este tema?"),
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold
                )
            }
        },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text(
                    text = L(
                        "Souhaitez-vous que d'autres personnes puissent bénéficier de ce thème d'étude et de sa matière ?",
                        "Would you like others to benefit from this study theme and its material?",
                        "¿Desea que otras personas puedan beneficiarse de este tema de estudio y su material?"
                    ),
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
                    text = L(
                        "Si vous répondez Oui, seul l'administrateur devra valider l'ajout de ce thème avant qu'il soit visible aux autres utilisateurs.",
                        "If you choose Yes, only an administrator needs to approve adding this theme before it becomes visible to other users.",
                        "Si responde que Sí, solo el administrador deberá aprobar este tema antes de que sea visible para otros usuarios."
                    ),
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
                Text(L("Oui, partager", "Yes, share", "Sí, compartir"))
            }
        },
        dismissButton = {
            OutlinedButton(
                onClick = onDecline,
                modifier = Modifier.testTag("decline_propose_community_button")
            ) {
                Text(L("Non, garder privé", "No, keep private", "No, mantener privado"))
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
                    text = L("Thèmes communautaires", "Community themes", "Temas de la comunidad"),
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
                        text = {
                            Text(
                                L(
                                    "Validés (${approvedThemes.size})",
                                    "Approved (${approvedThemes.size})",
                                    "Aprobados (${approvedThemes.size})"
                                ),
                                fontSize = 12.sp
                            )
                        }
                    )
                    Tab(
                        selected = selectedTab == 1,
                        onClick = { selectedTab = 1 },
                        icon = { Icon(Icons.Default.History, contentDescription = null, modifier = Modifier.size(18.dp)) },
                        text = {
                            Text(
                                L(
                                    "Mes envois (${mySubmissions.size})",
                                    "My submissions (${mySubmissions.size})",
                                    "Mis envíos (${mySubmissions.size})"
                                ),
                                fontSize = 12.sp
                            )
                        }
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
                                text = L(
                                    "Aucun thème communautaire validé pour l'instant.",
                                    "No approved community themes yet.",
                                    "Aún no hay temas aprobados en la comunidad."
                                ),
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
                                text = L(
                                    "Vous n'avez encore proposé aucun thème. Ajoutez un thème avec de la matière via « Changer le thème » pour le proposer.",
                                    "You haven't submitted any theme yet. Add a theme with material via \"Change theme\" to submit it.",
                                    "Aún no ha enviado ningún tema. Añada un tema con material mediante «Cambiar tema» para proponerlo."
                                ),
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
                                text = L(
                                    "Aucun thème en attente de validation.",
                                    "No theme pending approval.",
                                    "No hay ningún tema pendiente de aprobación."
                                ),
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
                                                text = L(
                                                    "Proposé par : ${doc.authorName} · Public : ${doc.targetAudience}",
                                                    "Submitted by: ${doc.authorName} · Audience: ${doc.targetAudience}",
                                                    "Propuesto por: ${doc.authorName} · Público: ${doc.targetAudience}"
                                                ),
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
                                                    Text(L("Refuser", "Reject", "Rechazar"), fontSize = 12.sp)
                                                }
                                                Button(
                                                    onClick = { onModerateTheme(doc.id, true) },
                                                    modifier = Modifier
                                                        .weight(1f)
                                                        .testTag("admin_approve_theme_${doc.id}")
                                                ) {
                                                    Icon(Icons.Default.Check, contentDescription = null, modifier = Modifier.size(16.dp))
                                                    Spacer(modifier = Modifier.width(4.dp))
                                                    Text(L("Valider", "Approve", "Aprobar"), fontSize = 12.sp)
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
                Text(L("Fermer", "Close", "Cerrar"))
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
        "approved" -> L("Validé et publié", "Approved and published", "Aprobado y publicado")
        "rejected" -> L("Refusé par l'admin", "Rejected by admin", "Rechazado por el admin")
        else -> L("En attente de validation", "Pending approval", "Pendiente de aprobación")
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
                text = L("Auteur : ${doc.authorName}", "Author: ${doc.authorName}", "Autor: ${doc.authorName}"),
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun AiProgramGeneratorDialog(
    isFamily: Boolean,
    familySummaryLabel: String,
    isGenerating: Boolean = false,
    progressText: String? = null,
    progressFraction: Float = 0f,
    errorMessage: String? = null,
    onOpenSettings: () -> Unit = {},
    onClearUpcoming: (keepExistingNotes: Boolean) -> Unit = {},
    onDismiss: () -> Unit,
    onGenerateProgram: (
        scope: AiProgramScope,
        specificNeeds: String,
        keepExistingNotes: Boolean
    ) -> Unit
) {
    val context = LocalContext.current
    val appLanguage = LocalAppLanguage.current
    val situationConfig = remember(context) { UserSituationPreferences.loadConfig(context) }

    var selectedScope by remember { mutableStateOf(AiProgramScope.MONTH) }
    var specificNeeds by remember {
        mutableStateOf(
            if (isFamily) situationConfig.familyFocusTopics else situationConfig.personalFocusTopics
        )
    }
    var keepExistingNotes by remember { mutableStateOf(true) }

    val programLabel = if (isFamily) {
        L("Culte familial", "Family Worship", "Adoración en familia")
    } else {
        L("Étude individuelle", "Personal Study", "Estudio personal")
    }

    val quickTopicPrompts = remember(isFamily, appLanguage) {
        if (isFamily) {
            listOf(
                txt("Confiance en Jéhovah", "Trust in Jehovah", "Confianza en Jehová", appLanguage),
                txt("Vie de famille & paix", "Family life & peace", "Vida familiar y paz", appLanguage),
                txt("Courage & école", "Courage & school", "Valor y escuela", appLanguage),
                txt("Joie en prédication", "Joy in ministry", "Alegría en el ministerio", appLanguage)
            )
        } else {
            listOf(
                txt("Foi & prière", "Faith & prayer", "Fe y oración", appLanguage),
                txt("Prophéties bibliques", "Bible prophecies", "Profecías bíblicas", appLanguage),
                txt("Qualités chrétiennes", "Christian qualities", "Cualidades cristianas", appLanguage),
                txt("Approfondissement versets", "Deep scripture study", "Estudio profundo bíblico", appLanguage)
            )
        }
    }

    Dialog(
        onDismissRequest = { if (!isGenerating) onDismiss() },
        properties = DialogProperties(usePlatformDefaultWidth = false)
    ) {
        Surface(
            modifier = Modifier
                .fillMaxWidth()
                .widthIn(max = 520.dp)
                .padding(horizontal = 16.dp, vertical = 20.dp)
                .testTag("ai_program_generator_dialog"),
            shape = RoundedCornerShape(24.dp),
            color = MaterialTheme.colorScheme.surface,
            tonalElevation = 6.dp
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(20.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Icon(
                        imageVector = Icons.Default.AutoAwesome,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.primary
                    )
                    Text(
                        text = L(
                            "Générateur IA · $programLabel",
                            "AI Generator · $programLabel",
                            "Generador IA · $programLabel"
                        ),
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold
                    )
                }

                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(max = 440.dp)
                        .verticalScroll(rememberScrollState()),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                // Résumé du profil configuré via la roue dentée
                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.45f),
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.3f)),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier.padding(10.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            val dayLabel = UserSituationPreferences.localizedDayOfWeekLabel(
                                situationConfig.familyWorshipDayOfWeek,
                                appLanguage
                            )
                            val durationMin = if (isFamily) {
                                situationConfig.familySessionDurationMinutes
                            } else {
                                situationConfig.personalSessionDurationMinutes
                            }
                            Text(
                                text = if (isFamily) {
                                    "$familySummaryLabel · $dayLabel · ${durationMin} min"
                                } else {
                                    "${L("Séance hebdo", "Weekly session", "Sesión semanal")} · ${durationMin} min"
                                },
                                style = MaterialTheme.typography.labelLarge,
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.onPrimaryContainer
                            )
                            val focusSaved = if (isFamily) {
                                situationConfig.familyFocusTopics
                            } else {
                                situationConfig.personalFocusTopics
                            }
                            if (focusSaved.isNotBlank()) {
                                Text(
                                    text = focusSaved,
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    maxLines = 2,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                        }
                        TextButton(
                            onClick = {
                                onDismiss()
                                onOpenSettings()
                            },
                            modifier = Modifier.minimumInteractiveComponentSize()
                        ) {
                            Icon(
                                imageVector = Icons.Default.Settings,
                                contentDescription = L("Paramètres", "Settings", "Ajustes"),
                                modifier = Modifier.size(16.dp)
                            )
                            Spacer(modifier = Modifier.width(4.dp))
                            Text(L("Profil", "Profile", "Perfil"), fontSize = 12.sp)
                        }
                    }
                }

                Text(
                    text = L("Période à générer (dès cette semaine)", "Period to generate (from this week)", "Período a generar (desde esta semana)"),
                    style = MaterialTheme.typography.labelLarge,
                    fontWeight = FontWeight.Bold
                )
                FlowRow(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    AiProgramScope.entries.forEach { scope ->
                        FilterChip(
                            selected = selectedScope == scope,
                            onClick = { if (!isGenerating) selectedScope = scope },
                            enabled = !isGenerating,
                            label = {
                                Text(
                                    text = scope.localizedLabel(appLanguage),
                                    fontSize = 12.sp,
                                    fontWeight = FontWeight.SemiBold
                                )
                            },
                            modifier = Modifier
                                .desktopPointerHover()
                                .testTag("ai_scope_${scope.name}")
                        )
                    }
                }

                OutlinedTextField(
                    value = specificNeeds,
                    onValueChange = { if (!isGenerating) specificNeeds = it },
                    enabled = !isGenerating,
                    label = {
                        Text(
                            L(
                                "Besoins ou thèmes spécifiques (optionnel)",
                                "Specific needs or topics (optional)",
                                "Necesidades o temas específicos (opcional)"
                            )
                        )
                    },
                    placeholder = {
                        Text(
                            L(
                                "Ex. préparer le baptême, gérer le stress, livres d'Isaïe…",
                                "E.g. preparing for baptism, handling stress, Isaiah…",
                                "Ej. preparación para el bautismo, estrés, Isaías…"
                            ),
                            fontSize = 12.sp
                        )
                    },
                    minLines = 2,
                    maxLines = 4,
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("ai_specific_needs_input")
                )

                FlowRow(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    quickTopicPrompts.forEach { suggestion ->
                        FilterChip(
                            selected = specificNeeds.contains(suggestion, ignoreCase = true),
                            onClick = {
                                if (!isGenerating) {
                                    specificNeeds = if (specificNeeds.isBlank()) {
                                        suggestion
                                    } else if (specificNeeds.contains(suggestion, ignoreCase = true)) {
                                        specificNeeds
                                    } else {
                                        "$specificNeeds, $suggestion"
                                    }
                                }
                            },
                            label = { Text("+ $suggestion", fontSize = 11.sp) }
                        )
                    }
                }

                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .minimumInteractiveComponentSize()
                        .clickable(enabled = !isGenerating) { keepExistingNotes = !keepExistingNotes },
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Checkbox(
                        checked = keepExistingNotes,
                        onCheckedChange = { if (!isGenerating) keepExistingNotes = it },
                        enabled = !isGenerating,
                        modifier = Modifier.testTag("keep_existing_notes_checkbox")
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(
                        text = L(
                            "Conserver mes notes personnelles existantes",
                            "Keep my existing personal notes",
                            "Conservar mis notas personales existentes"
                        ),
                        style = MaterialTheme.typography.bodySmall,
                        fontWeight = FontWeight.Medium
                    )
                }

                if (isGenerating) {
                    Surface(
                        shape = RoundedCornerShape(10.dp),
                        color = MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.55f),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(
                            modifier = Modifier.padding(12.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                CircularProgressIndicator(
                                    modifier = Modifier.size(18.dp),
                                    strokeWidth = 2.dp
                                )
                                Spacer(modifier = Modifier.width(10.dp))
                                Text(
                                    text = progressText ?: L(
                                        "Génération de votre programme sur mesure…",
                                        "Generating your tailored schedule…",
                                        "Generando tu programa a medida…"
                                    ),
                                    style = MaterialTheme.typography.bodySmall,
                                    fontWeight = FontWeight.SemiBold
                                )
                            }
                            LinearProgressIndicator(
                                progress = { progressFraction.coerceIn(0.05f, 1f) },
                                modifier = Modifier.fillMaxWidth()
                            )
                        }
                    }
                }

                if (!errorMessage.isNullOrBlank()) {
                    Surface(
                        shape = RoundedCornerShape(10.dp),
                        color = MaterialTheme.colorScheme.errorContainer,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text(
                            text = errorMessage,
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onErrorContainer,
                            modifier = Modifier.padding(10.dp)
                        )
                    }
                }

                if (!isGenerating) {
                    TextButton(
                        onClick = { onClearUpcoming(keepExistingNotes) },
                        modifier = Modifier
                            .minimumInteractiveComponentSize()
                            .testTag("clear_upcoming_themes_button")
                    ) {
                        Icon(
                            imageVector = Icons.Default.DeleteSweep,
                            contentDescription = null,
                            modifier = Modifier.size(16.dp)
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(
                            text = L(
                                "Vider les semaines à venir",
                                "Clear upcoming weeks",
                                "Vaciar próximas semanas"
                            ),
                            fontSize = 12.sp
                        )
                    }
                }
            }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.End,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    TextButton(
                        onClick = onDismiss,
                        enabled = !isGenerating,
                        modifier = Modifier
                            .minimumInteractiveComponentSize()
                            .testTag("cancel_ai_program_generator_button")
                    ) {
                        Text(L("Fermer", "Close", "Cerrar"))
                    }
                    Spacer(modifier = Modifier.width(8.dp))
                    Button(
                        onClick = {
                            onGenerateProgram(selectedScope, specificNeeds.trim(), keepExistingNotes)
                        },
                        enabled = !isGenerating,
                        modifier = Modifier
                            .minimumInteractiveComponentSize()
                            .testTag("confirm_generate_ai_program_button")
                    ) {
                        if (isGenerating) {
                            CircularProgressIndicator(
                                modifier = Modifier.size(16.dp),
                                strokeWidth = 2.dp,
                                color = MaterialTheme.colorScheme.onPrimary
                            )
                            Spacer(modifier = Modifier.width(8.dp))
                        } else {
                            Icon(
                                imageVector = Icons.Default.AutoAwesome,
                                contentDescription = null,
                                modifier = Modifier.size(16.dp)
                            )
                            Spacer(modifier = Modifier.width(6.dp))
                        }
                        Text(
                            text = if (isGenerating) {
                                L("Génération…", "Generating…", "Generando…")
                            } else {
                                L("Générer avec l'IA", "Generate with AI", "Generar con IA")
                            },
                            fontWeight = FontWeight.Bold
                        )
                    }
                }
            }
        }
    }
}


