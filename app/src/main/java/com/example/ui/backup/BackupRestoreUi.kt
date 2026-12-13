package com.example.ui.backup

import android.content.Context
import android.os.Handler
import android.os.Looper
import android.widget.Toast
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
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
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Backup
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.DeleteOutline
import androidx.compose.material.icons.filled.Download
import androidx.compose.material.icons.filled.FileOpen
import androidx.compose.material.icons.filled.History
import androidx.compose.material.icons.filled.Restore
import androidx.compose.material.icons.filled.Save
import androidx.compose.material.icons.filled.UploadFile
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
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
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.local.AppDatabase
import com.example.ui.adaptive.desktopPointerHover
import com.example.ui.theme.ForestGreenContainer
import com.example.ui.theme.ForestGreenOnContainer
import com.example.utils.AppBackupManager
import com.example.utils.AppBackupPreview
import com.example.utils.BackupRestoreResult
import com.example.utils.LocalBackupSummary
import kotlinx.coroutines.launch

private sealed interface PendingRestoreTarget {
    data class LocalFile(
        val summary: LocalBackupSummary
    ) : PendingRestoreTarget

    data class ImportedJson(
        val jsonText: String,
        val preview: AppBackupPreview
    ) : PendingRestoreTarget
}

private fun showSafeToast(context: Context, message: String) {
    Handler(Looper.getMainLooper()).post {
        Toast.makeText(context.applicationContext, message, Toast.LENGTH_SHORT).show()
    }
}

@Composable
fun BackupRestoreCard(
    database: AppDatabase,
    currentUid: String,
    onBackupRestored: (BackupRestoreResult) -> Unit,
    modifier: Modifier = Modifier
) {
    Card(
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
        modifier = modifier
            .fillMaxWidth()
            .testTag("settings_backup_restore_card")
    ) {
        BackupRestorePanelContent(
            database = database,
            currentUid = currentUid,
            onBackupRestored = onBackupRestored,
            modifier = Modifier.padding(16.dp)
        )
    }
}

@Composable
fun BackupRestoreDialog(
    database: AppDatabase,
    currentUid: String,
    onBackupRestored: (BackupRestoreResult) -> Unit,
    onDismiss: () -> Unit
) {
    AlertDialog(
        onDismissRequest = onDismiss,
        modifier = Modifier
            .widthIn(max = 560.dp)
            .testTag("backup_restore_dialog"),
        title = {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Icon(
                    imageVector = Icons.Default.Backup,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.primary
                )
                Text(
                    text = "Sauvegarde & Restauration",
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.ExtraBold
                )
            }
        },
        text = {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(max = 480.dp)
                    .verticalScroll(rememberScrollState())
            ) {
                BackupRestorePanelContent(
                    database = database,
                    currentUid = currentUid,
                    onBackupRestored = onBackupRestored,
                    showHeader = false
                )
            }
        },
        confirmButton = {
            TextButton(
                onClick = onDismiss,
                modifier = Modifier.testTag("close_backup_restore_dialog_button")
            ) {
                Text("Fermer")
            }
        }
    )
}

