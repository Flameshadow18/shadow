package com.example.ui.study

import android.content.Context
import android.content.Intent
import android.net.Uri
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
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.LibraryBooks
import androidx.compose.material.icons.automirrored.filled.MenuBook
import androidx.compose.material.icons.automirrored.filled.OpenInNew
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Clear
import androidx.compose.material.icons.filled.DeleteOutline
import androidx.compose.material.icons.filled.DoneAll
import androidx.compose.material.icons.filled.EditNote
import androidx.compose.material.icons.filled.ExpandLess
import androidx.compose.material.icons.filled.ExpandMore
import androidx.compose.material.icons.filled.FamilyRestroom
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material.icons.filled.Lightbulb
import androidx.compose.material.icons.filled.NotificationsActive
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.PictureAsPdf
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Shield
import androidx.compose.material.icons.filled.Tune
import androidx.compose.material.icons.filled.Visibility
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Checkbox
import androidx.compose.material3.CheckboxDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.local.JwReferenceBooksCatalog
import com.example.data.local.StudyMaterialEntry
import com.example.data.local.StudyMaterialsCatalog
import com.example.data.local.StudyResourceLink
import com.example.data.local.StudyThemeCategory
import com.example.data.local.StudyThemeIdea
import com.example.data.local.ThemeMaterialNoteEntity
import com.example.data.local.ThemeMaterialProgressEntity
import com.example.ui.adaptive.desktopPointerHover
import com.example.ui.theme.warmHeaderBackgroundBrush

private val QUICK_SEARCH_KEYWORDS = listOf("Isaïe", "Daniel", "Prière", "Âme", "Famille")

