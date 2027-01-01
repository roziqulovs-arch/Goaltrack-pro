package com.example.data

import android.content.Context
import com.example.R
import com.example.core.DateUtils
import com.example.core.OperationType
import com.example.core.handleFirestoreError
import com.google.firebase.Firebase
import com.google.firebase.auth.FirebaseAuth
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

class GoalTrackRepository(
    private val db: FirebaseFirestore,
    private val auth: FirebaseAuth = Firebase.auth,
) {
    constructor(context: Context) : this(
        FirebaseFirestore.getInstance(
            context.applicationContext.getString(R.string.firestore_database_id)
        )
    )

    private fun requireUserId(expected: String? = null): String {
        val uid = auth.currentUser?.uid
            ?: throw IllegalStateException("User must be signed in with Google before accessing Firestore.")
        if (expected != null && uid != expected) {
            throw IllegalStateException("Signed-in user changed; refusing cross-user access.")
        }
        return uid
    }

    private fun userDoc(uid: String) = db.collection("users").document(uid)

    private fun <T> observeCollection(
        uid: String,
        subcollection: String,
        clazz: Class<T>,
    ): Flow<List<T>> = flow {
        requireUserId(uid)
        val path = "users/$uid/$subcollection"
        emitAll(
            userDoc(uid).collection(subcollection)
                .snapshots()
                .map { snap ->
                    snap.toObjects(clazz, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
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

    fun observeProfile(uid: String): Flow<UserProfile?> = flow {
        requireUserId(uid)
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

    fun observeGoals(uid: String): Flow<List<Goal>> = observeCollection(uid, "goals", Goal::class.java)
    fun observeCategories(uid: String): Flow<List<GoalCategory>> = observeCollection(uid, "categories", GoalCategory::class.java)
    fun observeTasks(uid: String): Flow<List<PlannerTask>> = observeCollection(uid, "tasks", PlannerTask::class.java)
    fun observeHabits(uid: String): Flow<List<Habit>> = observeCollection(uid, "habits", Habit::class.java)
    fun observeJournal(uid: String): Flow<List<JournalEntry>> = observeCollection(uid, "journal", JournalEntry::class.java)
    fun observeVision(uid: String): Flow<List<VisionItem>> = observeCollection(uid, "vision", VisionItem::class.java)
    fun observeAchievements(uid: String): Flow<List<UnlockedAchievement>> = observeCollection(uid, "achievements", UnlockedAchievement::class.java)
    fun observeNotifications(uid: String): Flow<List<AppNotification>> = observeCollection(uid, "notifications", AppNotification::class.java)
    fun observeAiMessages(uid: String): Flow<List<AiMessage>> = observeCollection(uid, "ai_messages", AiMessage::class.java)

    private suspend inline fun <T> safeWrite(
        op: OperationType,
        path: String,
        block: () -> T,
    ): Result<T> = try {
        Result.success(block())
    } catch (e: CancellationException) {
        throw e
    } catch (e: Exception) {
        handleFirestoreError(e, op, path)
        Result.failure(e)
    }

    suspend fun ensureOrCreateProfile(
        uid: String,
        fullName: String,
        email: String,
        photoUrl: String,
        language: String,
        themeMode: String,
    ): Result<Unit> = safeWrite(OperationType.WRITE, "users/$uid") {
        requireUserId(uid)
        val docRef = userDoc(uid)
        val existing = docRef.get().await()
        if (!existing.exists()) {
            val safeName = fullName.trim().ifBlank { "GoalTrack User" }.take(120)
            val safeLang = if (language in listOf("en", "uz", "ru")) language else "en"
            val safeTheme = if (themeMode in listOf("system", "light", "dark")) themeMode else "system"
            val payload = mapOf(
                "userId" to uid,
                "fullName" to safeName,
                "email" to email.take(200),
                "photoUrl" to photoUrl.take(1000),
                "language" to safeLang,
                "themeMode" to safeTheme,
                "timezone" to DateUtils.defaultTimezone().take(80),
                "priorities" to emptyList<String>(),
                "shortTermGoal" to "",
                "longTermGoal" to "",
                "dailyMinutes" to 60L,
                "planningStyle" to "Time-blocked",
                "onboardingDone" to false,
                "xp" to 0L,
                "streak" to 0L,
                "bestStreak" to 0L,
                "notificationsEnabled" to true,
                "habitRemindersEnabled" to true,
                "deadlineAlertsEnabled" to true,
                "createdAt" to FieldValue.serverTimestamp(),
                "updatedAt" to FieldValue.serverTimestamp(),
            ).filterValues { it != null }
            docRef.set(payload).await()
        }
    }

    suspend fun updateProfileFields(uid: String, updates: Map<String, Any?>): Result<Unit> =
        safeWrite(OperationType.UPDATE, "users/$uid") {
            requireUserId(uid)
            val cleaned = updates.filterValues { it != null }.toMutableMap()
            cleaned.remove("id")
            cleaned.remove("userId")
            cleaned.remove("createdAt")
            cleaned["updatedAt"] = FieldValue.serverTimestamp()
            userDoc(uid).update(cleaned).await()
        }

    suspend fun saveGoal(uid: String, goal: Goal): Result<String> {
        val isNew = goal.id.isBlank()
        val docRef = if (isNew) {
            userDoc(uid).collection("goals").document()
        } else {
            userDoc(uid).collection("goals").document(goal.id)
        }
        return safeWrite(if (isNew) OperationType.CREATE else OperationType.UPDATE, docRef.path) {
            requireUserId(uid)
            val safeTitle = goal.title.trim().take(160)
            require(safeTitle.isNotEmpty()) { "Goal title cannot be empty" }
            val safeCategory = goal.category.trim().ifBlank { "Personal Development" }.take(80)
            val safePriority = GoalPriority.safeParse(goal.priority).name
            val safeStatus = GoalStatus.safeParse(goal.status).name
            val safeTarget = goal.targetValue.coerceIn(0.0, 1_000_000_000.0)
            val safeCurrent = goal.currentValue.coerceIn(0.0, 1_000_000_000.0)
            val safeMilestones = goal.milestones.map { it.trim().take(120) }.filter { it.isNotEmpty() }.take(25)
            val safeCompleted = goal.completedMilestones.filter { it in safeMilestones }.take(25)
            val score = calculateSmartScore(
                safeTitle, goal.deadline, safeTarget,
                goal.smartSpecific, goal.smartMeasurable, goal.smartAchievable,
                goal.smartRelevant, goal.smartTimeBound,
            ).toLong()

            val payload = mutableMapOf<String, Any?>(
                "title" to safeTitle,
                "description" to goal.description.trim().take(1500),
                "category" to safeCategory,
                "priority" to safePriority,
                "status" to safeStatus,
                "startDate" to goal.startDate.ifBlank { DateUtils.todayIso() }.take(20),
                "deadline" to goal.deadline.take(20),
                "targetValue" to safeTarget,
                "currentValue" to safeCurrent,
                "unit" to goal.unit.trim().take(40),
                "notes" to goal.notes.trim().take(2000),
                "smartSpecific" to goal.smartSpecific.trim().take(500),
                "smartMeasurable" to goal.smartMeasurable.trim().take(500),
                "smartAchievable" to goal.smartAchievable.trim().take(500),
                "smartRelevant" to goal.smartRelevant.trim().take(500),
                "smartTimeBound" to goal.smartTimeBound.trim().take(500),
                "smartScore" to score,
                "milestones" to safeMilestones,
                "completedMilestones" to safeCompleted,
                "updatedAt" to FieldValue.serverTimestamp(),
            )
            if (isNew) {
                payload["userId"] = uid
                payload["createdAt"] = FieldValue.serverTimestamp()
                docRef.set(payload.filterValues { it != null }).await()
            } else {
                docRef.update(payload.filterValues { it != null }).await()
            }
            docRef.id
        }
    }

    suspend fun deleteGoal(uid: String, goalId: String): Result<Unit> =
        safeWrite(OperationType.DELETE, "users/$uid/goals/$goalId") {
            requireUserId(uid)
            userDoc(uid).collection("goals").document(goalId).delete().await()
        }

    suspend fun shareGoal(uid: String, ownerName: String, goal: Goal): Result<String> {
        val docRef = db.collection("shared_goals").document()
        return safeWrite(OperationType.CREATE, docRef.path) {
            requireUserId(uid)
            val payload = mapOf(
                "ownerId" to uid,
                "ownerName" to ownerName.trim().ifBlank { "GoalTrack User" }.take(120),
                "title" to goal.title.trim().take(160),
                "description" to goal.description.trim().take(1000),
                "category" to goal.category.trim().take(80),
                "deadline" to goal.deadline.take(20),
                "progressPercent" to goal.progressPercent.toLong(),
                "status" to goal.status,
                "createdAt" to FieldValue.serverTimestamp(),
            )
            docRef.set(payload).await()
            docRef.id
        }
    }

    suspend fun addCategory(uid: String, name: String, colorHex: String): Result<Unit> {
        val docRef = userDoc(uid).collection("categories").document()
        return safeWrite(OperationType.CREATE, docRef.path) {
            requireUserId(uid)
            val safeName = name.trim().take(60)
            require(safeName.isNotEmpty()) { "Category name cannot be empty" }
            val safeColor = if (colorHex.startsWith("#") && colorHex.length in 7..9) colorHex else "#7C3AED"
            docRef.set(
                mapOf(
                    "userId" to uid,
                    "name" to safeName,
                    "iconKey" to "star",
                    "colorHex" to safeColor,
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp(),
                )
            ).await()
        }
    }

    suspend fun saveTask(uid: String, task: PlannerTask): Result<String> {
        val isNew = task.id.isBlank()
        val docRef = if (isNew) {
            userDoc(uid).collection("tasks").document()
        } else {
            userDoc(uid).collection("tasks").document(task.id)
        }
        return safeWrite(if (isNew) OperationType.CREATE else OperationType.UPDATE, docRef.path) {
            requireUserId(uid)
            val safeTitle = task.title.trim().take(200)
            require(safeTitle.isNotEmpty()) { "Task title cannot be empty" }
            val payload = mutableMapOf<String, Any?>(
                "title" to safeTitle,
                "description" to task.description.trim().take(1000),
                "date" to task.date.ifBlank { DateUtils.todayIso() }.take(20),
                "startTime" to task.startTime.trim().take(12),
                "endTime" to task.endTime.trim().take(12),
                "priority" to GoalPriority.safeParse(task.priority).name,
                "done" to task.done,
                "recurring" to TaskRecurring.safeParse(task.recurring).name,
                "goalId" to task.goalId.take(128),
                "sortOrder" to task.sortOrder.coerceIn(0L, 100_000L),
                "updatedAt" to FieldValue.serverTimestamp(),
            )
            if (isNew) {
                payload["userId"] = uid
                payload["createdAt"] = FieldValue.serverTimestamp()
                docRef.set(payload.filterValues { it != null }).await()
            } else {
                docRef.update(payload.filterValues { it != null }).await()
            }
            docRef.id
        }
    }

    suspend fun deleteTask(uid: String, taskId: String): Result<Unit> =
        safeWrite(OperationType.DELETE, "users/$uid/tasks/$taskId") {
            requireUserId(uid)
            userDoc(uid).collection("tasks").document(taskId).delete().await()
        }

    suspend fun saveHabit(uid: String, habit: Habit): Result<String> {
        val isNew = habit.id.isBlank()
        val docRef = if (isNew) {
            userDoc(uid).collection("habits").document()
        } else {
            userDoc(uid).collection("habits").document(habit.id)
        }
        return safeWrite(if (isNew) OperationType.CREATE else OperationType.UPDATE, docRef.path) {
            requireUserId(uid)
            val safeTitle = habit.title.trim().take(120)
            require(safeTitle.isNotEmpty()) { "Habit title cannot be empty" }
            val safeDates = habit.completedDates.distinct().sorted().takeLast(400)
            val (curStreak, bestStreak) = computeStreaks(safeDates, habit.bestStreak)
            val payload = mutableMapOf<String, Any?>(
                "title" to safeTitle,
                "description" to habit.description.trim().take(500),
                "category" to habit.category.trim().ifBlank { "Health" }.take(60),
                "targetDaysPerWeek" to habit.targetDaysPerWeek.coerceIn(1L, 7L),
                "reminderTime" to habit.reminderTime.trim().take(12),
                "colorHex" to habit.colorHex.take(12).ifBlank { "#7C3AED" },
                "completedDates" to safeDates,
                "currentStreak" to curStreak,
                "bestStreak" to bestStreak,
                "updatedAt" to FieldValue.serverTimestamp(),
            )
            if (isNew) {
                payload["userId"] = uid
                payload["createdAt"] = FieldValue.serverTimestamp()
                docRef.set(payload.filterValues { it != null }).await()
            } else {
                docRef.update(payload.filterValues { it != null }).await()
            }
            docRef.id
        }
    }

    suspend fun deleteHabit(uid: String, habitId: String): Result<Unit> =
        safeWrite(OperationType.DELETE, "users/$uid/habits/$habitId") {
            requireUserId(uid)
            userDoc(uid).collection("habits").document(habitId).delete().await()
        }

    suspend fun saveJournalEntry(uid: String, entry: JournalEntry): Result<Unit> {
        val isNew = entry.id.isBlank()
        val docRef = if (isNew) userDoc(uid).collection("journal").document()
        else userDoc(uid).collection("journal").document(entry.id)
        return safeWrite(if (isNew) OperationType.CREATE else OperationType.UPDATE, docRef.path) {
            requireUserId(uid)
            val safeTitle = entry.title.trim().take(160)
            val safeContent = entry.content.trim().take(5000)
            require(safeTitle.isNotEmpty() && safeContent.isNotEmpty()) { "Title and content required" }
            val payload = mutableMapOf<String, Any?>(
                "title" to safeTitle,
                "content" to safeContent,
                "mood" to entry.mood.trim().ifBlank { "Focused" }.take(40),
                "date" to entry.date.ifBlank { DateUtils.todayIso() }.take(20),
                "updatedAt" to FieldValue.serverTimestamp(),
            )
            if (isNew) {
                payload["userId"] = uid
                payload["createdAt"] = FieldValue.serverTimestamp()
                docRef.set(payload.filterValues { it != null }).await()
            } else {
                docRef.update(payload.filterValues { it != null }).await()
            }
        }
    }

    suspend fun deleteJournalEntry(uid: String, entryId: String): Result<Unit> =
        safeWrite(OperationType.DELETE, "users/$uid/journal/$entryId") {
            requireUserId(uid)
            userDoc(uid).collection("journal").document(entryId).delete().await()
        }

    suspend fun saveVisionItem(uid: String, item: VisionItem): Result<Unit> {
        val isNew = item.id.isBlank()
        val docRef = if (isNew) userDoc(uid).collection("vision").document()
        else userDoc(uid).collection("vision").document(item.id)
        return safeWrite(if (isNew) OperationType.CREATE else OperationType.UPDATE, docRef.path) {
            requireUserId(uid)
            val safeTitle = item.title.trim().take(120)
            require(safeTitle.isNotEmpty()) { "Title cannot be empty" }
            val payload = mutableMapOf<String, Any?>(
                "title" to safeTitle,
                "caption" to item.caption.trim().take(500),
                "category" to item.category.trim().ifBlank { "Personal Development" }.take(60),
                "imageUri" to item.imageUri.take(1000),
                "updatedAt" to FieldValue.serverTimestamp(),
            )
            if (isNew) {
                payload["userId"] = uid
                payload["createdAt"] = FieldValue.serverTimestamp()
                docRef.set(payload.filterValues { it != null }).await()
            } else {
                docRef.update(payload.filterValues { it != null }).await()
            }
        }
    }

    suspend fun deleteVisionItem(uid: String, itemId: String): Result<Unit> =
        safeWrite(OperationType.DELETE, "users/$uid/vision/$itemId") {
            requireUserId(uid)
            userDoc(uid).collection("vision").document(itemId).delete().await()
        }

    suspend fun claimAchievement(uid: String, badgeKey: String, xpAwarded: Long): Result<Boolean> =
        safeWrite(OperationType.CREATE, "users/$uid/achievements/$badgeKey") {
            requireUserId(uid)
            val docRef = userDoc(uid).collection("achievements").document(badgeKey)
            val snap = docRef.get().await()
            if (snap.exists()) return@safeWrite false // Prevent duplicate claim
            val batch = db.batch()
            batch.set(
                docRef,
                mapOf(
                    "userId" to uid,
                    "badgeKey" to badgeKey,
                    "xpAwarded" to xpAwarded.coerceIn(0L, 10_000L),
                    "createdAt" to FieldValue.serverTimestamp(),
                )
            )
            batch.update(
                userDoc(uid),
                mapOf(
                    "xp" to FieldValue.increment(xpAwarded),
                    "updatedAt" to FieldValue.serverTimestamp(),
                )
            )
            batch.commit().await()
            true
        }

    suspend fun addNotification(uid: String, title: String, message: String, type: String = "info"): Result<Unit> {
        val docRef = userDoc(uid).collection("notifications").document()
        return safeWrite(OperationType.CREATE, docRef.path) {
            requireUserId(uid)
            docRef.set(
                mapOf(
                    "userId" to uid,
                    "title" to title.trim().take(160),
                    "message" to message.trim().take(600),
                    "type" to type.take(40),
                    "read" to false,
                    "createdAt" to FieldValue.serverTimestamp(),
                )
            ).await()
        }
    }

    suspend fun markNotificationRead(uid: String, notifId: String): Result<Unit> =
        safeWrite(OperationType.UPDATE, "users/$uid/notifications/$notifId") {
            requireUserId(uid)
            userDoc(uid).collection("notifications").document(notifId).update(mapOf("read" to true)).await()
        }

    suspend fun addAiMessage(uid: String, role: String, text: String): Result<Unit> {
        val docRef = userDoc(uid).collection("ai_messages").document()
        return safeWrite(OperationType.CREATE, docRef.path) {
            requireUserId(uid)
            val safeRole = if (role == "model") "model" else "user"
            val safeText = text.trim().take(12_000)
            if (safeText.isEmpty()) return@safeWrite
            docRef.set(
                mapOf(
                    "userId" to uid,
                    "role" to safeRole,
                    "text" to safeText,
                    "createdAt" to FieldValue.serverTimestamp(),
                )
            ).await()
        }
    }

    suspend fun clearAiMessages(uid: String): Result<Unit> =
        safeWrite(OperationType.DELETE, "users/$uid/ai_messages") {
            requireUserId(uid)
            val docs = userDoc(uid).collection("ai_messages").get().await().documents
            docs.chunked(400).forEach { chunk ->
                val batch = db.batch()
                chunk.forEach { batch.delete(it.reference) }
                batch.commit().await()
            }
        }

    suspend fun resetAllUserData(uid: String): Result<Unit> =
        safeWrite(OperationType.DELETE, "users/$uid") {
            requireUserId(uid)
            val subs = listOf("goals", "categories", "tasks", "habits", "journal", "vision", "achievements", "notifications", "ai_messages")
            for (sub in subs) {
                val docs = userDoc(uid).collection(sub).get().await().documents
                docs.chunked(400).forEach { chunk ->
                    val batch = db.batch()
                    chunk.forEach { batch.delete(it.reference) }
                    batch.commit().await()
                }
            }
            userDoc(uid).update(
                mapOf(
                    "xp" to 0L,
                    "streak" to 0L,
                    "bestStreak" to 0L,
                    "updatedAt" to FieldValue.serverTimestamp(),
                )
            ).await()
        }

    companion object {
        fun computeStreaks(dates: List<String>, previousBest: Long): Pair<Long, Long> {
            if (dates.isEmpty()) return 0L to previousBest
            val dateSet = dates.toSet()
            var streak = 0L
            var checkIso = if (DateUtils.todayIso() in dateSet) DateUtils.todayIso() else DateUtils.offsetDaysIso(-1)
            while (checkIso in dateSet) {
                streak++
                checkIso = DateUtils.offsetDaysIso(-1, checkIso)
            }
            val best = maxOf(previousBest, streak)
            return streak to best
        }
    }
}
