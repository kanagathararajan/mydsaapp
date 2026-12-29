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
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowForward
import androidx.compose.material.icons.outlined.AccessTime
import androidx.compose.material.icons.outlined.AutoAwesome
import androidx.compose.material.icons.outlined.CalendarToday
import androidx.compose.material.icons.outlined.CheckCircle
import androidx.compose.material.icons.outlined.EmojiEvents
import androidx.compose.material.icons.outlined.Lightbulb
import androidx.compose.material.icons.outlined.LocalFireDepartment
import androidx.compose.material.icons.outlined.MenuBook
import androidx.compose.material.icons.outlined.PlayArrow
import androidx.compose.material.icons.outlined.Psychology
import androidx.compose.material.icons.outlined.TaskAlt
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.data.ConfusionNote
import com.example.data.DailyPracticeLog
import com.example.data.DateUtils
import com.example.data.ProblemStatus
import com.example.data.RoadmapTopicProgress
import com.example.data.ScheduleType
import com.example.data.SeedCatalog
import com.example.data.StreakCalculator
import com.example.data.TimetableBlock
import com.example.data.TrackedProblem
import com.example.data.UserProfile
import com.example.ui.components.AppDestination
import com.example.ui.components.ContributionHeatmap
import com.example.ui.components.ProgressRing
import com.example.ui.components.SoftPill
import com.example.ui.components.StatTile
import kotlin.math.max

