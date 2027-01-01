package com.example.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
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
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Flag
import androidx.compose.material.icons.filled.LocalFireDepartment
import androidx.compose.material.icons.filled.Notifications
import androidx.compose.material.icons.filled.RadioButtonUnchecked
import androidx.compose.material.icons.filled.Schedule
import androidx.compose.material.icons.filled.TaskAlt
import androidx.compose.material.icons.filled.TrendingUp
import androidx.compose.material.icons.outlined.EmojiEvents
import androidx.compose.material3.Badge
import androidx.compose.material3.BadgedBox
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.core.DateUtils
import com.example.data.AppNotification
import com.example.data.Goal
import com.example.data.GoalCategory
import com.example.data.GoalStatus
import com.example.data.Habit
import com.example.data.PlannerTask
import com.example.data.UserProfile
import com.example.data.categoryColorHex
import com.example.i18n.LocalAppLanguage
import com.example.i18n.LocalAppStrings
import com.example.i18n.localizeCategory
import com.example.ui.components.BundledImage
import com.example.ui.components.CategoryDonutChart
import com.example.ui.components.CircularProgressRing
import com.example.ui.components.LineTrendChart
import com.example.ui.components.SectionCard
import com.example.ui.components.StatKpiCard
import com.example.ui.components.StatusPill
import com.example.ui.components.WeeklyBarChart
import com.example.ui.theme.AmberWarning
import com.example.ui.theme.DeepNavy
import com.example.ui.theme.EmeraldSuccess
import com.example.ui.theme.MonoFontFamily
import com.example.ui.theme.PureWhite
import com.example.ui.theme.RoseDanger
import com.example.ui.theme.SkyInfo
import com.example.ui.theme.SoftLavender
import com.example.ui.theme.VividPurple
import com.example.ui.theme.parseColorHex
import java.util.Calendar
import kotlin.math.roundToInt

