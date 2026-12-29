package com.example.ui

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.AiMentorRepository
import com.example.data.ConfusionNote
import com.example.data.DailyPracticeLog
import com.example.data.DateUtils
import com.example.data.DsaRepository
import com.example.data.MentorLanguage
import com.example.data.MentorMessage
import com.example.data.RoadmapTopicProgress
import com.example.data.StreakCalculator
import com.example.data.ThemeMode
import com.example.data.TimetableBlock
import com.example.data.TopicStatus
import com.example.data.TrackedProblem
import com.example.data.UiState
import com.example.data.UnderstandingLevel
import com.example.data.UserProfile
import com.example.data.ReminderItem
import com.google.firebase.firestore.FirebaseFirestoreException
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import java.util.UUID

data class FocusTimerState(
    val running: Boolean = false,
    val totalSeconds: Int = 15 * 60,
    val remainingSeconds: Int = 15 * 60,
    val modeLabel: String = "Independent Think",
    val isBreak: Boolean = false,
    val minimalMode: Boolean = false
)

data class MentorUiState(
    val messages: List<MentorMessage> = emptyList(),
    val loading: Boolean = false,
    val streamingText: String = "",
    val errorMessage: String? = null
)

class MainViewModel(
    private val repository: DsaRepository,
    private val aiMentorRepository: AiMentorRepository,
    private val initialDisplayName: String
) : ViewModel() {

    private fun <T> kotlinx.coroutines.flow.Flow<T>.toUiState(
        errorFallback: String
    ): StateFlow<UiState<T>> = this
        .map<T, UiState<T>> { UiState.Success(it) }
        .catch { error ->
            val fsError = generateSequence(error) { it.cause }
                .filterIsInstance<FirebaseFirestoreException>()
                .firstOrNull()
            if (fsError == null && error is CancellationException) throw error
            val root = fsError ?: error
            emit(UiState.Error(root.message ?: errorFallback))
        }
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5000L),
            initialValue = UiState.Loading
        )

    val profileState: StateFlow<UiState<UserProfile?>> =
        repository.observeProfile().toUiState("Unable to load profile.")

    val dailyLogsState: StateFlow<UiState<List<DailyPracticeLog>>> =
        repository.observeDailyLogs().toUiState("Unable to load practice logs.")

    val problemsState: StateFlow<UiState<List<TrackedProblem>>> =
        repository.observeProblems().toUiState("Unable to load tracked problems.")

    val timetableState: StateFlow<UiState<List<TimetableBlock>>> =
        repository.observeTimetable().toUiState("Unable to load timetable.")

    val remindersState: StateFlow<UiState<List<ReminderItem>>> =
        repository.observeReminders().toUiState("Unable to load reminders.")

    val confusionNotesState: StateFlow<UiState<List<ConfusionNote>>> =
        repository.observeConfusionNotes().toUiState("Unable to load Confusion Notebook.")

    val roadmapProgressState: StateFlow<UiState<List<RoadmapTopicProgress>>> =
        repository.observeRoadmapProgress().toUiState("Unable to load roadmap progress.")

    private val _events = MutableSharedFlow<String>(extraBufferCapacity = 8)
    val events: SharedFlow<String> = _events.asSharedFlow()

    private val _initError = MutableStateFlow<String?>(null)
    val initError: StateFlow<String?> = _initError.asStateFlow()

    private val _timerState = MutableStateFlow(FocusTimerState())
    val timerState: StateFlow<FocusTimerState> = _timerState.asStateFlow()
    private var timerJob: Job? = null

    private val _mentorState = MutableStateFlow(MentorUiState())
    val mentorState: StateFlow<MentorUiState> = _mentorState.asStateFlow()

    // Active focus problem title prefill when launched from Roadmap/Dashboard
    private val _activePracticeTitle = MutableStateFlow("")
    val activePracticeTitle: StateFlow<String> = _activePracticeTitle.asStateFlow()

    init {
        viewModelScope.launch {
            val result = repository.ensureUserInitialized(initialDisplayName)
            result.onFailure { e ->
                _initError.value = e.localizedMessage ?: "Failed to initialize your workspace."
            }
        }
    }

    fun setActivePracticeTitle(title: String) {
        _activePracticeTitle.value = title
    }

    // --- Focus Timer Controls ---
    fun startTimer(minutes: Int, label: String, isBreak: Boolean = false) {
        timerJob?.cancel()
        val secs = (minutes.coerceAtLeast(1)) * 60
        _timerState.value = _timerState.value.copy(
            running = true,
            totalSeconds = secs,
            remainingSeconds = secs,
            modeLabel = label,
            isBreak = isBreak
        )
        runTimerLoop()
    }

    fun toggleTimerPause() {
        val current = _timerState.value
        if (current.running) {
            timerJob?.cancel()
            _timerState.value = current.copy(running = false)
        } else if (current.remainingSeconds > 0) {
            _timerState.value = current.copy(running = true)
            runTimerLoop()
        }
    }

    fun resetTimer(minutes: Int = 15) {
        timerJob?.cancel()
        val secs = (minutes.coerceAtLeast(1)) * 60
        _timerState.value = _timerState.value.copy(
            running = false,
            totalSeconds = secs,
            remainingSeconds = secs,
            isBreak = false
        )
    }

    fun setMinimalPracticeMode(enabled: Boolean) {
        _timerState.value = _timerState.value.copy(minimalMode = enabled)
        if (enabled) {
            startTimer(15, "Minimal 15-min Session", isBreak = false)
        }
    }

    private fun runTimerLoop() {
        timerJob?.cancel()
        timerJob = viewModelScope.launch {
            while (_timerState.value.remainingSeconds > 0 && _timerState.value.running) {
                delay(1000L)
                val next = _timerState.value.remainingSeconds - 1
                _timerState.value = _timerState.value.copy(
                    remainingSeconds = next,
                    running = next > 0
                )
            }
            if (_timerState.value.remainingSeconds == 0) {
                val label = _timerState.value.modeLabel
                _events.tryEmit("$label finished! Take a breath and capture one line of learning.")
            }
        }
    }

    // --- Profile & Preferences ---
    fun updateProfileField(updates: Map<String, Any>, successMsg: String? = null) {
        viewModelScope.launch {
            repository.updateProfile(updates)
                .onSuccess { if (successMsg != null) _events.tryEmit(successMsg) }
                .onFailure { _events.tryEmit(it.localizedMessage ?: "Failed to update settings.") }
        }
    }

    fun setThemeMode(mode: ThemeMode) =
        updateProfileField(mapOf("darkThemeMode" to mode.name))

    fun setMentorLanguage(lang: MentorLanguage) =
        updateProfileField(mapOf("mentorLanguage" to lang.name), "Mentor language: ${lang.displayName}")

    fun setLightStudyMode(enabled: Boolean) =
        updateProfileField(
            mapOf("lightStudyMode" to enabled),
            if (enabled) "Light-study mode enabled for today." else "Full timetable restored."
        )

    fun setCurrentTopic(topicId: String) =
        updateProfileField(mapOf("currentTopicId" to topicId), "Current roadmap topic updated.")

    fun updateInternshipHours(startHHmm: String, endHHmm: String) =
        updateProfileField(
            mapOf("internshipStartTime" to startHHmm, "internshipEndTime" to endHHmm),
            "Internship timings saved."
        )

    // --- Daily Streak Log (strict manual submission only!) ---
    fun submitTodayLog(
        minutesSpent: Int,
        problemsCount: Int,
        independentCount: Int,
        hintsCount: Int,
        assistedCount: Int,
        approachSummary: String,
        keyTakeaway: String,
        minimalMode: Boolean,
        onDone: () -> Unit = {}
    ) {
        val tz = (profileState.value as? UiState.Success)?.data?.timezone ?: DateUtils.DEFAULT_TIMEZONE
        viewModelScope.launch {
            repository.submitTodayPracticeLog(
                timezoneId = tz,
                minutesSpent = minutesSpent,
                problemsCount = problemsCount,
                independentCount = independentCount,
                hintsCount = hintsCount,
                assistedCount = assistedCount,
                approachSummary = approachSummary,
                keyTakeaway = keyTakeaway,
                minimalMode = minimalMode
            ).onSuccess {
                _events.tryEmit("Daily practice log saved! Your genuine streak is updated.")
                onDone()
            }.onFailure {
                _events.tryEmit(it.localizedMessage ?: "Could not submit daily log.")
            }
        }
    }

    // --- Problem Tracker ---
    fun saveProblem(problem: TrackedProblem, onDone: () -> Unit = {}) {
        viewModelScope.launch {
            repository.saveProblem(problem)
                .onSuccess {
                    _events.tryEmit("Problem saved to your tracker.")
                    onDone()
                }
                .onFailure {
                    _events.tryEmit(it.localizedMessage ?: "Failed to save problem.")
                }
        }
    }

    fun deleteProblem(problemId: String) {
        viewModelScope.launch {
            repository.deleteProblem(problemId)
                .onSuccess { _events.tryEmit("Problem removed.") }
                .onFailure { _events.tryEmit(it.localizedMessage ?: "Failed to delete problem.") }
        }
    }

    // --- Timetable ---
    fun saveTimetableBlock(block: TimetableBlock, onDone: () -> Unit = {}) {
        viewModelScope.launch {
            repository.saveTimetableBlock(block)
                .onSuccess {
                    _events.tryEmit("Schedule updated.")
                    onDone()
                }
                .onFailure { _events.tryEmit(it.localizedMessage ?: "Failed to save activity.") }
        }
    }

    fun toggleTimetableDone(block: TimetableBlock) {
        val tz = (profileState.value as? UiState.Success)?.data?.timezone ?: DateUtils.DEFAULT_TIMEZONE
        val today = DateUtils.todayKey(tz)
        val next = if (block.completedToday == today) "" else today
        viewModelScope.launch {
            repository.toggleTimetableDone(block.id, next)
                .onFailure { _events.tryEmit(it.localizedMessage ?: "Failed to update check.") }
        }
    }

    fun deleteTimetableBlock(blockId: String) {
        viewModelScope.launch {
            repository.deleteTimetableBlock(blockId)
                .onSuccess { _events.tryEmit("Activity removed.") }
                .onFailure { _events.tryEmit(it.localizedMessage ?: "Failed to remove activity.") }
        }
    }

    // --- Reminders ---
    fun updateReminder(
        item: ReminderItem,
        hour: Int = item.hour.toInt(),
        minute: Int = item.minute.toInt(),
        enabled: Boolean = item.enabled,
        snoozedUntilEpochMs: Long = 0L,
        msg: String? = null
    ) {
        viewModelScope.launch {
            repository.updateReminder(item.id, hour, minute, enabled, snoozedUntilEpochMs)
                .onSuccess { if (msg != null) _events.tryEmit(msg) }
                .onFailure { _events.tryEmit(it.localizedMessage ?: "Failed to update reminder.") }
        }
    }

    // --- Confusion Notebook ---
    fun saveConfusionNote(note: ConfusionNote, onDone: () -> Unit = {}) {
        viewModelScope.launch {
            repository.saveConfusionNote(note)
                .onSuccess {
                    _events.tryEmit("Saved to Confusion Notebook.")
                    onDone()
                }
                .onFailure { _events.tryEmit(it.localizedMessage ?: "Failed to save note.") }
        }
    }

    fun advanceSpacedRevision(note: ConfusionNote) {
        val tz = (profileState.value as? UiState.Success)?.data?.timezone ?: DateUtils.DEFAULT_TIMEZONE
        val nextStage = (note.revisionStage.toInt() + 1).coerceAtMost(4)
        val daysToAdd = DateUtils.spacedRevisionDays(nextStage)
        val nextDate = DateUtils.addDays(DateUtils.todayKey(tz), daysToAdd, tz)
        val nextLevel = if (nextStage >= 3) UnderstandingLevel.CLEAR.name else UnderstandingLevel.LEARNING.name
        saveConfusionNote(
            note.copy(
                revisionStage = nextStage.toLong(),
                nextRevisionDate = nextDate,
                understandingLevel = nextLevel
            )
        )
    }

    fun deleteConfusionNote(noteId: String) {
        viewModelScope.launch {
            repository.deleteConfusionNote(noteId)
                .onSuccess { _events.tryEmit("Note deleted.") }
                .onFailure { _events.tryEmit(it.localizedMessage ?: "Failed to delete note.") }
        }
    }

    // --- Roadmap Progress ---
    fun updateRoadmapTopic(
        topicId: String,
        status: TopicStatus,
        completedProblems: List<String>,
        revisionDone: Boolean,
        notes: String
    ) {
        viewModelScope.launch {
            repository.saveRoadmapProgress(
                RoadmapTopicProgress(
                    topicId = topicId,
                    status = status.name,
                    completedProblems = completedProblems,
                    revisionDone = revisionDone,
                    notes = notes
                )
            ).onFailure {
                _events.tryEmit(it.localizedMessage ?: "Failed to save roadmap progress.")
            }
        }
    }

    // --- AI DSA Mentor ---
    fun askMentor(
        prompt: String,
        language: MentorLanguage,
        problemContext: String,
        tag: String = ""
    ) {
        val trimmed = prompt.trim()
        if (trimmed.isEmpty() || _mentorState.value.loading) return

        val userMsg = MentorMessage(
            id = UUID.randomUUID().toString(),
            isUser = true,
            text = trimmed,
            tag = tag
        )
        val historyBefore = _mentorState.value.messages
        _mentorState.value = _mentorState.value.copy(
            messages = historyBefore + userMsg,
            loading = true,
            streamingText = "",
            errorMessage = null
        )

        viewModelScope.launch {
            val res = aiMentorRepository.streamMentorReply(
                history = historyBefore,
                userPrompt = trimmed,
                language = language,
                problemContext = problemContext,
                onChunk = { partial ->
                    _mentorState.value = _mentorState.value.copy(
                        streamingText = partial
                    )
                }
            )
            res.onSuccess { reply ->
                val aiMsg = MentorMessage(
                    id = UUID.randomUUID().toString(),
                    isUser = false,
                    text = reply
                )
                _mentorState.value = _mentorState.value.copy(
                    messages = _mentorState.value.messages + aiMsg,
                    loading = false,
                    streamingText = "",
                    errorMessage = null
                )
            }.onFailure { err ->
                _mentorState.value = _mentorState.value.copy(
                    loading = false,
                    streamingText = "",
                    errorMessage = err.localizedMessage ?: "Mentor could not respond right now."
                )
            }
        }
    }

    fun clearMentorChat() {
        _mentorState.value = MentorUiState()
    }

    // --- Export & Delete ---
    fun buildExportJson(): String = repository.exportDataAsJson(
        profile = (profileState.value as? UiState.Success)?.data,
        logs = (dailyLogsState.value as? UiState.Success)?.data.orEmpty(),
        problems = (problemsState.value as? UiState.Success)?.data.orEmpty(),
        timetable = (timetableState.value as? UiState.Success)?.data.orEmpty(),
        confusion = (confusionNotesState.value as? UiState.Success)?.data.orEmpty(),
        roadmap = (roadmapProgressState.value as? UiState.Success)?.data.orEmpty()
    )

    fun deleteAllData(onComplete: () -> Unit) {
        viewModelScope.launch {
            repository.deleteAllUserData()
                .onSuccess {
                    _events.tryEmit("All account data deleted.")
                    onComplete()
                }
                .onFailure {
                    _events.tryEmit(it.localizedMessage ?: "Failed to delete data.")
                }
        }
    }

    fun computeCurrentStreakSummary(logs: List<DailyPracticeLog>, timezoneId: String) =
        StreakCalculator.computeStreak(logs, timezoneId)

    override fun onCleared() {
        timerJob?.cancel()
        super.onCleared()
    }
}
