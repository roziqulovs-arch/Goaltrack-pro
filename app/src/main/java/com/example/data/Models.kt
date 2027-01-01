package com.example.data

import androidx.annotation.Keep
import com.google.firebase.Timestamp
import com.google.firebase.firestore.DocumentId
import com.google.firebase.firestore.IgnoreExtraProperties
import com.google.firebase.firestore.ServerTimestamp
import kotlin.math.roundToInt

enum class GoalPriority(val rank: Int) {
    LOW(1), MEDIUM(2), HIGH(3), CRITICAL(4);
    companion object {
        fun safeParse(raw: String): GoalPriority =
            entries.firstOrNull { it.name.equals(raw, true) } ?: MEDIUM
    }
}

enum class GoalStatus {
    NOT_STARTED, IN_PROGRESS, COMPLETED, PAUSED, OVERDUE, ARCHIVED;
    companion object {
        fun safeParse(raw: String): GoalStatus =
            entries.firstOrNull { it.name.equals(raw, true) } ?: NOT_STARTED
    }
}

enum class TaskRecurring {
    NONE, DAILY, WEEKLY;
    companion object {
        fun safeParse(raw: String): TaskRecurring =
            entries.firstOrNull { it.name.equals(raw, true) } ?: NONE
    }
}

@Keep
@IgnoreExtraProperties
data class UserProfile(
    @DocumentId val id: String = "",
    val userId: String = "",
    val fullName: String = "",
    val email: String = "",
    val photoUrl: String = "",
    val language: String = "en",
    val themeMode: String = "system",
    val timezone: String = "",
    val priorities: List<String> = emptyList(),
    val shortTermGoal: String = "",
    val longTermGoal: String = "",
    val dailyMinutes: Long = 60L,
    val planningStyle: String = "Time-blocked",
    val onboardingDone: Boolean = false,
    val xp: Long = 0L,
    val streak: Long = 0L,
    val bestStreak: Long = 0L,
    val notificationsEnabled: Boolean = true,
    val habitRemindersEnabled: Boolean = true,
    val deadlineAlertsEnabled: Boolean = true,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null,
)

@Keep
@IgnoreExtraProperties
data class Goal(
    @DocumentId val id: String = "",
    val userId: String = "",
    val title: String = "",
    val description: String = "",
    val category: String = "Personal Development",
    val priority: String = "MEDIUM",
    val status: String = "IN_PROGRESS",
    val startDate: String = "",
    val deadline: String = "",
    val targetValue: Double = 100.0,
    val currentValue: Double = 0.0,
    val unit: String = "%",
    val notes: String = "",
    val smartSpecific: String = "",
    val smartMeasurable: String = "",
    val smartAchievable: String = "",
    val smartRelevant: String = "",
    val smartTimeBound: String = "",
    val smartScore: Long = 0L,
    val milestones: List<String> = emptyList(),
    val completedMilestones: List<String> = emptyList(),
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null,
) {
    val progressPercent: Int
        get() = when {
            status == GoalStatus.COMPLETED.name -> 100
            targetValue > 0.0 -> ((currentValue / targetValue) * 100.0).roundToInt().coerceIn(0, 100)
            milestones.isNotEmpty() -> ((completedMilestones.size.toDouble() / milestones.size) * 100.0).roundToInt().coerceIn(0, 100)
            else -> 0
        }
}

@Keep
@IgnoreExtraProperties
data class GoalCategory(
    @DocumentId val id: String = "",
    val userId: String = "",
    val name: String = "",
    val iconKey: String = "star",
    val colorHex: String = "#7C3AED",
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null,
)

@Keep
@IgnoreExtraProperties
data class PlannerTask(
    @DocumentId val id: String = "",
    val userId: String = "",
    val title: String = "",
    val description: String = "",
    val date: String = "",
    val startTime: String = "",
    val endTime: String = "",
    val priority: String = "MEDIUM",
    val done: Boolean = false,
    val recurring: String = "NONE",
    val goalId: String = "",
    val sortOrder: Long = 0L,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null,
)