@Composable
fun DashboardScreen(
    profile: UserProfile?,
    goals: List<Goal>,
    categories: List<GoalCategory>,
    tasks: List<PlannerTask>,
    habits: List<Habit>,
    notifications: List<AppNotification>,
    onQuickAddGoal: () -> Unit,
    onOpenNotifications: () -> Unit,
    onOpenGoals: () -> Unit,
    onOpenPlanner: () -> Unit,
    onOpenAi: () -> Unit,
    onToggleTask: (PlannerTask) -> Unit,
) {
    val s = LocalAppStrings.current
    val lang = LocalAppLanguage.current
    val today = remember { DateUtils.todayIso() }
    val greetingPrefix = remember(s) {
        val hour = Calendar.getInstance().get(Calendar.HOUR_OF_DAY)
        when {
            hour < 12 -> s.greetingMorning
            hour < 18 -> s.greetingAfternoon
            else -> s.greetingEvening
        }
    }

    val activeGoals = goals.filter { it.status == GoalStatus.IN_PROGRESS.name || it.status == GoalStatus.NOT_STARTED.name }
    val completedGoals = goals.filter { it.status == GoalStatus.COMPLETED.name }
    val nonArchived = goals.filter { it.status != GoalStatus.ARCHIVED.name }
    val overallProgress = if (nonArchived.isEmpty()) 0 else nonArchived.map { it.progressPercent }.average().roundToInt()
    val streak = maxOf(profile?.streak ?: 0L, habits.maxOfOrNull { it.currentStreak } ?: 0L)
    val completedTasksCount = tasks.count { it.done }
    val unreadCount = notifications.count { !it.read }

    val weekDates = remember { DateUtils.lastNDatesIso(7) }
    val weekValues = remember(tasks, habits) {
        weekDates.map { d ->
            val tCount = tasks.count { it.date == d && it.done }
            val hCount = habits.count { d in it.completedDates }
            (tCount + hCount).toFloat()
        }
    }
    val weekLabels = remember(lang) { weekDates.map { DateUtils.formatShortDay(it, lang.code) } }

    val monthlyTrend = remember(tasks, habits) {
        DateUtils.lastNDatesIso(14).map { d ->
            val done = tasks.count { it.date == d && it.done } + habits.count { d in it.completedDates }
            (done * 20f).coerceAtMost(100f)
        }
    }

    val categorySlices = remember(nonArchived, categories, lang) {
        nonArchived.groupBy { it.category }
            .entries
            .sortedByDescending { it.value.size }
            .map { (cat, list) ->
                localizeCategory(cat, lang) to (list.size to parseColorHex(categoryColorHex(cat, categories)))
            }
    }

    val todaysFocus = remember(tasks, today) {
        tasks.filter { it.date == today }.sortedWith(compareBy({ it.done }, { it.sortOrder })).take(5)
    }

    val upcomingDeadlines = remember(nonArchived, today) {
        nonArchived.filter { it.status != GoalStatus.COMPLETED.name && it.deadline.isNotBlank() }
            .map { it to DateUtils.daysBetween(today, it.deadline) }
            .filter { it.second <= 30 }
            .sortedBy { it.second }
            .take(4)
    }

    val recentActivity = remember(tasks, goals) {
        val tItems = tasks.filter { it.done }.take(3).map { "✓ ${it.title}" to it.date }
        val gItems = goals.sortedByDescending { it.progressPercent }.take(3).map { "${it.title} (${it.progressPercent}%)" to it.deadline }
        (tItems + gItems).take(5)
    }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 12.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp),
    ) {
        // Hero Greeting Banner
        item {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(24.dp))
                    .background(DeepNavy),
            ) {
                BundledImage(
                    drawableRes = R.drawable.img_dashboard_banner_1798823952145,
                    contentDescription = "Dashboard horizon art",
                    modifier = Modifier.matchParentSize(),
                )
                Box(
                    modifier = Modifier
                        .matchParentSize()
                        .background(
                            Brush.horizontalGradient(
                                listOf(DeepNavy.copy(alpha = 0.90f), DeepNavy.copy(alpha = 0.50f))
                            )
                        )
                )
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(20.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.Top,
                    ) {
                        Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                            Text(
                                text = DateUtils.formatTodayHeader(lang.code),
                                style = MaterialTheme.typography.labelMedium,
                                color = SoftLavender,
                            )
                            Text(
                                text = "$greetingPrefix, ${profile?.fullName?.substringBefore(" ").orEmpty().ifBlank { "Friend" }}",
                                style = MaterialTheme.typography.headlineMedium,
                                color = PureWhite,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                            )
                        }
                        IconButton(
                            onClick = onOpenNotifications,
                            modifier = Modifier.testTag("notifications_button"),
                        ) {
                            BadgedBox(
                                badge = {
                                    if (unreadCount > 0) {
                                        Badge { Text("$unreadCount") }
                                    }
                                }
                            ) {
                                Icon(Icons.Filled.Notifications, contentDescription = s.notifications, tint = PureWhite)
                            }
                        }
                    }
                    Text(
                        text = s.dailyMotivation,
                        style = MaterialTheme.typography.bodyMedium,
                        color = PureWhite.copy(alpha = 0.85f),
                    )
                    Row(
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Button(
                            onClick = onQuickAddGoal,
                            colors = ButtonDefaults.buttonColors(containerColor = PureWhite, contentColor = DeepNavy),
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier.testTag("quick_add_goal_button"),
                        ) {
                            Icon(Icons.Filled.Add, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(Modifier.width(4.dp))
                            Text(s.quickAddGoal)
                        }
                        Box(
                            modifier = Modifier
                                .clip(RoundedCornerShape(12.dp))
                                .background(Color.White.copy(alpha = 0.16f))
                                .clickable { onOpenAi() }
                                .padding(horizontal = 14.dp, vertical = 10.dp),
                        ) {
                            Text(
                                text = s.navAiAssistant,
                                style = MaterialTheme.typography.labelLarge,
                                color = SoftLavender,
                            )
                        }
                    }
                }
            }
        }

        // 6 KPI Cards (2 rows of 3)
        item {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    StatKpiCard(s.totalGoals, "${nonArchived.size}", Icons.Filled.Flag, VividPurple, Modifier.weight(1f))
                    StatKpiCard(s.activeGoals, "${activeGoals.size}", Icons.Filled.TrendingUp, SkyInfo, Modifier.weight(1f))
                    StatKpiCard(s.completedGoals, "${completedGoals.size}", Icons.Outlined.EmojiEvents, EmeraldSuccess, Modifier.weight(1f))
                }
                Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    StatKpiCard(s.overallProgress, "$overallProgress%", Icons.Filled.CheckCircle, VividPurple, Modifier.weight(1f))
                    StatKpiCard(s.currentStreak, "${streak}d", Icons.Filled.LocalFireDepartment, AmberWarning, Modifier.weight(1f))
                    StatKpiCard(s.completedTasks, "$completedTasksCount", Icons.Filled.TaskAlt, EmeraldSuccess, Modifier.weight(1f))
                }
            }
        }

        // Today's Focus
        item {
            SectionCard {
                Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Text(s.todaysFocus, style = MaterialTheme.typography.titleMedium)
                        Text(
                            text = s.navPlanner,
                            style = MaterialTheme.typography.labelLarge,
                            color = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.clickable { onOpenPlanner() }.padding(4.dp),
                        )
                    }
                    if (todaysFocus.isEmpty()) {
                        Text(s.noFocusTasks, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    } else {
                        todaysFocus.forEach { task ->
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clip(RoundedCornerShape(12.dp))
                                    .clickable { onToggleTask(task) }
                                    .padding(vertical = 8.dp, horizontal = 4.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(10.dp),
                            ) {
                                Icon(
                                    imageVector = if (task.done) Icons.Filled.CheckCircle else Icons.Filled.RadioButtonUnchecked,
                                    contentDescription = task.title,
                                    tint = if (task.done) EmeraldSuccess else MaterialTheme.colorScheme.onSurfaceVariant,
                                )
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = task.title,
                                        style = MaterialTheme.typography.bodyMedium,
                                        textDecoration = if (task.done) TextDecoration.LineThrough else null,
                                        color = if (task.done) MaterialTheme.colorScheme.onSurfaceVariant else MaterialTheme.colorScheme.onSurface,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis,
                                    )
                                    if (task.startTime.isNotBlank()) {
                                        Text(task.startTime, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }

        // Weekly Productivity Chart
        item {
            SectionCard {
                Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(s.weeklyProductivity, style = MaterialTheme.typography.titleMedium)
                    WeeklyBarChart(labels = weekLabels, values = weekValues, barColor = VividPurple)
                }
            }
        }

        // Monthly Trend + Category Distribution
        item {
            SectionCard {
                Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Text(s.monthlyProgress, style = MaterialTheme.typography.titleMedium)
                        CircularProgressRing(
                            progress = overallProgress / 100f,
                            size = 44.dp,
                            strokeWidth = 4.dp,
                            centerText = "$overallProgress%",
                        )
                    }
                    LineTrendChart(values = monthlyTrend, lineColor = EmeraldSuccess)
                }
            }
        }

        item {
            SectionCard {
                Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text(s.categoryDistribution, style = MaterialTheme.typography.titleMedium)
                    CategoryDonutChart(slices = categorySlices)
                }
            }
        }

        // Upcoming Deadlines
        item {
            SectionCard {
                Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Text(s.upcomingDeadlines, style = MaterialTheme.typography.titleMedium)
                        Text(
                            text = s.navGoals,
                            style = MaterialTheme.typography.labelLarge,
                            color = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.clickable { onOpenGoals() }.padding(4.dp),
                        )
                    }
                    if (upcomingDeadlines.isEmpty()) {
                        Text(s.noUpcomingDeadlines, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    } else {
                        upcomingDeadlines.forEach { (goal, daysLeft) ->
                            val isLate = daysLeft < 0
                            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically,
                                ) {
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                                        modifier = Modifier.weight(1f),
                                    ) {
                                        Icon(
                                            Icons.Filled.Schedule,
                                            contentDescription = null,
                                            tint = if (isLate) RoseDanger else AmberWarning,
                                            modifier = Modifier.size(16.dp),
                                        )
                                        Text(
                                            text = goal.title,
                                            style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.Medium),
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis,
                                        )
                                    }
                                    Text(
                                        text = if (isLate) "${s.overdueBy} ${-daysLeft}d" else "$daysLeft ${s.daysLeft}",
                                        style = MaterialTheme.typography.labelSmall.copy(fontFamily = MonoFontFamily),
                                        color = if (isLate) RoseDanger else AmberWarning,
                                    )
                                }
                                LinearProgressIndicator(
                                    progress = { goal.progressPercent / 100f },
                                    modifier = Modifier.fillMaxWidth().height(6.dp).clip(RoundedCornerShape(3.dp)),
                                )
                            }
                        }
                    }
                }
            }
        }

        // Recent Activity
        item {
            SectionCard {
                Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text(s.recentActivity, style = MaterialTheme.typography.titleMedium)
                    if (recentActivity.isEmpty()) {
                        Text(s.noRecentActivity, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    } else {
                        recentActivity.forEach { (label, date) ->
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                Text(
                                    text = label,
                                    style = MaterialTheme.typography.bodyMedium,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                    modifier = Modifier.weight(1f),
                                )
                                if (date.isNotBlank()) {
                                    Text(
                                        text = date,
                                        style = MaterialTheme.typography.labelSmall.copy(fontFamily = MonoFontFamily),
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }

        item { Spacer(Modifier.height(12.dp)) }
    }
}
