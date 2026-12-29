package com.example.data

import android.content.Context
import com.example.R
import com.google.firebase.Firebase
import com.google.firebase.auth.auth
import com.google.firebase.firestore.DocumentSnapshot
import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.FirebaseFirestoreException
import com.google.firebase.firestore.snapshots
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.emitAll
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.tasks.await
import org.json.JSONArray
import org.json.JSONObject

class DsaRepository(private val db: FirebaseFirestore) {

    constructor(context: Context) : this(
        FirebaseFirestore.getInstance(
            context.applicationContext.getString(R.string.firestore_database_id)
        )
    )

    private val auth = Firebase.auth

    private fun requireUserId(): String =
        auth.currentUser?.uid
            ?: throw IllegalStateException("Please sign in with Google to access your DSA Journey.")

    private fun userDoc(uid: String) = db.collection("users").document(uid)

    private inline fun <reified T : Any> observeSubcollection(
        subcollection: String
    ): Flow<List<T>> = flow {
        val uid = requireUserId()
        val path = "users/$uid/$subcollection"
        emitAll(
            userDoc(uid).collection(subcollection)
                .snapshots()
                .map { snap ->
                    snap.toObjects(T::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                }
                .catch { error ->
                    val fsError = generateSequence(error) { it.cause }
                        .filterIsInstance<FirebaseFirestoreException>()
                        .firstOrNull()
                    if (fsError == null && error is CancellationException) throw error
                    val toLog = fsError ?: (error as? Exception)
                    if (toLog != null && auth.currentUser?.uid == uid) {
                        handleFirestoreError(toLog, OperationType.LIST, path)
                    }
                    throw error
                }
        )
    }

    fun observeProfile(): Flow<UserProfile?> = flow {
        val uid = requireUserId()
        val path = "users/$uid"
        emitAll(
            userDoc(uid)
                .snapshots()
                .map { snap ->
                    if (snap.exists()) {
                        snap.toObject(UserProfile::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                    } else null
                }
                .catch { error ->
                    val fsError = generateSequence(error) { it.cause }
                        .filterIsInstance<FirebaseFirestoreException>()
                        .firstOrNull()
                    if (fsError == null && error is CancellationException) throw error
                    val toLog = fsError ?: (error as? Exception)
                    if (toLog != null && auth.currentUser?.uid == uid) {
                        handleFirestoreError(toLog, OperationType.GET, path)
                    }
                    throw error
                }
        )
    }

    fun observeDailyLogs(): Flow<List<DailyPracticeLog>> = observeSubcollection("dailyLogs")
    fun observeProblems(): Flow<List<TrackedProblem>> = observeSubcollection("problems")
    fun observeTimetable(): Flow<List<TimetableBlock>> = observeSubcollection("timetable")
    fun observeReminders(): Flow<List<ReminderItem>> = observeSubcollection("reminders")
    fun observeConfusionNotes(): Flow<List<ConfusionNote>> = observeSubcollection("confusionNotes")
    fun observeRoadmapProgress(): Flow<List<RoadmapTopicProgress>> = observeSubcollection("roadmapProgress")

    // Initializes ONLY empty profile + preconfigured timetable & default reminders (zero fake progress/logs!)
    suspend fun ensureUserInitialized(displayName: String): Result<Unit> {
        var path = "users/${auth.currentUser?.uid ?: "unauthenticated"}"
        return try {
            val uid = requireUserId()
            val profileRef = userDoc(uid)
            path = profileRef.path
            val snap = profileRef.get().await()
            val safeName = displayName.trim().ifBlank { "Student" }.take(80)
            if (!snap.exists()) {
                val defaultPlacementDate = DateUtils.addDays(DateUtils.todayKey(), 180)
                val profileData = mapOf(
                    "userId" to uid,
                    "displayName" to safeName,
                    "timezone" to DateUtils.DEFAULT_TIMEZONE,
                    "placementDate" to defaultPlacementDate,
                    "currentTopicId" to SeedCatalog.roadmapTopics.first().id,
                    "lightStudyMode" to false,
                    "mentorLanguage" to MentorLanguage.ENGLISH.name,
                    "darkThemeMode" to ThemeMode.SYSTEM.name,
                    "internshipStartTime" to "17:30",
                    "internshipEndTime" to "19:30",
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
                profileRef.set(profileData).await()
            }

            // Seed preconfigured weekday + weekend timetable only if empty
            val ttSnap = profileRef.collection("timetable").limit(1).get().await()
            if (ttSnap.isEmpty) {
                val batch = db.batch()
                (SeedCatalog.defaultWeekdayTimetable + SeedCatalog.defaultWeekendTimetable).forEach { tmpl ->
                    val ref = profileRef.collection("timetable").document(tmpl.id)
                    batch.set(
                        ref,
                        mapOf(
                            "userId" to uid,
                            "scheduleType" to tmpl.scheduleType.name,
                            "title" to tmpl.title,
                            "category" to tmpl.category.name,
                            "startMinutes" to tmpl.startMinutes.toLong(),
                            "endMinutes" to tmpl.endMinutes.toLong(),
                            "lightStudyMinutes" to tmpl.lightStudyMinutes.toLong(),
                            "completedToday" to "",
                            "sortOrder" to tmpl.sortOrder.toLong(),
                            "createdAt" to FieldValue.serverTimestamp(),
                            "updatedAt" to FieldValue.serverTimestamp()
                        )
                    )
                }
                batch.commit().await()
            }

            // Seed default 4 Asia/Kolkata reminders only if empty
            val remSnap = profileRef.collection("reminders").limit(1).get().await()
            if (remSnap.isEmpty) {
                val batch = db.batch()
                SeedCatalog.defaultReminders.forEach { tmpl ->
                    val ref = profileRef.collection("reminders").document(tmpl.id)
                    batch.set(
                        ref,
                        mapOf(
                            "userId" to uid,
                            "label" to tmpl.label,
                            "message" to tmpl.message,
                            "hour" to tmpl.hour.toLong(),
                            "minute" to tmpl.minute.toLong(),
                            "enabled" to true,
                            "snoozedUntilEpochMs" to 0L,
                            "sortOrder" to tmpl.sortOrder.toLong(),
                            "createdAt" to FieldValue.serverTimestamp(),
                            "updatedAt" to FieldValue.serverTimestamp()
                        )
                    )
                }
                batch.commit().await()
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, path)
            Result.failure(e)
        }
    }

    suspend fun updateProfile(updates: Map<String, Any>): Result<Unit> {
        var path = "users/${auth.currentUser?.uid ?: "unauthenticated"}"
        return try {
            val uid = requireUserId()
            val ref = userDoc(uid)
            path = ref.path
            val payload = updates.toMutableMap().apply {
                put("updatedAt", FieldValue.serverTimestamp())
            }
            ref.update(payload).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    // Strict Daily Streak log — ONLY submits for current date in user's timezone (no backdating!)
    suspend fun submitTodayPracticeLog(
        timezoneId: String,
        minutesSpent: Int,
        problemsCount: Int,
        independentCount: Int,
        hintsCount: Int,
        assistedCount: Int,
        approachSummary: String,
        keyTakeaway: String,
        minimalMode: Boolean
    ): Result<String> {
        var path = "users/${auth.currentUser?.uid ?: "unauthenticated"}/dailyLogs"
        return try {
            val uid = requireUserId()
            val safeApproach = approachSummary.trim().take(2000)
            require(safeApproach.isNotEmpty()) {
                "Please record your approach or what you learned before submitting today's log."
            }
            val todayKey = DateUtils.todayKey(timezoneId)
            val docRef = userDoc(uid).collection("dailyLogs").document(todayKey)
            path = docRef.path
            val existing = docRef.get().await()
            val clampedMin = minutesSpent.coerceIn(0, 1440).toLong()
            val clampedProb = problemsCount.coerceIn(0, 100).toLong()
            val clampedInd = independentCount.coerceIn(0, 100).toLong()
            val clampedHints = hintsCount.coerceIn(0, 100).toLong()
            val clampedAst = assistedCount.coerceIn(0, 100).toLong()
            val safeTakeaway = keyTakeaway.trim().take(1000)

            if (existing.exists()) {
                val prevMin = existing.getLong("minutesSpent") ?: 0L
                val prevProb = existing.getLong("problemsCount") ?: 0L
                val prevInd = existing.getLong("independentCount") ?: 0L
                val prevHints = existing.getLong("hintsCount") ?: 0L
                val prevAst = existing.getLong("assistedCount") ?: 0L
                docRef.update(
                    mapOf(
                        "minutesSpent" to (prevMin + clampedMin).coerceAtMost(1440L),
                        "problemsCount" to (prevProb + clampedProb).coerceAtMost(100L),
                        "independentCount" to (prevInd + clampedInd).coerceAtMost(100L),
                        "hintsCount" to (prevHints + clampedHints).coerceAtMost(100L),
                        "assistedCount" to (prevAst + clampedAst).coerceAtMost(100L),
                        "approachSummary" to safeApproach,
                        "keyTakeaway" to safeTakeaway,
                        "minimalMode" to minimalMode,
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                ).await()
            } else {
                docRef.set(
                    mapOf(
                        "userId" to uid,
                        "dateKey" to todayKey,
                        "minutesSpent" to clampedMin,
                        "problemsCount" to clampedProb,
                        "independentCount" to clampedInd,
                        "hintsCount" to clampedHints,
                        "assistedCount" to clampedAst,
                        "approachSummary" to safeApproach,
                        "keyTakeaway" to safeTakeaway,
                        "minimalMode" to minimalMode,
                        "createdAt" to FieldValue.serverTimestamp(),
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                ).await()
            }
            Result.success(todayKey)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, path)
            Result.failure(e)
        }
    }

    suspend fun saveProblem(problem: TrackedProblem): Result<String> {
        var path = "users/${auth.currentUser?.uid ?: "unauthenticated"}/problems"
        return try {
            val uid = requireUserId()
            val title = problem.title.trim().take(150)
            require(title.isNotEmpty()) { "Problem name is required." }
            val dateKey = problem.dateKey.ifBlank { DateUtils.todayKey() }.take(10)
            val revDate = problem.revisionDate.trim().take(10)
            val isNew = problem.id.isBlank()
            val docRef = if (isNew) {
                userDoc(uid).collection("problems").document()
            } else {
                userDoc(uid).collection("problems").document(problem.id)
            }
            path = docRef.path

            val baseFields = mapOf(
                "title" to title,
                "leetcodeNumber" to problem.leetcodeNumber.coerceIn(0L, 10000L),
                "url" to problem.url.trim().take(400),
                "difficulty" to Difficulty.safeParse(problem.difficulty).name,
                "topic" to problem.topic.trim().ifBlank { "Arrays" }.take(80),
                "dateKey" to dateKey,
                "timeSpentMinutes" to problem.timeSpentMinutes.coerceIn(0L, 600L),
                "status" to ProblemStatus.safeParse(problem.status).name,
                "cppCode" to problem.cppCode.take(20000),
                "initialApproach" to problem.initialApproach.trim().take(3000),
                "mistakesMade" to problem.mistakesMade.trim().take(2000),
                "conceptsLearned" to problem.conceptsLearned.trim().take(2000),
                "personalNotes" to problem.personalNotes.trim().take(3000),
                "revisionDate" to revDate,
                "updatedAt" to FieldValue.serverTimestamp()
            )
            if (isNew) {
                docRef.set(
                    baseFields + mapOf(
                        "userId" to uid,
                        "createdAt" to FieldValue.serverTimestamp()
                    )
                ).await()
            } else {
                docRef.update(baseFields).await()
            }
            Result.success(docRef.id)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, path)
            Result.failure(e)
        }
    }

    suspend fun deleteProblem(problemId: String): Result<Unit> =
        deleteSubdoc("problems", problemId)

    suspend fun saveTimetableBlock(block: TimetableBlock): Result<Unit> {
        var path = "users/${auth.currentUser?.uid ?: "unauthenticated"}/timetable"
        return try {
            val uid = requireUserId()
            val title = block.title.trim().take(100)
            require(title.isNotEmpty()) { "Activity title is required." }
            require(block.endMinutes > block.startMinutes) { "End time must be after start time." }
            val isNew = block.id.isBlank()
            val docRef = if (isNew) {
                userDoc(uid).collection("timetable").document()
            } else {
                userDoc(uid).collection("timetable").document(block.id)
            }
            path = docRef.path
            val base = mapOf(
                "scheduleType" to ScheduleType.safeParse(block.scheduleType).name,
                "title" to title,
                "category" to BlockCategory.safeParse(block.category).name,
                "startMinutes" to block.startMinutes.coerceIn(0L, 1439L),
                "endMinutes" to block.endMinutes.coerceIn(1L, 1440L),
                "lightStudyMinutes" to block.lightStudyMinutes.coerceIn(0L, 300L),
                "completedToday" to block.completedToday.take(10),
                "sortOrder" to block.sortOrder.coerceIn(0L, 100L),
                "updatedAt" to FieldValue.serverTimestamp()
            )
            if (isNew) {
                docRef.set(
                    base + mapOf(
                        "userId" to uid,
                        "createdAt" to FieldValue.serverTimestamp()
                    )
                ).await()
            } else {
                docRef.update(base).await()
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, path)
            Result.failure(e)
        }
    }

    suspend fun toggleTimetableDone(blockId: String, doneDateKey: String): Result<Unit> {
        var path = "users/${auth.currentUser?.uid ?: "unauthenticated"}/timetable/$blockId"
        return try {
            val uid = requireUserId()
            val ref = userDoc(uid).collection("timetable").document(blockId)
            path = ref.path
            ref.update(
                mapOf(
                    "completedToday" to doneDateKey,
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    suspend fun deleteTimetableBlock(blockId: String): Result<Unit> =
        deleteSubdoc("timetable", blockId)

    suspend fun updateReminder(
        reminderId: String,
        hour: Int,
        minute: Int,
        enabled: Boolean,
        snoozedUntilEpochMs: Long = 0L
    ): Result<Unit> {
        var path = "users/${auth.currentUser?.uid ?: "unauthenticated"}/reminders/$reminderId"
        return try {
            val uid = requireUserId()
            val ref = userDoc(uid).collection("reminders").document(reminderId)
            path = ref.path
            ref.update(
                mapOf(
                    "hour" to hour.coerceIn(0, 23).toLong(),
                    "minute" to minute.coerceIn(0, 59).toLong(),
                    "enabled" to enabled,
                    "snoozedUntilEpochMs" to snoozedUntilEpochMs.coerceAtLeast(0L),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    suspend fun saveConfusionNote(note: ConfusionNote): Result<Unit> {
        var path = "users/${auth.currentUser?.uid ?: "unauthenticated"}/confusionNotes"
        return try {
            val uid = requireUserId()
            val title = note.title.trim().take(150)
            val desc = note.description.trim().take(3000)
            require(title.isNotEmpty() && desc.isNotEmpty()) {
                "Title and explanation are required."
            }
            val isNew = note.id.isBlank()
            val docRef = if (isNew) {
                userDoc(uid).collection("confusionNotes").document()
            } else {
                userDoc(uid).collection("confusionNotes").document(note.id)
            }
            path = docRef.path
            val nextRev = note.nextRevisionDate.ifBlank {
                DateUtils.addDays(DateUtils.todayKey(), DateUtils.spacedRevisionDays(note.revisionStage.toInt()))
            }
            val base = mapOf(
                "title" to title,
                "noteType" to ConfusionType.safeParse(note.noteType).name,
                "confusingWith" to note.confusingWith.trim().take(150),
                "description" to desc,
                "understandingLevel" to UnderstandingLevel.safeParse(note.understandingLevel).name,
                "nextRevisionDate" to nextRev,
                "revisionStage" to note.revisionStage.coerceIn(0L, 4L),
                "updatedAt" to FieldValue.serverTimestamp()
            )
            if (isNew) {
                docRef.set(
                    base + mapOf(
                        "userId" to uid,
                        "createdAt" to FieldValue.serverTimestamp()
                    )
                ).await()
            } else {
                docRef.update(base).await()
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, path)
            Result.failure(e)
        }
    }

    suspend fun deleteConfusionNote(noteId: String): Result<Unit> =
        deleteSubdoc("confusionNotes", noteId)

    suspend fun saveRoadmapProgress(progress: RoadmapTopicProgress): Result<Unit> {
        var path = "users/${auth.currentUser?.uid ?: "unauthenticated"}/roadmapProgress/${progress.topicId}"
        return try {
            val uid = requireUserId()
            val ref = userDoc(uid).collection("roadmapProgress").document(progress.topicId)
            path = ref.path
            val existing = ref.get().await()
            val safeProblems = progress.completedProblems.distinct().take(30)
            val base = mapOf(
                "status" to TopicStatus.safeParse(progress.status).name,
                "completedProblems" to safeProblems,
                "revisionDone" to progress.revisionDone,
                "notes" to progress.notes.trim().take(2000),
                "updatedAt" to FieldValue.serverTimestamp()
            )
            if (existing.exists()) {
                ref.update(base).await()
            } else {
                ref.set(
                    base + mapOf(
                        "userId" to uid,
                        "topicId" to progress.topicId,
                        "createdAt" to FieldValue.serverTimestamp()
                    )
                ).await()
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, path)
            Result.failure(e)
        }
    }

    private suspend fun deleteSubdoc(subcollection: String, id: String): Result<Unit> {
        var path = "users/${auth.currentUser?.uid ?: "unauthenticated"}/$subcollection/$id"
        return try {
            val uid = requireUserId()
            val ref = userDoc(uid).collection(subcollection).document(id)
            path = ref.path
            ref.delete().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, path)
            Result.failure(e)
        }
    }

    fun exportDataAsJson(
        profile: UserProfile?,
        logs: List<DailyPracticeLog>,
        problems: List<TrackedProblem>,
        timetable: List<TimetableBlock>,
        confusion: List<ConfusionNote>,
        roadmap: List<RoadmapTopicProgress>
    ): String {
        val root = JSONObject()
        root.put("exportedAt", DateUtils.todayKey(profile?.timezone ?: DateUtils.DEFAULT_TIMEZONE))
        root.put("app", "DSA Journey — My Placement Companion")
        root.put("profile", JSONObject().apply {
            put("displayName", profile?.displayName ?: "")
            put("timezone", profile?.timezone ?: DateUtils.DEFAULT_TIMEZONE)
            put("placementDate", profile?.placementDate ?: "")
            put("currentTopicId", profile?.currentTopicId ?: "")
            put("mentorLanguage", profile?.mentorLanguage ?: MentorLanguage.ENGLISH.name)
        })
        root.put("dailyLogs", JSONArray().apply {
            logs.forEach {
                put(JSONObject().apply {
                    put("dateKey", it.dateKey)
                    put("minutesSpent", it.minutesSpent)
                    put("problemsCount", it.problemsCount)
                    put("independentCount", it.independentCount)
                    put("hintsCount", it.hintsCount)
                    put("assistedCount", it.assistedCount)
                    put("approachSummary", it.approachSummary)
                    put("keyTakeaway", it.keyTakeaway)
                })
            }
        })
        root.put("problems", JSONArray().apply {
            problems.forEach {
                put(JSONObject().apply {
                    put("leetcodeNumber", it.leetcodeNumber)
                    put("title", it.title)
                    put("difficulty", it.difficulty)
                    put("topic", it.topic)
                    put("status", it.status)
                    put("dateKey", it.dateKey)
                    put("timeSpentMinutes", it.timeSpentMinutes)
                    put("cppCode", it.cppCode)
                    put("initialApproach", it.initialApproach)
                    put("mistakesMade", it.mistakesMade)
                    put("conceptsLearned", it.conceptsLearned)
                    put("personalNotes", it.personalNotes)
                    put("revisionDate", it.revisionDate)
                })
            }
        })
        root.put("confusionNotes", JSONArray().apply {
            confusion.forEach {
                put(JSONObject().apply {
                    put("title", it.title)
                    put("noteType", it.noteType)
                    put("confusingWith", it.confusingWith)
                    put("description", it.description)
                    put("understandingLevel", it.understandingLevel)
                    put("nextRevisionDate", it.nextRevisionDate)
                })
            }
        })
        root.put("timetableCount", timetable.size)
        root.put("roadmapProgressCount", roadmap.size)
        return root.toString(2)
    }

    suspend fun deleteAllUserData(): Result<Unit> {
        var path = "users/${auth.currentUser?.uid ?: "unauthenticated"}"
        return try {
            val uid = requireUserId()
            val root = userDoc(uid)
            path = root.path
            val subcollections = listOf(
                "dailyLogs", "problems", "timetable", "reminders", "confusionNotes", "roadmapProgress"
            )
            for (sub in subcollections) {
                val docs = root.collection(sub).get().await().documents
                docs.chunked(400).forEach { chunk ->
                    val batch = db.batch()
                    chunk.forEach { batch.delete(it.reference) }
                    batch.commit().await()
                }
            }
            root.delete().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, path)
            Result.failure(e)
        }
    }
}
