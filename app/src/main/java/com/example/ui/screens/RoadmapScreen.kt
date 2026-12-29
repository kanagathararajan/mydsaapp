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
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.CheckCircle
import androidx.compose.material.icons.outlined.ExpandLess
import androidx.compose.material.icons.outlined.ExpandMore
import androidx.compose.material.icons.outlined.PlayArrow
import androidx.compose.material.icons.outlined.RadioButtonUnchecked
import androidx.compose.material3.Checkbox
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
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
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.data.RoadmapTopic
import com.example.data.RoadmapTopicProgress
import com.example.data.SeedCatalog
import com.example.data.TopicStatus
import com.example.ui.components.SoftPill

@Composable
fun RoadmapScreen(
    currentTopicId: String,
    progressList: List<RoadmapTopicProgress>,
    onSetCurrentTopic: (String) -> Unit,
    onUpdateTopic: (String, TopicStatus, List<String>, Boolean, String) -> Unit,
    onPracticeProblem: (String) -> Unit,
    modifier: Modifier = Modifier
) {
    val progressMap = remember(progressList) { progressList.associateBy { it.topicId } }
    var expandedTopicId by remember { mutableStateOf(currentTopicId.ifBlank { SeedCatalog.roadmapTopics.first().id }) }

    val foundation = SeedCatalog.roadmapTopics.filter { it.phase == "30-Day Foundation" }
    val core = SeedCatalog.roadmapTopics.filter { it.phase != "30-Day Foundation" }

    Box(modifier = modifier.fillMaxSize(), contentAlignment = Alignment.TopCenter) {
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .widthIn(max = 820.dp),
            contentPadding = PaddingValues(horizontal = 16.dp, vertical = 12.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            item {
                Surface(
                    shape = MaterialTheme.shapes.large,
                    color = MaterialTheme.colorScheme.secondaryContainer,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(modifier = Modifier.padding(16.dp)) {
                        Text(
                            "Never restart from zero",
                            style = MaterialTheme.typography.titleMedium,
                            color = MaterialTheme.colorScheme.onSecondaryContainer
                        )
                        Spacer(modifier = Modifier.height(4.dp))
                        Text(
                            "If a topic feels tricky, mark it \"Revisiting\" and keep moving forward. Understanding compounds on the second pass.",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSecondaryContainer
                        )
                    }
                }
            }

            item {
                Text(
                    text = "Initial 30-Day Foundation Plan",
                    style = MaterialTheme.typography.headlineSmall,
                    modifier = Modifier.padding(top = 6.dp)
                )
            }

            items(foundation, key = { it.id }) { topic ->
                RoadmapTopicCard(
                    topic = topic,
                    isCurrent = topic.id == currentTopicId,
                    expanded = expandedTopicId == topic.id,
                    progress = progressMap[topic.id],
                    onToggleExpand = {
                        expandedTopicId = if (expandedTopicId == topic.id) "" else topic.id
                    },
                    onSetCurrent = { onSetCurrentTopic(topic.id) },
                    onUpdate = onUpdateTopic,
                    onPracticeProblem = onPracticeProblem
                )
            }

            item {
                Text(
                    text = "Core Placement Track (After Day 30)",
                    style = MaterialTheme.typography.headlineSmall,
                    modifier = Modifier.padding(top = 10.dp)
                )
            }

            items(core, key = { it.id }) { topic ->
                RoadmapTopicCard(
                    topic = topic,
                    isCurrent = topic.id == currentTopicId,
                    expanded = expandedTopicId == topic.id,
                    progress = progressMap[topic.id],
                    onToggleExpand = {
                        expandedTopicId = if (expandedTopicId == topic.id) "" else topic.id
                    },
                    onSetCurrent = { onSetCurrentTopic(topic.id) },
                    onUpdate = onUpdateTopic,
                    onPracticeProblem = onPracticeProblem
                )
            }

            item { Spacer(modifier = Modifier.height(20.dp)) }
        }
    }
}