@Composable
fun DashboardScreen(
    profile: UserProfile?,
    logs: List<DailyPracticeLog>,
    problems: List<TrackedProblem>,
    timetable: List<TimetableBlock>,
    confusionNotes: List<ConfusionNote>,
    roadmapProgress: List<RoadmapTopicProgress>,
    onNavigate: (AppDestination) -> Unit,
    onStartPracticeWithTopic: (String) -> Unit,
    modifier: Modifier = Modifier
) {
    val tz = profile?.timezone ?: DateUtils.DEFAULT_TIMEZONE
    val (greeting, prettyDate) = remember(tz) { DateUtils.greetingAndDate(tz) }
    val todayKey = remember(tz) { DateUtils.todayKey(tz) }
    val streak = remember(logs, tz) { StreakCalculator.computeStreak(logs, tz) }
    val heatmap = remember(logs, tz) { StreakCalculator.buildHeatmap(logs, weeks = 12, timezoneId = tz) }
    val weekly = remember(logs, problems, roadmapProgress, tz) {
        StreakCalculator.buildWeeklyReport(logs, problems, roadmapProgress, tz)
    }

    val totalAttempted = problems.size
    val independentSolved = problems.count { it.status == ProblemStatus.SOLVED_INDEPENDENTLY.name }
    val hintsSolved = problems.count { it.status == ProblemStatus.SOLVED_WITH_HINTS.name }
    val assistedSolved = problems.count { it.status == ProblemStatus.SOLVED_WITH_ASSISTANCE.name }
    val pendingProblemRevisions = problems.filter {
        it.status == ProblemStatus.NEEDS_REVISION.name || (it.revisionDate.isNotBlank() && it.revisionDate <= todayKey)
    }
    val dueConfusionNotes = confusionNotes.filter { it.nextRevisionDate.isNotBlank() && it.nextRevisionDate <= todayKey }

    val placementDate = profile?.placementDate ?: DateUtils.addDays(todayKey, 180, tz)
    val daysToPlacement = max(0L, DateUtils.daysBetween(todayKey, placementDate, tz))

    val currentTopic = SeedCatalog.roadmapTopics.firstOrNull { it.id == profile?.currentTopicId }
        ?: SeedCatalog.roadmapTopics.first()

    val isWeekend = remember(tz) { DateUtils.isWeekend(tz) }
    val scheduleFilter = if (isWeekend) ScheduleType.WEEKEND.name else ScheduleType.WEEKDAY.name
    val todayBlocks = remember(timetable, scheduleFilter) {
        timetable.filter { it.scheduleType == scheduleFilter }.sortedBy { it.startMinutes }
    }

    Box(modifier = modifier.fillMaxSize(), contentAlignment = Alignment.TopCenter) {
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .widthIn(max = 820.dp),
            contentPadding = PaddingValues(horizontal = 16.dp, vertical = 12.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            // Greeting + Placement Countdown
            item {
                Column {
                    Text(
                        text = prettyDate,
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Spacer(modifier = Modifier.height(2.dp))
                    Text(
                        text = "$greeting, ${profile?.displayName?.split(" ")?.firstOrNull() ?: "there"}",
                        style = MaterialTheme.typography.displaySmall,
                        color = MaterialTheme.colorScheme.onBackground
                    )
                    Spacer(modifier = Modifier.height(8.dp))
                    Row(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        SoftPill(
                            text = "$daysToPlacement days to placements",
                            containerColor = MaterialTheme.colorScheme.secondaryContainer,
                            contentColor = MaterialTheme.colorScheme.onSecondaryContainer,
                            modifier = Modifier.clickable { onNavigate(AppDestination.SETTINGS) }
                        )
                        if (profile?.lightStudyMode == true) {
                            SoftPill(
                                text = "Light-study mode",
                                containerColor = MaterialTheme.colorScheme.tertiaryContainer,
                                contentColor = MaterialTheme.colorScheme.onTertiaryContainer
                            )
                        }
                    }
                }
            }

            // Primary Hero Card: Strict Daily Streak + Prominent Start Practice CTA
            item {
                Surface(
                    shape = MaterialTheme.shapes.extraLarge,
                    color = MaterialTheme.colorScheme.primaryContainer,
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.22f)),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(modifier = Modifier.padding(20.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    Icon(
                                        imageVector = Icons.Outlined.LocalFireDepartment,
                                        contentDescription = null,
                                        tint = MaterialTheme.colorScheme.primary,
                                        modifier = Modifier.size(20.dp)
                                    )
                                    Spacer(modifier = Modifier.width(6.dp))
                                    Text(
                                        text = if (streak.loggedToday) "Logged today" else "Strict daily streak",
                                        style = MaterialTheme.typography.labelLarge,
                                        color = MaterialTheme.colorScheme.onPrimaryContainer
                                    )
                                }
                                Spacer(modifier = Modifier.height(4.dp))
                                Text(
                                    text = "${streak.currentStreak} ${if (streak.currentStreak == 1) "day" else "days"}",
                                    style = MaterialTheme.typography.displaySmall,
                                    color = MaterialTheme.colorScheme.onPrimaryContainer
                                )
                            }
                            ProgressRing(
                                progress = weekly.consistencyPercent / 100f,
                                size = 72.dp,
                                strokeWidth = 7.dp,
                                trackColor = MaterialTheme.colorScheme.surface.copy(alpha = 0.5f),
                                progressColor = MaterialTheme.colorScheme.primary,
                                centerLabel = "${weekly.practiceDays}/7",
                                centerSublabel = "week"
                            )
                        }
                        Spacer(modifier = Modifier.height(10.dp))
                        Text(
                            text = streak.encouragingMessage,
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onPrimaryContainer
                        )
                        Spacer(modifier = Modifier.height(16.dp))
                        Button(
                            onClick = { onStartPracticeWithTopic(currentTopic.title) },
                            shape = MaterialTheme.shapes.medium,
                            colors = ButtonDefaults.buttonColors(
                                containerColor = MaterialTheme.colorScheme.primary,
                                contentColor = MaterialTheme.colorScheme.onPrimary
                            ),
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(52.dp)
                                .testTag("start_practice_button")
                        ) {
                            Icon(Icons.Outlined.PlayArrow, contentDescription = null)
                            Spacer(modifier = Modifier.width(8.dp))
                            Text(
                                text = "Start Today's Practice",
                                style = MaterialTheme.typography.labelLarge
                            )
                        }
                    }
                }
            }

            // Key Metrics Grid (all initialized strictly at 0!)
            item {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        StatTile(
                            label = "Longest streak",
                            value = "${streak.longestStreak}d",
                            icon = Icons.Outlined.EmojiEvents,
                            modifier = Modifier.weight(1f),
                            accentColor = MaterialTheme.colorScheme.tertiary
                        )
                        StatTile(
                            label = "Practice days",
                            value = "${streak.totalPracticeDays}",
                            icon = Icons.Outlined.CalendarToday,
                            modifier = Modifier.weight(1f),
                            accentColor = MaterialTheme.colorScheme.primary
                        )
                    }
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        StatTile(
                            label = "Attempted",
                            value = "$totalAttempted",
                            icon = Icons.Outlined.TaskAlt,
                            modifier = Modifier.weight(1f),
                            accentColor = MaterialTheme.colorScheme.secondary
                        )
                        StatTile(
                            label = "Independent",
                            value = "$independentSolved",
                            icon = Icons.Outlined.CheckCircle,
                            modifier = Modifier.weight(1f),
                            accentColor = MaterialTheme.colorScheme.primary
                        )
                    }
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        StatTile(
                            label = "With hints",
                            value = "$hintsSolved",
                            icon = Icons.Outlined.Lightbulb,
                            modifier = Modifier.weight(1f),
                            accentColor = MaterialTheme.colorScheme.tertiary
                        )
                        StatTile(
                            label = "With assistance",
                            value = "$assistedSolved",
                            icon = Icons.Outlined.AutoAwesome,
                            modifier = Modifier.weight(1f),
                            accentColor = MaterialTheme.colorScheme.secondary
                        )
                    }
                }
            }

            // Contribution Heatmap
            item {
                Surface(
                    shape = MaterialTheme.shapes.large,
                    color = MaterialTheme.colorScheme.surface,
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(modifier = Modifier.padding(16.dp)) {
                        Text(
                            text = "Practice Consistency Heatmap",
                            style = MaterialTheme.typography.titleMedium
                        )
                        Spacer(modifier = Modifier.height(4.dp))
                        Text(
                            text = "Only manually submitted daily logs light up a square.",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        Spacer(modifier = Modifier.height(14.dp))
                        ContributionHeatmap(days = heatmap)
                    }
                }
            }

            // Current DSA Topic Card
            item {
                Surface(
                    shape = MaterialTheme.shapes.large,
                    color = MaterialTheme.colorScheme.surface,
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                    modifier = Modifier
                        .fillMaxWidth()
                        .clickable { onNavigate(AppDestination.ROADMAP) }
                        .testTag("current_topic_card")
                ) {
                    Row(
                        modifier = Modifier.padding(16.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Box(
                            modifier = Modifier
                                .size(44.dp)
                                .clip(CircleShape)
                                .background(MaterialTheme.colorScheme.secondaryContainer),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = Icons.Outlined.Psychology,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.onSecondaryContainer
                            )
                        }
                        Spacer(modifier = Modifier.width(12.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = "Current topic • ${currentTopic.dayRange}",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.secondary
                            )
                            Text(
                                text = currentTopic.title,
                                style = MaterialTheme.typography.titleMedium
                            )
                            Text(
                                text = currentTopic.patternHint,
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                maxLines = 2
                            )
                        }
                        Icon(
                            imageVector = Icons.AutoMirrored.Rounded.ArrowForward,
                            contentDescription = "Open roadmap",
                            tint = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            }

            // Pending Revision Topics
            item {
                Surface(
                    shape = MaterialTheme.shapes.large,
                    color = MaterialTheme.colorScheme.surface,
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(modifier = Modifier.padding(16.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Icon(
                                    imageVector = Icons.Outlined.MenuBook,
                                    contentDescription = null,
                                    tint = MaterialTheme.colorScheme.secondary,
                                    modifier = Modifier.size(18.dp)
                                )
                                Spacer(modifier = Modifier.width(8.dp))
                                Text(
                                    text = "Pending Revisions",
                                    style = MaterialTheme.typography.titleMedium
                                )
                            }
                            TextButton(onClick = { onNavigate(AppDestination.CONFUSION) }) {
                                Text("Notebook")
                            }
                        }
                        val totalDue = pendingProblemRevisions.size + dueConfusionNotes.size
                        if (totalDue == 0) {
                            Text(
                                text = "Nothing overdue yet. As you log tricky problems or confusion notes, spaced revision items (1, 3, 7, 14 days) will appear here.",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        } else {
                            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                pendingProblemRevisions.take(3).forEach { p ->
                                    Text(
                                        text = "• Problem: ${p.title} (${p.topic})",
                                        style = MaterialTheme.typography.bodyMedium
                                    )
                                }
                                dueConfusionNotes.take(3).forEach { n ->
                                    Text(
                                        text = "• Concept: ${n.title}",
                                        style = MaterialTheme.typography.bodyMedium,
                                        color = MaterialTheme.colorScheme.secondary
                                    )
                                }
                            }
                        }
                    }
                }
            }

            // Today's Scheduled Activities Preview
            item {
                Surface(
                    shape = MaterialTheme.shapes.large,
                    color = MaterialTheme.colorScheme.surface,
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(modifier = Modifier.padding(16.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Icon(
                                    imageVector = Icons.Outlined.AccessTime,
                                    contentDescription = null,
                                    tint = MaterialTheme.colorScheme.primary,
                                    modifier = Modifier.size(18.dp)
                                )
                                Spacer(modifier = Modifier.width(8.dp))
                                Text(
                                    text = if (isWeekend) "Today (Weekend Plan)" else "Today's Schedule",
                                    style = MaterialTheme.typography.titleMedium
                                )
                            }
                            TextButton(onClick = { onNavigate(AppDestination.TIMETABLE) }) {
                                Text("Edit")
                            }
                        }
                        Spacer(modifier = Modifier.height(6.dp))
                        val focusPreview = todayBlocks.filter {
                            it.category == "DSA" || it.category == "INTERNSHIP" || it.category == "REVISION" || it.category == "CLASS"
                        }.ifEmpty { todayBlocks.take(4) }

                        focusPreview.forEach { block ->
                            val isDone = block.completedToday == todayKey
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(vertical = 6.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    text = DateUtils.formatMinutesOfDay(block.startMinutes.toInt()),
                                    style = MaterialTheme.typography.labelMedium,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    modifier = Modifier.width(74.dp)
                                )
                                Text(
                                    text = block.title,
                                    style = MaterialTheme.typography.bodyMedium,
                                    fontWeight = if (block.category == "DSA" || block.category == "REVISION") FontWeight.SemiBold else FontWeight.Normal,
                                    modifier = Modifier.weight(1f)
                                )
                                if (isDone) {
                                    Icon(
                                        imageVector = Icons.Outlined.CheckCircle,
                                        contentDescription = "Done",
                                        tint = MaterialTheme.colorScheme.primary,
                                        modifier = Modifier.size(18.dp)
                                    )
                                }
                            }
                        }
                    }
                }
            }

            item { Spacer(modifier = Modifier.height(16.dp)) }
        }
    }
}
