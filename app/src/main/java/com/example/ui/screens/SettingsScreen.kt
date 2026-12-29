package com.example.ui.screens

import android.Manifest
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Build
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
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
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.DeleteForever
import androidx.compose.material.icons.outlined.Download
import androidx.compose.material.icons.outlined.Edit
import androidx.compose.material.icons.outlined.Logout
import androidx.compose.material.icons.outlined.NotificationsActive
import androidx.compose.material.icons.outlined.Snooze
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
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
import androidx.compose.ui.unit.dp
import androidx.core.content.ContextCompat
import com.example.data.DateUtils
import com.example.data.MentorLanguage
import com.example.data.ReminderItem
import com.example.data.ThemeMode
import com.example.data.UserProfile
import com.example.notifications.ReminderReceiver
import com.example.ui.components.SoftPill

@Composable
fun SettingsScreen(
    profile: UserProfile?,
    reminders: List<ReminderItem>,
    onUpdatePlacementDate: (String) -> Unit,
    onSetThemeMode: (ThemeMode) -> Unit,
    onSetMentorLanguage: (MentorLanguage) -> Unit,
    onUpdateReminder: (ReminderItem, Int, Int, Boolean, Long, String?) -> Unit,
    onExportJson: () -> String,
    onDeleteAllData: () -> Unit,
    onSignOut: () -> Unit,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    var placementDateDraft by remember(profile?.placementDate) {
        mutableStateOf(profile?.placementDate ?: DateUtils.addDays(DateUtils.todayKey(), 180))
    }
    var hasNotifPermission by remember {
        mutableStateOf(
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                ContextCompat.checkSelfPermission(context, Manifest.permission.POST_NOTIFICATIONS) == PackageManager.PERMISSION_GRANTED
            } else true
        )
    }
    val permissionLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestPermission()
    ) { granted ->
        hasNotifPermission = granted
    }

    var editingReminder by remember { mutableStateOf<ReminderItem?>(null) }
    var showDeleteConfirm by remember { mutableStateOf(false) }

    val themeMode = ThemeMode.safeParse(profile?.darkThemeMode)
    val mentorLang = MentorLanguage.safeParse(profile?.mentorLanguage)

    Box(modifier = modifier.fillMaxSize(), contentAlignment = Alignment.TopCenter) {
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .widthIn(max = 820.dp),
            contentPadding = PaddingValues(horizontal = 16.dp, vertical = 12.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            // Placement Countdown & Timezone
            item {
                Surface(
                    shape = MaterialTheme.shapes.large,
                    color = MaterialTheme.colorScheme.surface,
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        Text("Placement & Timezone", style = MaterialTheme.typography.titleMedium)
                        SoftPill(
                            text = "Timezone: ${profile?.timezone ?: DateUtils.DEFAULT_TIMEZONE} (strict midnight cutoff)",
                            containerColor = MaterialTheme.colorScheme.secondaryContainer,
                            contentColor = MaterialTheme.colorScheme.onSecondaryContainer
                        )
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            OutlinedTextField(
                                value = placementDateDraft,
                                onValueChange = { placementDateDraft = it.take(10) },
                                label = { Text("Placement date (YYYY-MM-DD)") },
                                singleLine = true,
                                modifier = Modifier.weight(1f).testTag("placement_date_input")
                            )
                            Button(
                                onClick = {
                                    if (placementDateDraft.matches(Regex("^\\d{4}-\\d{2}-\\d{2}$"))) {
                                        onUpdatePlacementDate(placementDateDraft)
                                    }
                                }
                            ) {
                                Text("Save")
                            }
                        }
                    }
                }
            }

            // Appearance & Mentor Language
            item {
                Surface(
                    shape = MaterialTheme.shapes.large,
                    color = MaterialTheme.colorScheme.surface,
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        Text("Appearance", style = MaterialTheme.typography.titleMedium)
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            ThemeMode.entries.forEach { mode ->
                                FilterChip(
                                    selected = themeMode == mode,
                                    onClick = { onSetThemeMode(mode) },
                                    label = { Text(mode.displayName) },
                                    modifier = Modifier.testTag("theme_${mode.name.lowercase()}")
                                )
                            }
                        }
                        Spacer(modifier = Modifier.height(4.dp))
                        Text("AI Mentor Language", style = MaterialTheme.typography.titleMedium)
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            MentorLanguage.entries.forEach { lang ->
                                FilterChip(
                                    selected = mentorLang == lang,
                                    onClick = { onSetMentorLanguage(lang) },
                                    label = { Text(lang.displayName) }
                                )
                            }
                        }
                    }
                }
            }

            // Smart Reminder System (Asia/Kolkata)
            item {
                Surface(
                    shape = MaterialTheme.shapes.large,
                    color = MaterialTheme.colorScheme.surface,
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text("Smart Reminders (Asia/Kolkata)", style = MaterialTheme.typography.titleMedium)
                                Text(
                                    "Scheduled natively on your device with AlarmManager — works even when the app is closed.",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }
                        if (!hasNotifPermission && Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                            Button(
                                onClick = { permissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS) },
                                modifier = Modifier.fillMaxWidth().testTag("request_notif_permission_button")
                            ) {
                                Icon(Icons.Outlined.NotificationsActive, null)
                                Spacer(modifier = Modifier.width(8.dp))
                                Text("Allow Notification Permission")
                            }
                        } else {
                            OutlinedButton(
                                onClick = {
                                    val testIntent = Intent(context, ReminderReceiver::class.java).apply {
                                        putExtra("extra_reminder_id", "test_ping")
                                        putExtra("extra_label", "DSA Journey Reminder")
                                        putExtra("extra_message", "Notifications are active! Ready for your 5-minute quick start?")
                                    }
                                    context.sendBroadcast(testIntent)
                                }
                            ) {
                                Icon(Icons.Outlined.NotificationsActive, null)
                                Spacer(modifier = Modifier.width(8.dp))
                                Text("Send Real Notification Test")
                            }
                        }
                    }
                }
            }

            items(reminders.sortedBy { it.sortOrder }, key = { it.id }) { rem ->
                Surface(
                    shape = MaterialTheme.shapes.medium,
                    color = MaterialTheme.colorScheme.surface,
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = DateUtils.formatHourMinute12h(rem.hour.toInt(), rem.minute.toInt()),
                                style = MaterialTheme.typography.titleMedium,
                                color = MaterialTheme.colorScheme.primary
                            )
                            Text(rem.label, style = MaterialTheme.typography.titleSmall)
                            Text(
                                rem.message,
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        IconButton(onClick = {
                            val snoozeUntil = System.currentTimeMillis() + 15 * 60 * 1000L
                            onUpdateReminder(rem, rem.hour.toInt(), rem.minute.toInt(), true, snoozeUntil, "Snoozed '${rem.label}' for 15 min.")
                        }) {
                            Icon(Icons.Outlined.Snooze, contentDescription = "Snooze 15 minutes")
                        }
                        IconButton(onClick = { editingReminder = rem }) {
                            Icon(Icons.Outlined.Edit, contentDescription = "Reschedule reminder")
                        }
                        Switch(
                            checked = rem.enabled,
                            onCheckedChange = { enabled ->
                                onUpdateReminder(rem, rem.hour.toInt(), rem.minute.toInt(), enabled, 0L, null)
                            }
                        )
                    }
                }
            }

            // Data Export & Account Safety
            item {
                Surface(
                    shape = MaterialTheme.shapes.large,
                    color = MaterialTheme.colorScheme.surface,
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        Text("Data & Account", style = MaterialTheme.typography.titleMedium)
                        OutlinedButton(
                            onClick = {
                                val json = onExportJson()
                                val share = Intent(Intent.ACTION_SEND).apply {
                                    type = "application/json"
                                    putExtra(Intent.EXTRA_SUBJECT, "DSA Journey Export")
                                    putExtra(Intent.EXTRA_TEXT, json)
                                }
                                context.startActivity(Intent.createChooser(share, "Export DSA Journey data"))
                            },
                            modifier = Modifier.fillMaxWidth().testTag("export_data_button")
                        ) {
                            Icon(Icons.Outlined.Download, null)
                            Spacer(modifier = Modifier.width(8.dp))
                            Text("Export All Data (JSON)")
                        }
                        OutlinedButton(
                            onClick = onSignOut,
                            modifier = Modifier.fillMaxWidth().testTag("sign_out_button")
                        ) {
                            Icon(Icons.Outlined.Logout, null)
                            Spacer(modifier = Modifier.width(8.dp))
                            Text("Sign Out")
                        }
                        Button(
                            onClick = { showDeleteConfirm = true },
                            colors = ButtonDefaults.buttonColors(
                                containerColor = MaterialTheme.colorScheme.errorContainer,
                                contentColor = MaterialTheme.colorScheme.error
                            ),
                            modifier = Modifier.fillMaxWidth().testTag("delete_data_button")
                        ) {
                            Icon(Icons.Outlined.DeleteForever, null)
                            Spacer(modifier = Modifier.width(8.dp))
                            Text("Delete All My Data")
                        }
                    }
                }
            }

            item { Spacer(modifier = Modifier.height(20.dp)) }
        }
    }

    if (editingReminder != null) {
        val rem = editingReminder!!
        var timeDraft by remember(rem.id) {
            mutableStateOf(DateUtils.formatTimeHHmm(rem.hour.toInt(), rem.minute.toInt()))
        }
        var err by remember { mutableStateOf<String?>(null) }

        AlertDialog(
            onDismissRequest = { editingReminder = null },
            title = { Text("Reschedule: ${rem.label}") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(
                        "Enter time in 24-hour Asia/Kolkata format (e.g. 20:30 for 8:30 PM).",
                        style = MaterialTheme.typography.bodySmall
                    )
                    OutlinedTextField(
                        value = timeDraft,
                        onValueChange = { timeDraft = it },
                        label = { Text("Time (HH:mm)") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                    if (err != null) {
                        Text(err!!, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.error)
                    }
                }
            },
            confirmButton = {
                Button(onClick = {
                    val parsed = DateUtils.parseTimeHHmm(timeDraft.trim())
                    if (parsed == null) {
                        err = "Use HH:mm format."
                    } else {
                        onUpdateReminder(rem, parsed.first, parsed.second, rem.enabled, 0L, "Reminder rescheduled to ${timeDraft.trim()}.")
                        editingReminder = null
                    }
                }) { Text("Save") }
            },
            dismissButton = { TextButton(onClick = { editingReminder = null }) { Text("Cancel") } }
        )
    }

    if (showDeleteConfirm) {
        AlertDialog(
            onDismissRequest = { showDeleteConfirm = false },
            title = { Text("Delete all account data?") },
            text = {
                Text("This permanently deletes your practice logs, tracked problems, timetable, reminders, confusion notes, and roadmap progress from Firestore.")
            },
            confirmButton = {
                Button(
                    onClick = {
                        showDeleteConfirm = false
                        onDeleteAllData()
                    },
                    colors = ButtonDefaults.buttonColors(
                        containerColor = MaterialTheme.colorScheme.error,
                        contentColor = MaterialTheme.colorScheme.onError
                    )
                ) {
                    Text("Delete everything")
                }
            },
            dismissButton = {
                TextButton(onClick = { showDeleteConfirm = false }) { Text("Cancel") }
            }
        )
    }
}