private data class ActiveMaterialNoteTarget(
    val entry: StudyMaterialEntry,
    val materialIndex: Int,
    val link: StudyResourceLink
)

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun StudyThemesSectionScreen(
    customEntries: List<StudyMaterialEntry> = emptyList(),
    onDeleteCustomTheme: (String) -> Unit = {},
    readMaterialKeys: Set<String> = emptySet(),
    readMaterials: List<ThemeMaterialProgressEntity> = emptyList(),
    materialNotes: Map<String, ThemeMaterialNoteEntity> = emptyMap(),
    onToggleMaterialRead: (StudyMaterialEntry, Int, StudyResourceLink) -> Unit = { _, _, _ -> },
    onToggleThemeAllRead: (StudyMaterialEntry, Boolean) -> Unit = { _, _ -> },
    onSaveMaterialNote: (StudyMaterialEntry, Int, StudyResourceLink, String) -> Unit = { _, _, _, _ -> },
    onDeleteMaterialNote: (String) -> Unit = {},
    onOpenDailyReminderSettings: () -> Unit = {},
    onOpenNotesExport: () -> Unit = {},
    onOpenJwOrgAgent: () -> Unit = {},
    onApplyToFamily: (StudyThemeIdea) -> Unit,
    onApplyToPersonal: (StudyThemeIdea) -> Unit,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    var selectedCategoryName by rememberSaveable { mutableStateOf<String?>(null) }
    var onlyFromProvidedLinks by rememberSaveable { mutableStateOf(false) }
    var onlyUnread by rememberSaveable { mutableStateOf(false) }
    var searchQuery by rememberSaveable { mutableStateOf("") }
    var showSourcesPanel by rememberSaveable { mutableStateOf(false) }
    var showThemesControls by rememberSaveable { mutableStateOf(false) }
    var activeNoteTarget by remember { mutableStateOf<ActiveMaterialNoteTarget?>(null) }

    val combinedEntries = remember(customEntries) {
        customEntries + StudyMaterialsCatalog.ALL_ENTRIES
    }

    val selectedCategory = remember(selectedCategoryName) {
        StudyThemeCategory.entries.firstOrNull { it.name == selectedCategoryName }
    }

    val categoryCounts = remember(combinedEntries, onlyFromProvidedLinks, onlyUnread, readMaterialKeys, searchQuery) {
        StudyThemeCategory.entries.associateWith { cat ->
            StudyMaterialsCatalog.filterEntries(
                themeCategory = cat,
                onlyFromProvidedLinks = onlyFromProvidedLinks,
                onlyUnread = onlyUnread,
                readMaterialKeys = readMaterialKeys,
                query = searchQuery,
                entries = combinedEntries
            ).size
        }
    }

    val filteredEntries = remember(combinedEntries, selectedCategory, onlyFromProvidedLinks, onlyUnread, readMaterialKeys, searchQuery) {
        StudyMaterialsCatalog.filterEntries(
            themeCategory = selectedCategory,
            onlyFromProvidedLinks = onlyFromProvidedLinks,
            onlyUnread = onlyUnread,
            readMaterialKeys = readMaterialKeys,
            query = searchQuery,
            entries = combinedEntries
        )
    }

    val groupedByCategory = remember(filteredEntries) {
        StudyThemeCategory.entries.mapNotNull { category ->
            val items = filteredEntries.filter { it.resolveThemeCategory() == category }
            if (items.isEmpty()) null else category to items
        }
    }

    val extractedCount = remember {
        StudyMaterialsCatalog.ALL_ENTRIES.count { StudyMaterialsCatalog.isFromProvidedLinks(it) }
    }

    val globalStats = remember(combinedEntries, readMaterialKeys) {
        StudyMaterialsCatalog.computeGlobalCompletion(
            entries = combinedEntries,
            readMaterialKeys = readMaterialKeys
        )
    }
    val completedThemesCount = remember(combinedEntries, readMaterialKeys) {
        combinedEntries.count { entry ->
            StudyMaterialsCatalog.computeThemeCompletion(entry, readMaterialKeys).isCompleted
        }
    }

    BoxWithConstraints(
        modifier = modifier
            .fillMaxSize()
            .testTag("study_themes_section_screen")
    ) {
        val isWideLayout = maxWidth >= 760.dp

        Column(
            modifier = Modifier
                .fillMaxSize()
                .widthIn(max = 1140.dp)
                .align(Alignment.TopCenter)
        ) {
            val activeThemesBadgeCount = remember(
                selectedCategoryName,
                onlyFromProvidedLinks,
                onlyUnread,
                searchQuery
            ) {
                var count = 0
                if (selectedCategoryName != null) count++
                if (onlyFromProvidedLinks) count++
                if (onlyUnread) count++
                if (searchQuery.isNotBlank()) count++
                count
            }

            // En-tête minimaliste par défaut ; recherche, filtres et outils sont accessibles en 1 clic
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(warmHeaderBackgroundBrush())
                    .padding(horizontal = 14.dp, vertical = 10.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "Thèmes d'étude & Matières",
                            style = MaterialTheme.typography.titleLarge,
                            fontWeight = FontWeight.ExtraBold,
                            color = MaterialTheme.colorScheme.onSurface,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.fillMaxWidth()
                        )
                        Text(
                            text = "${filteredEntries.size} thèmes · Classés par catégories",
                            style = MaterialTheme.typography.labelMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.fillMaxWidth()
                        )
                    }

                    Spacer(modifier = Modifier.width(8.dp))

                    OutlinedButton(
                        onClick = { showThemesControls = !showThemesControls },
                        shape = RoundedCornerShape(12.dp),
                        contentPadding = PaddingValues(horizontal = 10.dp, vertical = 6.dp),
                        border = BorderStroke(
                            1.dp,
                            if (showThemesControls || activeThemesBadgeCount > 0) {
                                MaterialTheme.colorScheme.primary.copy(alpha = 0.65f)
                            } else {
                                MaterialTheme.colorScheme.outlineVariant
                            }
                        ),
                        modifier = Modifier
                            .desktopPointerHover()
                            .testTag("toggle_themes_controls_button")
                    ) {
                        Icon(
                            imageVector = Icons.Default.Tune,
                            contentDescription = if (showThemesControls) "Masquer les filtres et outils" else "Afficher les filtres et outils",
                            tint = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.size(16.dp)
                        )
                        Spacer(modifier = Modifier.width(4.dp))
                        Text(
                            text = if (showThemesControls) {
                                "Masquer"
                            } else if (activeThemesBadgeCount > 0) {
                                "Filtres ($activeThemesBadgeCount)"
                            } else {
                                "Filtres"
                            },
                            fontSize = 12.sp,
                            fontWeight = FontWeight.Bold,
                            maxLines = 1
                        )
                        Spacer(modifier = Modifier.width(2.dp))
                        Icon(
                            imageVector = if (showThemesControls) Icons.Default.ExpandLess else Icons.Default.ExpandMore,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.size(16.dp)
                        )
                    }
                }

                AnimatedVisibility(
                    visible = showThemesControls,
                    enter = fadeIn() + expandVertically(),
                    exit = fadeOut() + shrinkVertically()
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(max = 390.dp)
                            .verticalScroll(rememberScrollState())
                            .testTag("themes_controls_panel"),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Surface(
                            shape = RoundedCornerShape(10.dp),
                            color = MaterialTheme.colorScheme.secondaryContainer,
                            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                            modifier = Modifier
                                .minimumInteractiveComponentSize()
                                .desktopPointerHover()
                                .clickable { onOpenDailyReminderSettings() }
                                .testTag("themes_open_daily_reminder_button")
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(4.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Default.NotificationsActive,
                                    contentDescription = "Rappel quotidien d'étude biblique",
                                    tint = MaterialTheme.colorScheme.onSecondaryContainer,
                                    modifier = Modifier.size(16.dp)
                                )
                                Text(
                                    text = "Rappel",
                                    style = MaterialTheme.typography.labelMedium,
                                    fontWeight = FontWeight.Bold,
                                    color = MaterialTheme.colorScheme.onSecondaryContainer
                                )
                            }
                        }
                        Surface(
                            shape = RoundedCornerShape(10.dp),
                            color = MaterialTheme.colorScheme.primaryContainer,
                            border = BorderStroke(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.4f)),
                            modifier = Modifier
                                .minimumInteractiveComponentSize()
                                .desktopPointerHover()
                                .clickable { onOpenJwOrgAgent() }
                                .testTag("themes_open_jw_agent_button")
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(4.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Default.AutoAwesome,
                                    contentDescription = "Agent jw.org",
                                    tint = MaterialTheme.colorScheme.primary,
                                    modifier = Modifier.size(16.dp)
                                )
                                Text(
                                    text = "Agent jw.org",
                                    style = MaterialTheme.typography.labelMedium,
                                    fontWeight = FontWeight.Bold,
                                    color = MaterialTheme.colorScheme.onPrimaryContainer
                                )
                            }
                        }
                        Surface(
                            shape = RoundedCornerShape(10.dp),
                            color = MaterialTheme.colorScheme.tertiaryContainer,
                            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                            modifier = Modifier
                                .minimumInteractiveComponentSize()
                                .desktopPointerHover()
                                .clickable { onOpenNotesExport() }
                                .testTag("themes_open_export_notes_button")
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(4.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Default.PictureAsPdf,
                                    contentDescription = "Exporter toutes les notes en texte ou PDF",
                                    tint = MaterialTheme.colorScheme.onTertiaryContainer,
                                    modifier = Modifier.size(16.dp)
                                )
                                Text(
                                    text = if (materialNotes.isNotEmpty()) {
                                        "Exporter (${materialNotes.size})"
                                    } else {
                                        "Exporter"
                                    },
                                    style = MaterialTheme.typography.labelMedium,
                                    fontWeight = FontWeight.Bold,
                                    color = MaterialTheme.colorScheme.onTertiaryContainer
                                )
                            }
                        }
                        Surface(
                            shape = RoundedCornerShape(10.dp),
                            color = MaterialTheme.colorScheme.primaryContainer,
                            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                            modifier = Modifier
                                .minimumInteractiveComponentSize()
                                .desktopPointerHover()
                                .clickable { showSourcesPanel = !showSourcesPanel }
                                .testTag("toggle_sources_links_panel")
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(4.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.AutoMirrored.Filled.MenuBook,
                                    contentDescription = "Livres sources",
                                    tint = MaterialTheme.colorScheme.onPrimaryContainer,
                                    modifier = Modifier.size(16.dp)
                                )
                                Text(
                                    text = "6 sources",
                                    style = MaterialTheme.typography.labelMedium,
                                    fontWeight = FontWeight.Bold,
                                    color = MaterialTheme.colorScheme.onPrimaryContainer
                                )
                                Icon(
                                    imageVector = if (showSourcesPanel) Icons.Default.ExpandLess else Icons.Default.ExpandMore,
                                    contentDescription = null,
                                    tint = MaterialTheme.colorScheme.onPrimaryContainer,
                                    modifier = Modifier.size(16.dp)
                                )
                            }
                        }
                    }

                AnimatedVisibility(visible = showSourcesPanel) {
                    Surface(
                        shape = RoundedCornerShape(14.dp),
                        color = MaterialTheme.colorScheme.surface,
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(
                            modifier = Modifier.padding(10.dp),
                            verticalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Text(
                                text = "Ouvrages et outils sources (accès direct jw.org / WOL)",
                                style = MaterialTheme.typography.labelMedium,
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.primary
                            )
                            FlowRow(
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                                verticalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                JwReferenceBooksCatalog.EXTRA_REFERENCE_BOOKS.forEach { book ->
                                    OutlinedButton(
                                        onClick = { openThemeSourceUrl(context, book.url) },
                                        shape = RoundedCornerShape(10.dp),
                                        contentPadding = PaddingValues(horizontal = 10.dp, vertical = 6.dp),
                                        modifier = Modifier
                                            .desktopPointerHover()
                                            .testTag("source_book_button_${book.code}")
                                    ) {
                                        Icon(
                                            imageVector = Icons.AutoMirrored.Filled.OpenInNew,
                                            contentDescription = "Ouvrir ${book.title}",
                                            modifier = Modifier.size(14.dp)
                                        )
                                        Spacer(modifier = Modifier.width(6.dp))
                                        Text(
                                            text = book.code,
                                            fontSize = 12.sp,
                                            fontWeight = FontWeight.Bold
                                        )
                                    }
                                }
                            }
                        }
                    }
                }

                // Barre de recherche par mots-clés ou par titre
                OutlinedTextField(
                    value = searchQuery,
                    onValueChange = { searchQuery = it },
                    placeholder = {
                        Text(
                            "Filtrer par titre, mot-clé ou matière (ex : Daniel, âme, prière…)",
                            fontSize = 13.sp,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    },
                    leadingIcon = {
                        Icon(
                            imageVector = Icons.Default.Search,
                            contentDescription = "Rechercher un thème",
                            modifier = Modifier.size(18.dp)
                        )
                    },
                    trailingIcon = {
                        if (searchQuery.isNotEmpty()) {
                            IconButton(
                                onClick = { searchQuery = "" },
                                modifier = Modifier.testTag("themes_section_search_clear")
                            ) {
                                Icon(
                                    imageVector = Icons.Default.Clear,
                                    contentDescription = "Effacer la recherche",
                                    modifier = Modifier.size(18.dp)
                                )
                            }
                        }
                    },
                    singleLine = true,
                    shape = RoundedCornerShape(14.dp),
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedContainerColor = MaterialTheme.colorScheme.surface,
                        unfocusedContainerColor = MaterialTheme.colorScheme.surface,
                        focusedBorderColor = MaterialTheme.colorScheme.primary,
                        unfocusedBorderColor = MaterialTheme.colorScheme.outlineVariant
                    ),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("themes_section_search_input")
                )

                // Suggestions de mots-clés rapides ou compteur de résultats
                if (searchQuery.isBlank()) {
                    LazyRow(
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier.testTag("themes_quick_keywords_row")
                    ) {
                        items(QUICK_SEARCH_KEYWORDS, key = { it }) { keyword ->
                            Surface(
                                shape = RoundedCornerShape(999.dp),
                                color = MaterialTheme.colorScheme.surface,
                                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                                modifier = Modifier
                                    .desktopPointerHover()
                                    .clickable { searchQuery = keyword }
                                    .testTag("quick_keyword_chip_$keyword")
                            ) {
                                Text(
                                    text = "#$keyword",
                                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp),
                                    style = MaterialTheme.typography.labelSmall,
                                    fontWeight = FontWeight.SemiBold,
                                    color = MaterialTheme.colorScheme.primary
                                )
                            }
                        }
                    }
                } else {
                    Text(
                        text = "${filteredEntries.size} thème(s) trouvé(s) pour « $searchQuery »",
                        style = MaterialTheme.typography.labelMedium,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.testTag("themes_search_results_count")
                    )
                }

                // Filtres source & suivi de lecture
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    FilterChip(
                        selected = !onlyFromProvidedLinks,
                        onClick = { onlyFromProvidedLinks = false },
                        leadingIcon = {
                            Icon(
                                imageVector = Icons.AutoMirrored.Filled.LibraryBooks,
                                contentDescription = null,
                                modifier = Modifier.size(15.dp)
                            )
                        },
                        label = {
                            Text(
                                "Tous (${combinedEntries.size})",
                                fontSize = 11.5.sp,
                                fontWeight = FontWeight.SemiBold
                            )
                        },
                        modifier = Modifier
                            .desktopPointerHover()
                            .testTag("filter_all_organized_themes")
                    )
                    FilterChip(
                        selected = onlyFromProvidedLinks,
                        onClick = { onlyFromProvidedLinks = !onlyFromProvidedLinks },
                        leadingIcon = {
                            Icon(
                                imageVector = Icons.Default.AutoAwesome,
                                contentDescription = null,
                                modifier = Modifier.size(15.dp)
                            )
                        },
                        label = {
                            Text(
                                "6 liens ($extractedCount)",
                                fontSize = 11.5.sp,
                                fontWeight = FontWeight.SemiBold
                            )
                        },
                        modifier = Modifier
                            .desktopPointerHover()
                            .testTag("filter_extracted_links_only")
                    )
                    FilterChip(
                        selected = onlyUnread,
                        onClick = { onlyUnread = !onlyUnread },
                        leadingIcon = {
                            Icon(
                                imageVector = Icons.Default.CheckCircle,
                                contentDescription = null,
                                modifier = Modifier.size(15.dp)
                            )
                        },
                        label = {
                            Text(
                                "Non lus",
                                fontSize = 11.5.sp,
                                fontWeight = FontWeight.SemiBold
                            )
                        },
                        modifier = Modifier
                            .desktopPointerHover()
                            .testTag("filter_unread_themes_only")
                    )
                }

                // Filtre par catégories thématiques
                LazyRow(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    modifier = Modifier.testTag("themes_category_filter_row")
                ) {
                    item(key = "cat_all") {
                        val total = categoryCounts.values.sum()
                        FilterChip(
                            selected = selectedCategory == null,
                            onClick = { selectedCategoryName = null },
                            label = {
                                Text(
                                    "Toutes ($total)",
                                    fontSize = 12.sp,
                                    fontWeight = FontWeight.SemiBold
                                )
                            },
                            colors = FilterChipDefaults.filterChipColors(
                                selectedContainerColor = MaterialTheme.colorScheme.primary,
                                selectedLabelColor = MaterialTheme.colorScheme.onPrimary
                            ),
                            modifier = Modifier
                                .desktopPointerHover()
                                .testTag("theme_category_chip_ALL")
                        )
                    }
                    items(StudyThemeCategory.entries, key = { it.name }) { category ->
                        val count = categoryCounts[category] ?: 0
                        FilterChip(
                            selected = selectedCategory == category,
                            onClick = {
                                selectedCategoryName = if (selectedCategory == category) null else category.name
                            },
                            leadingIcon = {
                                Icon(
                                    imageVector = categoryIcon(category),
                                    contentDescription = null,
                                    modifier = Modifier.size(15.dp)
                                )
                            },
                            label = {
                                Text(
                                    "${category.labelFr} ($count)",
                                    fontSize = 12.sp,
                                    fontWeight = FontWeight.SemiBold
                                )
                            },
                            colors = FilterChipDefaults.filterChipColors(
                                selectedContainerColor = MaterialTheme.colorScheme.primary,
                                selectedLabelColor = MaterialTheme.colorScheme.onPrimary
                            ),
                            modifier = Modifier
                                .desktopPointerHover()
                                .testTag("theme_category_chip_${category.name}")
                        )
                    }
                }
                    }
                }
            }

            HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)

            // Contenu : liste groupée par catégorie
            if (groupedByCategory.isEmpty()) {
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(24.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Card(
                        shape = RoundedCornerShape(18.dp),
                        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
                    ) {
                        Column(
                            modifier = Modifier.padding(24.dp),
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Default.Search,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.primary,
                                modifier = Modifier.size(34.dp)
                            )
                            Text(
                                text = "Aucun thème ne correspond à votre recherche.",
                                style = MaterialTheme.typography.titleSmall,
                                fontWeight = FontWeight.Bold
                            )
                            TextButton(onClick = {
                                selectedCategoryName = null
                                onlyFromProvidedLinks = false
                                onlyUnread = false
                                searchQuery = ""
                            }) {
                                Text("Réinitialiser les filtres")
                            }
                        }
                    }
                }
            } else {
                LazyColumn(
                    modifier = Modifier
                        .fillMaxSize()
                        .testTag("themes_section_list"),
                    contentPadding = PaddingValues(horizontal = 16.dp, vertical = 14.dp),
                    verticalArrangement = Arrangement.spacedBy(16.dp)
                ) {
                    item(key = "global_progress_summary") {
                        ThemesGlobalProgressCard(
                            stats = globalStats,
                            completedThemesCount = completedThemesCount,
                            totalThemesCount = combinedEntries.size
                        )
                    }

                    item(key = "weekly_study_regularity_dashboard") {
                        WeeklyStudyDashboardCard(
                            readMaterials = readMaterials
                        )
                    }

                    groupedByCategory.forEach { (category, entries) ->
                        item(key = "header_${category.name}") {
                            CategorySectionHeader(
                                category = category,
                                count = entries.size
                            )
                        }

                        if (isWideLayout) {
                            val chunkedRows = entries.chunked(2)
                            items(
                                items = chunkedRows,
                                key = { row -> "row_${category.name}_${row.first().id}" }
                            ) { pair ->
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                                ) {
                                    pair.forEach { entry ->
                                        ThemeWithClickableMaterialsCard(
                                            entry = entry,
                                            isFromLinks = StudyMaterialsCatalog.isFromProvidedLinks(entry),
                                            readMaterialKeys = readMaterialKeys,
                                            materialNotes = materialNotes,
                                            onToggleMaterialRead = { idx, link ->
                                                onToggleMaterialRead(entry, idx, link)
                                            },
                                            onToggleThemeAllRead = { markRead ->
                                                onToggleThemeAllRead(entry, markRead)
                                            },
                                            onTakeMaterialNote = { idx, link ->
                                                activeNoteTarget = ActiveMaterialNoteTarget(entry, idx, link)
                                            },
                                            onOpenMaterialLink = { url -> openThemeSourceUrl(context, url) },
                                            onApplyToFamily = { onApplyToFamily(entry.toStudyThemeIdea()) },
                                            onApplyToPersonal = { onApplyToPersonal(entry.toStudyThemeIdea()) },
                                            onDeleteCustom = if (entry.isUserAdded) {
                                                { onDeleteCustomTheme(entry.id) }
                                            } else null,
                                            modifier = Modifier.weight(1f)
                                        )
                                    }
                                    if (pair.size == 1) {
                                        Spacer(modifier = Modifier.weight(1f))
                                    }
                                }
                            }
                        } else {
                            items(
                                items = entries,
                                key = { entry -> entry.id }
                            ) { entry ->
                                ThemeWithClickableMaterialsCard(
                                    entry = entry,
                                    isFromLinks = StudyMaterialsCatalog.isFromProvidedLinks(entry),
                                    readMaterialKeys = readMaterialKeys,
                                    materialNotes = materialNotes,
                                    onToggleMaterialRead = { idx, link ->
                                        onToggleMaterialRead(entry, idx, link)
                                    },
                                    onToggleThemeAllRead = { markRead ->
                                        onToggleThemeAllRead(entry, markRead)
                                    },
                                    onTakeMaterialNote = { idx, link ->
                                        activeNoteTarget = ActiveMaterialNoteTarget(entry, idx, link)
                                    },
                                    onOpenMaterialLink = { url -> openThemeSourceUrl(context, url) },
                                    onApplyToFamily = { onApplyToFamily(entry.toStudyThemeIdea()) },
                                    onApplyToPersonal = { onApplyToPersonal(entry.toStudyThemeIdea()) },
                                    onDeleteCustom = if (entry.isUserAdded) {
                                        { onDeleteCustomTheme(entry.id) }
                                    } else null,
                                    modifier = Modifier.fillMaxWidth()
                                )
                            }
                        }
                    }
                }
            }
        }

        activeNoteTarget?.let { target ->
            val key = StudyMaterialsCatalog.materialProgressKey(target.entry.id, target.materialIndex)
            ThemeMaterialNoteDialog(
                entry = target.entry,
                materialIndex = target.materialIndex,
                link = target.link,
                existingNote = materialNotes[key],
                onSave = { content ->
                    onSaveMaterialNote(target.entry, target.materialIndex, target.link, content)
                    activeNoteTarget = null
                },
                onDelete = {
                    onDeleteMaterialNote(key)
                    activeNoteTarget = null
                },
                onDismiss = { activeNoteTarget = null }
            )
        }
    }
}

