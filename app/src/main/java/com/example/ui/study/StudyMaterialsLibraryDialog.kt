package com.example.ui.study

import android.content.Context
import android.content.Intent
import android.net.Uri
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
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
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.LibraryBooks
import androidx.compose.material.icons.automirrored.filled.MenuBook
import androidx.compose.material.icons.filled.Clear
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.ExpandLess
import androidx.compose.material.icons.filled.ExpandMore
import androidx.compose.material.icons.filled.OpenInBrowser
import androidx.compose.material.icons.filled.Search
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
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
import com.example.data.local.StudyCatalogSection
import com.example.data.local.StudyMaterialEntry
import com.example.data.local.StudyMaterialsCatalog
import com.example.data.local.StudyResourceLink
import com.example.data.local.StudyThemeCategory
import com.example.data.local.StudyThemeIdea

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun StudyMaterialsLibraryDialog(
    customEntries: List<StudyMaterialEntry> = emptyList(),
    initialSection: StudyCatalogSection? = null,
    applyButtonLabel: String = "Appliquer à la prochaine séance",
    onDismiss: () -> Unit,
    onApplyTheme: (StudyThemeIdea) -> Unit
) {
    val context = LocalContext.current
    var selectedSection by remember(initialSection) { mutableStateOf(initialSection) }
    var selectedCategory by remember { mutableStateOf<StudyThemeCategory?>(null) }
    var selectedBookCode by remember { mutableStateOf<String?>(null) }
    var searchQuery by remember { mutableStateOf("") }
    var showBooksGuide by remember { mutableStateOf(false) }

    val combinedEntries = remember(customEntries) {
        customEntries + StudyMaterialsCatalog.ALL_ENTRIES
    }

    val filteredEntries = remember(combinedEntries, selectedSection, selectedCategory, selectedBookCode, searchQuery) {
        StudyMaterialsCatalog.filterEntries(
            section = selectedSection,
            themeCategory = selectedCategory,
            bookCode = selectedBookCode,
            query = searchQuery,
            entries = combinedEntries
        )
    }

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false)
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 20.dp),
            contentAlignment = Alignment.Center
        ) {
            Surface(
                shape = RoundedCornerShape(20.dp),
                color = MaterialTheme.colorScheme.surface,
                tonalElevation = 4.dp,
                modifier = Modifier
                    .widthIn(max = 780.dp)
                    .fillMaxWidth()
                    .testTag("study_materials_library_dialog")
            ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(16.dp),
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
                            imageVector = Icons.AutoMirrored.Filled.LibraryBooks,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.size(22.dp)
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Column {
                            Text(
                                text = "Matières & Livres d'étude",
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.Bold
                            )
                            Text(
                                text = "${filteredEntries.size} thèmes · ${StudyMaterialsCatalog.REFERENCE_BOOKS.size} ouvrages & outils · Liens directs",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                    IconButton(onClick = onDismiss) {
                        Icon(Icons.Default.Close, contentDescription = "Fermer")
                    }
                }

                // Encadré repliable : Les livres & outils à examiner + liens directs + méthode ① ② ③
                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.65f),
                    modifier = Modifier
                        .fillMaxWidth()
                        .clickable { showBooksGuide = !showBooksGuide }
                ) {
                    Column(modifier = Modifier.padding(10.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.weight(1f)) {
                                Icon(
                                    imageVector = Icons.AutoMirrored.Filled.MenuBook,
                                    contentDescription = null,
                                    tint = MaterialTheme.colorScheme.primary,
                                    modifier = Modifier.size(16.dp)
                                )
                                Spacer(modifier = Modifier.width(6.dp))
                                Text(
                                    text = "Accès direct aux ${StudyMaterialsCatalog.REFERENCE_BOOKS.size} livres & outils · méthode ①②③",
                                    style = MaterialTheme.typography.labelMedium,
                                    fontWeight = FontWeight.Bold
                                )
                            }
                            Icon(
                                imageVector = if (showBooksGuide) Icons.Default.ExpandLess else Icons.Default.ExpandMore,
                                contentDescription = if (showBooksGuide) "Masquer le guide" else "Afficher le guide"
                            )
                        }

                        AnimatedVisibility(visible = showBooksGuide) {
                            Column(
                                modifier = Modifier
                                    .padding(top = 8.dp)
                                    .heightIn(max = 220.dp)
                                    .verticalScroll(rememberScrollState()),
                                verticalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                Text(
                                    text = StudyMaterialsCatalog.METHOD_OVERVIEW,
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSecondaryContainer
                                )
                                StudyMaterialsCatalog.REFERENCE_BOOKS.forEach { book ->
                                    Surface(
                                        shape = RoundedCornerShape(8.dp),
                                        color = MaterialTheme.colorScheme.surface,
                                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                                        modifier = Modifier.fillMaxWidth()
                                    ) {
                                        Row(
                                            modifier = Modifier.padding(8.dp),
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                                        ) {
                                            Column(modifier = Modifier.weight(1f)) {
                                                Text(
                                                    text = "${book.code} — ${book.title}",
                                                    style = MaterialTheme.typography.labelMedium,
                                                    fontWeight = FontWeight.Bold,
                                                    color = MaterialTheme.colorScheme.primary
                                                )
                                                Text(
                                                    text = "${book.summary} ${book.studyTip}",
                                                    style = MaterialTheme.typography.labelSmall,
                                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                                )
                                            }
                                            if (book.url.isNotBlank()) {
                                                OutlinedButton(
                                                    onClick = { openResourceUrl(context, book.url) },
                                                    shape = RoundedCornerShape(8.dp),
                                                    contentPadding = PaddingValues(horizontal = 8.dp, vertical = 4.dp),
                                                    modifier = Modifier.testTag("open_book_link_${book.code}")
                                                ) {
                                                    Icon(
                                                        imageVector = Icons.Default.OpenInBrowser,
                                                        contentDescription = "Ouvrir ${book.title}",
                                                        modifier = Modifier.size(14.dp)
                                                    )
                                                    Spacer(modifier = Modifier.width(4.dp))
                                                    Text("Ouvrir", fontSize = 11.sp, fontWeight = FontWeight.Bold)
                                                }
                                            }
                                        }
                                    }
                                }
                            }
                        }
                    }
                }

                // Barre de recherche
                OutlinedTextField(
                    value = searchQuery,
                    onValueChange = { searchQuery = it },
                    placeholder = { Text("Rechercher un thème, livre, verset ou difficulté…", fontSize = 13.sp) },
                    leadingIcon = {
                        Icon(Icons.Default.Search, contentDescription = null, modifier = Modifier.size(18.dp))
                    },
                    trailingIcon = {
                        if (searchQuery.isNotEmpty()) {
                            IconButton(onClick = { searchQuery = "" }) {
                                Icon(Icons.Default.Clear, contentDescription = "Effacer", modifier = Modifier.size(18.dp))
                            }
                        }
                    },
                    singleLine = true,
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("materials_library_search_input")
                )

                // Filtres par section du programme
                LazyRow(
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    item(key = "section_all") {
                        FilterChip(
                            selected = selectedSection == null,
                            onClick = { selectedSection = null },
                            label = { Text("Tout (${combinedEntries.size})", fontSize = 11.sp) }
                        )
                    }
                    items(StudyCatalogSection.entries, key = { it.name }) { section ->
                        val count = combinedEntries.count { it.section == section }
                        FilterChip(
                            selected = selectedSection == section,
                            onClick = {
                                selectedSection = if (selectedSection == section) null else section
                            },
                            label = { Text("${section.shortLabel} ($count)", fontSize = 11.sp) }
                        )
                    }
                }

                // Filtres par catégorie thématique
                LazyRow(
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    item(key = "cat_all") {
                        FilterChip(
                            selected = selectedCategory == null,
                            onClick = { selectedCategory = null },
                            label = { Text("Toutes catégories", fontSize = 11.sp) }
                        )
                    }
                    items(StudyThemeCategory.entries, key = { it.name }) { category ->
                        val count = combinedEntries.count { it.resolveThemeCategory() == category }
                        FilterChip(
                            selected = selectedCategory == category,
                            onClick = {
                                selectedCategory = if (selectedCategory == category) null else category
                            },
                            label = { Text("${category.labelFr} ($count)", fontSize = 11.sp) }
                        )
                    }
                }

                // Filtres par livre
                LazyRow(
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    item(key = "book_all") {
                        FilterChip(
                            selected = selectedBookCode == null,
                            onClick = { selectedBookCode = null },
                            label = { Text("Tous les livres", fontSize = 11.sp) }
                        )
                    }
                    items(StudyMaterialsCatalog.REFERENCE_BOOKS, key = { it.code }) { book ->
                        FilterChip(
                            selected = selectedBookCode == book.code,
                            onClick = {
                                selectedBookCode = if (selectedBookCode == book.code) null else book.code
                            },
                            label = { Text(book.code, fontSize = 11.sp) }
                        )
                    }
                }

                // Liste des matières et plans ① ② ③
                LazyColumn(
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(min = 200.dp, max = 420.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    if (filteredEntries.isEmpty()) {
                        item(key = "empty_materials") {
                            Column(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(24.dp),
                                horizontalAlignment = Alignment.CenterHorizontally
                            ) {
                                Text(
                                    text = "Aucune matière ne correspond à ce filtre.",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                                TextButton(onClick = {
                                    selectedSection = null
                                    selectedCategory = null
                                    selectedBookCode = null
                                    searchQuery = ""
                                }) {
                                    Text("Tout afficher")
                                }
                            }
                        }
                    } else {
                        items(filteredEntries, key = { it.id }) { entry ->
                            StudyMaterialEntryCard(
                                entry = entry,
                                applyButtonLabel = applyButtonLabel,
                                onOpenLink = { url -> openResourceUrl(context, url) },
                                onApply = {
                                    onApplyTheme(entry.toStudyThemeIdea())
                                    onDismiss()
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

private fun openResourceUrl(context: Context, url: String) {
    if (url.isBlank()) return
    runCatching {
        context.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(url)))
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun StudyMaterialEntryCard(
    entry: StudyMaterialEntry,
    applyButtonLabel: String,
    onOpenLink: (String) -> Unit,
    onApply: () -> Unit
) {
    val resourceLinks: List<StudyResourceLink> = remember(entry.id) {
        entry.resolveClickableMaterials()
    }

    Card(
        shape = RoundedCornerShape(14.dp),
        colors = CardDefaults.cardColors(
            containerColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.55f)
        ),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
        modifier = Modifier
            .fillMaxWidth()
            .testTag("catalog_entry_card_${entry.id}")
    ) {
        Column(
            modifier = Modifier.padding(12.dp),
            verticalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(6.dp),
                verticalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                Surface(
                    shape = RoundedCornerShape(6.dp),
                    color = MaterialTheme.colorScheme.primaryContainer
                ) {
                    Text(
                        text = if (entry.groupLabel.isNotBlank()) {
                            "${entry.section.shortLabel} · ${entry.groupLabel}"
                        } else {
                            entry.section.shortLabel
                        },
                        modifier = Modifier.padding(horizontal = 7.dp, vertical = 2.dp),
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onPrimaryContainer,
                        fontWeight = FontWeight.SemiBold,
                        fontSize = 10.sp
                    )
                }
                entry.bookTags.forEach { book ->
                    Surface(
                        shape = RoundedCornerShape(6.dp),
                        color = MaterialTheme.colorScheme.tertiaryContainer
                    ) {
                        Text(
                            text = book,
                            modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp),
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onTertiaryContainer,
                            fontWeight = FontWeight.SemiBold,
                            fontSize = 10.sp
                        )
                    }
                }
            }

            Text(
                text = entry.title,
                style = MaterialTheme.typography.titleSmall,
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.onSurface
            )

            Text(
                text = "Matières : ${entry.materials}",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.primary,
                fontWeight = FontWeight.SemiBold
            )

            Surface(
                shape = RoundedCornerShape(10.dp),
                color = MaterialTheme.colorScheme.surface,
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
            ) {
                Text(
                    text = entry.studyPlan,
                    modifier = Modifier.padding(9.dp),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurface
                )
            }

            if (resourceLinks.isNotEmpty()) {
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    resourceLinks.forEachIndexed { idx, link ->
                        OutlinedButton(
                            onClick = { onOpenLink(link.url) },
                            shape = RoundedCornerShape(8.dp),
                            contentPadding = PaddingValues(horizontal = 10.dp, vertical = 4.dp),
                            modifier = Modifier.testTag("catalog_entry_link_${entry.id}_$idx")
                        ) {
                            Icon(
                                imageVector = Icons.Default.OpenInBrowser,
                                contentDescription = link.label,
                                modifier = Modifier.size(14.dp)
                            )
                            Spacer(modifier = Modifier.width(4.dp))
                            Text(
                                text = link.label,
                                fontSize = 11.5.sp,
                                fontWeight = FontWeight.Bold,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }
                }
            }

            Button(
                onClick = onApply,
                shape = RoundedCornerShape(10.dp),
                contentPadding = PaddingValues(horizontal = 12.dp, vertical = 8.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("apply_catalog_entry_${entry.id}")
            ) {
                Text(applyButtonLabel, fontSize = 12.sp, fontWeight = FontWeight.SemiBold)
            }
        }
    }
}