@Keep
@IgnoreExtraProperties
data class Habit(
    @DocumentId val id: String = "",
    val userId: String = "",
    val title: String = "",
    val description: String = "",
    val category: String = "Health",
    val targetDaysPerWeek: Long = 7L,
    val reminderTime: String = "08:00",
    val colorHex: String = "#7C3AED",
    val completedDates: List<String> = emptyList(),
    val currentStreak: Long = 0L,
    val bestStreak: Long = 0L,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null,
)

@Keep
@IgnoreExtraProperties
data class JournalEntry(
    @DocumentId val id: String = "",
    val userId: String = "",
    val title: String = "",
    val content: String = "",
    val mood: String = "Focused",
    val date: String = "",
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null,
)

@Keep
@IgnoreExtraProperties
data class VisionItem(
    @DocumentId val id: String = "",
    val userId: String = "",
    val title: String = "",
    val caption: String = "",
    val category: String = "Personal Development",
    val imageUri: String = "",
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null,
)

@Keep
@IgnoreExtraProperties
data class UnlockedAchievement(
    @DocumentId val id: String = "",
    val userId: String = "",
    val badgeKey: String = "",
    val xpAwarded: Long = 0L,
    @ServerTimestamp val createdAt: Timestamp? = null,
)

@Keep
@IgnoreExtraProperties
data class AppNotification(
    @DocumentId val id: String = "",
    val userId: String = "",
    val title: String = "",
    val message: String = "",
    val type: String = "info",
    val read: Boolean = false,
    @ServerTimestamp val createdAt: Timestamp? = null,
)

@Keep
@IgnoreExtraProperties
data class AiMessage(
    @DocumentId val id: String = "",
    val userId: String = "",
    val role: String = "user",
    val text: String = "",
    @ServerTimestamp val createdAt: Timestamp? = null,
)

data class GeneratedGoalPlan(
    val goalTitle: String,
    val category: String,
    val summary: String,
    val milestones: List<String>,
    val tasks: List<String>,
    val suggestedDeadlineDays: Int,
)

data class CategoryPreset(val name: String, val colorHex: String)

val DEFAULT_CATEGORIES = listOf(
    CategoryPreset("Education", "#6366F1"),
    CategoryPreset("Career", "#7C3AED"),
    CategoryPreset("Finance", "#10B981"),
    CategoryPreset("Health", "#EF4444"),
    CategoryPreset("Personal Development", "#8B5CF6"),
    CategoryPreset("Languages", "#0EA5E9"),
    CategoryPreset("Business", "#F97316"),
    CategoryPreset("Relationships", "#EC4899"),
    CategoryPreset("Travel", "#14B8A6"),
    CategoryPreset("Other", "#64748B"),
)

fun categoryColorHex(name: String, custom: List<GoalCategory>): String {
    custom.firstOrNull { it.name.equals(name, true) }?.let { return it.colorHex }
    return DEFAULT_CATEGORIES.firstOrNull { it.name.equals(name, true) }?.colorHex ?: "#7C3AED"
}

data class GoalTemplate(
    val title: String,
    val category: String,
    val description: String,
    val targetValue: Double,
    val unit: String,
    val durationDays: Int,
    val milestones: List<String>,
)

