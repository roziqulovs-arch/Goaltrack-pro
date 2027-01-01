package com.example.viewmodel

import android.util.Log
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.core.DateUtils
import com.example.core.PreferencesStore
import com.example.data.ACHIEVEMENT_CATALOG
import com.example.data.AiAssistantRepository
import com.example.data.AiMessage
import com.example.data.AppNotification
import com.example.data.GeneratedGoalPlan
import com.example.data.Goal
import com.example.data.GoalCategory
import com.example.data.GoalStatus
import com.example.data.GoalTrackRepository
import com.example.data.Habit
import com.example.data.JournalEntry
import com.example.data.PlannerTask
import com.example.data.UnlockedAchievement
import com.example.data.UserProfile
import com.example.data.VisionItem
import com.example.i18n.AppLanguage
import com.google.firebase.firestore.FirebaseFirestoreException
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.TimeoutCancellationException
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import org.json.JSONArray
import org.json.JSONObject
import kotlin.math.roundToInt

private const val VM_TAG = "MainViewModel"
private const val STOP_TIMEOUT_MS = 5_000L

sealed interface UiState<out T> {
    data object Loading : UiState<Nothing>
    data class Success<T>(val data: T) : UiState<T>
    data class Error(val message: String) : UiState<Nothing>
}

sealed interface AiUiState {
    data object Idle : AiUiState
    data object Loading : AiUiState
    data class Streaming(val partialText: String) : AiUiState
    data class PlanReady(val plan: GeneratedGoalPlan) : AiUiState
    data class Error(val message: String) : AiUiState
}

