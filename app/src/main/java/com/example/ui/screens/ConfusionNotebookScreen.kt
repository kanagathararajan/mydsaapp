package com.example.ui.screens

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.BorderStroke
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
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Add
import androidx.compose.material.icons.outlined.CheckCircle
import androidx.compose.material.icons.outlined.DeleteOutline
import androidx.compose.material.icons.outlined.Edit
import androidx.compose.material.icons.outlined.ExpandLess
import androidx.compose.material.icons.outlined.ExpandMore
import androidx.compose.material.icons.outlined.MenuBook
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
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
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.data.ConfusionNote
import com.example.data.ConfusionType
import com.example.data.DateUtils
import com.example.data.PatternComparison
import com.example.data.SeedCatalog
import com.example.data.UnderstandingLevel
import com.example.ui.components.CodeBlockCard
import com.example.ui.components.EmptyStateCard
import com.example.ui.components.SoftPill

@Composable
fun ConfusionNotebookScreen(
    notes: List<ConfusionNote>,
    timezoneId: String,
    onSaveNote: (ConfusionNote, () -> Unit) -> Unit,
    onAdvanceRevision: (ConfusionNote) -> Unit,
    onDeleteNote: (String) -> Unit,
    modifier: Modifier = Modifier
) {
    val todayKey = remember(timezoneId) { DateUtils.todayKey(timezoneId) }
    var expandedComparisonId by remember { mutableStateOf("prefix_vs_window") }
    var showAdd by remember { mutableStateOf(false) }
    var editing by remember { mutableStateOf<ConfusionNote?>(null) }

    Box(modifier = modifier.fillMaxSize(), contentAlignment = Alignment.TopCenter) {
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .widthIn(max = 820.dp),
            contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 12.dp, bottom = 92.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            item {
                Text(
                    text = "Pattern Comparison Cards",
                    style = MaterialTheme.typography.headlineSmall
                )
                Spacer(modifier = Modifier.height(2.dp))
                Text(
                    text = "Quick side-by-side reminders for the patterns students mix up most.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }

            items(SeedCatalog.patternComparisons, key = { it.id }) { card ->
                PatternComparisonCard(
                    card = card,
                    expanded = expandedComparisonId == card.id,
                    onToggle = {
                        expandedComparisonId = if (expandedComparisonId == card.id) "" else card.id
                    }
                )
            }

            item {
                Spacer(modifier = Modifier.height(8.dp))
                Text(
                    text = "My Confusion Notes (Spaced Revision: 1, 3, 7, 14 days)",
                    style = MaterialTheme.typography.headlineSmall
                )
            }

            if (notes.isEmpty()) {
                item {
                    EmptyStateCard(
                        icon = Icons.Outlined.MenuBook,
                        title = "Your notebook is ready",
                        subtitle = "Log any confusing concept, pattern mix-up, unsolved problem, or question. We'll schedule calm spaced revisions at 1, 3, 7, and 14 days."
                    )
                }
            } else {
                items(notes.sortedBy { it.nextRevisionDate }, key = { it.id }) { note ->
                    val isDue = note.nextRevisionDate.isNotBlank() && note.nextRevisionDate <= todayKey
                    val level = UnderstandingLevel.safeParse(note.understandingLevel)
                    val type = ConfusionType.safeParse(note.noteType)
                    val nextDays = DateUtils.spacedRevisionDays((note.revisionStage.toInt() + 1).coerceAtMost(4))

                    Surface(
                        shape = MaterialTheme.shapes.large,
                        color = MaterialTheme.colorScheme.surface,
                        border = BorderStroke(
                            width = if (isDue) 1.5.dp else 1.dp,
                            color = if (isDue) MaterialTheme.colorScheme.secondary else MaterialTheme.colorScheme.outlineVariant
                        ),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = if (note.confusingWith.isNotBlank()) "${note.title} vs ${note.confusingWith}" else note.title,
                                        style = MaterialTheme.typography.titleMedium,
                                        fontWeight = FontWeight.SemiBold
                                    )
                                    Spacer(modifier = Modifier.height(4.dp))
                                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                        SoftPill(
                                            text = type.displayName,
                                            containerColor = MaterialTheme.colorScheme.surfaceVariant,
                                            contentColor = MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                        SoftPill(
                                            text = level.displayName,
                                            containerColor = when (level) {
                                                UnderstandingLevel.CLEAR -> MaterialTheme.colorScheme.primaryContainer
                                                UnderstandingLevel.LEARNING -> MaterialTheme.colorScheme.tertiaryContainer
                                                UnderstandingLevel.FUZZY -> MaterialTheme.colorScheme.secondaryContainer
                                            },
                                            contentColor = MaterialTheme.colorScheme.onSurface
                                        )
                                    }
                                }
                                IconButton(onClick = { editing = note }) {
                                    Icon(Icons.Outlined.Edit, contentDescription = "Edit confusion note")
                                }
                                IconButton(onClick = { onDeleteNote(note.id) }) {
                                    Icon(Icons.Outlined.DeleteOutline, contentDescription = "Delete note")
                                }
                            }
                            Text(note.description, style = MaterialTheme.typography.bodyMedium)
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    text = if (isDue) "Due for revision today (${note.nextRevisionDate})" else "Next review: ${note.nextRevisionDate} (Stage ${note.revisionStage + 1}/5)",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = if (isDue) MaterialTheme.colorScheme.secondary else MaterialTheme.colorScheme.onSurfaceVariant
                                )
                                TextButton(
                                    onClick = { onAdvanceRevision(note) },
                                    modifier = Modifier.testTag("revise_note_${note.id}")
                                ) {
                                    Icon(Icons.Outlined.CheckCircle, null, modifier = Modifier.padding(end = 4.dp))
                                    Text("Revised (+${nextDays}d)")
                                }
                            }
                        }
                    }
                }
            }
        }

        FloatingActionButton(
            onClick = { showAdd = true },
            containerColor = MaterialTheme.colorScheme.secondary,
            contentColor = MaterialTheme.colorScheme.onSecondary,
            modifier = Modifier
                .align(Alignment.BottomEnd)
                .padding(20.dp)
                .testTag("add_confusion_note_fab")
        ) {
            Icon(Icons.Outlined.Add, contentDescription = "Add confusion note")
        }
    }

    if (showAdd || editing != null) {
        ConfusionEditDialog(
            initial = editing ?: ConfusionNote(
                noteType = ConfusionType.PATTERN_MIXUP.name,
                understandingLevel = UnderstandingLevel.FUZZY.name,
                nextRevisionDate = DateUtils.addDays(todayKey, 1, timezoneId),
                revisionStage = 0L
            ),
            onDismiss = {
                showAdd = false
                editing = null
            },
            onSave = { updated ->
                onSaveNote(updated) {
                    showAdd = false
                    editing = null
                }
            }
        )
    }
}

