package com.example.ui.study

import android.Manifest
import android.content.pm.PackageManager
import android.os.Build
import android.widget.Toast
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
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
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.MenuBook
import androidx.compose.material.icons.filled.AccessTime
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Alarm
import androidx.compose.material.icons.filled.FamilyRestroom
import androidx.compose.material.icons.filled.NotificationsActive
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.Remove
import androidx.compose.material.icons.filled.Schedule
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TimePicker
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.material3.rememberTimePickerState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.content.ContextCompat
import com.example.reminder.BibleReminderManager
import com.example.reminder.StudyNotificationManager
import com.example.reminder.StudyReminderConfig
import com.example.reminder.StudyReminderFrequency
import com.example.reminder.StudyReminderType
import com.example.ui.adaptive.desktopPointerHover
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Date
import java.util.Locale

private val WEEK_DAYS_FR = listOf(
    Calendar.MONDAY to "L",
    Calendar.TUESDAY to "M",
    Calendar.WEDNESDAY to "M",
    Calendar.THURSDAY to "J",
    Calendar.FRIDAY to "V",
    Calendar.SATURDAY to "S",
    Calendar.SUNDAY to "D"
)

private val PERSONAL_STUDY_PRESETS = listOf(
    Triple(7, 0, "Matin · 07h00"),
    Triple(12, 30, "Midi · 12h30"),
    Triple(18, 0, "Soir · 18h00"),
    Triple(20, 30, "Nuit · 20h30")
)

private val PERSONAL_DURATION_OPTIONS = listOf(15, 20, 30, 45, 60)

