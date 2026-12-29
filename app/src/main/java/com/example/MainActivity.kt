package com.example

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.BackHandler
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.credentials.CredentialManager
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import com.example.data.AiMentorRepository
import com.example.data.DateUtils
import com.example.data.DsaRepository
import com.example.data.ThemeMode
import com.example.data.UiState
import com.example.data.attemptAutoSignIn
import com.example.data.configureAppCheck
import com.example.data.signOutUser
import com.example.notifications.ReminderScheduler
import com.example.ui.MainViewModel
import com.example.ui.components.AppDestination
import com.example.ui.components.AppNavigationShell
import com.example.ui.screens.AnalyticsScreen
import com.example.ui.screens.AuthScreen
import com.example.ui.screens.ConfusionNotebookScreen
import com.example.ui.screens.DashboardScreen
import com.example.ui.screens.PracticeFocusScreen
import com.example.ui.screens.ProblemTrackerScreen
import com.example.ui.screens.RoadmapScreen
import com.example.ui.screens.SettingsScreen
import com.example.ui.screens.TimetableScreen
import com.example.ui.theme.DsaJourneyTheme
import com.google.firebase.Firebase
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.auth

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        // STEP 1: Configure Firebase App Check with launch intent before UI or ViewModels
        configureAppCheck(this, intent)

        enableEdgeToEdge()
        setContent {
            DsaJourneyAppRoot()
        }
    }
}

@Composable
private fun DsaJourneyAppRoot() {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val credentialManager = remember(context) { CredentialManager.create(context) }

    var currentUser by remember { mutableStateOf(Firebase.auth.currentUser) }
    var checkedAutoSignIn by remember { mutableStateOf(currentUser != null) }

    DisposableEffect(Unit) {
        val listener = FirebaseAuth.AuthStateListener { auth ->
            currentUser = auth.currentUser
        }
        Firebase.auth.addAuthStateListener(listener)
        onDispose { Firebase.auth.removeAuthStateListener(listener) }
    }

    LaunchedEffect(Unit) {
        if (!checkedAutoSignIn) {
            attemptAutoSignIn(
                context = context,
                credentialManager = credentialManager,
                onAuthSuccess = {
                    currentUser = Firebase.auth.currentUser
                    checkedAutoSignIn = true
                },
                onUnauthenticated = {
                    checkedAutoSignIn = true
                },
                scope = scope
            )
        }
    }

    val user = currentUser
    if (user == null) {
        DsaJourneyTheme(themeMode = ThemeMode.SYSTEM) {
            Surface(modifier = Modifier.fillMaxSize(), color = MaterialTheme.colorScheme.background) {
                if (!checkedAutoSignIn) {
                    Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                        CircularProgressIndicator()
                    }
                } else {
                    AuthScreen(onAuthSuccess = { currentUser = Firebase.auth.currentUser })
                }
            }
        }
    } else {
        val uid = user.uid
        val displayName = user.displayName ?: user.email?.substringBefore("@") ?: "Student"
        key(uid) {
            val viewModel: MainViewModel = viewModel(
                key = uid,
                factory = viewModelFactory {
                    initializer {
                        MainViewModel(
                            repository = DsaRepository(context.applicationContext),
                            aiMentorRepository = AiMentorRepository(),
                            initialDisplayName = displayName
                        )
                    }
                }
            )
            AuthenticatedAppShell(
                viewModel = viewModel,
                fallbackName = displayName,
                onSignOut = {
                    signOutUser(credentialManager, scope) {
                        currentUser = null
                    }
                }
            )
        }
    }
}

