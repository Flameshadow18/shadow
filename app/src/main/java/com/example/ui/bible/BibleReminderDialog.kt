package com.example.ui.bible

import android.Manifest
import android.content.pm.PackageManager
import android.os.Build
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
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
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AccessTime
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Alarm
import androidx.compose.material.icons.filled.Notifications
import androidx.compose.material.icons.filled.NotificationsActive
import androidx.compose.material.icons.filled.Remove
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Checkbox
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TimePicker
import androidx.compose.material3.rememberTimePickerState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.content.ContextCompat
import com.example.i18n.L
import com.example.i18n.LocalAppLanguage
import com.example.i18n.txt
import com.example.reminder.BibleReminderManager

@OptIn(ExperimentalLayoutApi::class, ExperimentalMaterial3Api::class)
@Composable
fun BibleReminderDialog(
    isOpen: Boolean,
    onClose: () -> Unit
) {
    if (!isOpen) return

    val context = LocalContext.current
    val appLanguage = LocalAppLanguage.current
    val reminderManager = remember { BibleReminderManager(context) }

    var isEnabled by remember { mutableStateOf(reminderManager.isReminderEnabled()) }
    var hour by remember { mutableIntStateOf(reminderManager.getReminderHour()) }
    var minute by remember { mutableIntStateOf(reminderManager.getReminderMinute()) }
    var remind1hBefore by remember { mutableStateOf(reminderManager.isRemind1HourBeforeEnabled()) }
    var remind30mBefore by remember { mutableStateOf(reminderManager.isRemind30MinBeforeEnabled()) }
    var remindAtExactTime by remember { mutableStateOf(reminderManager.isRemindAtExactTimeEnabled()) }
    var showTimePickerModal by remember { mutableStateOf(false) }
    var testStatusText by remember { mutableStateOf<String?>(null) }

    // Gestion de la permission Android 13+ (POST_NOTIFICATIONS)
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

    var pendingPermissionAction by remember { mutableStateOf<(() -> Unit)?>(null) }

    val permissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) { isGranted ->
        hasNotificationPermission = isGranted
        if (isGranted) {
            pendingPermissionAction?.invoke()
        }
        pendingPermissionAction = null
    }

    fun ensurePermissionThen(action: () -> Unit) {
        if (!hasNotificationPermission && Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            pendingPermissionAction = action
            permissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
        } else {
            action()
        }
    }

    val (h1h, m1h) = BibleReminderManager.shiftHourMinute(hour, minute, -BibleReminderManager.LEAD_1_HOUR)
    val (h30m, m30m) = BibleReminderManager.shiftHourMinute(hour, minute, -BibleReminderManager.LEAD_30_MIN)
    val time1hStr = BibleReminderManager.formatTime(h1h, m1h, appLanguage)
    val time30mStr = BibleReminderManager.formatTime(h30m, m30m, appLanguage)
    val targetTimeStr = BibleReminderManager.formatTime(hour, minute, appLanguage)

    AlertDialog(
        onDismissRequest = onClose,
        modifier = Modifier.testTag("bible_reminder_dialog"),
        icon = {
            Icon(
                imageVector = if (isEnabled) Icons.Default.NotificationsActive else Icons.Default.Notifications,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.primary,
                modifier = Modifier.size(30.dp)
            )
        },
        title = {
            Text(
                text = L("Heure de lecture & Rappels", "Reading Time & Reminders", "Hora de lectura y Recordatorios"),
                style = MaterialTheme.typography.titleLarge,
                fontWeight = FontWeight.Bold
            )
        },
        text = {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(max = 460.dp)
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Text(
                    text = L(
                        "Choisissez votre heure quotidienne de lecture biblique. L'application vous avertit à l'heure choisie, 30 min et/ou 1 h avant.",
                        "Choose your daily Bible reading time. The app notifies you at the chosen time, 30 min and/or 1 hr before.",
                        "Elige tu hora diaria de lectura bíblica. La app te avisa a la hora elegida, 30 min y/o 1 h antes."
                    ),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )

                // Sélecteur de l'heure souhaitée chaque jour (toujours personnalisable)
                Surface(
                    modifier = Modifier.fillMaxWidth(),
                    color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.38f),
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.35f)),
                    shape = RoundedCornerShape(14.dp)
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
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = L("Heure de lecture quotidienne", "Daily reading time", "Hora de lectura diaria"),
                                    style = MaterialTheme.typography.labelMedium,
                                    fontWeight = FontWeight.Bold
                                )
                                Text(
                                    text = L("Touchez l'heure pour choisir librement", "Tap the time to customize", "Toca la hora para ajustarla"),
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }

                            Row(verticalAlignment = Alignment.CenterVertically) {
                                IconButton(
                                    onClick = {
                                        val (nh, nm) = BibleReminderManager.shiftHourMinute(hour, minute, -15)
                                        hour = nh
                                        minute = nm
                                    },
                                    modifier = Modifier.size(40.dp)
                                ) {
                                    Icon(Icons.Default.Remove, contentDescription = L("Reculer de 15 minutes", "15 minutes earlier", "15 minutos antes"), modifier = Modifier.size(18.dp))
                                }

                                Surface(
                                    shape = RoundedCornerShape(10.dp),
                                    color = MaterialTheme.colorScheme.primary,
                                    modifier = Modifier
                                        .clickable { showTimePickerModal = true }
                                        .testTag("open_bible_time_picker_button")
                                ) {
                                    Row(
                                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 7.dp),
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Icon(
                                            imageVector = Icons.Default.AccessTime,
                                            contentDescription = L("Choisir l'heure exacte", "Choose exact time", "Elegir hora exacta"),
                                            tint = MaterialTheme.colorScheme.onPrimary,
                                            modifier = Modifier.size(16.dp)
                                        )
                                        Spacer(modifier = Modifier.width(5.dp))
                                        Text(
                                            text = targetTimeStr,
                                            style = MaterialTheme.typography.titleMedium,
                                            fontWeight = FontWeight.ExtraBold,
                                            color = MaterialTheme.colorScheme.onPrimary
                                        )
                                    }
                                }

                                IconButton(
                                    onClick = {
                                        val (nh, nm) = BibleReminderManager.shiftHourMinute(hour, minute, 15)
                                        hour = nh
                                        minute = nm
                                    },
                                    modifier = Modifier.size(40.dp)
                                ) {
                                    Icon(Icons.Default.Add, contentDescription = L("Avancer de 15 minutes", "15 minutes later", "15 minutos después"), modifier = Modifier.size(18.dp))
                                }
                            }
                        }

                        FlowRow(
                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                            verticalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            listOf(
                                6 to 30,
                                7 to 0,
                                8 to 0,
                                12 to 30,
                                19 to 30,
                                21 to 0
                            ).forEach { (h, m) ->
                                FilterChip(
                                    selected = hour == h && minute == m,
                                    onClick = {
                                        hour = h
                                        minute = m
                                    },
                                    label = {
                                        Text(
                                            text = BibleReminderManager.formatTime(h, m, appLanguage),
                                            fontSize = 11.sp,
                                            fontWeight = FontWeight.SemiBold
                                        )
                                    }
                                )
                            }
                        }
                    }
                }

                // Activation des notifications locales 1h et 30min avant
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = L("Activer les rappels quotidiens", "Enable daily reminders", "Activar recordatorios diarios"),
                            style = MaterialTheme.typography.bodyMedium,
                            fontWeight = FontWeight.Bold
                        )
                        Text(
                            text = L(
                                "Notifications automatiques avant $targetTimeStr",
                                "Automatic alerts before $targetTimeStr",
                                "Notificaciones automáticas antes de las $targetTimeStr"
                            ),
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    Switch(
                        checked = isEnabled,
                        onCheckedChange = { checked ->
                            if (checked) {
                                ensurePermissionThen {
                                    isEnabled = true
                                    if (!remind1hBefore && !remind30mBefore && !remindAtExactTime) {
                                        remindAtExactTime = true
                                        remind1hBefore = true
                                        remind30mBefore = true
                                    }
                                }
                            } else {
                                isEnabled = false
                            }
                        },
                        modifier = Modifier.testTag("reminder_switch")
                    )
                }

                if (isEnabled) {
                    Surface(
                        shape = RoundedCornerShape(12.dp),
                        color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.45f),
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(
                            modifier = Modifier.padding(10.dp),
                            verticalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            Text(
                                text = L("Rappels programmés chaque jour :", "Scheduled daily reminders:", "Recordatorios diarios programados:"),
                                style = MaterialTheme.typography.labelMedium,
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.primary
                            )

                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clickable { remind1hBefore = !remind1hBefore },
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Checkbox(
                                    checked = remind1hBefore,
                                    onCheckedChange = { remind1hBefore = it },
                                    modifier = Modifier.testTag("bible_remind_1h_checkbox")
                                )
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = L("1 heure avant ($time1hStr)", "1 hour before ($time1hStr)", "1 hora antes ($time1hStr)"),
                                        style = MaterialTheme.typography.bodySmall,
                                        fontWeight = FontWeight.SemiBold
                                    )
                                    Text(
                                        text = L("Premier rappel pour préparer votre lecture", "First reminder to prepare your reading", "Primer aviso para preparar tu lectura"),
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                            }

                            HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f))

                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clickable { remind30mBefore = !remind30mBefore },
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Checkbox(
                                    checked = remind30mBefore,
                                    onCheckedChange = { remind30mBefore = it },
                                    modifier = Modifier.testTag("bible_remind_30m_checkbox")
                                )
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = L("30 minutes avant ($time30mStr)", "30 minutes before ($time30mStr)", "30 minutos antes ($time30mStr)"),
                                        style = MaterialTheme.typography.bodySmall,
                                        fontWeight = FontWeight.SemiBold
                                    )
                                    Text(
                                        text = L("Deuxième rappel juste avant l'heure prévue", "Second reminder right before scheduled time", "Segundo aviso justo antes de la hora prevista"),
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                            }
                            HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f))

                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clickable { remindAtExactTime = !remindAtExactTime },
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Checkbox(
                                    checked = remindAtExactTime,
                                    onCheckedChange = { remindAtExactTime = it },
                                    modifier = Modifier.testTag("bible_remind_exact_time_checkbox")
                                )
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = L("À l'heure choisie ($targetTimeStr)", "At chosen time ($targetTimeStr)", "A la hora elegida ($targetTimeStr)"),
                                        style = MaterialTheme.typography.bodySmall,
                                        fontWeight = FontWeight.SemiBold
                                    )
                                    Text(
                                        text = L("Rappel quotidien principal à l'heure exacte", "Main daily reminder at exact time", "Recordatorio diario principal a la hora exacta"),
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                            }
                        }
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        OutlinedButton(
                            onClick = {
                                ensurePermissionThen {
                                    reminderManager.scheduleDailyReminders(hour, minute, remind1hBefore, remind30mBefore, remindAtExactTime)
                                    reminderManager.sendTestNotificationNow(BibleReminderManager.LEAD_1_HOUR)
                                    testStatusText = txt(
                                        "Notification de test « 1 h avant » envoyée !",
                                        "Test notification “1 hr before” sent!",
                                        "¡Notificación de prueba «1 h antes» enviada!",
                                        appLanguage
                                    )
                                }
                            },
                            contentPadding = PaddingValues(horizontal = 6.dp, vertical = 6.dp),
                            modifier = Modifier
                                .weight(1f)
                                .testTag("test_notification_1h_button")
                        ) {
                            Text(L("Test 1 h", "Test 1 hr", "Prueba 1 h"), fontSize = 11.sp)
                        }

                        OutlinedButton(
                            onClick = {
                                ensurePermissionThen {
                                    reminderManager.scheduleDailyReminders(hour, minute, remind1hBefore, remind30mBefore, remindAtExactTime)
                                    reminderManager.sendTestNotificationNow(BibleReminderManager.LEAD_30_MIN)
                                    testStatusText = txt(
                                        "Notification de test « 30 min avant » envoyée !",
                                        "Test notification “30 min before” sent!",
                                        "¡Notificación de prueba «30 min antes» enviada!",
                                        appLanguage
                                    )
                                }
                            },
                            contentPadding = PaddingValues(horizontal = 6.dp, vertical = 6.dp),
                            modifier = Modifier
                                .weight(1f)
                                .testTag("test_notification_button")
                        ) {
                            Text(L("Test 30m", "Test 30m", "Prueba 30m"), fontSize = 11.sp)
                        }

                        OutlinedButton(
                            onClick = {
                                ensurePermissionThen {
                                    reminderManager.scheduleDailyReminders(hour, minute, remind1hBefore, remind30mBefore, remindAtExactTime)
                                    reminderManager.sendTestNotificationNow(BibleReminderManager.LEAD_AT_TIME)
                                    testStatusText = txt(
                                        "Notification de test « à $targetTimeStr » envoyée !",
                                        "Test notification “at $targetTimeStr” sent!",
                                        "¡Notificación de prueba «a las $targetTimeStr» enviada!",
                                        appLanguage
                                    )
                                }
                            },
                            contentPadding = PaddingValues(horizontal = 6.dp, vertical = 6.dp),
                            modifier = Modifier
                                .weight(1f)
                                .testTag("test_notification_at_time_button")
                        ) {
                            Icon(Icons.Default.Alarm, contentDescription = null, modifier = Modifier.size(14.dp))
                            Spacer(modifier = Modifier.width(3.dp))
                            Text(L("Test $targetTimeStr", "Test $targetTimeStr", "Prueba $targetTimeStr"), fontSize = 11.sp)
                        }
                    }

                    if (!testStatusText.isNullOrBlank()) {
                        Text(
                            text = testStatusText.orEmpty(),
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.primary,
                            fontWeight = FontWeight.Medium
                        )
                    }
                }
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    if (isEnabled && (remind1hBefore || remind30mBefore || remindAtExactTime)) {
                        reminderManager.scheduleDailyReminders(
                            hour = hour,
                            minute = minute,
                            remind1HourBefore = remind1hBefore,
                            remind30MinBefore = remind30mBefore,
                            remindAtExactTime = remindAtExactTime
                        )
                    } else {
                        reminderManager.cancelDailyReminder()
                    }
                    onClose()
                },
                modifier = Modifier.testTag("save_reminder_button")
            ) {
                Text(L("Enregistrer", "Save", "Guardar"))
            }
        },
        dismissButton = {
            TextButton(onClick = onClose) {
                Text(L("Annuler", "Cancel", "Cancelar"))
            }
        }
    )

    if (showTimePickerModal) {
        val timePickerState = rememberTimePickerState(
            initialHour = hour,
            initialMinute = minute,
            is24Hour = true
        )
        AlertDialog(
            onDismissRequest = { showTimePickerModal = false },
            title = {
                Text(
                    text = L("Choisir l'heure de lecture", "Choose reading time", "Elegir hora de lectura"),
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold
                )
            },
            text = {
                TimePicker(state = timePickerState)
            },
            confirmButton = {
                Button(
                    onClick = {
                        hour = timePickerState.hour
                        minute = timePickerState.minute
                        showTimePickerModal = false
                    },
                    modifier = Modifier.testTag("confirm_bible_time_picker_button")
                ) {
                    Text(L("Valider", "Confirm", "Confirmar"))
                }
            },
            dismissButton = {
                TextButton(onClick = { showTimePickerModal = false }) {
                    Text(L("Annuler", "Cancel", "Cancelar"))
                }
            }
        )
    }
}
