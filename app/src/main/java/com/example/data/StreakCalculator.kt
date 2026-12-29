package com.example.data

import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Locale
import java.util.TimeZone
import kotlin.math.max

data class HeatmapDay(
    val dateKey: String,
    val minutesSpent: Int,
    val problemsCount: Int,
    val intensityLevel: Int, // 0..4
    val isToday: Boolean
)

data class StreakSummary(
    val currentStreak: Int,
    val longestStreak: Int,
    val totalPracticeDays: Int,
    val loggedToday: Boolean,
    val streakBrokenYesterday: Boolean,
    val encouragingMessage: String
)

data class WeeklyReport(
    val practiceDays: Int,
    val missedDays: Int,
    val totalMinutes: Int,
    val problemsAttempted: Int,
    val independentSolved: Int,
    val hintsSolved: Int,
    val assistedSolved: Int,
    val independentPercent: Int,
    val aiAssistancePercent: Int,
    val consistencyPercent: Int,
    val topicsCompleted: Int,
    val topicsNeedingRevision: Int,
    val recommendations: List<String>
)

object DateUtils {
    const val DEFAULT_TIMEZONE = "Asia/Kolkata"

    private fun formatter(pattern: String, timezoneId: String): SimpleDateFormat =
        SimpleDateFormat(pattern, Locale.US).apply {
            timeZone = TimeZone.getTimeZone(timezoneId.ifBlank { DEFAULT_TIMEZONE })
            isLenient = false
        }

    fun todayKey(timezoneId: String = DEFAULT_TIMEZONE): String =
        formatter("yyyy-MM-dd", timezoneId).format(Calendar.getInstance(TimeZone.getTimeZone(timezoneId)).time)

    fun addDays(dateKey: String, days: Int, timezoneId: String = DEFAULT_TIMEZONE): String {
        val tz = TimeZone.getTimeZone(timezoneId.ifBlank { DEFAULT_TIMEZONE })
        val cal = Calendar.getInstance(tz)
        val parsed = try {
            formatter("yyyy-MM-dd", timezoneId).parse(dateKey)
        } catch (_: Exception) {
            null
        }
        if (parsed != null) cal.time = parsed
        cal.add(Calendar.DAY_OF_YEAR, days)
        return formatter("yyyy-MM-dd", timezoneId).format(cal.time)
    }

    fun daysBetween(fromDateKey: String, toDateKey: String, timezoneId: String = DEFAULT_TIMEZONE): Long {
        val fmt = formatter("yyyy-MM-dd", timezoneId)
        val from = try { fmt.parse(fromDateKey) } catch (_: Exception) { null } ?: return 0L
        val to = try { fmt.parse(toDateKey) } catch (_: Exception) { null } ?: return 0L
        val diffMs = to.time - from.time
        return diffMs / (24L * 60L * 60L * 1000L)
    }

    fun greetingAndDate(timezoneId: String = DEFAULT_TIMEZONE): Pair<String, String> {
        val tz = TimeZone.getTimeZone(timezoneId.ifBlank { DEFAULT_TIMEZONE })
        val cal = Calendar.getInstance(tz)
        val hour = cal.get(Calendar.HOUR_OF_DAY)
        val greeting = when {
            hour < 12 -> "Good morning"
            hour < 17 -> "Good afternoon"
            else -> "Good evening"
        }
        val prettyDate = formatter("EEEE, d MMM yyyy", timezoneId).format(cal.time)
        return greeting to prettyDate
    }

    fun isWeekend(timezoneId: String = DEFAULT_TIMEZONE): Boolean {
        val cal = Calendar.getInstance(TimeZone.getTimeZone(timezoneId.ifBlank { DEFAULT_TIMEZONE }))
        val day = cal.get(Calendar.DAY_OF_WEEK)
        return day == Calendar.SATURDAY || day == Calendar.SUNDAY
    }

    fun formatMinutesOfDay(totalMinutes: Int): String {
        val safe = totalMinutes.coerceIn(0, 1440)
        val h24 = (safe / 60) % 24
        val m = safe % 60
        val amPm = if (h24 < 12) "AM" else "PM"
        val h12 = when {
            h24 == 0 -> 12
            h24 > 12 -> h24 - 12
            else -> h24
        }
        return String.format(Locale.US, "%d:%02d %s", h12, m, amPm)
    }

