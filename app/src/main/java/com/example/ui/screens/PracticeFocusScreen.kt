package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.Send
import androidx.compose.material.icons.outlined.AutoAwesome
import androidx.compose.material.icons.outlined.CheckCircle
import androidx.compose.material.icons.outlined.Close
import androidx.compose.material.icons.outlined.Coffee
import androidx.compose.material.icons.outlined.DeleteOutline
import androidx.compose.material.icons.outlined.Pause
import androidx.compose.material.icons.outlined.PlayArrow
import androidx.compose.material.icons.outlined.Refresh
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.data.MentorLanguage
import com.example.data.UserProfile
import com.example.ui.FocusTimerState
import com.example.ui.MentorUiState
import com.example.ui.components.ProgressRing
import com.example.ui.components.SoftPill
import com.example.ui.theme.JetBrainsMonoFontFamily
import java.util.Locale

private data class FocusStage(
    val number: Int,
    val title: String,
    val prompt: String
)

private val FOCUS_STAGES = listOf(
    FocusStage(1, "Understand the problem", "Rewrite the problem in one plain sentence without looking at hints."),
    FocusStage(2, "Inputs, outputs & examples", "Write 1 normal example and 1 edge case (empty, single element, or negative numbers)."),
    FocusStage(3, "Think independently (15m)", "Stay off AI & solutions. Note which pattern fits (Prefix Sum vs Sliding Window vs HashMap)."),
    FocusStage(4, "Brute-force approach", "Draft the simplest working idea first — even O(n²) is real progress!"),
    FocusStage(5, "Manual dry run", "Trace your variables index-by-index on a 3–4 element array."),
    FocusStage(6, "Write C++ code independently", "Write clean C++ yourself. Keep it simple and readable."),
    FocusStage(7, "Test & improve", "Check edge cases, time/space complexity, and ask if one loop or map simplifies it."),
    FocusStage(8, "Record learning & submit log", "Honest attempts count! Submit today's log to extend your strict daily streak.")
)

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun PracticeFocusScreen(
    profile: UserProfile?,
    initialProblemTitle: String,
    timerState: FocusTimerState,
    mentorState: MentorUiState,
    onStartTimer: (Int, String, Boolean) -> Unit,
    onTogglePause: () -> Unit,
    onResetTimer: (Int) -> Unit,
    onToggleMinimalMode: (Boolean) -> Unit,
    onLanguageChange: (MentorLanguage) -> Unit,
    onAskMentor: (String, MentorLanguage, String, String) -> Unit,
    onClearMentor: () -> Unit,
    onSubmitDailyLog: (
        minutesSpent: Int,
        problemsCount: Int,
        independentCount: Int,
        hintsCount: Int,
        assistedCount: Int,
        approachSummary: String,
        keyTakeaway: String,
        minimalMode: Boolean,
        onDone: () -> Unit
    ) -> Unit,
    modifier: Modifier = Modifier
) {
    var currentStage by rememberSaveable { mutableIntStateOf(0) }
    var problemName by rememberSaveable { mutableStateOf(initialProblemTitle) }
    var stage1Notes by rememberSaveable { mutableStateOf("") }
    var stage2Notes by rememberSaveable { mutableStateOf("") }
    var stage3Notes by rememberSaveable { mutableStateOf("") }
    var stage4Notes by rememberSaveable { mutableStateOf("") }
    var stage5Notes by rememberSaveable { mutableStateOf("") }
    var cppCode by rememberSaveable { mutableStateOf("") }
    var stage7Notes by rememberSaveable { mutableStateOf("") }
    var keyTakeaway by rememberSaveable { mutableStateOf("") }
    var logMinutes by rememberSaveable { mutableStateOf("25") }
    var logProblems by rememberSaveable { mutableStateOf("1") }
    var logIndependent by rememberSaveable { mutableStateOf("0") }
    var logHints by rememberSaveable { mutableStateOf("0") }
    var logAssisted by rememberSaveable { mutableStateOf("0") }
    var customMinutes by rememberSaveable { mutableStateOf("25") }
    var showMentorSheet by remember { mutableStateOf(false) }

    val mentorLang = MentorLanguage.safeParse(profile?.mentorLanguage)
    val mins = timerState.remainingSeconds / 60
    val secs = timerState.remainingSeconds % 60
    val timerFormatted = String.format(Locale.US, "%02d:%02d", mins, secs)
    val timerProgress = if (timerState.totalSeconds > 0) {
        timerState.remainingSeconds.toFloat() / timerState.totalSeconds.toFloat()
    } else 0f

    val problemContext = buildString {
        if (problemName.isNotBlank()) append("Problem: $problemName. ")
        if (stage3Notes.isNotBlank()) append("Student thinking: ${stage3Notes.take(300)}. ")
        if (stage4Notes.isNotBlank()) append("Brute force: ${stage4Notes.take(300)}. ")
        if (cppCode.isNotBlank()) append("C++ draft:\n${cppCode.take(1500)}")
    }

    Box(modifier = modifier.fillMaxSize(), contentAlignment = Alignment.TopCenter) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .widthIn(max = 820.dp)
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 16.dp, vertical = 12.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            // Focus Timer Card
            Surface(
                shape = MaterialTheme.shapes.extraLarge,
                color = if (timerState.isBreak) MaterialTheme.colorScheme.secondaryContainer else MaterialTheme.colorScheme.primaryContainer,
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(modifier = Modifier.padding(18.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            SoftPill(
                                text = timerState.modeLabel,
                                containerColor = MaterialTheme.colorScheme.surface.copy(alpha = 0.7f),
                                contentColor = MaterialTheme.colorScheme.onSurface
                            )
                            Spacer(modifier = Modifier.height(6.dp))
                            Text(
                                text = timerFormatted,
                                fontFamily = JetBrainsMonoFontFamily,
                                style = MaterialTheme.typography.displaySmall,
                                fontWeight = FontWeight.Bold,
                                color = if (timerState.isBreak) MaterialTheme.colorScheme.onSecondaryContainer else MaterialTheme.colorScheme.onPrimaryContainer
                            )
                        }
                        ProgressRing(
                            progress = timerProgress,
                            size = 66.dp,
                            strokeWidth = 6.dp,
                            trackColor = MaterialTheme.colorScheme.surface.copy(alpha = 0.45f),
                            progressColor = if (timerState.isBreak) MaterialTheme.colorScheme.secondary else MaterialTheme.colorScheme.primary,
                            centerLabel = "${mins}m"
                        )
                    }
                    Spacer(modifier = Modifier.height(12.dp))
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        Button(
                            onClick = {
                                if (timerState.remainingSeconds == timerState.totalSeconds && !timerState.running) {
                                    onStartTimer((customMinutes.toIntOrNull() ?: 15).coerceIn(1, 120), "Focus Session", false)
                                } else {
                                    onTogglePause()
                                }
                            },
                            modifier = Modifier.testTag("timer_toggle_button")
                        ) {
                            Icon(
                                if (timerState.running) Icons.Outlined.Pause else Icons.Outlined.PlayArrow,
                                contentDescription = null,
                                modifier = Modifier.size(18.dp)
                            )
                            Spacer(modifier = Modifier.width(4.dp))
                            Text(if (timerState.running) "Pause" else "Start")
                        }
                        OutlinedButton(onClick = { onResetTimer(customMinutes.toIntOrNull() ?: 15) }) {
                            Icon(Icons.Outlined.Refresh, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(modifier = Modifier.width(4.dp))
                            Text("Reset")
                        }
                        OutlinedButton(onClick = { onStartTimer(5, "5-min Quick Start", false) }) {
                            Text("5m Start")
                        }
                    }
                    Spacer(modifier = Modifier.height(10.dp))
                    Row(
                        modifier = Modifier.horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        FilterChip(
                            selected = false,
                            onClick = { onStartTimer(15, "Independent Think", false) },
                            label = { Text("15m Think") }
                        )
                        FilterChip(
                            selected = false,
                            onClick = { onStartTimer(5, "Short Break", true) },
                            leadingIcon = { Icon(Icons.Outlined.Coffee, null, Modifier.size(16.dp)) },
                            label = { Text("5m Break") }
                        )
                        OutlinedTextField(
                            value = customMinutes,
                            onValueChange = { customMinutes = it.filter(Char::isDigit).take(3) },
                            label = { Text("Min") },
                            singleLine = true,
                            modifier = Modifier.width(84.dp)
                        )
                    }
                    Spacer(modifier = Modifier.height(8.dp))
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Text(
                            text = "Minimal 15-min busy-day mode",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onPrimaryContainer
                        )
                        Switch(
                            checked = timerState.minimalMode,
                            onCheckedChange = onToggleMinimalMode,
                            modifier = Modifier.testTag("minimal_mode_switch")
                        )
                    }
                }
            }

            // Problem Title & Open AI Mentor button
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                OutlinedTextField(
                    value = problemName,
                    onValueChange = { problemName = it },
                    label = { Text("Active problem or topic") },
                    singleLine = true,
                    modifier = Modifier.weight(1f).testTag("practice_problem_input")
                )
                Button(
                    onClick = { showMentorSheet = true },
                    shape = MaterialTheme.shapes.medium,
                    colors = androidx.compose.material3.ButtonDefaults.buttonColors(
                        containerColor = MaterialTheme.colorScheme.secondary,
                        contentColor = MaterialTheme.colorScheme.onSecondary
                    ),
                    modifier = Modifier.height(54.dp).testTag("open_ai_mentor_button")
                ) {
                    Icon(Icons.Outlined.AutoAwesome, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(modifier = Modifier.width(6.dp))
                    Text("Mentor")
                }
            }

            // Stage Selector Strip (8 anti-procrastination stages)
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                val visibleStages = if (timerState.minimalMode) {
                    listOf(FOCUS_STAGES[0], FOCUS_STAGES[2], FOCUS_STAGES[5], FOCUS_STAGES[7])
                } else FOCUS_STAGES

                visibleStages.forEach { stage ->
                    val idx = stage.number - 1
                    FilterChip(
                        selected = currentStage == idx,
                        onClick = { currentStage = idx },
                        label = { Text("${stage.number}. ${stage.title.substringBefore(" (")}") },
                        modifier = Modifier.testTag("stage_chip_${stage.number}")
                    )
                }
            }

            // Active Stage Workspace Card
            val active = FOCUS_STAGES[currentStage]
            Surface(
                shape = MaterialTheme.shapes.large,
                color = MaterialTheme.colorScheme.surface,
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(modifier = Modifier.padding(18.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        SoftPill(text = "Stage ${active.number} of 8")
                        if (active.number == 3) {
                            TextButton(onClick = { onStartTimer(15, "15m Independent Think", false) }) {
                                Text("Start 15m")
                            }
                        }
                    }
                    Text(active.title, style = MaterialTheme.typography.headlineSmall)
                    Text(
                        active.prompt,
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )

                    when (active.number) {
                        1 -> OutlinedTextField(
                            value = stage1Notes,
                            onValueChange = { stage1Notes = it },
                            label = { Text("In my own words...") },
                            minLines = 4,
                            modifier = Modifier.fillMaxWidth()
                        )
                        2 -> OutlinedTextField(
                            value = stage2Notes,
                            onValueChange = { stage2Notes = it },
                            label = { Text("Inputs, outputs, normal & edge examples") },
                            minLines = 4,
                            modifier = Modifier.fillMaxWidth()
                        )
                        3 -> OutlinedTextField(
                            value = stage3Notes,
                            onValueChange = { stage3Notes = it },
                            label = { Text("My independent ideas & possible pattern") },
                            minLines = 5,
                            modifier = Modifier.fillMaxWidth()
                        )
                        4 -> OutlinedTextField(
                            value = stage4Notes,
                            onValueChange = { stage4Notes = it },
                            label = { Text("Brute-force steps & time complexity") },
                            minLines = 4,
                            modifier = Modifier.fillMaxWidth()
                        )
                        5 -> OutlinedTextField(
                            value = stage5Notes,
                            onValueChange = { stage5Notes = it },
                            label = { Text("Dry run table (i, nums[i], sum/window, ans)") },
                            minLines = 5,
                            modifier = Modifier.fillMaxWidth()
                        )
                        6 -> OutlinedTextField(
                            value = cppCode,
                            onValueChange = { cppCode = it },
                            label = { Text("Write your C++ code independently") },
                            textStyle = MaterialTheme.typography.bodySmall.copy(fontFamily = JetBrainsMonoFontFamily),
                            minLines = 9,
                            modifier = Modifier.fillMaxWidth()
                        )
                        7 -> OutlinedTextField(
                            value = stage7Notes,
                            onValueChange = { stage7Notes = it },
                            label = { Text("Edge cases tested & improvements found") },
                            minLines = 4,
                            modifier = Modifier.fillMaxWidth()
                        )
                        8 -> {
                            Surface(
                                shape = MaterialTheme.shapes.small,
                                color = MaterialTheme.colorScheme.secondaryContainer,
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Text(
                                    "Strict streak check: opening the app or running a timer does NOT count. Submitting your genuine approach & learning below locks in today.",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSecondaryContainer,
                                    modifier = Modifier.padding(12.dp)
                                )
                            }
                            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                OutlinedTextField(
                                    value = logMinutes,
                                    onValueChange = { logMinutes = it.filter(Char::isDigit).take(3) },
                                    label = { Text("Minutes") },
                                    singleLine = true,
                                    modifier = Modifier.weight(1f)
                                )
                                OutlinedTextField(
                                    value = logProblems,
                                    onValueChange = { logProblems = it.filter(Char::isDigit).take(2) },
                                    label = { Text("Attempted") },
                                    singleLine = true,
                                    modifier = Modifier.weight(1f)
                                )
                            }
                            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                OutlinedTextField(
                                    value = logIndependent,
                                    onValueChange = { logIndependent = it.filter(Char::isDigit).take(2) },
                                    label = { Text("Independent") },
                                    singleLine = true,
                                    modifier = Modifier.weight(1f)
                                )
                                OutlinedTextField(
                                    value = logHints,
                                    onValueChange = { logHints = it.filter(Char::isDigit).take(2) },
                                    label = { Text("With hints") },
                                    singleLine = true,
                                    modifier = Modifier.weight(1f)
                                )
                                OutlinedTextField(
                                    value = logAssisted,
                                    onValueChange = { logAssisted = it.filter(Char::isDigit).take(2) },
                                    label = { Text("Assisted") },
                                    singleLine = true,
                                    modifier = Modifier.weight(1f)
                                )
                            }
                            OutlinedTextField(
                                value = stage3Notes,
                                onValueChange = { stage3Notes = it },
                                label = { Text("My approach / attempt summary (required)") },
                                minLines = 3,
                                modifier = Modifier.fillMaxWidth().testTag("daily_log_approach_input")
                            )
                            OutlinedTextField(
                                value = keyTakeaway,
                                onValueChange = { keyTakeaway = it },
                                label = { Text("One concept or mistake I learned today") },
                                minLines = 2,
                                modifier = Modifier.fillMaxWidth()
                            )
                            Button(
                                onClick = {
                                    val summary = stage3Notes.ifBlank { stage4Notes.ifBlank { stage1Notes } }
                                    onSubmitDailyLog(
                                        logMinutes.toIntOrNull() ?: 15,
                                        logProblems.toIntOrNull() ?: 1,
                                        logIndependent.toIntOrNull() ?: 0,
                                        logHints.toIntOrNull() ?: 0,
                                        logAssisted.toIntOrNull() ?: 0,
                                        summary,
                                        keyTakeaway,
                                        timerState.minimalMode
                                    ) {
                                        currentStage = 0
                                    }
                                },
                                modifier = Modifier.fillMaxWidth().height(50.dp).testTag("submit_daily_log_button")
                            ) {
                                Icon(Icons.Outlined.CheckCircle, contentDescription = null)
                                Spacer(modifier = Modifier.width(8.dp))
                                Text("Submit Today's Practice Log")
                            }
                        }
                    }

                    // Prev / Next Stage Navigation
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        TextButton(
                            onClick = { if (currentStage > 0) currentStage -= 1 },
                            enabled = currentStage > 0
                        ) {
                            Text("Previous stage")
                        }
                        if (currentStage < FOCUS_STAGES.lastIndex) {
                            Button(
                                onClick = { currentStage += 1 },
                                modifier = Modifier.testTag("next_stage_button")
                            ) {
                                Text("Next stage")
                            }
                        }
                    }
                }
            }

            Spacer(modifier = Modifier.height(20.dp))
        }
    }

    if (showMentorSheet) {
        ModalBottomSheet(
            onDismissRequest = { showMentorSheet = false },
            sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true),
            containerColor = MaterialTheme.colorScheme.surface
        ) {
            AiMentorPanel(
                language = mentorLang,
                mentorState = mentorState,
                problemContext = problemContext,
                cppCode = cppCode,
                onLanguageChange = onLanguageChange,
                onAskMentor = { prompt, tag ->
                    onAskMentor(prompt, mentorLang, problemContext, tag)
                },
                onClear = onClearMentor,
                onClose = { showMentorSheet = false }
            )
        }
    }
}