@Composable
private fun AuthenticatedAppShell(
    viewModel: MainViewModel,
    fallbackName: String,
    onSignOut: () -> Unit
) {
    val context = LocalContext.current
    val snackbarHostState = remember { SnackbarHostState() }
    var destination by remember { mutableStateOf(AppDestination.DASHBOARD) }

    val profileUi by viewModel.profileState.collectAsStateWithLifecycle()
    val logsUi by viewModel.dailyLogsState.collectAsStateWithLifecycle()
    val problemsUi by viewModel.problemsState.collectAsStateWithLifecycle()
    val timetableUi by viewModel.timetableState.collectAsStateWithLifecycle()
    val remindersUi by viewModel.remindersState.collectAsStateWithLifecycle()
    val confusionUi by viewModel.confusionNotesState.collectAsStateWithLifecycle()
    val roadmapUi by viewModel.roadmapProgressState.collectAsStateWithLifecycle()
    val timerState by viewModel.timerState.collectAsStateWithLifecycle()
    val mentorState by viewModel.mentorState.collectAsStateWithLifecycle()
    val activePracticeTitle by viewModel.activePracticeTitle.collectAsStateWithLifecycle()

    val profile = (profileUi as? UiState.Success)?.data
    val logs = (logsUi as? UiState.Success)?.data.orEmpty()
    val problems = (problemsUi as? UiState.Success)?.data.orEmpty()
    val timetable = (timetableUi as? UiState.Success)?.data.orEmpty()
    val reminders = (remindersUi as? UiState.Success)?.data.orEmpty()
    val confusionNotes = (confusionUi as? UiState.Success)?.data.orEmpty()
    val roadmapProgress = (roadmapUi as? UiState.Success)?.data.orEmpty()

    val tz = profile?.timezone ?: DateUtils.DEFAULT_TIMEZONE
    val themeMode = ThemeMode.safeParse(profile?.darkThemeMode)
    val streakSummary = remember(logs, tz) { viewModel.computeCurrentStreakSummary(logs, tz) }

    // Keep native AlarmManager reminders synced in Asia/Kolkata whenever Firestore changes
    LaunchedEffect(reminders) {
        if (reminders.isNotEmpty()) {
            ReminderScheduler.syncReminders(context.applicationContext, reminders)
        }
    }

    LaunchedEffect(Unit) {
        viewModel.events.collect { msg ->
            snackbarHostState.showSnackbar(msg)
        }
    }

    // Back press on any secondary destination returns calmly to Dashboard
    if (destination != AppDestination.DASHBOARD) {
        BackHandler { destination = AppDestination.DASHBOARD }
    }

    DsaJourneyTheme(themeMode = themeMode) {
        AppNavigationShell(
            currentDestination = destination,
            onNavigate = { destination = it },
            userName = profile?.displayName ?: fallbackName,
            streakDays = streakSummary.currentStreak,
            snackbarHostState = snackbarHostState
        ) { contentModifier ->
            when (destination) {
                AppDestination.DASHBOARD -> DashboardScreen(
                    profile = profile,
                    logs = logs,
                    problems = problems,
                    timetable = timetable,
                    confusionNotes = confusionNotes,
                    roadmapProgress = roadmapProgress,
                    onNavigate = { destination = it },
                    onStartPracticeWithTopic = { title ->
                        viewModel.setActivePracticeTitle(title)
                        destination = AppDestination.PRACTICE
                    },
                    modifier = contentModifier
                )
                AppDestination.TIMETABLE -> TimetableScreen(
                    profile = profile,
                    blocks = timetable,
                    onToggleDone = viewModel::toggleTimetableDone,
                    onSaveBlock = viewModel::saveTimetableBlock,
                    onDeleteBlock = viewModel::deleteTimetableBlock,
                    onToggleLightStudy = viewModel::setLightStudyMode,
                    onUpdateInternshipHours = viewModel::updateInternshipHours,
                    modifier = contentModifier
                )
                AppDestination.PRACTICE -> PracticeFocusScreen(
                    profile = profile,
                    initialProblemTitle = activePracticeTitle,
                    timerState = timerState,
                    mentorState = mentorState,
                    onStartTimer = viewModel::startTimer,
                    onTogglePause = viewModel::toggleTimerPause,
                    onResetTimer = viewModel::resetTimer,
                    onToggleMinimalMode = viewModel::setMinimalPracticeMode,
                    onLanguageChange = viewModel::setMentorLanguage,
                    onAskMentor = viewModel::askMentor,
                    onClearMentor = viewModel::clearMentorChat,
                    onSubmitDailyLog = viewModel::submitTodayLog,
                    modifier = contentModifier
                )
                AppDestination.ROADMAP -> RoadmapScreen(
                    currentTopicId = profile?.currentTopicId ?: "foundation_arrays",
                    progressList = roadmapProgress,
                    onSetCurrentTopic = viewModel::setCurrentTopic,
                    onUpdateTopic = viewModel::updateRoadmapTopic,
                    onPracticeProblem = { problemTitle ->
                        viewModel.setActivePracticeTitle(problemTitle)
                        destination = AppDestination.PRACTICE
                    },
                    modifier = contentModifier
                )
                AppDestination.TRACKER -> ProblemTrackerScreen(
                    problems = problems,
                    onSaveProblem = viewModel::saveProblem,
                    onDeleteProblem = viewModel::deleteProblem,
                    modifier = contentModifier
                )
                AppDestination.CONFUSION -> ConfusionNotebookScreen(
                    notes = confusionNotes,
                    timezoneId = tz,
                    onSaveNote = viewModel::saveConfusionNote,
                    onAdvanceRevision = viewModel::advanceSpacedRevision,
                    onDeleteNote = viewModel::deleteConfusionNote,
                    modifier = contentModifier
                )
                AppDestination.ANALYTICS -> AnalyticsScreen(
                    logs = logs,
                    problems = problems,
                    roadmapProgress = roadmapProgress,
                    timezoneId = tz,
                    modifier = contentModifier
                )
                AppDestination.SETTINGS -> SettingsScreen(
                    profile = profile,
                    reminders = reminders,
                    onUpdatePlacementDate = { date ->
                        viewModel.updateProfileField(mapOf("placementDate" to date), "Placement date updated.")
                    },
                    onSetThemeMode = viewModel::setThemeMode,
                    onSetMentorLanguage = viewModel::setMentorLanguage,
                    onUpdateReminder = viewModel::updateReminder,
                    onExportJson = viewModel::buildExportJson,
                    onDeleteAllData = {
                        viewModel.deleteAllData(onComplete = onSignOut)
                    },
                    onSignOut = onSignOut,
                    modifier = contentModifier
                )
            }
        }
    }
}