class MainViewModel(
    private val repository: GoalTrackRepository,
    private val aiRepository: AiAssistantRepository,
    private val preferencesStore: PreferencesStore,
    val currentUserId: String,
    private val initialDisplayName: String,
    private val initialEmail: String,
    private val initialPhotoUrl: String,
) : ViewModel() {

    private fun <T> Flow<T>.toSafeUiState(label: String): StateFlow<UiState<T>> =
        this.map<T, UiState<T>> { UiState.Success(it) }
            .catch { error ->
                val fsError = generateSequence(error) { it.cause }
                    .filterIsInstance<FirebaseFirestoreException>()
                    .firstOrNull()
                if (fsError == null && error is CancellationException) throw error
                val root = fsError ?: error
                Log.w(VM_TAG, "Stream failed for $label", root)
                emit(UiState.Error(root.message ?: "Failed to load $label"))
            }
            .stateIn(viewModelScope, SharingStarted.WhileSubscribed(STOP_TIMEOUT_MS), UiState.Loading)

    val profileState: StateFlow<UiState<UserProfile?>> =
        repository.observeProfile(currentUserId).toSafeUiState("profile")

    val goalsState: StateFlow<UiState<List<Goal>>> =
        repository.observeGoals(currentUserId).toSafeUiState("goals")

    val categoriesState: StateFlow<UiState<List<GoalCategory>>> =
        repository.observeCategories(currentUserId).toSafeUiState("categories")

    val tasksState: StateFlow<UiState<List<PlannerTask>>> =
        repository.observeTasks(currentUserId).toSafeUiState("tasks")

    val habitsState: StateFlow<UiState<List<Habit>>> =
        repository.observeHabits(currentUserId).toSafeUiState("habits")

    val journalState: StateFlow<UiState<List<JournalEntry>>> =
        repository.observeJournal(currentUserId).toSafeUiState("journal")

    val visionState: StateFlow<UiState<List<VisionItem>>> =
        repository.observeVision(currentUserId).toSafeUiState("vision")

    val achievementsState: StateFlow<UiState<List<UnlockedAchievement>>> =
        repository.observeAchievements(currentUserId).toSafeUiState("achievements")

    val notificationsState: StateFlow<UiState<List<AppNotification>>> =
        repository.observeNotifications(currentUserId).toSafeUiState("notifications")

    val aiMessagesState: StateFlow<UiState<List<AiMessage>>> =
        repository.observeAiMessages(currentUserId).toSafeUiState("ai_messages")

    private val _aiState = MutableStateFlow<AiUiState>(AiUiState.Idle)
    val aiState: StateFlow<AiUiState> = _aiState.asStateFlow()

    private val _toastEvents = MutableSharedFlow<String>(extraBufferCapacity = 8)
    val toastEvents: SharedFlow<String> = _toastEvents.asSharedFlow()

    init {
        viewModelScope.launch {
            val savedLang = preferencesStore.language.first()
            val savedTheme = preferencesStore.themeMode.first()
            val result = repository.ensureOrCreateProfile(
                uid = currentUserId,
                fullName = initialDisplayName,
                email = initialEmail,
                photoUrl = initialPhotoUrl,
                language = savedLang,
                themeMode = savedTheme,
            )
            result.onFailure {
                _toastEvents.tryEmit(it.localizedMessage ?: "Failed to initialize profile")
            }
        }
    }

    private fun goalsList(): List<Goal> = (goalsState.value as? UiState.Success)?.data.orEmpty()
    private fun tasksList(): List<PlannerTask> = (tasksState.value as? UiState.Success)?.data.orEmpty()
    private fun habitsList(): List<Habit> = (habitsState.value as? UiState.Success)?.data.orEmpty()
    private fun journalList(): List<JournalEntry> = (journalState.value as? UiState.Success)?.data.orEmpty()
    private fun visionList(): List<VisionItem> = (visionState.value as? UiState.Success)?.data.orEmpty()
    private fun achievementsList(): List<UnlockedAchievement> = (achievementsState.value as? UiState.Success)?.data.orEmpty()
    private fun currentProfile(): UserProfile? = (profileState.value as? UiState.Success)?.data

    // ---------- Onboarding & Settings ----------
    fun setLanguage(lang: AppLanguage) {
        viewModelScope.launch {
            preferencesStore.setLanguage(lang.code)
            repository.updateProfileFields(currentUserId, mapOf("language" to lang.code))
                .onFailure { _toastEvents.tryEmit(it.localizedMessage ?: "Failed to update language") }
        }
    }

    fun setThemeMode(mode: String) {
        viewModelScope.launch {
            preferencesStore.setThemeMode(mode)
            repository.updateProfileFields(currentUserId, mapOf("themeMode" to mode))
                .onFailure { _toastEvents.tryEmit(it.localizedMessage ?: "Failed to update theme") }
        }
    }

    fun completeOnboarding(
        fullName: String,
        photoUrl: String,
        lang: AppLanguage,
        timezone: String,
        priorities: List<String>,
        shortTermGoal: String,
        longTermGoal: String,
        dailyMinutes: Int,
        planningStyle: String,
    ) {
        viewModelScope.launch {
            preferencesStore.setLanguage(lang.code)
            repository.updateProfileFields(
                currentUserId,
                mapOf(
                    "fullName" to fullName.trim().ifBlank { initialDisplayName.ifBlank { "GoalTrack User" } }.take(120),
                    "photoUrl" to photoUrl.take(1000),
                    "language" to lang.code,
                    "timezone" to timezone.ifBlank { DateUtils.defaultTimezone() }.take(80),
                    "priorities" to priorities.take(10),
                    "shortTermGoal" to shortTermGoal.trim().take(300),
                    "longTermGoal" to longTermGoal.trim().take(300),
                    "dailyMinutes" to dailyMinutes.coerceIn(15, 720).toLong(),
                    "planningStyle" to planningStyle.take(60),
                    "onboardingDone" to true,
                )
            ).onSuccess {
                if (shortTermGoal.isNotBlank()) {
                    repository.saveGoal(
                        currentUserId,
                        Goal(
                            title = shortTermGoal.trim(),
                            category = priorities.firstOrNull() ?: "Personal Development",
                            priority = "HIGH",
                            status = "IN_PROGRESS",
                            startDate = DateUtils.todayIso(),
                            deadline = DateUtils.offsetDaysIso(90),
                            targetValue = 100.0,
                            currentValue = 0.0,
                            unit = "%",
                        )
                    )
                }
                repository.addNotification(
                    currentUserId,
                    "Welcome to GoalTrack Pro",
                    "Your personalized dashboard is ready. Start adding daily focus tasks and habits!",
                    "welcome",
                )
            }.onFailure {
                _toastEvents.tryEmit(it.localizedMessage ?: "Failed to save onboarding")
            }
        }
    }

    fun updateProfile(
        fullName: String,
        timezone: String,
        photoUrl: String?,
        notifEnabled: Boolean,
        habitReminders: Boolean,
        deadlineAlerts: Boolean,
        savedMessage: String,
    ) {
        viewModelScope.launch {
            val map = mutableMapOf<String, Any?>(
                "fullName" to fullName.trim().ifBlank { "GoalTrack User" }.take(120),
                "timezone" to timezone.ifBlank { DateUtils.defaultTimezone() }.take(80),
                "notificationsEnabled" to notifEnabled,
                "habitRemindersEnabled" to habitReminders,
                "deadlineAlertsEnabled" to deadlineAlerts,
            )
            if (photoUrl != null) map["photoUrl"] = photoUrl.take(1000)
            repository.updateProfileFields(currentUserId, map)
                .onSuccess { _toastEvents.tryEmit(savedMessage) }
                .onFailure { _toastEvents.tryEmit(it.localizedMessage ?: "Failed to update profile") }
        }
    }

    // ---------- Goals ----------
    fun saveGoal(goal: Goal, onSaved: (() -> Unit)? = null) {
        viewModelScope.launch {
            val wasNew = goal.id.isBlank()
            repository.saveGoal(currentUserId, goal)
                .onSuccess {
                    if (wasNew && (currentProfile()?.deadlineAlertsEnabled != false) && goal.deadline.isNotBlank()) {
                        repository.addNotification(
                            currentUserId,
                            goal.title.take(60),
                            "Deadline tracked for ${goal.deadline}",
                            "goal",
                        )
                    }
                    onSaved?.invoke()
                }
                .onFailure { _toastEvents.tryEmit(it.localizedMessage ?: "Failed to save goal") }
        }
    }

    fun duplicateGoal(goal: Goal) {
        saveGoal(
            goal.copy(
                id = "",
                title = "${goal.title} (Copy)".take(160),
                status = GoalStatus.NOT_STARTED.name,
                currentValue = 0.0,
                completedMilestones = emptyList(),
            )
        )
    }

    fun deleteGoal(goalId: String) {
        viewModelScope.launch {
            repository.deleteGoal(currentUserId, goalId)
                .onFailure { _toastEvents.tryEmit(it.localizedMessage ?: "Failed to delete goal") }
        }
    }

    fun shareGoal(goal: Goal, onCodeReady: (String) -> Unit) {
        viewModelScope.launch {
            val ownerName = currentProfile()?.fullName ?: initialDisplayName
            repository.shareGoal(currentUserId, ownerName, goal)
                .onSuccess { shareId -> onCodeReady("goaltrack://shared/$shareId") }
                .onFailure { _toastEvents.tryEmit(it.localizedMessage ?: "Failed to share goal") }
        }
    }

    fun addCustomCategory(name: String, colorHex: String) {
        viewModelScope.launch {
            repository.addCategory(currentUserId, name, colorHex)
                .onFailure { _toastEvents.tryEmit(it.localizedMessage ?: "Failed to add category") }
        }
    }

    // ---------- Planner Tasks ----------
    fun saveTask(task: PlannerTask, onSaved: (() -> Unit)? = null) {
        viewModelScope.launch {
            repository.saveTask(currentUserId, task)
                .onSuccess { onSaved?.invoke() }
                .onFailure { _toastEvents.tryEmit(it.localizedMessage ?: "Failed to save task") }
        }
    }

    fun toggleTaskDone(task: PlannerTask) {
        saveTask(task.copy(done = !task.done))
    }

    fun moveTaskOrder(task: PlannerTask, delta: Int, sameDayTasks: List<PlannerTask>) {
        val sorted = sameDayTasks.sortedBy { it.sortOrder }
        val index = sorted.indexOfFirst { it.id == task.id }
        val targetIndex = index + delta
        if (index < 0 || targetIndex !in sorted.indices) return
        val other = sorted[targetIndex]
        viewModelScope.launch {
            val orderA = if (task.sortOrder == other.sortOrder) index.toLong() else task.sortOrder
            val orderB = if (task.sortOrder == other.sortOrder) targetIndex.toLong() else other.sortOrder
            repository.saveTask(currentUserId, task.copy(sortOrder = orderB))
            repository.saveTask(currentUserId, other.copy(sortOrder = orderA))
        }
    }

    fun rescheduleOpenTasksToTomorrow(fromDate: String, message: String) {
        viewModelScope.launch {
            val tomorrow = DateUtils.offsetDaysIso(1, fromDate)
            val open = tasksList().filter { it.date == fromDate && !it.done }
            open.forEach { repository.saveTask(currentUserId, it.copy(date = tomorrow)) }
            if (open.isNotEmpty()) _toastEvents.tryEmit(message)
        }
    }

    fun deleteTask(taskId: String) {
        viewModelScope.launch {
            repository.deleteTask(currentUserId, taskId)
                .onFailure { _toastEvents.tryEmit(it.localizedMessage ?: "Failed to delete task") }
        }
    }

    // ---------- Habits ----------
    fun saveHabit(habit: Habit, onSaved: (() -> Unit)? = null) {
        viewModelScope.launch {
            repository.saveHabit(currentUserId, habit)
                .onSuccess { onSaved?.invoke() }
                .onFailure { _toastEvents.tryEmit(it.localizedMessage ?: "Failed to save habit") }
        }
    }

    fun toggleHabitDate(habit: Habit, dateIso: String = DateUtils.todayIso()) {
        val updatedDates = if (dateIso in habit.completedDates) {
            habit.completedDates - dateIso
        } else {
            habit.completedDates + dateIso
        }
        val updatedBest = maxOf(habit.bestStreak, GoalTrackRepository.computeStreaks(updatedDates, habit.bestStreak).second)
        viewModelScope.launch {
            repository.saveHabit(currentUserId, habit.copy(completedDates = updatedDates, bestStreak = updatedBest))
                .onSuccess {
                    val newBest = maxOf(currentProfile()?.bestStreak ?: 0L, updatedBest)
                    val curMax = (habitsList().map { it.currentStreak } + GoalTrackRepository.computeStreaks(updatedDates, updatedBest).first).maxOrNull() ?: 0L
                    repository.updateProfileFields(currentUserId, mapOf("streak" to curMax, "bestStreak" to newBest))
                }
                .onFailure { _toastEvents.tryEmit(it.localizedMessage ?: "Failed to check in habit") }
        }
    }

    fun deleteHabit(habitId: String) {
        viewModelScope.launch {
            repository.deleteHabit(currentUserId, habitId)
                .onFailure { _toastEvents.tryEmit(it.localizedMessage ?: "Failed to delete habit") }
        }
    }

    // ---------- Journal & Vision ----------
    fun saveJournalEntry(entry: JournalEntry, onSaved: (() -> Unit)? = null) {
        viewModelScope.launch {
            repository.saveJournalEntry(currentUserId, entry)
                .onSuccess { onSaved?.invoke() }
                .onFailure { _toastEvents.tryEmit(it.localizedMessage ?: "Failed to save entry") }
        }
    }

    fun deleteJournalEntry(id: String) {
        viewModelScope.launch {
            repository.deleteJournalEntry(currentUserId, id)
        }
    }

    fun saveVisionItem(item: VisionItem, onSaved: (() -> Unit)? = null) {
        viewModelScope.launch {
            repository.saveVisionItem(currentUserId, item)
                .onSuccess { onSaved?.invoke() }
                .onFailure { _toastEvents.tryEmit(it.localizedMessage ?: "Failed to save vision item") }
        }
    }

    fun deleteVisionItem(id: String) {
        viewModelScope.launch {
            repository.deleteVisionItem(currentUserId, id)
        }
    }

    // ---------- Achievements ----------
    fun isAchievementEligible(key: String): Boolean {
        val goals = goalsList()
        val tasks = tasksList()
        val habits = habitsList()
        val maxStreak = maxOf(
            currentProfile()?.bestStreak ?: 0L,
            habits.maxOfOrNull { it.bestStreak } ?: 0L,
            habits.maxOfOrNull { it.currentStreak } ?: 0L,
        )
        val completedGoals = goals.count { it.status == GoalStatus.COMPLETED.name }
        val activeOrAll = goals.filter { it.status != GoalStatus.ARCHIVED.name }
        return when (key) {
            "first_goal" -> goals.isNotEmpty()
            "smart_master" -> goals.any { it.smartScore >= 80L }
            "streak_7" -> maxStreak >= 7L
            "goals_10" -> completedGoals >= 10
            "tasks_25" -> tasks.count { it.done } >= 25
            "streak_30" -> maxStreak >= 30L
            "journal_5" -> journalList().size >= 5
            "vision_3" -> visionList().size >= 3
            "all_complete" -> activeOrAll.size >= 3 && activeOrAll.all { it.status == GoalStatus.COMPLETED.name }
            else -> false
        }
    }

    fun claimAchievement(badgeKey: String) {
        val def = ACHIEVEMENT_CATALOG.firstOrNull { it.key == badgeKey } ?: return
        if (!isAchievementEligible(badgeKey)) return
        if (achievementsList().any { it.badgeKey == badgeKey }) return
        viewModelScope.launch {
            repository.claimAchievement(currentUserId, def.key, def.xp)
                .onSuccess { claimed ->
                    if (claimed) {
                        repository.addNotification(
                            currentUserId,
                            "Achievement Unlocked: ${def.titleEn}",
                            "+${def.xp} XP awarded!",
                            "achievement",
                        )
                        _toastEvents.tryEmit("+${def.xp} XP — ${def.titleEn}!")
                    }
                }
                .onFailure { _toastEvents.tryEmit(it.localizedMessage ?: "Failed to claim reward") }
        }
    }

    // ---------- Notifications ----------
    fun markNotificationRead(id: String) {
        viewModelScope.launch {
            repository.markNotificationRead(currentUserId, id)
        }
    }

    fun markAllNotificationsRead(list: List<AppNotification>) {
        viewModelScope.launch {
            list.filter { !it.read }.forEach { repository.markNotificationRead(currentUserId, it.id) }
        }
    }

    // ---------- AI Assistant ----------
    private fun buildRealUserContext(): String {
        val goals = goalsList()
        val tasks = tasksList()
        val habits = habitsList()
        val profile = currentProfile()
        val today = DateUtils.todayIso()
        return buildString {
            appendLine("Date: $today | User: ${profile?.fullName ?: initialDisplayName}")
            appendLine("Daily Available Minutes: ${profile?.dailyMinutes ?: 60} | Style: ${profile?.planningStyle ?: "Time-blocked"}")
            appendLine("XP: ${profile?.xp ?: 0} | Best Streak: ${profile?.bestStreak ?: 0}")
            appendLine("Goals (${goals.size}):")
            if (goals.isEmpty()) appendLine("  - None yet")
            goals.take(15).forEach {
                appendLine("  - [${it.status}] ${it.title} (${it.category}, ${it.priority}, ${it.progressPercent}%, deadline: ${it.deadline.ifBlank { "none" }}, SMART: ${it.smartScore}%)")
            }
            val todayTasks = tasks.filter { it.date == today }
            appendLine("Today's Tasks (${todayTasks.size}, done: ${todayTasks.count { it.done }}):")
            todayTasks.take(15).forEach {
                appendLine("  - [${if (it.done) "DONE" else "OPEN"}] ${it.title} (${it.startTime} ${it.priority})")
            }
            appendLine("Habits (${habits.size}):")
            habits.take(12).forEach {
                appendLine("  - ${it.title}: streak ${it.currentStreak}, best ${it.bestStreak}, target ${it.targetDaysPerWeek}d/wk")
            }
        }
    }

    fun sendAiMessage(prompt: String, language: AppLanguage) {
        val trimmed = prompt.trim()
        if (trimmed.isEmpty()) return
        val history = (aiMessagesState.value as? UiState.Success)?.data.orEmpty()
        viewModelScope.launch {
            _aiState.value = AiUiState.Loading
            repository.addAiMessage(currentUserId, "user", trimmed)
            try {
                val reply = aiRepository.streamCoachReply(
                    userPrompt = trimmed,
                    language = language,
                    contextSnapshot = buildRealUserContext(),
                    recentHistory = history,
                    onChunk = { partial ->
                        _aiState.value = AiUiState.Streaming(partial)
                    },
                )
                if (reply.isNotBlank()) {
                    repository.addAiMessage(currentUserId, "model", reply)
                    _aiState.value = AiUiState.Idle
                } else {
                    _aiState.value = AiUiState.Error("The AI assistant returned an empty response.")
                }
            } catch (e: TimeoutCancellationException) {
                Log.e(VM_TAG, "AI request timed out", e)
                _aiState.value = AiUiState.Error(
                    when (language) {
                        AppLanguage.UZ -> "AI javobi vaqti tugadi. Qayta urinib ko‘ring."
                        AppLanguage.RU -> "Время ожидания ответа ИИ истекло. Попробуйте ещё раз."
                        AppLanguage.EN -> "AI request timed out. Please try again."
                    }
                )
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                Log.e(VM_TAG, "AI request failed", e)
                _aiState.value = AiUiState.Error(formatAiError(e, language))
            }
        }
    }

    fun generateGoalRoadmap(goalIdea: String, language: AppLanguage) {
        val trimmed = goalIdea.trim()
        if (trimmed.isEmpty()) return
        viewModelScope.launch {
            _aiState.value = AiUiState.Loading
            try {
                val plan = aiRepository.generateStructuredPlan(
                    goalIdea = trimmed,
                    language = language,
                    contextSnapshot = buildRealUserContext(),
                )
                _aiState.value = AiUiState.PlanReady(plan)
            } catch (e: TimeoutCancellationException) {
                Log.e(VM_TAG, "Plan generation timed out", e)
                _aiState.value = AiUiState.Error(
                    when (language) {
                        AppLanguage.UZ -> "Reja tuzish vaqti tugadi. Qayta urinib ko‘ring."
                        AppLanguage.RU -> "Время ожидания создания плана истекло. Попробуйте ещё раз."
                        AppLanguage.EN -> "Roadmap generation timed out. Please try again."
                    }
                )
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                Log.e(VM_TAG, "Plan generation failed", e)
                _aiState.value = AiUiState.Error(formatAiError(e, language))
            }
        }
    }

    private fun formatAiError(e: Exception, language: AppLanguage): String {
        val raw = e.message.orEmpty().lowercase()
        return when {
            "free tier is not available" in raw || "set up billing" in raw || "upgrade to the paid tier" in raw -> when (language) {
                AppLanguage.UZ -> "Bu loyiha uchun Gemini API bepul tarifi mavjud emas. AI funksiyalarini ishlatish uchun https://aistudio.google.com/billing sahifasida billing (to‘lov rejasi) ni yoqing."
                AppLanguage.RU -> "Бесплатный тариф Gemini API недоступен для этого проекта. Включите оплату (billing) на https://aistudio.google.com/billing, чтобы использовать ИИ."
                AppLanguage.EN -> "The Gemini API free tier is not available for this project. Upgrade billing at https://aistudio.google.com/billing to use AI features."
            }
            "quota" in raw || "429" in raw || "resource_exhausted" in raw -> when (language) {
                AppLanguage.UZ -> "AI so‘rovlar limiti tugadi. Birozdan so‘ng qayta urinib ko‘ring."
                AppLanguage.RU -> "Лимит запросов к ИИ временно исчерпан. Повторите попытку позже."
                AppLanguage.EN -> "AI request quota exceeded. Please try again shortly."
            }
            "app check" in raw -> when (language) {
                AppLanguage.UZ -> "App Check tekshiruvidan o‘tib bo‘lmadi. Ilovani qayta ochib ko‘ring."
                AppLanguage.RU -> "Ошибка проверки App Check. Перезапустите приложение."
                AppLanguage.EN -> "App Check verification failed. Please restart the app."
            }
            else -> e.localizedMessage ?: when (language) {
                AppLanguage.UZ -> "AI so‘rovida xatolik yuz berdi."
                AppLanguage.RU -> "Ошибка при обращении к ИИ."
                AppLanguage.EN -> "AI request failed."
            }
        }
    }

    fun applyGeneratedPlan(plan: GeneratedGoalPlan, successMessage: String) {
        viewModelScope.launch {
            val today = DateUtils.todayIso()
            val deadline = DateUtils.offsetDaysIso(plan.suggestedDeadlineDays, today)
            val goalResult = repository.saveGoal(
                currentUserId,
                Goal(
                    title = plan.goalTitle,
                    description = plan.summary,
                    category = plan.category,
                    priority = "HIGH",
                    status = GoalStatus.IN_PROGRESS.name,
                    startDate = today,
                    deadline = deadline,
                    targetValue = 100.0,
                    currentValue = 0.0,
                    unit = "%",
                    smartSpecific = plan.goalTitle,
                    smartMeasurable = "${plan.milestones.size} milestones tracked",
                    smartAchievable = "Broken into ${plan.tasks.size} starter tasks",
                    smartRelevant = plan.summary,
                    smartTimeBound = "Target deadline $deadline",
                    milestones = plan.milestones,
                )
            )
            goalResult.onSuccess { goalId ->
                plan.tasks.forEachIndexed { idx, taskTitle ->
                    repository.saveTask(
                        currentUserId,
                        PlannerTask(
                            title = taskTitle,
                            description = plan.goalTitle,
                            date = DateUtils.offsetDaysIso(idx.coerceAtMost(6), today),
                            priority = if (idx < 2) "HIGH" else "MEDIUM",
                            goalId = goalId,
                            sortOrder = idx.toLong(),
                        )
                    )
                }
                _aiState.value = AiUiState.Idle
                _toastEvents.tryEmit(successMessage)
            }.onFailure {
                _toastEvents.tryEmit(it.localizedMessage ?: "Failed to apply roadmap")
            }
        }
    }

    fun dismissAiPlan() {
        _aiState.value = AiUiState.Idle
    }

    fun clearAiChat() {
        viewModelScope.launch {
            repository.clearAiMessages(currentUserId)
            _aiState.value = AiUiState.Idle
        }
    }

    // ---------- Export & Account Reset ----------
    fun buildCsvExport(): String {
        val sb = StringBuilder()
        sb.appendLine("Type,Title,Category,Priority,Status,Progress,Deadline")
        goalsList().forEach {
            sb.appendLine("Goal,\"${it.title.replace("\"", "'")}\",\"${it.category}\",${it.priority},${it.status},${it.progressPercent}%,${it.deadline}")
        }
        tasksList().forEach {
            sb.appendLine("Task,\"${it.title.replace("\"", "'")}\",Planner,${it.priority},${if (it.done) "DONE" else "OPEN"},${if (it.done) "100%" else "0%"},${it.date}")
        }
        habitsList().forEach {
            sb.appendLine("Habit,\"${it.title.replace("\"", "'")}\",\"${it.category}\",STREAK_${it.currentStreak},BEST_${it.bestStreak},${it.targetDaysPerWeek}d/wk,")
        }
        return sb.toString()
    }

    fun buildJsonExport(): String {
        val root = JSONObject()
        root.put("exportedAt", DateUtils.todayIso())
        root.put("profile", JSONObject().apply {
            val p = currentProfile()
            put("fullName", p?.fullName.orEmpty())
            put("language", p?.language ?: "en")
            put("xp", p?.xp ?: 0L)
            put("bestStreak", p?.bestStreak ?: 0L)
        })
        root.put("goals", JSONArray(goalsList().map { g ->
            JSONObject().apply {
                put("title", g.title)
                put("category", g.category)
                put("priority", g.priority)
                put("status", g.status)
                put("progressPercent", g.progressPercent)
                put("deadline", g.deadline)
                put("smartScore", g.smartScore)
            }
        }))
        root.put("tasksCount", tasksList().size)
        root.put("habitsCount", habitsList().size)
        root.put("journalCount", journalList().size)
        return root.toString(2)
    }

    fun resetAllData() {
        viewModelScope.launch {
            repository.resetAllUserData(currentUserId)
                .onSuccess { _toastEvents.tryEmit("All account data cleared.") }
                .onFailure { _toastEvents.tryEmit(it.localizedMessage ?: "Failed to reset data") }
        }
    }

    // ---------- Computed helpers ----------
    fun overallProgressPercent(): Int {
        val active = goalsList().filter { it.status != GoalStatus.ARCHIVED.name }
        if (active.isEmpty()) return 0
        return active.map { it.progressPercent }.average().roundToInt()
    }
}