@OptIn(ExperimentalLayoutApi::class, ExperimentalMaterial3Api::class)
@Composable
fun PersonalStudyDailyPlannerDialog(
    isOpen: Boolean,
    onClose: () -> Unit,
    onOpenAllReminders: (() -> Unit)? = null
) {
    if (!isOpen) return

    val context = LocalContext.current
    val studyManager = remember { StudyNotificationManager(context) }
    var config by remember {
        mutableStateOf(studyManager.getConfig(StudyReminderType.PERSONAL_STUDY))
    }
    var showExactTimePicker by remember { mutableStateOf(false) }

    var hasNotificationPermission by remember {
        mutableStateOf(
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                ContextCompat.checkSelfPermission(
                    context,
                    Manifest.permission.POST_NOTIFICATIONS
                ) == PackageManager.PERMISSION_GRANTED
            } else {
                true
            }
        )
    }

    var pendingEnableAction by remember { mutableStateOf<(() -> Unit)?>(null) }

    val permissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) { isGranted ->
        hasNotificationPermission = isGranted
        if (isGranted) {
            pendingEnableAction?.invoke()
        } else {
            Toast.makeText(
                context,
                "Autorisez les notifications Android pour recevoir votre rappel quotidien.",
                Toast.LENGTH_SHORT
            ).show()
        }
        pendingEnableAction = null
    }

    fun ensurePermissionThen(action: () -> Unit) {
        if (!hasNotificationPermission && Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            pendingEnableAction = action
            permissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
        } else {
            action()
        }
    }

    val nextTriggerFormatted = remember(config) {
        if (!config.enabled) {
            "Rappel désactivé"
        } else {
            val nextMillis = studyManager.computeNextTriggerMillis(config)
            val fmt = SimpleDateFormat("EEEE d MMM 'à' HH'h'mm", Locale.FRENCH)
            "Prochain rappel : ${fmt.format(Date(nextTriggerFormattedMillisSafe(nextMillis)))}"
        }
    }

    AlertDialog(
        onDismissRequest = onClose,
        modifier = Modifier
            .widthIn(max = 560.dp)
            .testTag("personal_study_daily_planner_dialog"),
        icon = {
            Icon(
                imageVector = Icons.Default.Schedule,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.primary,
                modifier = Modifier.size(30.dp)
            )
        },
        title = {
            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                Text(
                    text = "Planifier l'étude quotidienne",
                    style = MaterialTheme.typography.titleLarge,
                    fontWeight = FontWeight.Bold
                )
                Text(
                    text = "Définissez un rendez-vous quotidien régulier pour votre étude personnelle",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        },
        text = {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(max = 460.dp)
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = if (config.enabled) {
                        MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.45f)
                    } else {
                        MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.45f)
                    },
                    border = BorderStroke(
                        1.dp,
                        if (config.enabled) MaterialTheme.colorScheme.primary.copy(alpha = 0.45f) else MaterialTheme.colorScheme.outlineVariant
                    ),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = "Rappel quotidien d'étude",
                                style = MaterialTheme.typography.titleSmall,
                                fontWeight = FontWeight.Bold
                            )
                            Text(
                                text = nextTriggerFormatted,
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.primary
                            )
                        }
                        Switch(
                            checked = config.enabled,
                            onCheckedChange = { checked ->
                                if (checked) {
                                    ensurePermissionThen {
                                        config = config.copy(enabled = true)
                                    }
                                } else {
                                    config = config.copy(enabled = false)
                                }
                            },
                            modifier = Modifier.testTag("personal_daily_switch")
                        )
                    }
                }

                // 1. Fréquence (Tous les jours / Lun-Ven / Jours choisis)
                Text(
                    text = "1. Fréquence",
                    style = MaterialTheme.typography.labelLarge,
                    fontWeight = FontWeight.Bold
                )
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    StudyReminderFrequency.entries.forEach { freq ->
                        val tag = when (freq) {
                            StudyReminderFrequency.DAILY -> "personal_freq_daily"
                            StudyReminderFrequency.WEEKDAYS -> "personal_freq_weekdays"
                            StudyReminderFrequency.CUSTOM -> "personal_freq_custom"
                        }
                        FilterChip(
                            selected = config.frequency == freq,
                            onClick = {
                                val updatedDays = when (freq) {
                                    StudyReminderFrequency.DAILY -> StudyNotificationManager.ALL_WEEK_DAYS
                                    StudyReminderFrequency.WEEKDAYS -> StudyNotificationManager.WORK_WEEK_DAYS
                                    StudyReminderFrequency.CUSTOM -> config.daysOfWeek
                                }
                                config = config.copy(frequency = freq, daysOfWeek = updatedDays)
                            },
                            label = { Text(freq.labelFr, fontSize = 12.sp, fontWeight = FontWeight.SemiBold) },
                            modifier = Modifier
                                .desktopPointerHover()
                                .testTag(tag)
                        )
                    }
                }

                if (config.frequency == StudyReminderFrequency.CUSTOM) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        WEEK_DAYS_FR.forEach { (calDay, letter) ->
                            val active = config.daysOfWeek.contains(calDay)
                            Surface(
                                shape = CircleShape,
                                color = if (active) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.surface,
                                border = BorderStroke(
                                    1.dp,
                                    if (active) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outlineVariant
                                ),
                                modifier = Modifier
                                    .minimumInteractiveComponentSize()
                                    .size(38.dp)
                                    .desktopPointerHover()
                                    .clickable {
                                        val next = config.daysOfWeek.toMutableSet()
                                        if (next.contains(calDay) && next.size > 1) {
                                            next.remove(calDay)
                                        } else {
                                            next.add(calDay)
                                        }
                                        config = config.copy(daysOfWeek = next)
                                    }
                                    .testTag("personal_daily_day_$calDay")
                            ) {
                                Box(contentAlignment = Alignment.Center) {
                                    Text(
                                        text = letter,
                                        fontSize = 12.sp,
                                        fontWeight = FontWeight.Bold,
                                        color = if (active) MaterialTheme.colorScheme.onPrimary else MaterialTheme.colorScheme.onSurface
                                    )
                                }
                            }
                        }
                    }
                }

                HorizontalDivider()

                // 2. Heure quotidienne + raccourcis
                Text(
                    text = "2. Heure de la session quotidienne",
                    style = MaterialTheme.typography.labelLarge,
                    fontWeight = FontWeight.Bold
                )

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        OutlinedButton(
                            onClick = {
                                val total = ((config.hour * 60 + config.minute - 15) + 1440) % 1440
                                config = config.copy(hour = total / 60, minute = total % 60)
                            },
                            contentPadding = PaddingValues(horizontal = 8.dp, vertical = 4.dp),
                            modifier = Modifier
                                .minimumInteractiveComponentSize()
                                .desktopPointerHover()
                                .testTag("personal_daily_minus_15")
                        ) {
                            Text("-15m", fontSize = 11.sp)
                        }
                        Spacer(modifier = Modifier.width(4.dp))
                        IconButton(
                            onClick = {
                                val total = ((config.hour * 60 + config.minute - 5) + 1440) % 1440
                                config = config.copy(hour = total / 60, minute = total % 60)
                            },
                            modifier = Modifier
                                .minimumInteractiveComponentSize()
                                .desktopPointerHover()
                        ) {
                            Icon(Icons.Default.Remove, contentDescription = "-5 min", modifier = Modifier.size(18.dp))
                        }
                    }

                    Surface(
                        shape = RoundedCornerShape(10.dp),
                        color = MaterialTheme.colorScheme.primary,
                        modifier = Modifier
                            .minimumInteractiveComponentSize()
                            .desktopPointerHover()
                            .clickable { showExactTimePicker = true }
                            .testTag("personal_daily_time_picker_button")
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 7.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(5.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Default.AccessTime,
                                contentDescription = "Définir l'heure exacte",
                                tint = MaterialTheme.colorScheme.onPrimary,
                                modifier = Modifier.size(16.dp)
                            )
                            Text(
                                text = String.format("%02dh%02d", config.hour, config.minute),
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.ExtraBold,
                                color = MaterialTheme.colorScheme.onPrimary,
                                modifier = Modifier.testTag("personal_daily_time_text")
                            )
                        }
                    }

                    Row(verticalAlignment = Alignment.CenterVertically) {
                        IconButton(
                            onClick = {
                                val total = ((config.hour * 60 + config.minute + 5) + 1440) % 1440
                                config = config.copy(hour = total / 60, minute = total % 60)
                            },
                            modifier = Modifier
                                .minimumInteractiveComponentSize()
                                .desktopPointerHover()
                        ) {
                            Icon(Icons.Default.Add, contentDescription = "+5 min", modifier = Modifier.size(18.dp))
                        }
                        Spacer(modifier = Modifier.width(4.dp))
                        OutlinedButton(
                            onClick = {
                                val total = ((config.hour * 60 + config.minute + 15) + 1440) % 1440
                                config = config.copy(hour = total / 60, minute = total % 60)
                            },
                            contentPadding = PaddingValues(horizontal = 8.dp, vertical = 4.dp),
                            modifier = Modifier
                                .minimumInteractiveComponentSize()
                                .desktopPointerHover()
                                .testTag("personal_daily_plus_15")
                        ) {
                            Text("+15m", fontSize = 11.sp)
                        }
                    }
                }

                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    PERSONAL_STUDY_PRESETS.forEach { (h, m, label) ->
                        FilterChip(
                            selected = config.hour == h && config.minute == m,
                            onClick = { config = config.copy(hour = h, minute = m) },
                            label = { Text(label, fontSize = 11.sp) },
                            modifier = Modifier.desktopPointerHover()
                        )
                    }
                }

                HorizontalDivider()

                // 3. Durée quotidienne cible & Thème / Objectif optionnel
                Text(
                    text = "3. Durée cible & Objectif",
                    style = MaterialTheme.typography.labelLarge,
                    fontWeight = FontWeight.Bold
                )
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    PERSONAL_DURATION_OPTIONS.forEach { min ->
                        FilterChip(
                            selected = config.dailyDurationMinutes == min,
                            onClick = { config = config.copy(dailyDurationMinutes = min) },
                            label = { Text("$min min", fontSize = 11.5.sp, fontWeight = FontWeight.SemiBold) },
                            modifier = Modifier
                                .desktopPointerHover()
                                .testTag("personal_daily_duration_$min")
                        )
                    }
                }

                OutlinedTextField(
                    value = config.focusTopic,
                    onValueChange = { config = config.copy(focusTopic = it) },
                    label = { Text("Focus ou thème personnel (optionnel)") },
                    placeholder = { Text("Ex : Préparer l'assemblée, qualités de Jéhovah…", fontSize = 12.sp) },
                    singleLine = true,
                    shape = RoundedCornerShape(10.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("personal_daily_focus_input")
                )

                // 4. Anticipation du rappel
                Text(
                    text = "4. Avertir avant le créneau :",
                    style = MaterialTheme.typography.labelMedium,
                    fontWeight = FontWeight.SemiBold,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    listOf(
                        0 to "À l'heure",
                        15 to "15 min avant",
                        30 to "30 min avant",
                        60 to "1 h avant"
                    ).forEach { (lead, label) ->
                        FilterChip(
                            selected = config.leadMinutes == lead,
                            onClick = { config = config.copy(leadMinutes = lead) },
                            label = { Text(label, fontSize = 11.sp) },
                            modifier = Modifier.desktopPointerHover()
                        )
                    }
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    OutlinedButton(
                        onClick = {
                            ensurePermissionThen {
                                studyManager.saveAndSchedule(StudyReminderType.PERSONAL_STUDY, config)
                                studyManager.sendTestNotificationNow(StudyReminderType.PERSONAL_STUDY)
                                Toast.makeText(context, "Notification d'étude envoyée !", Toast.LENGTH_SHORT).show()
                            }
                        },
                        shape = RoundedCornerShape(10.dp),
                        contentPadding = PaddingValues(horizontal = 10.dp, vertical = 6.dp),
                        modifier = Modifier
                            .weight(1f)
                            .desktopPointerHover()
                            .testTag("personal_daily_test_button")
                    ) {
                        Icon(Icons.Default.Alarm, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("Tester", fontSize = 12.sp)
                    }

                    if (onOpenAllReminders != null) {
                        OutlinedButton(
                            onClick = {
                                onClose()
                                onOpenAllReminders()
                            },
                            shape = RoundedCornerShape(10.dp),
                            contentPadding = PaddingValues(horizontal = 10.dp, vertical = 6.dp),
                            modifier = Modifier
                                .weight(1.3f)
                                .desktopPointerHover()
                                .testTag("personal_daily_all_reminders_button")
                        ) {
                            Text("Tous les rappels (Culte, Bible…)", fontSize = 11.sp)
                        }
                    }
                }
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    if (config.enabled) {
                        ensurePermissionThen {
                            studyManager.saveAndSchedule(StudyReminderType.PERSONAL_STUDY, config)
                            Toast.makeText(context, "Rappel quotidien d'étude enregistré.", Toast.LENGTH_SHORT).show()
                            onClose()
                        }
                    } else {
                        studyManager.saveAndSchedule(StudyReminderType.PERSONAL_STUDY, config)
                        Toast.makeText(context, "Rappel quotidien mis à jour.", Toast.LENGTH_SHORT).show()
                        onClose()
                    }
                },
                modifier = Modifier
                    .desktopPointerHover()
                    .testTag("personal_daily_save_button")
            ) {
                Text("Enregistrer")
            }
        },
        dismissButton = {
            TextButton(onClick = onClose) {
                Text("Fermer")
            }
        }
    )

    if (showExactTimePicker) {
        StudyReminderTimePickerModal(
            title = "Heure exacte d'étude quotidienne",
            initialHour = config.hour,
            initialMinute = config.minute,
            onDismiss = { showExactTimePicker = false },
            onConfirm = { h, m ->
                config = config.copy(hour = h, minute = m)
                showExactTimePicker = false
            }
        )
    }
}