@Composable
private fun ThemesGlobalProgressCard(
    stats: StudyMaterialsCatalog.ThemeCompletionStats,
    completedThemesCount: Int,
    totalThemesCount: Int
) {
    Surface(
        shape = RoundedCornerShape(16.dp),
        color = MaterialTheme.colorScheme.surface,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
        shadowElevation = 2.dp,
        modifier = Modifier
            .fillMaxWidth()
            .testTag("themes_global_progress_card")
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
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Icon(
                        imageVector = Icons.Default.DoneAll,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.tertiary,
                        modifier = Modifier.size(20.dp)
                    )
                    Column {
                        Text(
                            text = "Suivi de lecture des matières",
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                        Text(
                            text = "${stats.readMaterials} / ${stats.totalMaterials} matières lues · $completedThemesCount / $totalThemesCount thèmes terminés",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
                Surface(
                    shape = RoundedCornerShape(999.dp),
                    color = if (stats.isCompleted) MaterialTheme.colorScheme.tertiaryContainer else MaterialTheme.colorScheme.primaryContainer
                ) {
                    Text(
                        text = "${stats.progressPercent}%",
                        style = MaterialTheme.typography.labelMedium,
                        fontWeight = FontWeight.ExtraBold,
                        color = if (stats.isCompleted) MaterialTheme.colorScheme.onTertiaryContainer else MaterialTheme.colorScheme.onPrimaryContainer,
                        modifier = Modifier
                            .padding(horizontal = 10.dp, vertical = 4.dp)
                            .testTag("themes_global_progress_percent")
                    )
                }
            }
            LinearProgressIndicator(
                progress = { stats.progressFraction },
                color = MaterialTheme.colorScheme.tertiary,
                trackColor = MaterialTheme.colorScheme.surfaceVariant,
                modifier = Modifier
                    .fillMaxWidth()
                    .height(8.dp)
                    .clip(RoundedCornerShape(999.dp))
                    .testTag("themes_global_progress_bar")
            )
        }
    }
}

@Composable
private fun CategorySectionHeader(
    category: StudyThemeCategory,
    count: Int
) {
    Surface(
        shape = RoundedCornerShape(14.dp),
        color = MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.72f),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
        modifier = Modifier
            .fillMaxWidth()
            .testTag("category_header_${category.name}")
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Surface(
                shape = RoundedCornerShape(10.dp),
                color = MaterialTheme.colorScheme.primary,
                modifier = Modifier.size(34.dp)
            ) {
                Box(contentAlignment = Alignment.Center) {
                    Icon(
                        imageVector = categoryIcon(category),
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.onPrimary,
                        modifier = Modifier.size(19.dp)
                    )
                }
            }
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = category.labelFr,
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.ExtraBold,
                    color = MaterialTheme.colorScheme.onSurface
                )
                Text(
                    text = category.subtitleFr,
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
            Surface(
                shape = RoundedCornerShape(999.dp),
                color = MaterialTheme.colorScheme.surface,
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
            ) {
                Text(
                    text = "$count thèmes",
                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
                    style = MaterialTheme.typography.labelSmall,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.primary
                )
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun ThemeWithClickableMaterialsCard(
    entry: StudyMaterialEntry,
    isFromLinks: Boolean,
    readMaterialKeys: Set<String>,
    materialNotes: Map<String, ThemeMaterialNoteEntity>,
    onToggleMaterialRead: (Int, StudyResourceLink) -> Unit,
    onToggleThemeAllRead: (Boolean) -> Unit,
    onTakeMaterialNote: (Int, StudyResourceLink) -> Unit,
    onOpenMaterialLink: (String) -> Unit,
    onApplyToFamily: () -> Unit,
    onApplyToPersonal: () -> Unit,
    onDeleteCustom: (() -> Unit)? = null,
    modifier: Modifier = Modifier
) {
    val clickableMaterials: List<StudyResourceLink> = remember(entry.id) {
        entry.resolveClickableMaterials()
    }
    val completionStats = remember(entry.id, readMaterialKeys) {
        StudyMaterialsCatalog.computeThemeCompletion(entry, readMaterialKeys)
    }

    Card(
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(
            containerColor = MaterialTheme.colorScheme.surface
        ),
        border = BorderStroke(
            width = if (completionStats.isCompleted) 1.5.dp else 1.dp,
            color = if (completionStats.isCompleted) MaterialTheme.colorScheme.tertiary.copy(alpha = 0.7f) else MaterialTheme.colorScheme.outlineVariant
        ),
        elevation = CardDefaults.cardElevation(defaultElevation = 2.dp),
        modifier = modifier.testTag("theme_section_card_${entry.id}")
    ) {
        Column(
            modifier = Modifier.padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.Top
            ) {
                // Badges de catégorie, source et livres
                FlowRow(
                    modifier = Modifier.weight(1f),
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    Surface(
                        shape = RoundedCornerShape(6.dp),
                        color = MaterialTheme.colorScheme.primaryContainer
                    ) {
                        Text(
                            text = entry.groupLabel.ifBlank { entry.section.shortLabel },
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp),
                            style = MaterialTheme.typography.labelSmall,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.onPrimaryContainer,
                            fontSize = 10.5.sp
                        )
                    }
                    if (entry.isUserAdded) {
                        Surface(
                            shape = RoundedCornerShape(6.dp),
                            color = MaterialTheme.colorScheme.secondaryContainer,
                            modifier = Modifier.testTag("custom_theme_badge_${entry.id}")
                        ) {
                            Text(
                                text = "Ajouté",
                                modifier = Modifier.padding(horizontal = 7.dp, vertical = 3.dp),
                                style = MaterialTheme.typography.labelSmall,
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.onSecondaryContainer,
                                fontSize = 10.5.sp
                            )
                        }
                    }
                    if (isFromLinks) {
                        Surface(
                            shape = RoundedCornerShape(6.dp),
                            color = MaterialTheme.colorScheme.tertiaryContainer
                        ) {
                            Text(
                                text = "Extrait des liens",
                                modifier = Modifier.padding(horizontal = 7.dp, vertical = 3.dp),
                                style = MaterialTheme.typography.labelSmall,
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.onTertiaryContainer,
                                fontSize = 10.5.sp
                            )
                        }
                    }
                    entry.bookTags.forEach { tag ->
                        Surface(
                            shape = RoundedCornerShape(6.dp),
                            color = MaterialTheme.colorScheme.surfaceVariant
                        ) {
                            Text(
                                text = tag,
                                modifier = Modifier.padding(horizontal = 7.dp, vertical = 3.dp),
                                style = MaterialTheme.typography.labelSmall,
                                fontWeight = FontWeight.SemiBold,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                fontSize = 10.5.sp
                            )
                        }
                    }
                }
                if (onDeleteCustom != null) {
                    IconButton(
                        onClick = onDeleteCustom,
                        modifier = Modifier
                            .size(32.dp)
                            .desktopPointerHover()
                            .testTag("delete_custom_theme_${entry.id}")
                    ) {
                        Icon(
                            imageVector = Icons.Default.DeleteOutline,
                            contentDescription = "Retirer ce thème ajouté",
                            tint = MaterialTheme.colorScheme.error,
                            modifier = Modifier.size(18.dp)
                        )
                    }
                }
            }

            // Titre du thème
            Text(
                text = entry.title,
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.ExtraBold,
                color = MaterialTheme.colorScheme.onSurface
            )

            // Résumé des matières
            Text(
                text = entry.materials,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )

            // Barre de progression par thème + action tout cocher/décocher
            Surface(
                shape = RoundedCornerShape(10.dp),
                color = if (completionStats.isCompleted) {
                    MaterialTheme.colorScheme.tertiaryContainer.copy(alpha = 0.45f)
                } else {
                    MaterialTheme.colorScheme.surfaceContainerLow
                },
                border = BorderStroke(
                    1.dp,
                    if (completionStats.isCompleted) {
                        MaterialTheme.colorScheme.tertiary.copy(alpha = 0.5f)
                    } else {
                        MaterialTheme.colorScheme.outlineVariant
                    }
                )
            ) {
                Column(
                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 8.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = if (completionStats.isCompleted) {
                                "Terminé (${completionStats.readMaterials}/${completionStats.totalMaterials} · 100%)"
                            } else {
                                "${completionStats.readMaterials} / ${completionStats.totalMaterials} lues · ${completionStats.progressPercent}%"
                            },
                            style = MaterialTheme.typography.labelMedium,
                            fontWeight = FontWeight.Bold,
                            color = if (completionStats.isCompleted) {
                                MaterialTheme.colorScheme.tertiary
                            } else {
                                MaterialTheme.colorScheme.onSurface
                            },
                            modifier = Modifier.testTag("theme_progress_text_${entry.id}")
                        )
                        TextButton(
                            onClick = { onToggleThemeAllRead(!completionStats.isCompleted) },
                            contentPadding = PaddingValues(horizontal = 8.dp, vertical = 2.dp),
                            modifier = Modifier
                                .minimumInteractiveComponentSize()
                                .desktopPointerHover()
                                .testTag("toggle_theme_complete_${entry.id}")
                        ) {
                            Text(
                                text = if (completionStats.isCompleted) "Décocher" else "Tout cocher",
                                style = MaterialTheme.typography.labelSmall,
                                fontWeight = FontWeight.Bold
                            )
                        }
                    }
                    LinearProgressIndicator(
                        progress = { completionStats.progressFraction },
                        color = MaterialTheme.colorScheme.tertiary,
                        trackColor = MaterialTheme.colorScheme.surfaceVariant,
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(6.dp)
                            .clip(RoundedCornerShape(999.dp))
                            .testTag("theme_progress_bar_${entry.id}")
                    )
                }
            }

            // Liste cliquable des matières ouvrant les articles sources + case à cocher « lue »
            Surface(
                shape = RoundedCornerShape(12.dp),
                color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.55f),
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
            ) {
                Column(
                    modifier = Modifier.padding(10.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Text(
                        text = "Matières à examiner (cocher comme lue ou ouvrir l'article) :",
                        style = MaterialTheme.typography.labelSmall,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.primary
                    )
                    clickableMaterials.forEachIndexed { idx, link ->
                        val materialKey = StudyMaterialsCatalog.materialProgressKey(entry.id, idx)
                        val isRead = readMaterialKeys.contains(materialKey)
                        val existingNote = materialNotes[materialKey]
                        val hasNote = existingNote != null && existingNote.noteContent.isNotBlank()

                        Surface(
                            shape = RoundedCornerShape(9.dp),
                            color = if (isRead) {
                                MaterialTheme.colorScheme.tertiaryContainer.copy(alpha = 0.42f)
                            } else {
                                MaterialTheme.colorScheme.surface
                            },
                            border = BorderStroke(
                                1.dp,
                                if (isRead) {
                                    MaterialTheme.colorScheme.tertiary.copy(alpha = 0.55f)
                                } else {
                                    MaterialTheme.colorScheme.primary.copy(alpha = 0.35f)
                                }
                            ),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Column(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(bottom = 6.dp)
                            ) {
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(end = 10.dp, top = 4.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                                ) {
                                    Checkbox(
                                        checked = isRead,
                                        onCheckedChange = { onToggleMaterialRead(idx, link) },
                                        colors = CheckboxDefaults.colors(
                                            checkedColor = MaterialTheme.colorScheme.tertiary
                                        ),
                                        modifier = Modifier
                                            .minimumInteractiveComponentSize()
                                            .desktopPointerHover()
                                            .testTag("theme_material_checkbox_${entry.id}_$idx")
                                    )
                                    Row(
                                        modifier = Modifier
                                            .weight(1f)
                                            .minimumInteractiveComponentSize()
                                            .desktopPointerHover()
                                            .clickable { onOpenMaterialLink(link.url) }
                                            .padding(vertical = 4.dp)
                                            .testTag("theme_material_link_${entry.id}_$idx"),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                                    ) {
                                        Icon(
                                            imageVector = Icons.AutoMirrored.Filled.OpenInNew,
                                            contentDescription = "Ouvrir ${link.label}",
                                            tint = if (isRead) MaterialTheme.colorScheme.tertiary else MaterialTheme.colorScheme.primary,
                                            modifier = Modifier.size(16.dp)
                                        )
                                        Text(
                                            text = link.label,
                                            style = MaterialTheme.typography.bodySmall,
                                            fontWeight = FontWeight.SemiBold,
                                            textDecoration = if (isRead) TextDecoration.LineThrough else TextDecoration.None,
                                            color = if (isRead) MaterialTheme.colorScheme.onSurfaceVariant else MaterialTheme.colorScheme.primary,
                                            modifier = Modifier.weight(1f),
                                            maxLines = 2,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                        if (isRead) {
                                            Surface(
                                                shape = RoundedCornerShape(6.dp),
                                                color = MaterialTheme.colorScheme.tertiaryContainer
                                            ) {
                                                Text(
                                                    text = "Lue",
                                                    modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp),
                                                    style = MaterialTheme.typography.labelSmall,
                                                    fontWeight = FontWeight.Bold,
                                                    color = MaterialTheme.colorScheme.onTertiaryContainer,
                                                    fontSize = 10.sp
                                                )
                                            }
                                        }
                                    }
                                }

                                if (hasNote && existingNote != null) {
                                    Surface(
                                        shape = RoundedCornerShape(8.dp),
                                        color = MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.48f),
                                        border = BorderStroke(
                                            1.dp,
                                            MaterialTheme.colorScheme.secondary.copy(alpha = 0.45f)
                                        ),
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .padding(horizontal = 10.dp, vertical = 4.dp)
                                            .desktopPointerHover()
                                            .clickable { onTakeMaterialNote(idx, link) }
                                            .testTag("theme_material_note_card_${entry.id}_$idx")
                                    ) {
                                        Column(
                                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 7.dp),
                                            verticalArrangement = Arrangement.spacedBy(2.dp)
                                        ) {
                                            Text(
                                                text = "Réflexion personnelle :",
                                                style = MaterialTheme.typography.labelSmall,
                                                fontWeight = FontWeight.Bold,
                                                color = MaterialTheme.colorScheme.secondary
                                            )
                                            Text(
                                                text = existingNote.noteContent,
                                                style = MaterialTheme.typography.bodySmall,
                                                color = MaterialTheme.colorScheme.onSurface,
                                                modifier = Modifier.testTag("theme_material_note_text_${entry.id}_$idx")
                                            )
                                        }
                                    }
                                }

                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(horizontal = 10.dp),
                                    horizontalArrangement = Arrangement.Start
                                ) {
                                    OutlinedButton(
                                        onClick = { onTakeMaterialNote(idx, link) },
                                        shape = RoundedCornerShape(8.dp),
                                        contentPadding = PaddingValues(horizontal = 10.dp, vertical = 4.dp),
                                        border = BorderStroke(
                                            1.dp,
                                            if (hasNote) {
                                                MaterialTheme.colorScheme.secondary.copy(alpha = 0.7f)
                                            } else {
                                                MaterialTheme.colorScheme.outlineVariant
                                            }
                                        ),
                                        colors = ButtonDefaults.outlinedButtonColors(
                                            contentColor = if (hasNote) {
                                                MaterialTheme.colorScheme.secondary
                                            } else {
                                                MaterialTheme.colorScheme.onSurfaceVariant
                                            }
                                        ),
                                        modifier = Modifier
                                            .minimumInteractiveComponentSize()
                                            .desktopPointerHover()
                                            .testTag("take_note_button_${entry.id}_$idx")
                                    ) {
                                        Icon(
                                            imageVector = Icons.Default.EditNote,
                                            contentDescription = "Prendre une note pour ${link.label}",
                                            modifier = Modifier.size(16.dp)
                                        )
                                        Spacer(modifier = Modifier.width(6.dp))
                                        Text(
                                            text = if (hasNote) "Modifier la note" else "Prendre une note",
                                            style = MaterialTheme.typography.labelSmall,
                                            fontWeight = FontWeight.Bold
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }

            // Plan ① Lire · ② Examiner · ③ Appliquer
            Surface(
                shape = RoundedCornerShape(10.dp),
                color = MaterialTheme.colorScheme.surfaceContainerLow,
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.7f))
            ) {
                Text(
                    text = entry.studyPlan,
                    modifier = Modifier.padding(10.dp),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurface
                )
            }

            // Actions d'application directe au programme Culte familial ou Étude personnelle
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Button(
                    onClick = onApplyToFamily,
                    shape = RoundedCornerShape(10.dp),
                    contentPadding = PaddingValues(horizontal = 10.dp, vertical = 8.dp),
                    modifier = Modifier
                        .weight(1f)
                        .minimumInteractiveComponentSize()
                        .desktopPointerHover()
                        .testTag("apply_theme_family_${entry.id}")
                ) {
                    Icon(
                        imageVector = Icons.Default.FamilyRestroom,
                        contentDescription = null,
                        modifier = Modifier.size(15.dp)
                    )
                    Spacer(modifier = Modifier.width(5.dp))
                    Text(
                        text = "Culte familial",
                        fontSize = 11.5.sp,
                        fontWeight = FontWeight.Bold,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
                OutlinedButton(
                    onClick = onApplyToPersonal,
                    shape = RoundedCornerShape(10.dp),
                    contentPadding = PaddingValues(horizontal = 10.dp, vertical = 8.dp),
                    colors = ButtonDefaults.outlinedButtonColors(
                        contentColor = MaterialTheme.colorScheme.primary
                    ),
                    modifier = Modifier
                        .weight(1f)
                        .minimumInteractiveComponentSize()
                        .desktopPointerHover()
                        .testTag("apply_theme_personal_${entry.id}")
                ) {
                    Icon(
                        imageVector = Icons.Default.Person,
                        contentDescription = null,
                        modifier = Modifier.size(15.dp)
                    )
                    Spacer(modifier = Modifier.width(5.dp))
                    Text(
                        text = "Étude perso",
                        fontSize = 11.5.sp,
                        fontWeight = FontWeight.Bold,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }
        }
    }
}

private fun categoryIcon(category: StudyThemeCategory): ImageVector = when (category) {
    StudyThemeCategory.PROPHETIES -> Icons.Default.Visibility
    StudyThemeCategory.ETUDE_DE_DIEU -> Icons.Default.Lightbulb
    StudyThemeCategory.RECHERCHE_DE_VERITE -> Icons.AutoMirrored.Filled.MenuBook
    StudyThemeCategory.VIE_DE_FAMILLE -> Icons.Default.Favorite
    StudyThemeCategory.VIE_CHRETIENNE_ET_EPREUVES -> Icons.Default.Shield
}

private fun openThemeSourceUrl(context: Context, url: String) {
    if (url.isBlank()) return
    runCatching {
        context.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(url)))
    }
}