@Composable
fun BackupRestorePanelContent(
    database: AppDatabase,
    currentUid: String,
    onBackupRestored: (BackupRestoreResult) -> Unit,
    modifier: Modifier = Modifier,
    showHeader: Boolean = true
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()

    var customLabel by remember { mutableStateOf("") }
    var localBackups by remember { mutableStateOf<List<LocalBackupSummary>>(emptyList()) }
    var refreshTrigger by remember { mutableIntStateOf(0) }
    var isBusy by remember { mutableStateOf(false) }
    var statusBanner by remember { mutableStateOf<Pair<Boolean, String>?>(null) } // true=success, false=error
    var pendingExportJson by remember { mutableStateOf<String?>(null) }
    var pendingRestoreTarget by remember { mutableStateOf<PendingRestoreTarget?>(null) }

    LaunchedEffect(refreshTrigger) {
        localBackups = AppBackupManager.listLocalBackups(context)
    }

    val createDocumentLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.CreateDocument("application/json")
    ) { uri ->
        val jsonToWrite = pendingExportJson
        pendingExportJson = null
        if (uri != null && jsonToWrite != null) {
            scope.launch {
                isBusy = true
                val res = AppBackupManager.exportBackupToUri(context, uri, jsonToWrite)
                isBusy = false
                statusBanner = if (res.isSuccess) {
                    showSafeToast(context, "Sauvegarde exportée (.json)")
                    true to "Fichier de sauvegarde (.json) enregistré à l'emplacement choisi."
                } else {
                    false to (res.exceptionOrNull()?.message ?: "Échec de l'exportation.")
                }
            }
        }
    }

    val openDocumentLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocument()
    ) { uri ->
        if (uri != null) {
            scope.launch {
                isBusy = true
                val readRes = AppBackupManager.readBackupFromUri(context, uri)
                isBusy = false
                val jsonText = readRes.getOrNull()
                if (jsonText == null) {
                    statusBanner = false to (readRes.exceptionOrNull()?.message ?: "Impossible de lire ce fichier.")
                    return@launch
                }
                val preview = AppBackupManager.parseBackupPreview(jsonText)
                if (preview == null) {
                    statusBanner = false to "Fichier invalide : choisissez une sauvegarde Culte & Étude (.json)."
                    return@launch
                }
                pendingRestoreTarget = PendingRestoreTarget.ImportedJson(
                    jsonText = jsonText,
                    preview = preview
                )
            }
        }
    }

    Column(
        modifier = modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        if (showHeader) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Surface(
                    shape = RoundedCornerShape(10.dp),
                    color = MaterialTheme.colorScheme.primaryContainer,
                    modifier = Modifier.size(38.dp)
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Icon(
                            imageVector = Icons.Default.Backup,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.size(21.dp)
                        )
                    }
                }
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "Sauvegarde & Restauration",
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.Bold
                    )
                    Text(
                        text = "Enregistrez toutes vos lectures, études, notes, thèmes et rapports et rechargez-les à tout moment.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
        } else {
            Text(
                text = "Enregistrez l'ensemble de vos données (Plan biblique, Culte familial, Étude individuelle, thèmes ajoutés, notes et rapports de prédication) pour les restaurer au besoin.",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }

        OutlinedTextField(
            value = customLabel,
            onValueChange = { customLabel = it },
            label = { Text("Nom de la sauvegarde (optionnel)") },
            placeholder = { Text("Ex : Avant changement de plan, Fin d'année…") },
            singleLine = true,
            enabled = !isBusy,
            modifier = Modifier
                .fillMaxWidth()
                .testTag("backup_label_input")
        )

        Button(
            enabled = !isBusy,
            onClick = {
                scope.launch {
                    isBusy = true
                    runCatching {
                        AppBackupManager.createLocalBackup(
                            context = context,
                            db = database,
                            currentUid = currentUid,
                            label = customLabel
                        )
                    }.onSuccess { created ->
                        customLabel = ""
                        localBackups = listOf(created) + localBackups.filterNot { it.fileName == created.fileName }
                        refreshTrigger++
                        statusBanner = true to "Sauvegarde « ${created.preview.label} » créée (${created.preview.stats.shortSummaryFr()})."
                        showSafeToast(context, "Sauvegarde créée")
                    }.onFailure { err ->
                        statusBanner = false to (err.message ?: "Erreur lors de la création de la sauvegarde.")
                    }
                    isBusy = false
                }
            },
            shape = RoundedCornerShape(12.dp),
            modifier = Modifier
                .fillMaxWidth()
                .minimumInteractiveComponentSize()
                .desktopPointerHover()
                .testTag("create_local_backup_button")
        ) {
            if (isBusy) {
                CircularProgressIndicator(
                    modifier = Modifier.size(18.dp),
                    strokeWidth = 2.dp,
                    color = MaterialTheme.colorScheme.onPrimary
                )
            } else {
                Icon(Icons.Default.Save, contentDescription = null, modifier = Modifier.size(18.dp))
            }
            Spacer(modifier = Modifier.width(8.dp))
            Text("Créer une sauvegarde maintenant", fontWeight = FontWeight.Bold)
        }

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            OutlinedButton(
                enabled = !isBusy,
                onClick = {
                    scope.launch {
                        isBusy = true
                        val json = AppBackupManager.buildBackupJson(
                            context = context,
                            db = database,
                            currentUid = currentUid,
                            label = customLabel
                        )
                        isBusy = false
                        pendingExportJson = json
                        createDocumentLauncher.launch(AppBackupManager.suggestedFileName(customLabel))
                    }
                },
                shape = RoundedCornerShape(10.dp),
                contentPadding = PaddingValues(horizontal = 10.dp, vertical = 8.dp),
                modifier = Modifier
                    .weight(1f)
                    .minimumInteractiveComponentSize()
                    .desktopPointerHover()
                    .testTag("export_backup_file_button")
            ) {
                Icon(Icons.Default.UploadFile, contentDescription = null, modifier = Modifier.size(16.dp))
                Spacer(modifier = Modifier.width(5.dp))
                Text(
                    text = "Exporter (.json)",
                    fontSize = 12.sp,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }

            OutlinedButton(
                enabled = !isBusy,
                onClick = {
                    openDocumentLauncher.launch(arrayOf("application/json", "text/plain", "*/*"))
                },
                shape = RoundedCornerShape(10.dp),
                contentPadding = PaddingValues(horizontal = 10.dp, vertical = 8.dp),
                modifier = Modifier
                    .weight(1f)
                    .minimumInteractiveComponentSize()
                    .desktopPointerHover()
                    .testTag("import_backup_file_button")
            ) {
                Icon(Icons.Default.FileOpen, contentDescription = null, modifier = Modifier.size(16.dp))
                Spacer(modifier = Modifier.width(5.dp))
                Text(
                    text = "Charger (.json)",
                    fontSize = 12.sp,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }

        AnimatedVisibility(visible = statusBanner != null) {
            statusBanner?.let { (isSuccess, msg) ->
                Surface(
                    shape = RoundedCornerShape(10.dp),
                    color = if (isSuccess) ForestGreenContainer else MaterialTheme.colorScheme.errorContainer,
                    border = BorderStroke(
                        1.dp,
                        if (isSuccess) ForestGreenOnContainer.copy(alpha = 0.25f) else MaterialTheme.colorScheme.error.copy(alpha = 0.35f)
                    ),
                    modifier = Modifier
                        .fillMaxWidth()
                        .semantics(mergeDescendants = true) {}
                        .testTag("backup_status_banner")
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 8.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Default.CheckCircle,
                            contentDescription = null,
                            tint = if (isSuccess) ForestGreenOnContainer else MaterialTheme.colorScheme.onErrorContainer,
                            modifier = Modifier.size(16.dp)
                        )
                        Text(
                            text = msg,
                            style = MaterialTheme.typography.bodySmall,
                            fontWeight = FontWeight.Medium,
                            color = if (isSuccess) ForestGreenOnContainer else MaterialTheme.colorScheme.onErrorContainer,
                            modifier = Modifier.weight(1f)
                        )
                    }
                }
            }
        }

        HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                Icon(
                    imageVector = Icons.Default.History,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.size(17.dp)
                )
                Text(
                    text = "Sauvegardes enregistrées (${localBackups.size})",
                    style = MaterialTheme.typography.labelLarge,
                    fontWeight = FontWeight.Bold
                )
            }
        }

        if (localBackups.isEmpty()) {
            Surface(
                shape = RoundedCornerShape(10.dp),
                color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.45f),
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("empty_backups_hint")
            ) {
                Text(
                    text = "Aucune sauvegarde locale pour le moment. Appuyez sur « Créer une sauvegarde maintenant » pour conserver un point de restauration.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.padding(12.dp)
                )
            }
        } else {
            Column(
                verticalArrangement = Arrangement.spacedBy(8.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("backups_list")
            ) {
                localBackups.forEachIndexed { idx, item ->
                    Surface(
                        shape = RoundedCornerShape(12.dp),
                        color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.35f),
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("backup_item_$idx")
                    ) {
                        Column(
                            modifier = Modifier.padding(12.dp),
                            verticalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = item.preview.label,
                                        style = MaterialTheme.typography.bodyMedium,
                                        fontWeight = FontWeight.Bold,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                    Text(
                                        text = "${item.preview.formattedDateFr} · ${item.formattedSize()}",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MaterialTheme.colorScheme.primary
                                    )
                                }
                                IconButton(
                                    onClick = {
                                        scope.launch {
                                            val json = AppBackupManager.readLocalBackupJson(context, item.fileName)
                                            if (json != null) {
                                                pendingExportJson = json
                                                createDocumentLauncher.launch(item.fileName)
                                            }
                                        }
                                    },
                                    modifier = Modifier
                                        .minimumInteractiveComponentSize()
                                        .desktopPointerHover()
                                        .testTag("export_single_backup_button_$idx")
                                ) {
                                    Icon(
                                        imageVector = Icons.Default.Download,
                                        contentDescription = "Exporter cette sauvegarde",
                                        tint = MaterialTheme.colorScheme.primary,
                                        modifier = Modifier.size(18.dp)
                                    )
                                }
                                IconButton(
                                    onClick = {
                                        scope.launch {
                                            AppBackupManager.deleteLocalBackup(context, item.fileName)
                                            localBackups = localBackups.filterNot { it.fileName == item.fileName }
                                            refreshTrigger++
                                            statusBanner = true to "Sauvegarde « ${item.preview.label} » supprimée."
                                        }
                                    },
                                    modifier = Modifier
                                        .minimumInteractiveComponentSize()
                                        .desktopPointerHover()
                                        .testTag("delete_backup_button_$idx")
                                ) {
                                    Icon(
                                        imageVector = Icons.Default.DeleteOutline,
                                        contentDescription = "Supprimer cette sauvegarde",
                                        tint = MaterialTheme.colorScheme.error,
                                        modifier = Modifier.size(18.dp)
                                    )
                                }
                            }

                            Text(
                                text = item.preview.stats.shortSummaryFr(),
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )

                            OutlinedButton(
                                enabled = !isBusy,
                                onClick = {
                                    pendingRestoreTarget = PendingRestoreTarget.LocalFile(item)
                                },
                                shape = RoundedCornerShape(10.dp),
                                contentPadding = PaddingValues(horizontal = 12.dp, vertical = 6.dp),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .minimumInteractiveComponentSize()
                                    .desktopPointerHover()
                                    .testTag("load_backup_button_$idx")
                            ) {
                                Icon(Icons.Default.Restore, contentDescription = null, modifier = Modifier.size(16.dp))
                                Spacer(modifier = Modifier.width(6.dp))
                                Text("Charger cette sauvegarde", fontSize = 12.5.sp, fontWeight = FontWeight.SemiBold)
                            }
                        }
                    }
                }
            }
        }
    }

    pendingRestoreTarget?.let { target ->
        val preview = when (target) {
            is PendingRestoreTarget.LocalFile -> target.summary.preview
            is PendingRestoreTarget.ImportedJson -> target.preview
        }
        AlertDialog(
            onDismissRequest = { if (!isBusy) pendingRestoreTarget = null },
            modifier = Modifier
                .widthIn(max = 520.dp)
                .testTag("backup_restore_confirm_dialog"),
            icon = {
                Icon(
                    imageVector = Icons.Default.Restore,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.primary
                )
            },
            title = {
                Text(
                    text = "Charger la sauvegarde ?",
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.ExtraBold
                )
            },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Surface(
                        shape = RoundedCornerShape(10.dp),
                        color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.45f),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(
                            modifier = Modifier.padding(10.dp),
                            verticalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            Text(
                                text = preview.label,
                                style = MaterialTheme.typography.bodyMedium,
                                fontWeight = FontWeight.Bold
                            )
                            Text(
                                text = "Créée le ${preview.formattedDateFr}",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.primary
                            )
                            Text(
                                text = preview.stats.shortSummaryFr(),
                                style = MaterialTheme.typography.bodySmall
                            )
                            Text(
                                text = "Plan biblique : ${preview.biblePlanDurationLabel} · ${preview.biblePlanOrderLabel}",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                    Text(
                        text = "Le chargement remplacera les données locales actuelles (lectures, notes, programmes d'étude, thèmes ajoutés et rapports de service) par celles de cette sauvegarde.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            },
            confirmButton = {
                Button(
                    enabled = !isBusy,
                    onClick = {
                        scope.launch {
                            isBusy = true
                            val result = when (target) {
                                is PendingRestoreTarget.LocalFile ->
                                    AppBackupManager.restoreFromLocalBackup(
                                        context = context,
                                        db = database,
                                        currentUid = currentUid,
                                        fileName = target.summary.fileName
                                    )
                                is PendingRestoreTarget.ImportedJson ->
                                    AppBackupManager.restoreFromJson(
                                        context = context,
                                        db = database,
                                        currentUid = currentUid,
                                        jsonText = target.jsonText
                                    )
                            }
                            isBusy = false
                            pendingRestoreTarget = null
                            result.onSuccess { restored ->
                                onBackupRestored(restored)
                                statusBanner = true to "Sauvegarde « ${restored.preview.label} » chargée avec succès (${restored.preview.stats.shortSummaryFr()})."
                                showSafeToast(context, "Sauvegarde chargée avec succès")
                            }.onFailure { err ->
                                statusBanner = false to (err.message ?: "Impossible de charger cette sauvegarde.")
                            }
                        }
                    },
                    modifier = Modifier.testTag("confirm_load_backup_button")
                ) {
                    Text("Charger la sauvegarde")
                }
            },
            dismissButton = {
                TextButton(
                    enabled = !isBusy,
                    onClick = { pendingRestoreTarget = null }
                ) {
                    Text("Annuler")
                }
            }
        )
    }
}