private fun nextTriggerFormattedMillisSafe(millis: Long): Long =
    if (millis <= 0L || millis == Long.MAX_VALUE) System.currentTimeMillis() else millis

@OptIn(ExperimentalLayoutApi::class, ExperimentalMaterial3Api::class)
@Composable
fun StudyRemindersCenterDialog(
    isOpen: Boolean,
    initialFocusType: StudyReminderType? = null,
    onClose: () -> Unit
) {
    if (!isOpen) return

    val context = LocalContext.current
    val studyManager = remember { StudyNotificationManager(context) }
    val bibleManager = remember { BibleReminderManager(context) }

    var familyCfg by remember { mutableStateOf(studyManager.getConfig(StudyReminderType.FAMILY_WORSHIP)) }
    var personalCfg by remember { mutableStateOf(studyManager.getConfig(StudyReminderType.PERSONAL_STUDY)) }
    var bibleEnabled by remember { mutableStateOf(bibleManager.isReminderEnabled()) }
    var bibleHour by remember { mutableIntStateOf(bibleManager.getReminderHour()) }
    var bibleMinute by remember { mutableIntStateOf(bibleManager.getReminderMinute()) }
    var bibleRemind1h by remember { mutableStateOf(bibleManager.isRemind1HourBeforeEnabled()) }
    var bibleRemind30m by remember { mutableStateOf(bibleManager.isRemind30MinBeforeEnabled()) }
    var bibleRemindAtTime by remember { mutableStateOf(bibleManager.isRemindAtExactTimeEnabled()) }
    var activePickerTarget by remember { mutableStateOf<String?>(null) }

    var hasNotificationPermission by remember {
        mutableStateOf(
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                ContextCompat.checkSelfPermission(
                    context,
                    Manifest.permission.POST_NOTIFICATIONS
                ) == PackageManager.PERMISSION_GRANTED
            } else {
                true
            }
        )
    }

    var pendingEnableAction by remember { mutableStateOf<(() -> Unit)?>(null) }

    val permissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) { isGranted ->
        hasNotificationPermission = isGranted
        if (isGranted) {
            pendingEnableAction?.invoke()
        } else {
            Toast.makeText(
                context,
                "Autorisez les notifications Android pour recevoir vos rappels d'étude.",
                Toast.LENGTH_SHORT
            ).show()
        }
        pendingEnableAction = null
    }

    fun ensurePermissionThen(action: () -> Unit) {
        if (!hasNotificationPermission && Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            pendingEnableAction = action
            permissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
        } else {
            action()
        }
    }

    val (bH1h, bM1h) = BibleReminderManager.shiftHourMinute(bibleHour, bibleMinute, -BibleReminderManager.LEAD_1_HOUR)
    val (bH30m, bM30m) = BibleReminderManager.shiftHourMinute(bibleHour, bibleMinute, -BibleReminderManager.LEAD_30_MIN)

    AlertDialog(
        onDismissRequest = onClose,
        modifier = Modifier.testTag("study_reminders_center_dialog"),
        icon = {
            Icon(
                imageVector = Icons.Default.NotificationsActive,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.primary,
                modifier = Modifier.size(30.dp)
            )
        },
        title = {
            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                Text(
                    text = "Notifications locales",
                    style = MaterialTheme.typography.titleLarge,
                    fontWeight = FontWeight.Bold
                )
                Text(
                    text = "Rappels pour votre Culte familial, Étude et Bible",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        },
        text = {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(max = 460.dp)
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                // 1. Rendez-vous Culte familial
                StudyReminderScheduleCard(
                    title = "Culte familial",
                    subtitle = "Rendez-vous hebdomadaire du foyer",
                    icon = Icons.Default.FamilyRestroom,
                    highlighted = initialFocusType == StudyReminderType.FAMILY_WORSHIP,
                    config = familyCfg,
                    testTagPrefix = "family_reminder",
                    showFrequencyOptions = false,
                    onToggleEnabled = { checked ->
                        if (checked) {
                            ensurePermissionThen { familyCfg = familyCfg.copy(enabled = true) }
                        } else {
                            familyCfg = familyCfg.copy(enabled = false)
                        }
                    },
                    onSelectFrequency = { freq ->
                        familyCfg = familyCfg.copy(frequency = freq)
                    },
                    onToggleDay = { day ->
                        val next = familyCfg.daysOfWeek.toMutableSet()
                        if (next.contains(day) && next.size > 1) {
                            next.remove(day)
                        } else {
                            next.add(day)
                        }
                        familyCfg = familyCfg.copy(daysOfWeek = next)
                    },
                    onStepMinutes = { delta ->
                        val total = ((familyCfg.hour * 60 + familyCfg.minute + delta) + 1440) % 1440
                        familyCfg = familyCfg.copy(hour = total / 60, minute = total % 60)
                    },
                    onOpenExactTimePicker = { activePickerTarget = "family" },
                    onSelectLead = { lead ->
                        familyCfg = familyCfg.copy(leadMinutes = lead)
                    },
                    onTestNow = {
                        ensurePermissionThen {
                            studyManager.saveAndSchedule(StudyReminderType.FAMILY_WORSHIP, familyCfg)
                            studyManager.sendTestNotificationNow(StudyReminderType.FAMILY_WORSHIP)
                            Toast.makeText(context, "Notification Culte familial envoyée !", Toast.LENGTH_SHORT).show()
                        }
                    }
                )

                // 2. Session d'Étude individuelle (quotidienne ou jours choisis)
                StudyReminderScheduleCard(
                    title = "Étude biblique individuelle",
                    subtitle = "Rappel quotidien ou selon vos jours d'étude",
                    icon = Icons.Default.Person,
                    highlighted = initialFocusType == StudyReminderType.PERSONAL_STUDY,
                    config = personalCfg,
                    testTagPrefix = "personal_reminder",
                    showFrequencyOptions = true,
                    onToggleEnabled = { checked ->
                        if (checked) {
                            ensurePermissionThen { personalCfg = personalCfg.copy(enabled = true) }
                        } else {
                            personalCfg = personalCfg.copy(enabled = false)
                        }
                    },
                    onSelectFrequency = { freq ->
                        val updatedDays = when (freq) {
                            StudyReminderFrequency.DAILY -> StudyNotificationManager.ALL_WEEK_DAYS
                            StudyReminderFrequency.WEEKDAYS -> StudyNotificationManager.WORK_WEEK_DAYS
                            StudyReminderFrequency.CUSTOM -> personalCfg.daysOfWeek
                        }
                        personalCfg = personalCfg.copy(frequency = freq, daysOfWeek = updatedDays)
                    },
                    onToggleDay = { day ->
                        val next = personalCfg.daysOfWeek.toMutableSet()
                        if (next.contains(day) && next.size > 1) {
                            next.remove(day)
                        } else {
                            next.add(day)
                        }
                        personalCfg = personalCfg.copy(daysOfWeek = next)
                    },
                    onStepMinutes = { delta ->
                        val total = ((personalCfg.hour * 60 + personalCfg.minute + delta) + 1440) % 1440
                        personalCfg = personalCfg.copy(hour = total / 60, minute = total % 60)
                    },
                    onOpenExactTimePicker = { activePickerTarget = "personal" },
                    onSelectLead = { lead ->
                        personalCfg = personalCfg.copy(leadMinutes = lead)
                    },
                    onTestNow = {
                        ensurePermissionThen {
                            studyManager.saveAndSchedule(StudyReminderType.PERSONAL_STUDY, personalCfg)
                            studyManager.sendTestNotificationNow(StudyReminderType.PERSONAL_STUDY)
                            Toast.makeText(context, "Notification Étude individuelle envoyée !", Toast.LENGTH_SHORT).show()
                        }
                    }
                )

                // 3. Lecture biblique quotidienne (1h et 30min avant l'heure choisie)
                Card(
                    shape = RoundedCornerShape(14.dp),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.45f)),
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier.padding(12.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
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
                                    modifier = Modifier.size(20.dp)
                                )
                                Spacer(modifier = Modifier.width(8.dp))
                                Column {
                                    Text(
                                        text = "Lecture biblique quotidienne",
                                        style = MaterialTheme.typography.titleSmall,
                                        fontWeight = FontWeight.Bold
                                    )
                                    Text(
                                        text = "Rappels 1 h et 30 min avant l'heure choisie",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                            }
                            Switch(
                                checked = bibleEnabled,
                                onCheckedChange = { checked ->
                                    if (checked) {
                                        ensurePermissionThen {
                                            bibleEnabled = true
                                            if (!bibleRemind1h && !bibleRemind30m && !bibleRemindAtTime) {
                                                bibleRemindAtTime = true
                                                bibleRemind1h = true
                                                bibleRemind30m = true
                                            }
                                        }
                                    } else {
                                        bibleEnabled = false
                                    }
                                },
                                modifier = Modifier.testTag("center_bible_reminder_switch")
                            )
                        }

                        if (bibleEnabled) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text("Heure de lecture :", style = MaterialTheme.typography.bodySmall)
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    IconButton(
                                        onClick = {
                                            val (nh, nm) = BibleReminderManager.shiftHourMinute(bibleHour, bibleMinute, -15)
                                            bibleHour = nh
                                            bibleMinute = nm
                                        },
                                        modifier = Modifier.size(34.dp)
                                    ) {
                                        Icon(Icons.Default.Remove, contentDescription = "-15 min", modifier = Modifier.size(16.dp))
                                    }
                                    Surface(
                                        shape = RoundedCornerShape(8.dp),
                                        color = MaterialTheme.colorScheme.primary,
                                        modifier = Modifier
                                            .clickable { activePickerTarget = "bible" }
                                            .testTag("center_bible_time_picker_button")
                                    ) {
                                        Text(
                                            text = BibleReminderManager.formatTimeFr(bibleHour, bibleMinute),
                                            style = MaterialTheme.typography.titleSmall,
                                            fontWeight = FontWeight.Bold,
                                            color = MaterialTheme.colorScheme.onPrimary,
                                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                                        )
                                    }
                                    IconButton(
                                        onClick = {
                                            val (nh, nm) = BibleReminderManager.shiftHourMinute(bibleHour, bibleMinute, 15)
                                            bibleHour = nh
                                            bibleMinute = nm
                                        },
                                        modifier = Modifier.size(34.dp)
                                    ) {
                                        Icon(Icons.Default.Add, contentDescription = "+15 min", modifier = Modifier.size(16.dp))
                                    }
                                }
                            }

                            FlowRow(
                                horizontalArrangement = Arrangement.spacedBy(6.dp),
                                verticalArrangement = Arrangement.spacedBy(4.dp)
                            ) {
                                FilterChip(
                                    selected = bibleRemindAtTime,
                                    onClick = { bibleRemindAtTime = !bibleRemindAtTime },
                                    label = {
                                        Text(
                                            "À l'heure (${BibleReminderManager.formatTimeFr(bibleHour, bibleMinute)})",
                                            fontSize = 11.sp
                                        )
                                    }
                                )
                                FilterChip(
                                    selected = bibleRemind1h,
                                    onClick = { bibleRemind1h = !bibleRemind1h },
                                    label = {
                                        Text(
                                            "1 h avant (${BibleReminderManager.formatTimeFr(bH1h, bM1h)})",
                                            fontSize = 11.sp
                                        )
                                    }
                                )
                                FilterChip(
                                    selected = bibleRemind30m,
                                    onClick = { bibleRemind30m = !bibleRemind30m },
                                    label = {
                                        Text(
                                            "30 min avant (${BibleReminderManager.formatTimeFr(bH30m, bM30m)})",
                                            fontSize = 11.sp
                                        )
                                    }
                                )
                            }
                        }
                    }
                }
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    studyManager.saveAndSchedule(StudyReminderType.FAMILY_WORSHIP, familyCfg)
                    studyManager.saveAndSchedule(StudyReminderType.PERSONAL_STUDY, personalCfg)
                    if (bibleEnabled && (bibleRemind1h || bibleRemind30m || bibleRemindAtTime)) {
                        bibleManager.scheduleDailyReminders(bibleHour, bibleMinute, bibleRemind1h, bibleRemind30m, bibleRemindAtTime)
                    } else {
                        bibleManager.cancelDailyReminder()
                    }
                    Toast.makeText(context, "Rappels enregistrés.", Toast.LENGTH_SHORT).show()
                    onClose()
                },
                modifier = Modifier.testTag("save_all_reminders_button")
            ) {
                Text("Enregistrer")
            }
        },
        dismissButton = {
            TextButton(onClick = onClose) {
                Text("Fermer")
            }
        }
    )

    if (activePickerTarget != null) {
        val (initH, initM, pickerTitle) = when (activePickerTarget) {
            "family" -> Triple(familyCfg.hour, familyCfg.minute, "Heure du Culte familial")
            "personal" -> Triple(personalCfg.hour, personalCfg.minute, "Heure de l'Étude biblique")
            else -> Triple(bibleHour, bibleMinute, "Heure de lecture biblique")
        }
        StudyReminderTimePickerModal(
            title = pickerTitle,
            initialHour = initH,
            initialMinute = initM,
            onDismiss = { activePickerTarget = null },
            onConfirm = { h, m ->
                when (activePickerTarget) {
                    "family" -> familyCfg = familyCfg.copy(hour = h, minute = m)
                    "personal" -> personalCfg = personalCfg.copy(hour = h, minute = m)
                    "bible" -> {
                        bibleHour = h
                        bibleMinute = m
                    }
                }
                activePickerTarget = null
            }
        )
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun StudyReminderScheduleCard(
    title: String,
    subtitle: String,
    icon: ImageVector,
    highlighted: Boolean,
    config: StudyReminderConfig,
    testTagPrefix: String,
    showFrequencyOptions: Boolean = false,
    onToggleEnabled: (Boolean) -> Unit,
    onSelectFrequency: (StudyReminderFrequency) -> Unit = {},
    onToggleDay: (Int) -> Unit,
    onStepMinutes: (Int) -> Unit,
    onOpenExactTimePicker: () -> Unit = {},
    onSelectLead: (Int) -> Unit,
    onTestNow: () -> Unit
) {
    Card(
        shape = RoundedCornerShape(14.dp),
        colors = CardDefaults.cardColors(
            containerColor = if (highlighted || config.enabled) {
                MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.35f)
            } else {
                MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.45f)
            }
        ),
        border = BorderStroke(
            width = if (highlighted) 1.5.dp else 1.dp,
            color = if (highlighted) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outlineVariant
        ),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(
            modifier = Modifier.padding(12.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.weight(1f)) {
                    Icon(
                        imageVector = icon,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.size(20.dp)
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Column {
                        Text(
                            text = title,
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.Bold
                        )
                        Text(
                            text = subtitle,
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
                Switch(
                    checked = config.enabled,
                    onCheckedChange = onToggleEnabled,
                    modifier = Modifier.testTag("${testTagPrefix}_switch")
                )
            }

            if (config.enabled) {
                HorizontalDivider()

                if (showFrequencyOptions) {
                    Text(
                        text = "Rythme du rappel :",
                        style = MaterialTheme.typography.labelSmall,
                        fontWeight = FontWeight.SemiBold,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                        verticalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        StudyReminderFrequency.entries.forEach { freq ->
                            FilterChip(
                                selected = config.frequency == freq,
                                onClick = { onSelectFrequency(freq) },
                                label = { Text(freq.labelFr, fontSize = 11.sp) }
                            )
                        }
                    }
                }

                if (!showFrequencyOptions || config.frequency == StudyReminderFrequency.CUSTOM) {
                    Text(
                        text = "Jours du rendez-vous :",
                        style = MaterialTheme.typography.labelSmall,
                        fontWeight = FontWeight.SemiBold,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        WEEK_DAYS_FR.forEach { (calDay, letter) ->
                            val active = config.daysOfWeek.contains(calDay)
                            Surface(
                                shape = CircleShape,
                                color = if (active) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.surface,
                                border = BorderStroke(
                                    1.dp,
                                    if (active) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outlineVariant
                                ),
                                modifier = Modifier
                                    .minimumInteractiveComponentSize()
                                    .size(34.dp)
                                    .desktopPointerHover()
                                    .clickable { onToggleDay(calDay) }
                                    .testTag("${testTagPrefix}_day_$calDay")
                            ) {
                                Box(contentAlignment = Alignment.Center) {
                                    Text(
                                        text = letter,
                                        fontSize = 12.sp,
                                        fontWeight = FontWeight.Bold,
                                        color = if (active) MaterialTheme.colorScheme.onPrimary else MaterialTheme.colorScheme.onSurface
                                    )
                                }
                            }
                        }
                    }
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "Heure de la session :",
                        style = MaterialTheme.typography.bodySmall,
                        fontWeight = FontWeight.Medium
                    )
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        IconButton(
                            onClick = { onStepMinutes(-15) },
                            modifier = Modifier.size(34.dp)
                        ) {
                            Icon(Icons.Default.Remove, contentDescription = "-15 min", modifier = Modifier.size(16.dp))
                        }
                        Surface(
                            shape = RoundedCornerShape(8.dp),
                            color = MaterialTheme.colorScheme.primary,
                            modifier = Modifier
                                .clickable { onOpenExactTimePicker() }
                                .testTag("${testTagPrefix}_time_picker_button")
                        ) {
                            Text(
                                text = String.format("%02dh%02d", config.hour, config.minute),
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.onPrimary,
                                modifier = Modifier
                                    .padding(horizontal = 8.dp, vertical = 4.dp)
                                    .testTag("${testTagPrefix}_time_text")
                            )
                        }
                        IconButton(
                            onClick = { onStepMinutes(15) },
                            modifier = Modifier.size(34.dp)
                        ) {
                            Icon(Icons.Default.Add, contentDescription = "+15 min", modifier = Modifier.size(16.dp))
                        }
                    }
                }

                Text(
                    text = "Avertir :",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )

                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    listOf(
                        0 to "À l'heure",
                        15 to "15 min avant",
                        30 to "30 min avant",
                        60 to "1 h avant"
                    ).forEach { (lead, label) ->
                        FilterChip(
                            selected = config.leadMinutes == lead,
                            onClick = { onSelectLead(lead) },
                            label = { Text(label, fontSize = 11.sp) }
                        )
                    }
                }

                OutlinedButton(
                    onClick = onTestNow,
                    shape = RoundedCornerShape(10.dp),
                    contentPadding = PaddingValues(horizontal = 10.dp, vertical = 6.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("${testTagPrefix}_test_button")
                ) {
                    Icon(Icons.Default.Alarm, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(modifier = Modifier.width(6.dp))
                    Text("Tester la notification", fontSize = 12.sp)
                }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun StudyReminderTimePickerModal(
    title: String,
    initialHour: Int,
    initialMinute: Int,
    onDismiss: () -> Unit,
    onConfirm: (Int, Int) -> Unit
) {
    val state = rememberTimePickerState(
        initialHour = initialHour.coerceIn(0, 23),
        initialMinute = initialMinute.coerceIn(0, 59),
        is24Hour = true
    )
    AlertDialog(
        onDismissRequest = onDismiss,
        modifier = Modifier.testTag("study_reminder_time_picker_dialog"),
        title = {
            Text(
                text = title,
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold
            )
        },
        text = {
            TimePicker(state = state)
        },
        confirmButton = {
            Button(
                onClick = { onConfirm(state.hour, state.minute) },
                modifier = Modifier.testTag("confirm_study_time_picker_button")
            ) {
                Text("Valider")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text("Annuler")
            }
        }
    )
}
