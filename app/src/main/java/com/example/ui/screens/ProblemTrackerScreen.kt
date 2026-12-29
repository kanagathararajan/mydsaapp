package com.example.ui.screens

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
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
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Add
import androidx.compose.material.icons.outlined.Checklist
import androidx.compose.material.icons.outlined.DeleteOutline
import androidx.compose.material.icons.outlined.Edit
import androidx.compose.material.icons.outlined.Search
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExposedDropdownMenuBox
import androidx.compose.material3.ExposedDropdownMenuDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.MenuAnchorType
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
import com.example.data.DateUtils
import com.example.data.Difficulty
import com.example.data.ProblemStatus
import com.example.data.SeedCatalog
import com.example.data.TrackedProblem
import com.example.ui.components.CodeBlockCard
import com.example.ui.components.EmptyStateCard
import com.example.ui.components.SoftPill
import com.example.ui.theme.JetBrainsMonoFontFamily

@Composable
fun ProblemTrackerScreen(
    problems: List<TrackedProblem>,
    onSaveProblem: (TrackedProblem, () -> Unit) -> Unit,
    onDeleteProblem: (String) -> Unit,
    modifier: Modifier = Modifier
) {
    var search by remember { mutableStateOf("") }
    var statusFilter by remember { mutableStateOf<ProblemStatus?>(null) }
    var difficultyFilter by remember { mutableStateOf<Difficulty?>(null) }
    var editing by remember { mutableStateOf<TrackedProblem?>(null) }
    var showAdd by remember { mutableStateOf(false) }
    var expandedId by remember { mutableStateOf("") }

    val filtered = remember(problems, search, statusFilter, difficultyFilter) {
        problems.filter { p ->
            val matchesQuery = search.isBlank() ||
                p.title.contains(search, ignoreCase = true) ||
                p.topic.contains(search, ignoreCase = true) ||
                p.leetcodeNumber.toString().contains(search)
            val matchesStatus = statusFilter == null || p.status == statusFilter!!.name
            val matchesDiff = difficultyFilter == null || p.difficulty == difficultyFilter!!.name
            matchesQuery && matchesStatus && matchesDiff
        }.sortedByDescending { it.dateKey }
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
                OutlinedTextField(
                    value = search,
                    onValueChange = { search = it },
                    placeholder = { Text("Search name, topic, or LeetCode #") },
                    leadingIcon = { Icon(Icons.Outlined.Search, null) },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth().testTag("problem_search_input")
                )
            }

            item {
                Row(
                    modifier = Modifier.horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    FilterChip(
                        selected = statusFilter == null,
                        onClick = { statusFilter = null },
                        label = { Text("All") }
                    )
                    ProblemStatus.entries.forEach { st ->
                        FilterChip(
                            selected = statusFilter == st,
                            onClick = { statusFilter = if (statusFilter == st) null else st },
                            label = { Text(st.shortLabel) }
                        )
                    }
                }
            }

            item {
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    Difficulty.entries.forEach { diff ->
                        FilterChip(
                            selected = difficultyFilter == diff,
                            onClick = { difficultyFilter = if (difficultyFilter == diff) null else diff },
                            label = { Text(diff.displayName) }
                        )
                    }
                }
            }

            if (filtered.isEmpty()) {
                item {
                    EmptyStateCard(
                        icon = Icons.Outlined.Checklist,
                        title = if (problems.isEmpty()) "No problems logged yet" else "No matching problems",
                        subtitle = if (problems.isEmpty()) {
                            "Tap + to record your first genuine attempt, including your approach, C++ code, and mistakes learned."
                        } else "Try clearing a filter or search term."
                    )
                }
            } else {
                items(filtered, key = { it.id }) { p ->
                    val status = ProblemStatus.safeParse(p.status)
                    val diff = Difficulty.safeParse(p.difficulty)
                    val expanded = expandedId == p.id

                    Surface(
                        shape = MaterialTheme.shapes.large,
                        color = MaterialTheme.colorScheme.surface,
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable { expandedId = if (expanded) "" else p.id }
                    ) {
                        Column(modifier = Modifier.padding(16.dp)) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = if (p.leetcodeNumber > 0) "#${p.leetcodeNumber} ${p.title}" else p.title,
                                        style = MaterialTheme.typography.titleMedium,
                                        fontWeight = FontWeight.SemiBold
                                    )
                                    Spacer(modifier = Modifier.height(6.dp))
                                    Row(
                                        modifier = Modifier.horizontalScroll(rememberScrollState()),
                                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                                    ) {
                                        SoftPill(
                                            text = status.shortLabel,
                                            containerColor = when (status) {
                                                ProblemStatus.SOLVED_INDEPENDENTLY -> MaterialTheme.colorScheme.primaryContainer
                                                ProblemStatus.SOLVED_WITH_HINTS -> MaterialTheme.colorScheme.tertiaryContainer
                                                ProblemStatus.SOLVED_WITH_ASSISTANCE -> MaterialTheme.colorScheme.secondaryContainer
                                                else -> MaterialTheme.colorScheme.surfaceVariant
                                            },
                                            contentColor = MaterialTheme.colorScheme.onSurface
                                        )
                                        SoftPill(
                                            text = diff.displayName,
                                            containerColor = MaterialTheme.colorScheme.surfaceVariant,
                                            contentColor = MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                        SoftPill(
                                            text = "${p.topic} • ${p.timeSpentMinutes}m",
                                            containerColor = MaterialTheme.colorScheme.surfaceVariant,
                                            contentColor = MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                    }
                                }
                                IconButton(onClick = { editing = p }) {
                                    Icon(Icons.Outlined.Edit, contentDescription = "Edit problem")
                                }
                                IconButton(onClick = { onDeleteProblem(p.id) }) {
                                    Icon(Icons.Outlined.DeleteOutline, contentDescription = "Delete problem")
                                }
                            }

                            AnimatedVisibility(visible = expanded) {
                                Column(modifier = Modifier.padding(top = 12.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                    Text(
                                        "Date: ${p.dateKey}${if (p.revisionDate.isNotBlank()) " • Revise on: ${p.revisionDate}" else ""}",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                    if (p.url.isNotBlank()) {
                                        Text("URL: ${p.url}", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.primary)
                                    }
                                    if (p.initialApproach.isNotBlank()) {
                                        Text("Initial Approach", style = MaterialTheme.typography.labelMedium)
                                        Text(p.initialApproach, style = MaterialTheme.typography.bodySmall)
                                    }
                                    if (p.mistakesMade.isNotBlank()) {
                                        Text("Mistakes Made", style = MaterialTheme.typography.labelMedium)
                                        Text(p.mistakesMade, style = MaterialTheme.typography.bodySmall)
                                    }
                                    if (p.conceptsLearned.isNotBlank()) {
                                        Text("Concepts Learned", style = MaterialTheme.typography.labelMedium)
                                        Text(p.conceptsLearned, style = MaterialTheme.typography.bodySmall)
                                    }
                                    if (p.personalNotes.isNotBlank()) {
                                        Text("Notes", style = MaterialTheme.typography.labelMedium)
                                        Text(p.personalNotes, style = MaterialTheme.typography.bodySmall)
                                    }
                                    if (p.cppCode.isNotBlank()) {
                                        Text("C++ Solution Draft", style = MaterialTheme.typography.labelMedium)
                                        CodeBlockCard(code = p.cppCode)
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }

        FloatingActionButton(
            onClick = { showAdd = true },
            containerColor = MaterialTheme.colorScheme.primary,
            contentColor = MaterialTheme.colorScheme.onPrimary,
            modifier = Modifier
                .align(Alignment.BottomEnd)
                .padding(20.dp)
                .testTag("add_problem_fab")
        ) {
            Icon(Icons.Outlined.Add, contentDescription = "Log LeetCode problem")
        }
    }

    if (showAdd || editing != null) {
        ProblemEditDialog(
            initial = editing ?: TrackedProblem(
                dateKey = DateUtils.todayKey(),
                topic = "Arrays",
                difficulty = Difficulty.EASY.name,
                status = ProblemStatus.ATTEMPTED.name
            ),
            onDismiss = {
                showAdd = false
                editing = null
            },
            onSave = { updated ->
                onSaveProblem(updated) {
                    showAdd = false
                    editing = null
                }
            }
        )
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun ProblemEditDialog(
    initial: TrackedProblem,
    onDismiss: () -> Unit,
    onSave: (TrackedProblem) -> Unit
) {
    var title by remember { mutableStateOf(initial.title) }
    var number by remember { mutableStateOf(if (initial.leetcodeNumber > 0) initial.leetcodeNumber.toString() else "") }
    var url by remember { mutableStateOf(initial.url) }
    var difficulty by remember { mutableStateOf(Difficulty.safeParse(initial.difficulty)) }
    var topic by remember { mutableStateOf(initial.topic) }
    var topicExpanded by remember { mutableStateOf(false) }
    var dateKey by remember { mutableStateOf(initial.dateKey.ifBlank { DateUtils.todayKey() }) }
    var timeSpent by remember { mutableStateOf(if (initial.timeSpentMinutes > 0) initial.timeSpentMinutes.toString() else "25") }
    var status by remember { mutableStateOf(ProblemStatus.safeParse(initial.status)) }
    var statusExpanded by remember { mutableStateOf(false) }
    var cppCode by remember { mutableStateOf(initial.cppCode) }
    var approach by remember { mutableStateOf(initial.initialApproach) }
    var mistakes by remember { mutableStateOf(initial.mistakesMade) }
    var concepts by remember { mutableStateOf(initial.conceptsLearned) }
    var notes by remember { mutableStateOf(initial.personalNotes) }
    var revDate by remember { mutableStateOf(initial.revisionDate) }
    var err by remember { mutableStateOf<String?>(null) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(if (initial.id.isBlank()) "Log Problem" else "Edit Problem") },
        text = {
            Column(
                modifier = Modifier.verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                OutlinedTextField(
                    value = title,
                    onValueChange = { title = it },
                    label = { Text("Problem name*") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth().testTag("problem_title_input")
                )
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(
                        value = number,
                        onValueChange = { number = it.filter(Char::isDigit).take(5) },
                        label = { Text("LC #") },
                        singleLine = true,
                        modifier = Modifier.weight(1f)
                    )
                    OutlinedTextField(
                        value = timeSpent,
                        onValueChange = { timeSpent = it.filter(Char::isDigit).take(3) },
                        label = { Text("Minutes") },
                        singleLine = true,
                        modifier = Modifier.weight(1f)
                    )
                }
                OutlinedTextField(
                    value = url,
                    onValueChange = { url = it },
                    label = { Text("LeetCode URL") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    Difficulty.entries.forEach { d ->
                        FilterChip(
                            selected = difficulty == d,
                            onClick = { difficulty = d },
                            label = { Text(d.displayName) }
                        )
                    }
                }
                ExposedDropdownMenuBox(expanded = topicExpanded, onExpandedChange = { topicExpanded = it }) {
                    OutlinedTextField(
                        value = topic,
                        onValueChange = { topic = it },
                        label = { Text("DSA topic") },
                        trailingIcon = { ExposedDropdownMenuDefaults.TrailingIcon(topicExpanded) },
                        modifier = Modifier.menuAnchor(MenuAnchorType.PrimaryEditable).fillMaxWidth()
                    )
                    ExposedDropdownMenu(expanded = topicExpanded, onDismissRequest = { topicExpanded = false }) {
                        SeedCatalog.allTopicNames.forEach { t ->
                            DropdownMenuItem(text = { Text(t) }, onClick = { topic = t; topicExpanded = false })
                        }
                    }
                }
                ExposedDropdownMenuBox(expanded = statusExpanded, onExpandedChange = { statusExpanded = it }) {
                    OutlinedTextField(
                        value = status.displayName,
                        onValueChange = {},
                        readOnly = true,
                        label = { Text("Status") },
                        trailingIcon = { ExposedDropdownMenuDefaults.TrailingIcon(statusExpanded) },
                        modifier = Modifier.menuAnchor(MenuAnchorType.PrimaryNotEditable).fillMaxWidth()
                    )
                    ExposedDropdownMenu(expanded = statusExpanded, onDismissRequest = { statusExpanded = false }) {
                        ProblemStatus.entries.forEach { st ->
                            DropdownMenuItem(text = { Text(st.displayName) }, onClick = { status = st; statusExpanded = false })
                        }
                    }
                }
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(
                        value = dateKey,
                        onValueChange = { dateKey = it.take(10) },
                        label = { Text("Date (YYYY-MM-DD)") },
                        singleLine = true,
                        modifier = Modifier.weight(1f)
                    )
                    OutlinedTextField(
                        value = revDate,
                        onValueChange = { revDate = it.take(10) },
                        label = { Text("Revise date") },
                        singleLine = true,
                        modifier = Modifier.weight(1f)
                    )
                }
                OutlinedTextField(value = approach, onValueChange = { approach = it }, label = { Text("My initial approach") }, minLines = 2, modifier = Modifier.fillMaxWidth())
                OutlinedTextField(value = mistakes, onValueChange = { mistakes = it }, label = { Text("Mistakes made") }, minLines = 2, modifier = Modifier.fillMaxWidth())
                OutlinedTextField(value = concepts, onValueChange = { concepts = it }, label = { Text("Concepts learned") }, minLines = 2, modifier = Modifier.fillMaxWidth())
                OutlinedTextField(value = notes, onValueChange = { notes = it }, label = { Text("Personal notes") }, minLines = 2, modifier = Modifier.fillMaxWidth())
                OutlinedTextField(
                    value = cppCode,
                    onValueChange = { cppCode = it },
                    label = { Text("C++ code") },
                    textStyle = MaterialTheme.typography.bodySmall.copy(fontFamily = JetBrainsMonoFontFamily),
                    minLines = 4,
                    modifier = Modifier.fillMaxWidth()
                )
                if (err != null) {
                    Text(err!!, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.error)
                }
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    if (title.isBlank()) {
                        err = "Problem name is required."
                        return@Button
                    }
                    onSave(
                        initial.copy(
                            title = title.trim(),
                            leetcodeNumber = number.toLongOrNull() ?: 0L,
                            url = url.trim(),
                            difficulty = difficulty.name,
                            topic = topic.ifBlank { "Arrays" },
                            dateKey = dateKey.ifBlank { DateUtils.todayKey() },
                            timeSpentMinutes = timeSpent.toLongOrNull() ?: 0L,
                            status = status.name,
                            cppCode = cppCode,
                            initialApproach = approach,
                            mistakesMade = mistakes,
                            conceptsLearned = concepts,
                            personalNotes = notes,
                            revisionDate = revDate.trim()
                        )
                    )
                },
                modifier = Modifier.testTag("save_problem_button")
            ) {
                Text("Save")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("Cancel") }
        }
    )
}