@Composable
private fun RoadmapTopicCard(
    topic: RoadmapTopic,
    isCurrent: Boolean,
    expanded: Boolean,
    progress: RoadmapTopicProgress?,
    onToggleExpand: () -> Unit,
    onSetCurrent: () -> Unit,
    onUpdate: (String, TopicStatus, List<String>, Boolean, String) -> Unit,
    onPracticeProblem: (String) -> Unit
) {
    val completed = progress?.completedProblems.orEmpty()
    val status = TopicStatus.safeParse(progress?.status)
    val revDone = progress?.revisionDone ?: false
    var notesDraft by remember(progress?.notes) { mutableStateOf(progress?.notes.orEmpty()) }
    val fraction = if (topic.problems.isNotEmpty()) completed.size.toFloat() / topic.problems.size else 0f

    Surface(
        shape = MaterialTheme.shapes.large,
        color = MaterialTheme.colorScheme.surface,
        border = BorderStroke(
            width = if (isCurrent) 1.5.dp else 1.dp,
            color = if (isCurrent) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outlineVariant
        ),
        modifier = Modifier.fillMaxWidth().testTag("roadmap_topic_${topic.id}")
    ) {
        Column(modifier = Modifier.padding(16.dp)) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clickable { onToggleExpand() },
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalAlignment = Alignment.CenterVertically) {
                        SoftPill(
                            text = topic.dayRange,
                            containerColor = if (isCurrent) MaterialTheme.colorScheme.primaryContainer else MaterialTheme.colorScheme.surfaceVariant,
                            contentColor = if (isCurrent) MaterialTheme.colorScheme.onPrimaryContainer else MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        if (isCurrent) {
                            SoftPill(
                                text = "Active",
                                containerColor = MaterialTheme.colorScheme.secondaryContainer,
                                contentColor = MaterialTheme.colorScheme.onSecondaryContainer
                            )
                        }
                        if (status == TopicStatus.REVISITING) {
                            SoftPill(
                                text = "Revisiting",
                                containerColor = MaterialTheme.colorScheme.tertiaryContainer,
                                contentColor = MaterialTheme.colorScheme.onTertiaryContainer
                            )
                        }
                    }
                    Spacer(modifier = Modifier.height(6.dp))
                    Text(topic.title, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.SemiBold)
                    Spacer(modifier = Modifier.height(6.dp))
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        LinearProgressIndicator(
                            progress = { fraction },
                            modifier = Modifier.weight(1f).height(6.dp),
                            color = MaterialTheme.colorScheme.primary,
                            trackColor = MaterialTheme.colorScheme.surfaceVariant
                        )
                        Text(
                            "${completed.size}/${topic.problems.size}",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
                IconButton(onClick = onToggleExpand) {
                    Icon(
                        if (expanded) Icons.Outlined.ExpandLess else Icons.Outlined.ExpandMore,
                        contentDescription = if (expanded) "Collapse" else "Expand"
                    )
                }
            }

            AnimatedVisibility(visible = expanded) {
                Column(modifier = Modifier.padding(top = 12.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text(topic.explanation, style = MaterialTheme.typography.bodyMedium)
                    Surface(
                        shape = MaterialTheme.shapes.small,
                        color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.6f),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text(
                            "Pattern cue: ${topic.patternHint}",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onPrimaryContainer,
                            modifier = Modifier.padding(10.dp)
                        )
                    }

                    // Non-punitive status selector
                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        listOf(TopicStatus.IN_PROGRESS, TopicStatus.REVISITING, TopicStatus.COMPLETED).forEach { st ->
                            FilterChip(
                                selected = status == st,
                                onClick = { onUpdate(topic.id, st, completed, revDone, notesDraft) },
                                label = { Text(st.displayName, style = MaterialTheme.typography.labelSmall) }
                            )
                        }
                    }

                    if (!isCurrent) {
                        OutlinedButton(onClick = onSetCurrent) {
                            Text("Set as Current Topic on Dashboard")
                        }
                    }

                    Text("Practice Problems", style = MaterialTheme.typography.titleSmall)
                    topic.problems.forEach { prob ->
                        val checked = prob.id in completed
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            IconButton(
                                onClick = {
                                    val nextList = if (checked) completed - prob.id else completed + prob.id
                                    val nextStatus = when {
                                        nextList.size == topic.problems.size -> TopicStatus.COMPLETED
                                        status == TopicStatus.NOT_STARTED -> TopicStatus.IN_PROGRESS
                                        else -> status
                                    }
                                    onUpdate(topic.id, nextStatus, nextList, revDone, notesDraft)
                                }
                            ) {
                                Icon(
                                    if (checked) Icons.Outlined.CheckCircle else Icons.Outlined.RadioButtonUnchecked,
                                    contentDescription = "Toggle problem",
                                    tint = if (checked) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                            Column(modifier = Modifier.weight(1f)) {
                                Text("#${prob.number} ${prob.title}", style = MaterialTheme.typography.bodyMedium)
                                Text(
                                    prob.difficulty.displayName,
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                            TextButton(onClick = { onPracticeProblem("${prob.title} (#${prob.number})") }) {
                                Icon(Icons.Outlined.PlayArrow, null, Modifier.size(16.dp))
                                Spacer(modifier = Modifier.width(2.dp))
                                Text("Focus")
                            }
                        }
                    }

                    // Revision Exercise
                    Surface(
                        shape = MaterialTheme.shapes.small,
                        color = MaterialTheme.colorScheme.surfaceVariant,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Row(
                            modifier = Modifier.padding(10.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Checkbox(
                                checked = revDone,
                                onCheckedChange = {
                                    onUpdate(topic.id, status, completed, it, notesDraft)
                                }
                            )
                            Column(modifier = Modifier.weight(1f)) {
                                Text("Revision exercise", style = MaterialTheme.typography.labelMedium)
                                Text(topic.revisionExercise, style = MaterialTheme.typography.bodySmall)
                            }
                        }
                    }

                    OutlinedTextField(
                        value = notesDraft,
                        onValueChange = { notesDraft = it },
                        label = { Text("My personal topic notes") },
                        minLines = 2,
                        modifier = Modifier.fillMaxWidth()
                    )
                    TextButton(
                        onClick = { onUpdate(topic.id, status, completed, revDone, notesDraft) },
                        modifier = Modifier.align(Alignment.End)
                    ) {
                        Text("Save note")
                    }
                }
            }
        }
    }
}
