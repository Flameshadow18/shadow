package com.example.ui.study

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.DeleteOutline
import androidx.compose.material.icons.filled.EditNote
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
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
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.data.local.StudyMaterialEntry
import com.example.data.local.StudyResourceLink
import com.example.data.local.ThemeMaterialNoteEntity
import com.example.i18n.AppDateLocalization
import com.example.i18n.L
import com.example.i18n.LocalAppLanguage
import com.example.i18n.StudyContentLocalization
import com.example.i18n.txt
import com.example.ui.adaptive.desktopPointerHover
import java.text.SimpleDateFormat
import java.util.Date

@Composable
fun ThemeMaterialNoteDialog(
    entry: StudyMaterialEntry,
    materialIndex: Int,
    link: StudyResourceLink,
    existingNote: ThemeMaterialNoteEntity?,
    onSave: (String) -> Unit,
    onDelete: () -> Unit,
    onDismiss: () -> Unit
) {
    val appLanguage = LocalAppLanguage.current
    var noteText by remember(entry.id, materialIndex, existingNote?.noteContent) {
        mutableStateOf(existingNote?.noteContent.orEmpty())
    }

    val updatedDateText = remember(existingNote?.updatedAt, appLanguage) {
        existingNote?.updatedAt?.takeIf { it > 0L }?.let { millis ->
            val datePart = AppDateLocalization.formatDayMonthYearMillis(millis, appLanguage)
            val timePart = SimpleDateFormat("HH:mm", appLanguage.locale).format(Date(millis))
            txt("$datePart à $timePart", "$datePart at $timePart", "$datePart a las $timePart", appLanguage)
        }
    }

    AlertDialog(
        onDismissRequest = onDismiss,
        modifier = Modifier
            .widthIn(max = 520.dp)
            .testTag("theme_material_note_dialog"),
        icon = {
            Icon(
                imageVector = Icons.Default.EditNote,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.primary,
                modifier = Modifier.size(30.dp)
            )
        },
        title = {
            Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                Text(
                    text = L("Réflexion personnelle", "Personal reflection", "Reflexión personal"),
                    style = MaterialTheme.typography.titleLarge,
                    fontWeight = FontWeight.Bold
                )
                Text(
                    text = entry.localizedTitle(appLanguage),
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis
                )
            }
        },
        text = {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(max = 320.dp)
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Surface(
                    shape = RoundedCornerShape(10.dp),
                    color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.55f),
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text(
                        text = StudyContentLocalization.translateMaterials(link.label, appLanguage),
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 8.dp),
                        style = MaterialTheme.typography.labelMedium,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.onPrimaryContainer
                    )
                }

                OutlinedTextField(
                    value = noteText,
                    onValueChange = { noteText = it },
                    label = { Text(L("Vos réflexions personnelles", "Your personal reflections", "Tus reflexiones personales")) },
                    placeholder = {
                        Text(
                            L(
                                "Notez les idées marquantes, versets liés ou points d'application…",
                                "Write down key thoughts, related scriptures, or application points…",
                                "Anota las ideas clave, textos bíblicos o puntos de aplicación…"
                            )
                        )
                    },
                    minLines = 3,
                    maxLines = 6,
                    shape = RoundedCornerShape(12.dp),
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedContainerColor = MaterialTheme.colorScheme.surface,
                        unfocusedContainerColor = MaterialTheme.colorScheme.surface
                    ),
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(min = 96.dp)
                        .testTag("theme_material_note_input")
                )

                if (updatedDateText != null) {
                    Text(
                        text = L(
                            "Dernière modification : $updatedDateText",
                            "Last modified: $updatedDateText",
                            "Última modificación: $updatedDateText"
                        ),
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }

                if (existingNote != null) {
                    TextButton(
                        onClick = onDelete,
                        modifier = Modifier
                            .minimumInteractiveComponentSize()
                            .desktopPointerHover()
                            .testTag("delete_theme_material_note_button")
                    ) {
                        Icon(
                            imageVector = Icons.Default.DeleteOutline,
                            contentDescription = L("Supprimer cette réflexion", "Delete this reflection", "Eliminar esta reflexión"),
                            tint = MaterialTheme.colorScheme.error,
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(
                            text = L("Supprimer la note", "Delete note", "Eliminar nota"),
                            color = MaterialTheme.colorScheme.error,
                            fontWeight = FontWeight.SemiBold
                        )
                    }
                }
            }
        },
        confirmButton = {
            Button(
                onClick = { onSave(noteText) },
                enabled = noteText.isNotBlank() || existingNote != null,
                modifier = Modifier
                    .minimumInteractiveComponentSize()
                    .desktopPointerHover()
                    .testTag("save_theme_material_note_button")
            ) {
                Text(
                    text = L("Enregistrer", "Save", "Guardar"),
                    fontWeight = FontWeight.Bold
                )
            }
        },
        dismissButton = {
            TextButton(
                onClick = onDismiss,
                modifier = Modifier
                    .minimumInteractiveComponentSize()
                    .desktopPointerHover()
                    .testTag("cancel_theme_material_note_button")
            ) {
                Text(L("Annuler", "Cancel", "Cancelar"))
            }
        }
    )
}