@Composable
private fun AiMentorPanel(
    language: MentorLanguage,
    mentorState: MentorUiState,
    problemContext: String,
    cppCode: String,
    onLanguageChange: (MentorLanguage) -> Unit,
    onAskMentor: (String, String) -> Unit,
    onClear: () -> Unit,
    onClose: () -> Unit
) {
    var input by remember { mutableStateOf("") }

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .fillMaxHeight(0.86f)
            .imePadding()
            .padding(horizontal = 16.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column {
                Text("AI DSA Mentor", style = MaterialTheme.typography.headlineSmall)
                Text(
                    "Guides first • One hint at a time • No instant spoilers",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
            Row {
                IconButton(onClick = onClear) {
                    Icon(Icons.Outlined.DeleteOutline, contentDescription = "Clear chat")
                }
                IconButton(onClick = onClose) {
                    Icon(Icons.Outlined.Close, contentDescription = "Close mentor")
                }
            }
        }

        Spacer(modifier = Modifier.height(8.dp))

        // Language Toggle (English / Tamil)
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            MentorLanguage.entries.forEach { lang ->
                FilterChip(
                    selected = language == lang,
                    onClick = { onLanguageChange(lang) },
                    label = { Text(lang.displayName) },
                    modifier = Modifier.testTag("mentor_lang_${lang.name.lowercase()}")
                )
            }
        }

        Spacer(modifier = Modifier.height(8.dp))

        // Guided Action Chips
        Row(
            modifier = Modifier.horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            FilterChip(
                selected = false,
                onClick = { onAskMentor("Explain this problem simply and ask me 1 guiding question before any hint.", "Explain") },
                label = { Text("Explain simply") }
            )
            FilterChip(
                selected = false,
                onClick = { onAskMentor("Give me ONLY ONE small hint to get unstuck.", "Hint") },
                label = { Text("One hint") }
            )
            FilterChip(
                selected = false,
                onClick = { onAskMentor("Help me identify the DSA pattern — especially whether this is Prefix Sum, Sliding Window, or something else.", "Pattern") },
                label = { Text("Which pattern?") }
            )
            FilterChip(
                selected = false,
                onClick = {
                    val prompt = if (cppCode.isNotBlank()) {
                        "Review my C++ draft below and explain one mistake using a tiny example:\n$cppCode"
                    } else {
                        "Help me do a manual dry run on a small 4-element example."
                    }
                    onAskMentor(prompt, "Review")
                },
                label = { Text(if (cppCode.isNotBlank()) "Review my C++" else "Dry run help") }
            )
            FilterChip(
                selected = false,
                onClick = {
                    onAskMentor(
                        "I have made a genuine attempt. Please share the full C++ solution now with simple step-by-step reasoning so I can study it and rewrite it independently.",
                        "Full Solution"
                    )
                },
                label = { Text("Full solution (after attempt)") }
            )
        }

        Spacer(modifier = Modifier.height(10.dp))

        // Conversation List
        LazyColumn(
            modifier = Modifier
                .weight(1f)
                .fillMaxWidth(),
            verticalArrangement = Arrangement.spacedBy(10.dp),
            contentPadding = PaddingValues(vertical = 6.dp)
        ) {
            if (mentorState.messages.isEmpty() && !mentorState.loading) {
                item {
                    Surface(
                        shape = MaterialTheme.shapes.medium,
                        color = MaterialTheme.colorScheme.secondaryContainer,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(modifier = Modifier.padding(14.dp)) {
                            Text(
                                "Vanakkam! / Hi there!",
                                style = MaterialTheme.typography.titleSmall,
                                color = MaterialTheme.colorScheme.onSecondaryContainer
                            )
                            Spacer(modifier = Modifier.height(4.dp))
                            Text(
                                "Share the problem name, your brute-force idea, or where you feel stuck. Switch between English and தமிழ் anytime above.",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSecondaryContainer
                            )
                            if (problemContext.isNotBlank()) {
                                Spacer(modifier = Modifier.height(6.dp))
                                Text(
                                    "Context attached from your Focus workspace.",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.secondary
                                )
                            }
                        }
                    }
                }
            }

            items(mentorState.messages, key = { it.id }) { msg ->
                Box(
                    modifier = Modifier.fillMaxWidth(),
                    contentAlignment = if (msg.isUser) Alignment.CenterEnd else Alignment.CenterStart
                ) {
                    Surface(
                        shape = RoundedCornerShape(16.dp),
                        color = if (msg.isUser) MaterialTheme.colorScheme.primaryContainer else MaterialTheme.colorScheme.surfaceVariant,
                        modifier = Modifier.widthIn(max = 320.dp)
                    ) {
                        Text(
                            text = msg.text,
                            style = MaterialTheme.typography.bodyMedium,
                            color = if (msg.isUser) MaterialTheme.colorScheme.onPrimaryContainer else MaterialTheme.colorScheme.onSurface,
                            modifier = Modifier.padding(12.dp)
                        )
                    }
                }
            }

            if (mentorState.loading) {
                item {
                    Surface(
                        shape = RoundedCornerShape(16.dp),
                        color = MaterialTheme.colorScheme.surfaceVariant,
                        modifier = Modifier.widthIn(max = 320.dp)
                    ) {
                        if (mentorState.streamingText.isNotEmpty()) {
                            Text(
                                text = mentorState.streamingText,
                                style = MaterialTheme.typography.bodyMedium,
                                modifier = Modifier.padding(12.dp)
                            )
                        } else {
                            Row(
                                modifier = Modifier.padding(12.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                CircularProgressIndicator(modifier = Modifier.size(16.dp), strokeWidth = 2.dp)
                                Text("Thinking gently...", style = MaterialTheme.typography.bodySmall)
                            }
                        }
                    }
                }
            }

            if (mentorState.errorMessage != null) {
                item {
                    Surface(
                        shape = MaterialTheme.shapes.small,
                        color = MaterialTheme.colorScheme.errorContainer,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text(
                            text = mentorState.errorMessage,
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.error,
                            modifier = Modifier.padding(12.dp)
                        )
                    }
                }
            }
        }

        Spacer(modifier = Modifier.height(8.dp))

        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(bottom = 16.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            OutlinedTextField(
                value = input,
                onValueChange = { input = it },
                placeholder = { Text("Ask a question or paste C++ draft...") },
                maxLines = 3,
                modifier = Modifier.weight(1f).testTag("mentor_chat_input")
            )
            IconButton(
                onClick = {
                    val toSend = input.trim()
                    if (toSend.isNotEmpty()) {
                        onAskMentor(toSend, "Chat")
                        input = ""
                    }
                },
                enabled = !mentorState.loading && input.isNotBlank(),
                modifier = Modifier
                    .clip(CircleShape)
                    .background(MaterialTheme.colorScheme.primary)
                    .testTag("mentor_send_button")
            ) {
                Icon(
                    Icons.AutoMirrored.Rounded.Send,
                    contentDescription = "Send message",
                    tint = MaterialTheme.colorScheme.onPrimary
                )
            }
        }
    }
}
