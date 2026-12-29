package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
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
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Add
import androidx.compose.material.icons.outlined.CheckCircle
import androidx.compose.material.icons.outlined.DeleteOutline
import androidx.compose.material.icons.outlined.Edit
import androidx.compose.material.icons.outlined.RadioButtonUnchecked
import androidx.compose.material.icons.outlined.WorkOutline
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExposedDropdownMenuBox
import androidx.compose.material3.ExposedDropdownMenuDefaults
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.MenuAnchorType
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.SegmentedButton
import androidx.compose.material3.SegmentedButtonDefaults
import androidx.compose.material3.SingleChoiceSegmentedButtonRow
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
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.data.BlockCategory
import com.example.data.DateUtils
import com.example.data.ScheduleType
import com.example.data.TimetableBlock
import com.example.data.UserProfile
import com.example.ui.components.SoftPill

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun TimetableScreen(
    profile: UserProfile?,
    blocks: List<TimetableBlock>,
    onToggleDone: (TimetableBlock) -> Unit,
    onSaveBlock: (TimetableBlock, () -> Unit) -> Unit,
    onDeleteBlock: (String) -> Unit,
    onToggleLightStudy: (Boolean) -> Unit,
    onUpdateInternshipHours: (String, String) -> Unit,
    modifier: Modifier = Modifier
) {
    val tz = profile?.timezone ?: DateUtils.DEFAULT_TIMEZONE
    val todayKey = remember(tz) { DateUtils.todayKey(tz) }
    var selectedType by remember {
        mutableStateOf(if (DateUtils.isWeekend(tz)) ScheduleType.WEEKEND else ScheduleType.WEEKDAY)
    }
    var editingBlock by remember { mutableStateOf<TimetableBlock?>(null) }
    var showAddDialog by remember { mutableStateOf(false) }
    var showInternshipDialog by remember { mutableStateOf(false) }

    val filtered = remember(blocks, selectedType) {
        blocks.filter { it.scheduleType == selectedType.name }.sortedBy { it.startMinutes }
    }

    Box(modifier = modifier.fillMaxSize(), contentAlignment = Alignment.TopCenter) {
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .widthIn(max = 820.dp),
            contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 12.dp, bottom = 92.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            item {
                SingleChoiceSegmentedButtonRow(modifier = Modifier.fillMaxWidth()) {
                    ScheduleType.entries.forEachIndexed { idx, type ->
                        SegmentedButton(
                            shape = SegmentedButtonDefaults.itemShape(idx, ScheduleType.entries.size),
                            onClick = { selectedType = type },
                            selected = selectedType == type,
                            modifier = Modifier.testTag("schedule_tab_${type.name.lowercase()}")
                        ) {
                            Text(type.displayName)
                        }
                    }
                }
            }

            // Light-Study Mode toggle + Internship Window card
            item {
                Surface(
                    shape = MaterialTheme.shapes.large,
                    color = MaterialTheme.colorScheme.surface,
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Column(modifier = Modifier.weight(1f).padding(end = 12.dp)) {
                                Text("Light-Study Mode (Busy Days)", style = MaterialTheme.typography.titleSmall)
                                Text(
                                    "Trims DSA blocks to calm 15-minute essentials when exams or internship run late.",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                            Switch(
                                checked = profile?.lightStudyMode == true,
                                onCheckedChange = onToggleLightStudy,
                                modifier = Modifier.testTag("light_study_switch")
                            )
                        }
                        Surface(
                            shape = MaterialTheme.shapes.small,
                            color = MaterialTheme.colorScheme.surfaceVariant,
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable { showInternshipDialog = true }
                        ) {
                            Row(
                                modifier = Modifier.padding(12.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Icon(
                                    Icons.Outlined.WorkOutline,
                                    contentDescription = null,
                                    tint = MaterialTheme.colorScheme.secondary,
                                    modifier = Modifier.size(18.dp)
                                )
                                Spacer(modifier = Modifier.width(10.dp))
                                Text(
                                    text = "Flexible internship: ${profile?.internshipStartTime ?: "17:30"} – ${profile?.internshipEndTime ?: "19:30"}",
                                    style = MaterialTheme.typography.bodyMedium,
                                    modifier = Modifier.weight(1f)
                                )
                                Text(
                                    text = "Adjust",
                                    style = MaterialTheme.typography.labelMedium,
                                    color = MaterialTheme.colorScheme.primary
                                )
                            }
                        }
                    }
                }
            }

            items(filtered, key = { it.id }) { block ->
                val isDone = block.completedToday == todayKey
                val cat = BlockCategory.safeParse(block.category)
                val catBg = when (cat) {
                    BlockCategory.DSA -> MaterialTheme.colorScheme.primaryContainer
                    BlockCategory.REVISION -> MaterialTheme.colorScheme.secondaryContainer
                    BlockCategory.INTERNSHIP -> MaterialTheme.colorScheme.tertiaryContainer
                    else -> MaterialTheme.colorScheme.surfaceVariant
                }
                val catFg = when (cat) {
                    BlockCategory.DSA -> MaterialTheme.colorScheme.onPrimaryContainer
                    BlockCategory.REVISION -> MaterialTheme.colorScheme.onSecondaryContainer
                    BlockCategory.INTERNSHIP -> MaterialTheme.colorScheme.onTertiaryContainer
                    else -> MaterialTheme.colorScheme.onSurfaceVariant
                }

                Surface(
                    shape = MaterialTheme.shapes.medium,
                    color = MaterialTheme.colorScheme.surface,
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 10.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        IconButton(
                            onClick = { onToggleDone(block) },
                            modifier = Modifier.testTag("toggle_block_${block.id}")
                        ) {
                            Icon(
                                imageVector = if (isDone) Icons.Outlined.CheckCircle else Icons.Outlined.RadioButtonUnchecked,
                                contentDescription = if (isDone) "Mark not done" else "Mark done manually",
                                tint = if (isDone) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = "${DateUtils.formatMinutesOfDay(block.startMinutes.toInt())} – ${DateUtils.formatMinutesOfDay(block.endMinutes.toInt())}",
                                style = MaterialTheme.typography.labelMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                            Text(
                                text = block.title,
                                style = MaterialTheme.typography.titleSmall,
                                fontWeight = FontWeight.SemiBold
                            )
                            Spacer(modifier = Modifier.height(4.dp))
                            Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                SoftPill(text = cat.displayName, containerColor = catBg, contentColor = catFg)
                                if (profile?.lightStudyMode == true && block.lightStudyMinutes > 0L) {
                                    SoftPill(
                                        text = "Light: ${block.lightStudyMinutes}m",
                                        containerColor = MaterialTheme.colorScheme.tertiaryContainer,
                                        contentColor = MaterialTheme.colorScheme.onTertiaryContainer
                                    )
                                }
                            }
                        }
                        IconButton(onClick = { editingBlock = block }) {
                            Icon(Icons.Outlined.Edit, contentDescription = "Edit activity")
                        }
                        IconButton(onClick = { onDeleteBlock(block.id) }) {
                            Icon(
                                Icons.Outlined.DeleteOutline,
                                contentDescription = "Delete activity",
                                tint = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                }
            }
        }

        FloatingActionButton(
            onClick = { showAddDialog = true },
            containerColor = MaterialTheme.colorScheme.primary,
            contentColor = MaterialTheme.colorScheme.onPrimary,
            modifier = Modifier
                .align(Alignment.BottomEnd)
                .padding(20.dp)
                .testTag("add_timetable_block_fab")
        ) {
            Icon(Icons.Outlined.Add, contentDescription = "Add schedule activity")
        }
    }

    if (showAddDialog || editingBlock != null) {
        TimetableEditDialog(
            initial = editingBlock ?: TimetableBlock(
                scheduleType = selectedType.name,
                category = BlockCategory.DSA.name,
                startMinutes = 18 * 60L,
                endMinutes = 19 * 60L,
                lightStudyMinutes = 15L,
                sortOrder = (filtered.size + 1).toLong()
            ),
            onDismiss = {
                showAddDialog = false
                editingBlock = null
            },
            onSave = { updated ->
                onSaveBlock(updated) {
                    showAddDialog = false
                    editingBlock = null
                }
            }
        )
    }

    if (showInternshipDialog) {
        InternshipTimeDialog(
            currentStart = profile?.internshipStartTime ?: "17:30",
            currentEnd = profile?.internshipEndTime ?: "19:30",
            onDismiss = { showInternshipDialog = false },
            onSave = { start, end ->
                onUpdateInternshipHours(start, end)
                showInternshipDialog = false
            }
        )
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun TimetableEditDialog(
    initial: TimetableBlock,
    onDismiss: () -> Unit,
    onSave: (TimetableBlock) -> Unit
) {
    var title by remember { mutableStateOf(initial.title) }
    var startText by remember {
        mutableStateOf(
            DateUtils.formatTimeHHmm(
                (initial.startMinutes / 60).toInt(),
                (initial.startMinutes % 60).toInt()
            )
        )
    }
    var endText by remember {
        mutableStateOf(
            DateUtils.formatTimeHHmm(
                (initial.endMinutes / 60).toInt(),
                (initial.endMinutes % 60).toInt()
            )
        )
    }
    var lightMins by remember { mutableStateOf(initial.lightStudyMinutes.toString()) }
    var category by remember { mutableStateOf(BlockCategory.safeParse(initial.category)) }
    var catExpanded by remember { mutableStateOf(false) }
    var localError by remember { mutableStateOf<String?>(null) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(if (initial.id.isBlank()) "Add Activity" else "Edit Activity") },
        text = {
            Column(
                modifier = Modifier.verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                OutlinedTextField(
                    value = title,
                    onValueChange = { title = it },
                    label = { Text("Activity title") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(
                        value = startText,
                        onValueChange = { startText = it },
                        label = { Text("Start (HH:mm)") },
                        singleLine = true,
                        modifier = Modifier.weight(1f)
                    )
                    OutlinedTextField(
                        value = endText,
                        onValueChange = { endText = it },
                        label = { Text("End (HH:mm)") },
                        singleLine = true,
                        modifier = Modifier.weight(1f)
                    )
                }
                ExposedDropdownMenuBox(
                    expanded = catExpanded,
                    onExpandedChange = { catExpanded = it }
                ) {
                    OutlinedTextField(
                        value = category.displayName,
                        onValueChange = {},
                        readOnly = true,
                        label = { Text("Category") },
                        trailingIcon = { ExposedDropdownMenuDefaults.TrailingIcon(expanded = catExpanded) },
                        modifier = Modifier
                            .menuAnchor(MenuAnchorType.PrimaryNotEditable)
                            .fillMaxWidth()
                    )
                    ExposedDropdownMenu(
                        expanded = catExpanded,
                        onDismissRequest = { catExpanded = false }
                    ) {
                        BlockCategory.entries.forEach { option ->
                            DropdownMenuItem(
                                text = { Text(option.displayName) },
                                onClick = {
                                    category = option
                                    catExpanded = false
                                }
                            )
                        }
                    }
                }
                OutlinedTextField(
                    value = lightMins,
                    onValueChange = { lightMins = it.filter(Char::isDigit) },
                    label = { Text("Light-study minutes (optional)") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                if (localError != null) {
                    Text(localError!!, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.error)
                }
            }
        },
        confirmButton = {
            Button(onClick = {
                val s = DateUtils.parseTimeHHmm(startText.trim())
                val e = DateUtils.parseTimeHHmm(endText.trim())
                if (title.isBlank()) {
                    localError = "Enter an activity name."
                    return@Button
                }
                if (s == null || e == null) {
                    localError = "Use 24h HH:mm format, e.g. 17:30."
                    return@Button
                }
                val startM = s.first * 60L + s.second
                val endM = e.first * 60L + e.second
                if (endM <= startM) {
                    localError = "End time must be after start time."
                    return@Button
                }
                onSave(
                    initial.copy(
                        title = title.trim(),
                        category = category.name,
                        startMinutes = startM,
                        endMinutes = endM,
                        lightStudyMinutes = (lightMins.toLongOrNull() ?: 0L).coerceIn(0L, 300L)
                    )
                )
            }) {
                Text("Save")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("Cancel") }
        }
    )
}

@Composable
private fun InternshipTimeDialog(
    currentStart: String,
    currentEnd: String,
    onDismiss: () -> Unit,
    onSave: (String, String) -> Unit
) {
    var start by remember { mutableStateOf(currentStart) }
    var end by remember { mutableStateOf(currentEnd) }
    var err by remember { mutableStateOf<String?>(null) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Adjust Internship Hours") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Text(
                    "Set your flexible internship block in 24-hour Asia/Kolkata time.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                OutlinedTextField(
                    value = start,
                    onValueChange = { start = it },
                    label = { Text("Start (HH:mm)") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = end,
                    onValueChange = { end = it },
                    label = { Text("End (HH:mm)") },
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
                val s = DateUtils.parseTimeHHmm(start.trim())
                val e = DateUtils.parseTimeHHmm(end.trim())
                if (s == null || e == null) {
                    err = "Please use HH:mm (e.g. 17:30)."
                } else {
                    onSave(start.trim(), end.trim())
                }
            }) { Text("Save") }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text("Cancel") } }
    )
}