@Composable
private fun PatternComparisonCard(
    card: PatternComparison,
    expanded: Boolean,
    onToggle: () -> Unit
) {
    Surface(
        shape = MaterialTheme.shapes.large,
        color = if (card.id == "prefix_vs_window") MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.55f) else MaterialTheme.colorScheme.surface,
        border = BorderStroke(
            width = 1.dp,
            color = if (card.id == "prefix_vs_window") MaterialTheme.colorScheme.secondary.copy(alpha = 0.35f) else MaterialTheme.colorScheme.outlineVariant
        ),
        modifier = Modifier
            .fillMaxWidth()
            .clickable { onToggle() }
    ) {
        Column(modifier = Modifier.padding(16.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    if (card.id == "prefix_vs_window") {
                        SoftPill(
                            text = "Most confused",
                            containerColor = MaterialTheme.colorScheme.secondary,
                            contentColor = MaterialTheme.colorScheme.onSecondary
                        )
                        Spacer(modifier = Modifier.height(6.dp))
                    }
                    Text(
                        text = "${card.leftTitle} vs ${card.rightTitle}",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold
                    )
                }
                IconButton(onClick = onToggle) {
                    Icon(if (expanded) Icons.Outlined.ExpandLess else Icons.Outlined.ExpandMore, contentDescription = "Toggle card")
                }
            }

            AnimatedVisibility(visible = expanded) {
                Column(modifier = Modifier.padding(top = 10.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text(card.summary, style = MaterialTheme.typography.bodyMedium)
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Surface(
                            shape = MaterialTheme.shapes.small,
                            color = MaterialTheme.colorScheme.surface,
                            modifier = Modifier.weight(1f)
                        ) {
                            Column(modifier = Modifier.padding(10.dp)) {
                                Text(card.leftTitle, style = MaterialTheme.typography.labelLarge, color = MaterialTheme.colorScheme.primary)
                                Spacer(modifier = Modifier.height(4.dp))
                                Text(card.leftUseWhen, style = MaterialTheme.typography.bodySmall)
                            }
                        }
                        Surface(
                            shape = MaterialTheme.shapes.small,
                            color = MaterialTheme.colorScheme.surface,
                            modifier = Modifier.weight(1f)
                        ) {
                            Column(modifier = Modifier.padding(10.dp)) {
                                Text(card.rightTitle, style = MaterialTheme.typography.labelLarge, color = MaterialTheme.colorScheme.secondary)
                                Spacer(modifier = Modifier.height(4.dp))
                                Text(card.rightUseWhen, style = MaterialTheme.typography.bodySmall)
                            }
                        }
                    }
                    Surface(
                        shape = MaterialTheme.shapes.small,
                        color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.7f),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text(
                            "Golden rule: ${card.keyDifference}",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onPrimaryContainer,
                            modifier = Modifier.padding(10.dp)
                        )
                    }
                    CodeBlockCard(code = card.cppTip)
                }
            }
        }
    }
}

