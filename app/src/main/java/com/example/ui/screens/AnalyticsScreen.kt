package com.example.ui.screens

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
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.AutoAwesome
import androidx.compose.material.icons.outlined.CalendarToday
import androidx.compose.material.icons.outlined.CheckCircle
import androidx.compose.material.icons.outlined.History
import androidx.compose.material.icons.outlined.Lightbulb
import androidx.compose.material.icons.outlined.Schedule
import androidx.compose.material.icons.outlined.TaskAlt
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.example.data.DailyPracticeLog
import com.example.data.DateUtils
import com.example.data.RoadmapTopicProgress
import com.example.data.StreakCalculator
import com.example.data.TrackedProblem
import com.example.ui.components.ContributionHeatmap
import com.example.ui.components.ProgressRing
import com.example.ui.components.StatTile

@Composable
fun AnalyticsScreen(
    logs: List<DailyPracticeLog>,
    problems: List<TrackedProblem>,
    roadmapProgress: List<RoadmapTopicProgress>,
    timezoneId: String,
    modifier: Modifier = Modifier
) {
    val report = remember(logs, problems, roadmapProgress, timezoneId) {
        StreakCalculator.buildWeeklyReport(logs, problems, roadmapProgress, timezoneId)
    }
    val heatmap = remember(logs, timezoneId) {
        StreakCalculator.buildHeatmap(logs, weeks = 12, timezoneId = timezoneId)
    }

    Box(modifier = modifier.fillMaxSize(), contentAlignment = Alignment.TopCenter) {
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .widthIn(max = 820.dp),
            contentPadding = PaddingValues(horizontal = 16.dp, vertical = 12.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            item {
                Text("Weekly Performance Report", style = MaterialTheme.typography.headlineSmall)
                Spacer(modifier = Modifier.height(2.dp))
                Text(
                    "Generated strictly from your recorded activity in ${timezoneId.ifBlank { DateUtils.DEFAULT_TIMEZONE }}. Independent problem solving is weighted higher than raw solved count.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }

            // Dual Rings: Consistency & Independent Solving
            item {
                Surface(
                    shape = MaterialTheme.shapes.extraLarge,
                    color = MaterialTheme.colorScheme.surface,
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(20.dp),
                        horizontalArrangement = Arrangement.SpaceEvenly,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(horizontalAlignment = Alignment.CenterHorizontally) {
                            ProgressRing(
                                progress = report.consistencyPercent / 100f,
                                size = 94.dp,
                                strokeWidth = 9.dp,
                                progressColor = MaterialTheme.colorScheme.primary,
                                centerLabel = "${report.consistencyPercent}%",
                                centerSublabel = "${report.practiceDays}/7 days"
                            )
                            Spacer(modifier = Modifier.height(8.dp))
                            Text("Consistency", style = MaterialTheme.typography.titleSmall)
                        }
                        Column(horizontalAlignment = Alignment.CenterHorizontally) {
                            ProgressRing(
                                progress = report.independentPercent / 100f,
                                size = 94.dp,
                                strokeWidth = 9.dp,
                                progressColor = MaterialTheme.colorScheme.secondary,
                                centerLabel = "${report.independentPercent}%",
                                centerSublabel = "no AI"
                            )
                            Spacer(modifier = Modifier.height(8.dp))
                            Text("Independent", style = MaterialTheme.typography.titleSmall)
                        }
                    }
                }
            }

            // Metrics Grid
            item {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        StatTile("Practice days (7d)", "${report.practiceDays}", Icons.Outlined.CalendarToday, Modifier.weight(1f))
                        StatTile("Missed days (7d)", "${report.missedDays}", Icons.Outlined.History, Modifier.weight(1f), accentColor = MaterialTheme.colorScheme.tertiary)
                    }
                    Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        StatTile("Practice time", "${report.totalMinutes}m", Icons.Outlined.Schedule, Modifier.weight(1f))
                        StatTile("Attempted (7d)", "${report.problemsAttempted}", Icons.Outlined.TaskAlt, Modifier.weight(1f), accentColor = MaterialTheme.colorScheme.secondary)
                    }
                    Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        StatTile("AI assistance %", "${report.aiAssistancePercent}%", Icons.Outlined.AutoAwesome, Modifier.weight(1f), accentColor = MaterialTheme.colorScheme.secondary)
                        StatTile("With hints (7d)", "${report.hintsSolved}", Icons.Outlined.Lightbulb, Modifier.weight(1f), accentColor = MaterialTheme.colorScheme.tertiary)
                    }
                    Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        StatTile("Topics completed", "${report.topicsCompleted}", Icons.Outlined.CheckCircle, Modifier.weight(1f))
                        StatTile("Need revision", "${report.topicsNeedingRevision}", Icons.Outlined.History, Modifier.weight(1f), accentColor = MaterialTheme.colorScheme.secondary)
                    }
                }
            }

            // Constructive Mentor Recommendations
            item {
                Surface(
                    shape = MaterialTheme.shapes.large,
                    color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.65f),
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.25f)),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Text(
                            "Constructive Recommendations",
                            style = MaterialTheme.typography.titleMedium,
                            color = MaterialTheme.colorScheme.onPrimaryContainer
                        )
                        report.recommendations.forEach { tip ->
                            Text(
                                text = "• $tip",
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onPrimaryContainer
                            )
                        }
                    }
                }
            }

            // Heatmap
            item {
                Surface(
                    shape = MaterialTheme.shapes.large,
                    color = MaterialTheme.colorScheme.surface,
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(modifier = Modifier.padding(16.dp)) {
                        Text("12-Week Activity Heatmap", style = MaterialTheme.typography.titleMedium)
                        Spacer(modifier = Modifier.height(12.dp))
                        ContributionHeatmap(days = heatmap)
                    }
                }
            }

            item { Spacer(modifier = Modifier.height(20.dp)) }
        }
    }
}