val GOAL_TEMPLATES = listOf(
    GoalTemplate(
        title = "Achieve IELTS 8.0",
        category = "Languages",
        description = "Master Listening, Reading, Writing, and Speaking through structured weekly mock tests.",
        targetValue = 8.0,
        unit = "band",
        durationDays = 180,
        milestones = listOf("Diagnostic test", "Band 7.0 Writing", "10 full mock tests", "Speaking fluency sprint"),
    ),
    GoalTemplate(
        title = "Build Emergency Fund",
        category = "Finance",
        description = "Save 6 months of essential living expenses consistently every month.",
        targetValue = 6000.0,
        unit = "USD",
        durationDays = 365,
        milestones = listOf("First $1,000", "3-month runway", "Automate transfers", "Complete $6,000"),
    ),
    GoalTemplate(
        title = "Senior Engineering Promotion",
        category = "Career",
        description = "Lead a high-impact architecture project and mentor junior teammates.",
        targetValue = 100.0,
        unit = "%",
        durationDays = 240,
        milestones = listOf("Define growth rubric", "Ship flagship feature", "System design doc", "Promo packet"),
    ),
    GoalTemplate(
        title = "Run a Half Marathon",
        category = "Health",
        description = "Follow a progressive 16-week running program to finish 21.1 km strong.",
        targetValue = 21.1,
        unit = "km",
        durationDays = 112,
        milestones = listOf("5 km nonstop", "10 km milestone", "16 km long run", "Race day 21.1 km"),
    ),
    GoalTemplate(
        title = "Read 24 Books This Year",
        category = "Personal Development",
        description = "Build a lifelong learning habit by reading two books each month.",
        targetValue = 24.0,
        unit = "books",
        durationDays = 365,
        milestones = listOf("6 books (Q1)", "12 books (Q2)", "18 books (Q3)", "24 books complete"),
    ),
)

data class AchievementDef(
    val key: String,
    val titleEn: String,
    val titleUz: String,
    val titleRu: String,
    val descEn: String,
    val descUz: String,
    val descRu: String,
    val xp: Long,
)

val ACHIEVEMENT_CATALOG = listOf(
    AchievementDef("first_goal", "First Goal", "Birinchi maqsad", "Первая цель", "Create your first goal", "Birinchi maqsadingizni yarating", "Создайте первую цель", 50),
    AchievementDef("smart_master", "SMART Strategist", "SMART strateg", "Стратег SMART", "Score 80%+ on a SMART goal", "SMART maqsadda 80%+ ball oling", "Наберите 80%+ по SMART", 75),
    AchievementDef("streak_7", "7-Day Streak", "7 kunlik seriya", "Серия 7 дней", "Reach a 7-day habit streak", "7 kunlik odat seriyasiga yeting", "Достигните серии в 7 дней", 100),
    AchievementDef("goals_10", "10 Goals Done", "10 ta maqsad", "10 целей выполнено", "Complete 10 goals", "10 ta maqsadni bajaring", "Завершите 10 целей", 250),
    AchievementDef("tasks_25", "Action Taker", "Faol ijrochi", "Мастер действий", "Complete 25 planner tasks", "25 ta vazifani bajaring", "Выполните 25 задач", 150),
    AchievementDef("streak_30", "30-Day Unstoppable", "30 kunlik barqarorlik", "30 дней без остановок", "Maintain a 30-day streak", "30 kunlik seriyani saqlang", "Удерживайте серию 30 дней", 500),
    AchievementDef("journal_5", "Reflective Mind", "Tafakkur egasi", "Осознанность", "Write 5 journal reflections", "5 ta kundalik yozuvini kiriting", "Напишите 5 записей в дневник", 80),
    AchievementDef("vision_3", "Visionary", "Uzoqni ko‘ruvchi", "Визионер", "Add 3 vision board cards", "Orzular doskasiga 3 ta karta qo‘shing", "Добавьте 3 образа на доску", 60),
    AchievementDef("all_complete", "Grand Achiever", "Buyuk g‘olib", "Гранд-чемпион", "Complete every active goal (3+)", "Barcha faol maqsadlarni yakunlang (3+)", "Выполните все цели (3+)", 1000),
)

fun calculateSmartScore(
    title: String,
    deadline: String,
    targetValue: Double,
    specific: String,
    measurable: String,
    achievable: String,
    relevant: String,
    timeBound: String,
): Int {
    var score = 0
    if (specific.trim().length >= 8 || title.trim().length >= 10) score += 20
    if (measurable.trim().length >= 5 || targetValue > 0.0) score += 20
    if (achievable.trim().length >= 5) score += 20
    if (relevant.trim().length >= 5) score += 20
    if (timeBound.trim().length >= 5 || deadline.trim().length >= 8) score += 20
    return score.coerceIn(0, 100)
}