@Composable
private fun ConfusionEditDialog(
    initial: ConfusionNote,
    onDismiss: () -> Unit,
    onSave: (ConfusionNote) -> Unit
) {
    var title by remember { mutableStateOf(initial.title) }
    var confusingWith by remember { mutableStateOf(initial.confusingWith) }
    var desc by remember { mutableStateOf(initial.description) }
    var type by remember { mutableStateOf(ConfusionType.safeParse(initial.noteType)) }
    var level by remember { mutableStateOf(UnderstandingLevel.safeParse(initial.understandingLevel)) }
    var err by remember { mutableStateOf<String?>(null) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(if (initial.id.isBlank()) "Add Confusion Note" else "Edit Note") },
        text = {
            Column(
                modifier = Modifier.verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                OutlinedTextField(
                    value = title,
                    onValueChange = { title = it },
                    label = { Text("Concept / Problem / Question*") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = confusingWith,
                    onValueChange = { confusingWith = it },
                    label = { Text("Confusing with (optional)") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = desc,
                    onValueChange = { desc = it },
                    label = { Text("What confuses me / what I want to remember*") },
                    minLines = 3,
                    modifier = Modifier.fillMaxWidth()
                )
                Text("Type", style = MaterialTheme.typography.labelMedium)
                Column {
                    ConfusionType.entries.chunked(2).forEach { row ->
                        Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            row.forEach { t ->
                                FilterChip(
                                    selected = type == t,
                                    onClick = { type = t },
                                    label = { Text(t.displayName, style = MaterialTheme.typography.labelSmall) }
                                )
                            }
                        }
                    }
                }
                Text("Current understanding", style = MaterialTheme.typography.labelMedium)
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    UnderstandingLevel.entries.forEach { lvl ->
                        FilterChip(
                            selected = level == lvl,
                            onClick = { level = lvl },
                            label = { Text(lvl.displayName, style = MaterialTheme.typography.labelSmall) }
                        )
                    }
                }
                if (err != null) {
                    Text(err!!, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.error)
                }
            }
        },
        confirmButton = {
            Button(onClick = {
                if (title.isBlank() || desc.isBlank()) {
                    err = "Please enter both a title and description."
                    return@Button
                }
                onSave(
                    initial.copy(
                        title = title.trim(),
                        confusingWith = confusingWith.trim(),
                        description = desc.trim(),
                        noteType = type.name,
                        understandingLevel = level.name
                    )
                )
            }) { Text("Save") }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text("Cancel") } }
    )
}