    fun formatHourMinute12h(hour24: Int, minute: Int): String =
        formatMinutesOfDay(hour24.coerceIn(0, 23) * 60 + minute.coerceIn(0, 59))

    fun formatTimeHHmm(hour24: Int, minute: Int): String =
        String.format(Locale.US, "%02d:%02d", hour24.coerceIn(0, 23), minute.coerceIn(0, 59))

    fun parseTimeHHmm(value: String): Pair<Int, Int>? {
        val parts = value.split(":")
        if (parts.size != 2) return null
        val h = parts[0].toIntOrNull() ?: return null
        val m = parts[1].toIntOrNull() ?: return null
        if (h !in 0..23 || m !in 0..59) return null
        return h to m
    }

    fun spacedRevisionDays(stage: Int): Int = when (stage) {
        0 -> 1
        1 -> 3
        2 -> 7
        else -> 14
    }
}

object StreakCalculator {

    private fun isValidLog(log: DailyPracticeLog): Boolean =
        log.dateKey.length == 10 && log.approachSummary.isNotBlank()

    fun computeStreak(
        logs: List<DailyPracticeLog>,
        timezoneId: String = DateUtils.DEFAULT_TIMEZONE
    ): StreakSummary {
        val validDates = logs.filter(::isValidLog).map { it.dateKey }.toSortedSet()
        val today = DateUtils.todayKey(timezoneId)
        val yesterday = DateUtils.addDays(today, -1, timezoneId)
        val loggedToday = today in validDates

        if (validDates.isEmpty()) {
            return StreakSummary(
                currentStreak = 0,
                longestStreak = 0,
                totalPracticeDays = 0,
                loggedToday = false,
                streakBrokenYesterday = false,
                encouragingMessage = "Start small today — even a genuine 15-minute attempt begins your streak."
            )
        }

        // Compute longest consecutive streak across all preserved history
        var longest = 0
        var run = 0
        var prevDate: String? = null
        for (date in validDates) {
            val prev = prevDate
            if (prev != null && DateUtils.daysBetween(prev, date, timezoneId) == 1L) {
                run += 1
            } else {
                run = 1
            }
            if (run > longest) longest = run
            prevDate = date
        }

        // Current streak: strict rule — if neither today nor yesterday has a valid log, streak is 0!
        var current = 0
        val anchor = when {
            loggedToday -> today
            yesterday in validDates -> yesterday
            else -> null
        }

        if (anchor != null) {
            var cursor: String = anchor
            while (cursor in validDates) {
                current += 1
                cursor = DateUtils.addDays(cursor, -1, timezoneId)
            }
        }

        val streakBrokenYesterday = current == 0 && validDates.isNotEmpty()
        val message = when {
            loggedToday && current == 1 -> "Day 1 locked in! Showing up is the hardest part and you did it."
            loggedToday && current >= 7 -> "$current days steady. Quiet consistency beats last-minute cramming."
            loggedToday -> "Today's practice is logged ($current-day streak). Rest well tonight."
            current > 0 -> "Log today's session before midnight to extend your $current-day streak."
            streakBrokenYesterday -> "A fresh start is always okay. Your past $longest-day best is saved — today begins a new streak of 1."
            else -> "Start with 5 calm minutes on one problem."
        }

        return StreakSummary(
            currentStreak = current,
            longestStreak = longest,
            totalPracticeDays = validDates.size,
            loggedToday = loggedToday,
            streakBrokenYesterday = streakBrokenYesterday,
            encouragingMessage = message
        )
    }

