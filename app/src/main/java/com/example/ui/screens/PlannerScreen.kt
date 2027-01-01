package com.example.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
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
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.ArrowDownward
import androidx.compose.material.icons.filled.ArrowUpward
import androidx.compose.material.icons.filled.Calculate
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.FastForward
import androidx.compose.material.icons.filled.Pause
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.RadioButtonUnchecked
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Timer
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.unit.dp
import com.example.core.DateUtils
import com.example.data.Goal
import com.example.data.GoalPriority
import com.example.data.GoalStatus
import com.example.data.PlannerTask
import com.example.data.TaskRecurring
import com.example.i18n.LocalAppLanguage
import com.example.i18n.LocalAppStrings
import com.example.ui.components.CircularProgressRing
import com.example.ui.components.EmptyStateCard
import com.example.ui.components.PriorityPill
import com.example.ui.components.SectionCard
import com.example.ui.theme.EmeraldSuccess
import com.example.ui.theme.MonoFontFamily
import com.example.ui.theme.RoseDanger
import com.example.ui.theme.VividPurple
import kotlinx.coroutines.delay
import java.util.Locale
import kotlin.math.roundToInt

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun PlannerScreen(
    tasks: List<PlannerTask>,
    goals: List<Goal>,
    onSaveTask: (PlannerTask) -> Unit,
    onToggleTask: (PlannerTask) -> Unit,
    onDeleteTask: (String) -> Unit,
    onMoveOrder: (PlannerTask, Int, List<PlannerTask>) -> Unit,
    onRescheduleOpen: (String, String) -> Unit,
    onCreateFinanceGoal: (Goal) -> Unit,
) {
    val s = LocalAppStrings.current
    val lang = LocalAppLanguage.current
    var viewMode by remember { mutableStateOf("DAILY") }
    var selectedDate by remember { mutableStateOf(DateUtils.todayIso()) }
    var showTaskSheet by remember { mutableStateOf(false) }
    var showFocusTimer by remember { mutableStateOf(false) }
    var showSavingsCalc by remember { mutableStateOf(false) }

    val weekDates = remember(selectedDate) { DateUtils.weekDatesIso(selectedDate) }
    val monthDates = remember { DateUtils.currentMonthDates() }

    val visibleTasks = remember(tasks, viewMode, selectedDate, weekDates, monthDates) {
        when (viewMode) {
            "WEEKLY" -> tasks.filter { it.date in weekDates }.sortedWith(compareBy({ it.date }, { it.done }, { it.sortOrder }))
            "MONTHLY" -> tasks.filter { it.date in monthDates }.sortedWith(compareBy({ it.date }, { it.done }))
            else -> tasks.filter { it.date == selectedDate }.sortedWith(compareBy({ it.done }, { it.sortOrder }))
        }
    }

    val dayTasks = remember(tasks, selectedDate) { tasks.filter { it.date == selectedDate }.sortedBy { it.sortOrder } }
    val dayDone = dayTasks.count { it.done }
    val dayPct = if (dayTasks.isEmpty()) 0 else ((dayDone.toFloat() / dayTasks.size) * 100f).roundToInt()

    Scaffold(
        floatingActionButton = {
            FloatingActionButton(
                onClick = { showTaskSheet = true },
                containerColor = MaterialTheme.colorScheme.primary,
                modifier = Modifier.testTag("add_task_fab"),
            ) {
                Icon(Icons.Filled.Add, contentDescription = s.newTask)
            }
        }
    ) { innerPad ->
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .padding(bottom = innerPad.calculateBottomPadding()),
            contentPadding = PaddingValues(horizontal = 16.dp, vertical = 12.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            item {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Text(s.navPlanner, style = MaterialTheme.typography.headlineMedium)
                        Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                            IconButton(onClick = { showFocusTimer = true }, modifier = Modifier.testTag("focus_timer_button")) {
                                Icon(Icons.Filled.Timer, contentDescription = s.focusTimer, tint = MaterialTheme.colorScheme.primary)
                            }
                            IconButton(onClick = { showSavingsCalc = true }, modifier = Modifier.testTag("savings_calc_button")) {
                                Icon(Icons.Filled.Calculate, contentDescription = s.financialCalculator, tint = EmeraldSuccess)
                            }
                        }
                    }

                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        listOf("DAILY" to s.dailyView, "WEEKLY" to s.weeklyView, "MONTHLY" to s.monthlyView).forEach { (key, label) ->
                            FilterChip(
                                selected = viewMode == key,
                                onClick = { viewMode = key },
                                label = { Text(label) },
                            )
                        }
                    }

                    // Interactive date strip
                    Row(
                        modifier = Modifier.horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        DateUtils.weekDatesIso(DateUtils.todayIso()).forEach { iso ->
                            val selected = iso == selectedDate
                            Surface(
                                shape = RoundedCornerShape(14.dp),
                                color = if (selected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.surface,
                                border = if (!selected) androidx.compose.foundation.BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant) else null,
                                modifier = Modifier.clickable { selectedDate = iso },
                            ) {
                                Column(
                                    modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp),
                                    horizontalAlignment = Alignment.CenterHorizontally,
                                ) {
                                    Text(
                                        DateUtils.formatShortDay(iso, lang.code),
                                        style = MaterialTheme.typography.labelSmall,
                                        color = if (selected) MaterialTheme.colorScheme.onPrimary else MaterialTheme.colorScheme.onSurfaceVariant,
                                    )
                                    Text(
                                        DateUtils.formatDayNumber(iso),
                                        style = MaterialTheme.typography.titleMedium.copy(fontFamily = MonoFontFamily),
                                        color = if (selected) MaterialTheme.colorScheme.onPrimary else MaterialTheme.colorScheme.onSurface,
                                    )
                                }
                            }
                        }
                    }

                    // Daily Productivity Banner
                    SectionCard {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(14.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween,
                        ) {
                            Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                Text(
                                    "${s.dailyProductivity}: $dayPct% ($dayDone/${dayTasks.size})",
                                    style = MaterialTheme.typography.titleSmall,
                                )
                                LinearProgressIndicator(
                                    progress = { dayPct / 100f },
                                    modifier = Modifier.fillMaxWidth().height(7.dp).clip(RoundedCornerShape(4.dp)),
                                )
                                if (dayTasks.any { !it.done }) {
                                    TextButton(
                                        onClick = { onRescheduleOpen(selectedDate, s.rescheduledDone) },
                                        contentPadding = PaddingValues(0.dp),
                                    ) {
                                        Icon(Icons.Filled.FastForward, contentDescription = null, modifier = Modifier.size(16.dp))
                                        Spacer(Modifier.width(4.dp))
                                        Text(s.rescheduleIncomplete)
                                    }
                                }
                            }
                        }
                    }
                }
            }

            if (visibleTasks.isEmpty()) {
                item {
                    EmptyStateCard(
                        icon = Icons.Filled.CheckCircle,
                        title = s.noTasksToday,
                        subtitle = s.newTask,
                        actionLabel = s.newTask,
                        onAction = { showTaskSheet = true },
                    )
                }
            } else {
                itemsIndexed(visibleTasks, key = { _, t -> t.id }) { idx, task ->
                    val linkedGoalTitle = goals.firstOrNull { it.id == task.goalId }?.title
                    SectionCard {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 12.dp, vertical = 10.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                        ) {
                            IconButton(onClick = { onToggleTask(task) }) {
                                Icon(
                                    if (task.done) Icons.Filled.CheckCircle else Icons.Filled.RadioButtonUnchecked,
                                    contentDescription = task.title,
                                    tint = if (task.done) EmeraldSuccess else MaterialTheme.colorScheme.onSurfaceVariant,
                                )
                            }
                            Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(3.dp)) {
                                Text(
                                    text = task.title,
                                    style = MaterialTheme.typography.titleSmall,
                                    textDecoration = if (task.done) TextDecoration.LineThrough else null,
                                    color = if (task.done) MaterialTheme.colorScheme.onSurfaceVariant else MaterialTheme.colorScheme.onSurface,
                                )
                                Row(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalAlignment = Alignment.CenterVertically) {
                                    PriorityPill(task.priority)
                                    if (task.startTime.isNotBlank()) {
                                        Text(
                                            text = "${task.startTime}${if (task.endTime.isNotBlank()) "–${task.endTime}" else ""}",
                                            style = MaterialTheme.typography.labelSmall.copy(fontFamily = MonoFontFamily),
                                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                                        )
                                    }
                                    if (viewMode != "DAILY") {
                                        Text(task.date.takeLast(5), style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.primary)
                                    }
                                }
                                if (linkedGoalTitle != null) {
                                    Text(
                                        text = "↳ $linkedGoalTitle",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = VividPurple,
                                    )
                                }
                            }
                            if (viewMode == "DAILY") {
                                Column {
                                    IconButton(onClick = { onMoveOrder(task, -1, dayTasks) }) {
                                        Icon(Icons.Filled.ArrowUpward, contentDescription = "Move up", modifier = Modifier.size(18.dp))
                                    }
                                    IconButton(onClick = { onMoveOrder(task, 1, dayTasks) }) {
                                        Icon(Icons.Filled.ArrowDownward, contentDescription = "Move down", modifier = Modifier.size(18.dp))
                                    }
                                }
                            }
                            IconButton(onClick = { onDeleteTask(task.id) }) {
                                Icon(Icons.Filled.Delete, contentDescription = s.delete, tint = RoseDanger, modifier = Modifier.size(18.dp))
                            }
                        }
                    }
                }
            }
            item { Spacer(Modifier.height(72.dp)) }
        }
    }

    if (showTaskSheet) {
        AddTaskSheet(
            defaultDate = selectedDate,
            goals = goals,
            onDismiss = { showTaskSheet = false },
            onSave = {
                onSaveTask(it)
                showTaskSheet = false
            },
        )
    }

    if (showFocusTimer) {
        PomodoroTimerDialog(onDismiss = { showFocusTimer = false })
    }

    if (showSavingsCalc) {
        SavingsCalculatorDialog(
            onDismiss = { showSavingsCalc = false },
            onSaveAsGoal = { target, saved, months ->
                onCreateFinanceGoal(
                    Goal(
                        title = "Save ${DateUtils.formatCurrency(target, lang.code)}",
                        description = "Target reached in $months months by saving ${DateUtils.formatCurrency((target - saved).coerceAtLeast(0.0) / months, lang.code)}/month.",
                        category = "Finance",
                        priority = GoalPriority.HIGH.name,
                        status = GoalStatus.IN_PROGRESS.name,
                        startDate = DateUtils.todayIso(),
                        deadline = DateUtils.offsetDaysIso(months * 30),
                        targetValue = target,
                        currentValue = saved,
                        unit = "USD",
                        smartSpecific = "Reach ${DateUtils.formatCurrency(target, lang.code)} savings",
                        smartMeasurable = "Monthly deposit tracking",
                        smartAchievable = "Consistent savings schedule",
                        smartRelevant = "Long-term financial security",
                        smartTimeBound = "$months months",
                    )
                )
                showSavingsCalc = false
            },
        )
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun AddTaskSheet(
    defaultDate: String,
    goals: List<Goal>,
    onDismiss: () -> Unit,
    onSave: (PlannerTask) -> Unit,
) {
    val s = LocalAppStrings.current
    var title by remember { mutableStateOf("") }
    var description by remember { mutableStateOf("") }
    var date by remember { mutableStateOf(defaultDate) }
    var startTime by remember { mutableStateOf("09:00") }
    var endTime by remember { mutableStateOf("10:00") }
    var priority by remember { mutableStateOf("MEDIUM") }
    var recurring by remember { mutableStateOf("NONE") }
    var linkedGoalId by remember { mutableStateOf("") }

    ModalBottomSheet(onDismissRequest = onDismiss, sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 20.dp, vertical = 8.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Text(s.newTask, style = MaterialTheme.typography.headlineSmall)
            OutlinedTextField(title, { title = it }, label = { Text(s.taskTitle) }, singleLine = true, modifier = Modifier.fillMaxWidth().testTag("task_title_input"))
            OutlinedTextField(description, { description = it }, label = { Text(s.description) }, modifier = Modifier.fillMaxWidth())
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                OutlinedTextField(startTime, { startTime = it }, label = { Text(s.startTime) }, modifier = Modifier.weight(1f), singleLine = true)
                OutlinedTextField(endTime, { endTime = it }, label = { Text(s.endTime) }, modifier = Modifier.weight(1f), singleLine = true)
            }
            OutlinedTextField(date, { date = it }, label = { Text(s.deadline.replace("Deadline", "Date")) }, modifier = Modifier.fillMaxWidth(), singleLine = true)

            Text(s.priority, style = MaterialTheme.typography.labelLarge)
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                GoalPriority.entries.forEach { p ->
                    FilterChip(selected = priority == p.name, onClick = { priority = p.name }, label = { Text(p.name.lowercase().replaceFirstChar { it.uppercase() }) })
                }
            }
            Text(s.recurring, style = MaterialTheme.typography.labelLarge)
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                TaskRecurring.entries.forEach { r ->
                    FilterChip(
                        selected = recurring == r.name,
                        onClick = { recurring = r.name },
                        label = {
                            Text(
                                when (r) {
                                    TaskRecurring.NONE -> s.recurringNone
                                    TaskRecurring.DAILY -> s.recurringDaily
                                    TaskRecurring.WEEKLY -> s.recurringWeekly
                                }
                            )
                        },
                    )
                }
            }
            if (goals.isNotEmpty()) {
                Text(s.linkToGoal, style = MaterialTheme.typography.labelLarge)
                Row(modifier = Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    FilterChip(selected = linkedGoalId.isBlank(), onClick = { linkedGoalId = "" }, label = { Text(s.noGoalLinked) })
                    goals.take(10).forEach { g ->
                        FilterChip(selected = linkedGoalId == g.id, onClick = { linkedGoalId = g.id }, label = { Text(g.title.take(18)) })
                    }
                }
            }
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.fillMaxWidth()) {
                OutlinedButton(onClick = onDismiss, modifier = Modifier.weight(1f).height(50.dp)) { Text(s.cancel) }
                Button(
                    onClick = {
                        if (title.isNotBlank()) {
                            onSave(
                                PlannerTask(
                                    title = title.trim(),
                                    description = description.trim(),
                                    date = date.trim().ifBlank { defaultDate },
                                    startTime = startTime.trim(),
                                    endTime = endTime.trim(),
                                    priority = priority,
                                    recurring = recurring,
                                    goalId = linkedGoalId,
                                )
                            )
                        }
                    },
                    modifier = Modifier.weight(1f).height(50.dp).testTag("save_task_button"),
                ) { Text(s.save) }
            }
            Spacer(Modifier.height(24.dp))
        }
    }
}

