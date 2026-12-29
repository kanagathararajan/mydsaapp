package com.example.data

import androidx.annotation.Keep
import com.google.firebase.Timestamp
import com.google.firebase.firestore.DocumentId
import com.google.firebase.firestore.IgnoreExtraProperties
import com.google.firebase.firestore.ServerTimestamp

enum class MentorLanguage(val displayName: String) {
    ENGLISH("English"),
    TAMIL("தமிழ் (Tamil)");

    companion object {
        fun safeParse(raw: String?): MentorLanguage =
            entries.firstOrNull { it.name == raw } ?: ENGLISH
    }
}

enum class ThemeMode(val displayName: String) {
    SYSTEM("System"),
    LIGHT("Light"),
    DARK("Dark");

    companion object {
        fun safeParse(raw: String?): ThemeMode =
            entries.firstOrNull { it.name == raw } ?: SYSTEM
    }
}

enum class Difficulty(val displayName: String) {
    EASY("Easy"),
    MEDIUM("Medium"),
    HARD("Hard");

    companion object {
        fun safeParse(raw: String?): Difficulty =
            entries.firstOrNull { it.name == raw } ?: EASY
    }
}

enum class ProblemStatus(val displayName: String, val shortLabel: String) {
    ATTEMPTED("Attempted", "Attempted"),
    SOLVED_INDEPENDENTLY("Solved independently", "Independent"),
    SOLVED_WITH_HINTS("Solved with hints", "With hints"),
    SOLVED_WITH_ASSISTANCE("Solved with assistance", "Assisted"),
    NEEDS_REVISION("Needs revision", "Revise");

    companion object {
        fun safeParse(raw: String?): ProblemStatus =
            entries.firstOrNull { it.name == raw } ?: ATTEMPTED
    }
}

enum class ScheduleType(val displayName: String) {
    WEEKDAY("Weekday"),
    WEEKEND("Weekend");

    companion object {
        fun safeParse(raw: String?): ScheduleType =
            entries.firstOrNull { it.name == raw } ?: WEEKDAY
    }
}

enum class BlockCategory(val displayName: String) {
    DSA("DSA Practice"),
    CLASS("Classes"),
    INTERNSHIP("Internship"),
    REVISION("Revision"),
    ROUTINE("Routine"),
    REST("Rest");

    companion object {
        fun safeParse(raw: String?): BlockCategory =
            entries.firstOrNull { it.name == raw } ?: ROUTINE
    }
}

enum class ConfusionType(val displayName: String) {
    CONCEPT("Confusing Concept"),
    PATTERN_MIXUP("Pattern Mix-up"),
    UNSOLVED_PROBLEM("Unsolved Problem"),
    QUESTION("Question to Revisit");

    companion object {
        fun safeParse(raw: String?): ConfusionType =
            entries.firstOrNull { it.name == raw } ?: CONCEPT
    }
}

enum class UnderstandingLevel(val displayName: String) {
    FUZZY("Still fuzzy"),
    LEARNING("Getting clearer"),
    CLEAR("Feels clear");

    companion object {
        fun safeParse(raw: String?): UnderstandingLevel =
            entries.firstOrNull { it.name == raw } ?: FUZZY
    }
}

enum class TopicStatus(val displayName: String) {
    NOT_STARTED("Not started"),
    IN_PROGRESS("In progress"),
    REVISITING("Revisiting"),
    COMPLETED("Completed");

    companion object {
        fun safeParse(raw: String?): TopicStatus =
            entries.firstOrNull { it.name == raw } ?: NOT_STARTED
    }
}

@Keep
@IgnoreExtraProperties
data class UserProfile(
    @DocumentId val id: String = "",
    val userId: String = "",
    val displayName: String = "Student",
    val timezone: String = "Asia/Kolkata",
    val placementDate: String = "2027-07-01",
    val currentTopicId: String = "foundation_arrays",
    val lightStudyMode: Boolean = false,
    val mentorLanguage: String = MentorLanguage.ENGLISH.name,
    val darkThemeMode: String = ThemeMode.SYSTEM.name,
    val internshipStartTime: String = "17:30",
    val internshipEndTime: String = "19:30",
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class DailyPracticeLog(
    @DocumentId val id: String = "",
    val userId: String = "",
    val dateKey: String = "",
    val minutesSpent: Long = 0L,
    val problemsCount: Long = 0L,
    val independentCount: Long = 0L,
    val hintsCount: Long = 0L,
    val assistedCount: Long = 0L,
    val approachSummary: String = "",
    val keyTakeaway: String = "",
    val minimalMode: Boolean = false,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class TrackedProblem(
    @DocumentId val id: String = "",
    val userId: String = "",
    val title: String = "",
    val leetcodeNumber: Long = 0L,
    val url: String = "",
    val difficulty: String = Difficulty.EASY.name,
    val topic: String = "Arrays",
    val dateKey: String = "",
    val timeSpentMinutes: Long = 0L,
    val status: String = ProblemStatus.ATTEMPTED.name,
    val cppCode: String = "",
    val initialApproach: String = "",
    val mistakesMade: String = "",
    val conceptsLearned: String = "",
    val personalNotes: String = "",
    val revisionDate: String = "",
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class TimetableBlock(
    @DocumentId val id: String = "",
    val userId: String = "",
    val scheduleType: String = ScheduleType.WEEKDAY.name,
    val title: String = "",
    val category: String = BlockCategory.ROUTINE.name,
    val startMinutes: Long = 0L,
    val endMinutes: Long = 60L,
    val lightStudyMinutes: Long = 0L,
    val completedToday: String = "",
    val sortOrder: Long = 0L,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class ReminderItem(
    @DocumentId val id: String = "",
    val userId: String = "",
    val label: String = "",
    val message: String = "",
    val hour: Long = 12L,
    val minute: Long = 0L,
    val enabled: Boolean = true,
    val snoozedUntilEpochMs: Long = 0L,
    val sortOrder: Long = 0L,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class ConfusionNote(
    @DocumentId val id: String = "",
    val userId: String = "",
    val title: String = "",
    val noteType: String = ConfusionType.CONCEPT.name,
    val confusingWith: String = "",
    val description: String = "",
    val understandingLevel: String = UnderstandingLevel.FUZZY.name,
    val nextRevisionDate: String = "",
    val revisionStage: Long = 0L,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class RoadmapTopicProgress(
    @DocumentId val id: String = "",
    val userId: String = "",
    val topicId: String = "",
    val status: String = TopicStatus.NOT_STARTED.name,
    val completedProblems: List<String> = emptyList(),
    val revisionDone: Boolean = false,
    val notes: String = "",
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

sealed interface UiState<out T> {
    data object Loading : UiState<Nothing>
    data class Success<T>(val data: T) : UiState<T>
    data class Error(val message: String) : UiState<Nothing>
}

// Static curriculum DTOs
data class RoadmapProblem(
    val id: String,
    val number: Int,
    val title: String,
    val difficulty: Difficulty,
    val url: String
)

data class RoadmapTopic(
    val id: String,
    val phase: String,
    val dayRange: String,
    val title: String,
    val explanation: String,
    val patternHint: String,
    val revisionExercise: String,
    val problems: List<RoadmapProblem>
)

data class PatternComparison(
    val id: String,
    val leftTitle: String,
    val rightTitle: String,
    val summary: String,
    val leftUseWhen: String,
    val rightUseWhen: String,
    val keyDifference: String,
    val cppTip: String
)

data class MentorMessage(
    val id: String,
    val isUser: Boolean,
    val text: String,
    val tag: String = ""
)
