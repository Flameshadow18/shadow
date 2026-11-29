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
import com.example.reminder.BibleReminderManager

@OptIn(ExperimentalLayoutApi::class, ExperimentalMaterial3Api::class)
@Composable
fun BibleReminderDialog(
    isOpen: Boolean,
    onClose: () -> Unit
) {
    if (!isOpen) return

    val context = LocalContext.current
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
    val time1hStr = BibleReminderManager.formatTimeFr(h1h, m1h)
    val time30mStr = BibleReminderManager.formatTimeFr(h30m, m30m)
    val targetTimeStr = BibleReminderManager.formatTimeFr(hour, minute)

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
                text = "Heure de lecture & Rappels",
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
                    text = "Choisissez votre heure quotidienne de lecture biblique. L'application vous avertit à l'heure choisie, 30 min et/ou 1 h avant.",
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
                                    text = "Heure de lecture quotidienne",
                                    style = MaterialTheme.typography.labelMedium,
                                    fontWeight = FontWeight.Bold
                                )
                                Text(
                                    text = "Touchez l'heure pour choisir librement",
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
                                    Icon(Icons.Default.Remove, contentDescription = "Reculer de 15 minutes", modifier = Modifier.size(18.dp))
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
                                            contentDescription = "Choisir l'heure exacte",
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
                                    Icon(Icons.Default.Add, contentDescription = "Avancer de 15 minutes", modifier = Modifier.size(18.dp))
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
                                            text = BibleReminderManager.formatTimeFr(h, m),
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
                            text = "Activer les rappels quotidiens",
                            style = MaterialTheme.typography.bodyMedium,
                            fontWeight = FontWeight.Bold
                        )
                        Text(
                            text = "Notifications automatiques avant $targetTimeStr",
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
                                text = "Rappels programmés chaque jour :",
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
                                        text = "1 heure avant ($time1hStr)",
                                        style = MaterialTheme.typography.bodySmall,
                                        fontWeight = FontWeight.SemiBold
                                    )
                                    Text(
                                        text = "Premier rappel pour préparer votre lecture",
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
                                        text = "30 minutes avant ($time30mStr)",
                                        style = MaterialTheme.typography.bodySmall,
                                        fontWeight = FontWeight.SemiBold
                                    )
                                    Text(
                                        text = "Deuxième rappel juste avant l'heure prévue",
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
                                        text = "À l'heure choisie ($targetTimeStr)",
                                        style = MaterialTheme.typography.bodySmall,
                                        fontWeight = FontWeight.SemiBold
                                    )
                                    Text(
                                        text = "Rappel quotidien principal à l'heure exacte",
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
                                    testStatusText = "Notification de test « 1 h avant » envoyée !"
                                }
                            },
                            contentPadding = PaddingValues(horizontal = 6.dp, vertical = 6.dp),
                            modifier = Modifier
                                .weight(1f)
                                .testTag("test_notification_1h_button")
                        ) {
                            Text("Test 1 h", fontSize = 11.sp)
                        }

                        OutlinedButton(
                            onClick = {
                                ensurePermissionThen {
                                    reminderManager.scheduleDailyReminders(hour, minute, remind1hBefore, remind30mBefore, remindAtExactTime)
                                    reminderManager.sendTestNotificationNow(BibleReminderManager.LEAD_30_MIN)
                                    testStatusText = "Notification de test « 30 min avant » envoyée !"
                                }
                            },
                            contentPadding = PaddingValues(horizontal = 6.dp, vertical = 6.dp),
                            modifier = Modifier
                                .weight(1f)
                                .testTag("test_notification_button")
                        ) {
                            Text("Test 30m", fontSize = 11.sp)
                        }

                        OutlinedButton(
                            onClick = {
                                ensurePermissionThen {
                                    reminderManager.scheduleDailyReminders(hour, minute, remind1hBefore, remind30mBefore, remindAtExactTime)
                                    reminderManager.sendTestNotificationNow(BibleReminderManager.LEAD_AT_TIME)
                                    testStatusText = "Notification de test « à $targetTimeStr » envoyée !"
                                }
                            },
                            contentPadding = PaddingValues(horizontal = 6.dp, vertical = 6.dp),
                            modifier = Modifier
                                .weight(1f)
                                .testTag("test_notification_at_time_button")
                        ) {
                            Icon(Icons.Default.Alarm, contentDescription = null, modifier = Modifier.size(14.dp))
                            Spacer(modifier = Modifier.width(3.dp))
                            Text("Test $targetTimeStr", fontSize = 11.sp)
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
                Text("Enregistrer")
            }
        },
        dismissButton = {
            TextButton(onClick = onClose) {
                Text("Annuler")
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
                    text = "Choisir l'heure de lecture",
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
                    Text("Valider")
                }
            },
            dismissButton = {
                TextButton(onClick = { showTimePickerModal = false }) {
                    Text("Annuler")
                }
            }
        )
    }
}