@Composable
private fun PomodoroTimerDialog(onDismiss: () -> Unit) {
    val s = LocalAppStrings.current
    var isBreak by remember { mutableStateOf(false) }
    var workMinutes by remember { mutableIntStateOf(25) }
    var breakMinutes by remember { mutableIntStateOf(5) }
    var totalSeconds by remember { mutableIntStateOf(25 * 60) }
    var secondsLeft by remember { mutableIntStateOf(25 * 60) }
    var running by remember { mutableStateOf(false) }

    LaunchedEffect(running, secondsLeft) {
        if (running && secondsLeft > 0) {
            delay(1000L)
            secondsLeft--
        } else if (running && secondsLeft == 0) {
            running = false
            isBreak = !isBreak
            totalSeconds = (if (isBreak) breakMinutes else workMinutes) * 60
            secondsLeft = totalSeconds
        }
    }

    val mm = secondsLeft / 60
    val ss = secondsLeft % 60
    val formatted = String.format(Locale.US, "%02d:%02d", mm, ss)

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(s.focusTimer) },
        text = {
            Column(
                modifier = Modifier.fillMaxWidth(),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(14.dp),
            ) {
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    FilterChip(
                        selected = !isBreak,
                        onClick = {
                            running = false; isBreak = false
                            totalSeconds = workMinutes * 60; secondsLeft = totalSeconds
                        },
                        label = { Text("${s.focusWork} (${workMinutes}m)") },
                    )
                    FilterChip(
                        selected = isBreak,
                        onClick = {
                            running = false; isBreak = true
                            totalSeconds = breakMinutes * 60; secondsLeft = totalSeconds
                        },
                        label = { Text("${s.focusBreak} (${breakMinutes}m)") },
                    )
                }
                CircularProgressRing(
                    progress = if (totalSeconds > 0) secondsLeft.toFloat() / totalSeconds else 0f,
                    size = 148.dp,
                    strokeWidth = 10.dp,
                    activeColor = if (isBreak) EmeraldSuccess else VividPurple,
                    centerText = formatted,
                )
                Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    Button(onClick = { running = !running }) {
                        Icon(if (running) Icons.Filled.Pause else Icons.Filled.PlayArrow, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(4.dp))
                        Text(if (running) s.pauseTimer else s.startTimer)
                    }
                    OutlinedButton(onClick = {
                        running = false
                        totalSeconds = (if (isBreak) breakMinutes else workMinutes) * 60
                        secondsLeft = totalSeconds
                    }) {
                        Icon(Icons.Filled.Refresh, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(4.dp))
                        Text(s.resetTimer)
                    }
                }
            }
        },
        confirmButton = { TextButton(onClick = onDismiss) { Text("Close") } },
    )
}