    fun buildHeatmap(
        logs: List<DailyPracticeLog>,
        weeks: Int = 12,
        timezoneId: String = DateUtils.DEFAULT_TIMEZONE
    ): List<HeatmapDay> {
        val byDate = logs.filter(::isValidLog).associateBy { it.dateKey }
        val today = DateUtils.todayKey(timezoneId)
        val totalDays = weeks * 7
        return (-(totalDays - 1)..0).map { offset ->
            val key = DateUtils.addDays(today, offset, timezoneId)
            val log = byDate[key]
            val mins = (log?.minutesSpent ?: 0L).toInt()
            val probs = (log?.problemsCount ?: 0L).toInt()
            val level = when {
                log == null -> 0
                mins >= 90 || probs >= 3 -> 4
                mins >= 45 || probs >= 2 -> 3
                mins >= 20 -> 2
                else -> 1
            }
            HeatmapDay(
                dateKey = key,
                minutesSpent = mins,
                problemsCount = probs,
                intensityLevel = level,
                isToday = offset == 0
            )
        }
    }

    fun buildWeeklyReport(
        logs: List<DailyPracticeLog>,
        problems: List<TrackedProblem>,
        roadmapProgress: List<RoadmapTopicProgress>,
        timezoneId: String = DateUtils.DEFAULT_TIMEZONE
    ): WeeklyReport {
        val today = DateUtils.todayKey(timezoneId)
        val last7Keys = (-6..0).map { DateUtils.addDays(today, it, timezoneId) }.toSet()
        val weekLogs = logs.filter { isValidLog(it) && it.dateKey in last7Keys }
        val weekProblems = problems.filter { it.dateKey in last7Keys }

        val practiceDays = weekLogs.map { it.dateKey }.toSet().size
        val missedDays = max(0, 7 - practiceDays)
        val totalMinutes = weekLogs.sumOf { it.minutesSpent }.toInt()

        val attempted = weekProblems.size
        val independent = weekProblems.count { it.status == ProblemStatus.SOLVED_INDEPENDENTLY.name }
        val hints = weekProblems.count { it.status == ProblemStatus.SOLVED_WITH_HINTS.name }
        val assisted = weekProblems.count { it.status == ProblemStatus.SOLVED_WITH_ASSISTANCE.name }
        val resolved = independent + hints + assisted

        val independentPct = if (resolved > 0) (independent * 100) / resolved else 0
        val assistedPct = if (resolved > 0) (assisted * 100) / resolved else 0
        val consistencyPct = (practiceDays * 100) / 7

        val topicsCompleted = roadmapProgress.count { it.status == TopicStatus.COMPLETED.name }
        val topicsRevise = roadmapProgress.count { it.status == TopicStatus.REVISITING.name } +
            problems.count { it.status == ProblemStatus.NEEDS_REVISION.name }

        val recs = buildList {
            if (practiceDays == 0) {
                add("No practice logs yet this week. Try the 5-minute quick start in Today's Practice — momentum follows starting.")
            } else if (practiceDays < 4) {
                add("You practiced on $practiceDays of 7 days. On busy internship days, use 15-minute minimal mode so your rhythm stays alive.")
            } else {
                add("Solid rhythm ($practiceDays/7 days). Keep prioritizing daily presence over marathon sessions.")
            }

            if (resolved > 0 && independentPct < 40) {
                add("Only $independentPct% of solved problems were independent. Pause for the full 15-minute thinking stage and write a brute-force draft before asking the mentor for a hint.")
            } else if (resolved > 0 && independentPct >= 60) {
                add("Strong independent solving ($independentPct%). This is the #1 skill placement interviews test — keep rewriting hinted solutions from scratch the next evening.")
            }

            if (assistedPct > 40) {
                add("AI assistance was used on $assistedPct% of solved problems this week. Ask for guiding questions or a dry-run check instead of jumping to full code.")
            }

            if (topicsRevise > 0) {
                add("You have $topicsRevise topic/problem revision item(s) waiting. Spend your 7:30 PM block clearing one before starting something new.")
            }
        }

        return WeeklyReport(
            practiceDays = practiceDays,
            missedDays = missedDays,
            totalMinutes = totalMinutes,
            problemsAttempted = attempted,
            independentSolved = independent,
            hintsSolved = hints,
            assistedSolved = assisted,
            independentPercent = independentPct,
            aiAssistancePercent = assistedPct,
            consistencyPercent = consistencyPct,
            topicsCompleted = topicsCompleted,
            topicsNeedingRevision = topicsRevise,
            recommendations = recs
        )
    }
}