@Composable
private fun SavingsCalculatorDialog(
    onDismiss: () -> Unit,
    onSaveAsGoal: (target: Double, saved: Double, months: Int) -> Unit,
) {
    val s = LocalAppStrings.current
    val lang = LocalAppLanguage.current
    var targetStr by remember { mutableStateOf("6000") }
    var savedStr by remember { mutableStateOf("1000") }
    var monthsStr by remember { mutableStateOf("10") }

    val target = targetStr.toDoubleOrNull()?.coerceAtLeast(0.0) ?: 0.0
    val saved = savedStr.toDoubleOrNull()?.coerceAtLeast(0.0) ?: 0.0
    val months = monthsStr.toIntOrNull()?.coerceIn(1, 360) ?: 1
    val remaining = (target - saved).coerceAtLeast(0.0)
    val perMonth = remaining / months
    val perWeek = perMonth / 4.33

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(s.financialCalculator) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                OutlinedTextField(targetStr, { targetStr = it.filter { c -> c.isDigit() || c == '.' } }, label = { Text(s.savingsTarget) }, keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal), singleLine = true)
                OutlinedTextField(savedStr, { savedStr = it.filter { c -> c.isDigit() || c == '.' } }, label = { Text(s.alreadySaved) }, keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal), singleLine = true)
                OutlinedTextField(monthsStr, { monthsStr = it.filter { c -> c.isDigit() } }, label = { Text(s.monthsRemaining) }, keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number), singleLine = true)

                Surface(shape = RoundedCornerShape(14.dp), color = MaterialTheme.colorScheme.secondaryContainer) {
                    Column(modifier = Modifier.fillMaxWidth().padding(14.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        Text("${s.requiredMonthly}: ${DateUtils.formatCurrency(perMonth, lang.code)}", style = MaterialTheme.typography.titleMedium.copy(fontFamily = MonoFontFamily, fontWeight = FontWeight.Bold), color = EmeraldSuccess)
                        Text("${s.requiredWeekly}: ${DateUtils.formatCurrency(perWeek, lang.code)}", style = MaterialTheme.typography.bodySmall.copy(fontFamily = MonoFontFamily))
                    }
                }
            }
        },
        confirmButton = {
            Button(onClick = { if (target > 0) onSaveAsGoal(target, saved, months) }) {
                Text(s.createSavingsGoal)
            }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text(s.cancel) } },
    )
}
