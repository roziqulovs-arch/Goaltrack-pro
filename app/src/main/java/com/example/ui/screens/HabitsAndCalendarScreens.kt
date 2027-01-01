package com.example.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.LocalFireDepartment
import androidx.compose.material.icons.filled.Repeat
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Slider
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.core.DateUtils
import com.example.data.Goal
import com.example.data.Habit
import com.example.data.PlannerTask
import com.example.i18n.LocalAppLanguage
import com.example.i18n.LocalAppStrings
import com.example.ui.components.EmptyStateCard
import com.example.ui.components.Heatmap28Days
import com.example.ui.components.SectionCard
import com.example.ui.theme.AmberWarning
import com.example.ui.theme.EmeraldSuccess
import com.example.ui.theme.MonoFontFamily
import com.example.ui.theme.RoseDanger
import com.example.ui.theme.VividPurple
import com.example.ui.theme.parseColorHex
import kotlin.math.roundToInt

@Composable
fun HabitsScreen(
    habits: List<Habit>,
    onSaveHabit: (Habit) -> Unit,
    onToggleToday: (Habit, String) -> Unit,
    onDeleteHabit: (String) -> Unit,
) {
    val s = LocalAppStrings.current
    val today = remember { DateUtils.todayIso() }
    val last28 = remember { DateUtils.lastNDatesIso(28) }
    var showAdd by remember { mutableStateOf(false) }

    val aggregateHeatmap = remember(habits, last28) {
        last28.associateWith { d -> habits.count { d in it.completedDates } }
    }

    Scaffold(
        floatingActionButton = {
            FloatingActionButton(
                onClick = { showAdd = true },
                containerColor = MaterialTheme.colorScheme.primary,
                modifier = Modifier.testTag("add_habit_fab"),
            ) {
                Icon(Icons.Filled.Add, contentDescription = s.newHabit)
            }
        }
    ) { innerPad ->
        LazyColumn(
            modifier = Modifier.fillMaxSize().padding(bottom = innerPad.calculateBottomPadding()),
            contentPadding = PaddingValues(horizontal = 16.dp, vertical = 12.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            item {
                Text(s.navHabits, style = MaterialTheme.typography.headlineMedium)
            }

            item {
                SectionCard {
                    Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        Text(s.monthlyHeatmap, style = MaterialTheme.typography.titleMedium)
                        Heatmap28Days(
                            dates = last28,
                            countsByDate = aggregateHeatmap,
                            maxCount = habits.size.coerceAtLeast(1),
                            accent = VividPurple,
                        )
                    }
                }
            }

            if (habits.isEmpty()) {
                item {
                    EmptyStateCard(
                        icon = Icons.Filled.Repeat,
                        title = s.noHabitsYet,
                        subtitle = s.noHabitsHint,
                        actionLabel = s.newHabit,
                        onAction = { showAdd = true },
                    )
                }
            } else {
                items(habits, key = { it.id }) { habit ->
                    val doneToday = today in habit.completedDates
                    val accent = parseColorHex(habit.colorHex)
                    val last28Done = last28.count { it in habit.completedDates }
                    val rate = ((last28Done / 28f) * 100f).roundToInt()

                    SectionCard {
                        Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(10.dp),
                            ) {
                                Box(
                                    modifier = Modifier.size(14.dp).clip(CircleShape).background(accent)
                                )
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(habit.title, style = MaterialTheme.typography.titleMedium)
                                    Text(
                                        "${habit.targetDaysPerWeek}d/wk • ${habit.reminderTime}",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    )
                                }
                                IconButton(onClick = { onDeleteHabit(habit.id) }) {
                                    Icon(Icons.Filled.Delete, contentDescription = s.delete, tint = RoseDanger, modifier = Modifier.size(18.dp))
                                }
                            }

                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                Row(horizontalArrangement = Arrangement.spacedBy(14.dp)) {
                                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                                        Icon(Icons.Filled.LocalFireDepartment, contentDescription = null, tint = AmberWarning, modifier = Modifier.size(16.dp))
                                        Text("${habit.currentStreak}d", style = MaterialTheme.typography.labelLarge.copy(fontFamily = MonoFontFamily))
                                    }
                                    Text(
                                        "${s.bestStreak}: ${habit.bestStreak}d",
                                        style = MaterialTheme.typography.labelSmall.copy(fontFamily = MonoFontFamily),
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    )
                                    Text(
                                        "$rate%",
                                        style = MaterialTheme.typography.labelSmall.copy(fontFamily = MonoFontFamily, fontWeight = FontWeight.Bold),
                                        color = EmeraldSuccess,
                                    )
                                }
                                Button(
                                    onClick = { onToggleToday(habit, today) },
                                    colors = ButtonDefaults.buttonColors(
                                        containerColor = if (doneToday) EmeraldSuccess else accent,
                                        contentColor = Color.White,
                                    ),
                                    shape = RoundedCornerShape(12.dp),
                                ) {
                                    Icon(Icons.Filled.CheckCircle, contentDescription = null, modifier = Modifier.size(16.dp))
                                    Spacer(Modifier.width(4.dp))
                                    Text(if (doneToday) s.checkedIn else s.checkInToday)
                                }
                            }

                            // 7-day quick pills
                            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                DateUtils.lastNDatesIso(7).forEach { iso ->
                                    val checked = iso in habit.completedDates
                                    Box(
                                        modifier = Modifier
                                            .weight(1f)
                                            .clip(RoundedCornerShape(8.dp))
                                            .background(if (checked) accent else MaterialTheme.colorScheme.surfaceVariant)
                                            .clickable { onToggleToday(habit, iso) }
                                            .padding(vertical = 8.dp),
                                        contentAlignment = Alignment.Center,
                                    ) {
                                        Text(
                                            text = iso.takeLast(2).trimStart('0'),
                                            style = MaterialTheme.typography.labelSmall.copy(fontFamily = MonoFontFamily),
                                            color = if (checked) Color.White else MaterialTheme.colorScheme.onSurfaceVariant,
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }
            item { Spacer(Modifier.height(72.dp)) }
        }
    }

    if (showAdd) {
        var title by remember { mutableStateOf("") }
        var reminder by remember { mutableStateOf("08:00") }
        var days by remember { mutableFloatStateOf(7f) }
        val colors = listOf("#7C3AED", "#10B981", "#0EA5E9", "#EF4444", "#F97316", "#EC4899")
        var chosenColor by remember { mutableStateOf(colors.first()) }

        AlertDialog(
            onDismissRequest = { showAdd = false },
            title = { Text(s.newHabit) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    OutlinedTextField(title, { title = it }, label = { Text(s.habitTitle) }, singleLine = true, modifier = Modifier.fillMaxWidth().testTag("habit_title_input"))
                    OutlinedTextField(reminder, { reminder = it }, label = { Text(s.reminderTime) }, singleLine = true, modifier = Modifier.fillMaxWidth())
                    Text("${s.daysPerWeek}: ${days.toInt()}", style = MaterialTheme.typography.labelLarge)
                    Slider(days, { days = it }, valueRange = 1f..7f, steps = 5)
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        colors.forEach { hex ->
                            Box(
                                modifier = Modifier
                                    .size(32.dp)
                                    .clip(CircleShape)
                                    .background(parseColorHex(hex))
                                    .border(if (chosenColor == hex) 2.dp else 0.dp, MaterialTheme.colorScheme.onSurface, CircleShape)
                                    .clickable { chosenColor = hex },
                            )
                        }
                    }
                }
            },
            confirmButton = {
                Button(onClick = {
                    if (title.isNotBlank()) {
                        onSaveHabit(
                            Habit(
                                title = title.trim(),
                                targetDaysPerWeek = days.toLong(),
                                reminderTime = reminder.trim(),
                                colorHex = chosenColor,
                            )
                        )
                        showAdd = false
                    }
                }) { Text(s.save) }
            },
            dismissButton = { TextButton(onClick = { showAdd = false }) { Text(s.cancel) } },
        )
    }
}

@Composable
fun CalendarScreen(
    goals: List<Goal>,
    tasks: List<PlannerTask>,
    habits: List<Habit>,
) {
    val s = LocalAppStrings.current
    val lang = LocalAppLanguage.current
    val today = remember { DateUtils.todayIso() }
    var selectedDate by remember { mutableStateOf(today) }
    var viewMode by remember { mutableStateOf("MONTHLY") }

    val monthDates = remember { DateUtils.currentMonthDates() }
    val weekDates = remember(selectedDate) { DateUtils.weekDatesIso(selectedDate) }

    val dayDeadlines = remember(goals, selectedDate) { goals.filter { it.deadline == selectedDate } }
    val dayTasks = remember(tasks, selectedDate) { tasks.filter { it.date == selectedDate } }
    val dayHabits = remember(habits, selectedDate) { habits.filter { selectedDate in it.completedDates || it.reminderTime.isNotBlank() } }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 12.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        item {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text(s.navCalendar, style = MaterialTheme.typography.headlineMedium)
                Text(
                    DateUtils.formatMonthYear(selectedDate, lang.code),
                    style = MaterialTheme.typography.titleMedium,
                    color = MaterialTheme.colorScheme.primary,
                )
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    listOf("DAILY" to s.dailyView, "WEEKLY" to s.weeklyView, "MONTHLY" to s.monthlyView).forEach { (key, label) ->
                        FilterChip(selected = viewMode == key, onClick = { viewMode = key }, label = { Text(label) })
                    }
                }
            }
        }

        if (viewMode != "DAILY") {
            item {
                val datesToShow = if (viewMode == "WEEKLY") weekDates else monthDates
                SectionCard {
                    Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        datesToShow.chunked(7).forEach { row ->
                            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                row.forEach { iso ->
                                    val isSelected = iso == selectedDate
                                    val isToday = iso == today
                                    val hasDeadline = goals.any { it.deadline == iso }
                                    val hasTask = tasks.any { it.date == iso }
                                    Box(
                                        modifier = Modifier
                                            .weight(1f)
                                            .aspectRatio(1f)
                                            .clip(RoundedCornerShape(10.dp))
                                            .background(
                                                when {
                                                    isSelected -> MaterialTheme.colorScheme.primary
                                                    isToday -> MaterialTheme.colorScheme.primaryContainer
                                                    else -> MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f)
                                                }
                                            )
                                            .clickable { selectedDate = iso },
                                        contentAlignment = Alignment.Center,
                                    ) {
                                        Column(horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(2.dp)) {
                                            Text(
                                                text = DateUtils.formatDayNumber(iso),
                                                style = MaterialTheme.typography.labelMedium.copy(fontFamily = MonoFontFamily),
                                                color = if (isSelected) MaterialTheme.colorScheme.onPrimary else MaterialTheme.colorScheme.onSurface,
                                            )
                                            Row(horizontalArrangement = Arrangement.spacedBy(3.dp)) {
                                                if (hasDeadline) Box(Modifier.size(5.dp).clip(CircleShape).background(RoseDanger))
                                                if (hasTask) Box(Modifier.size(5.dp).clip(CircleShape).background(if (isSelected) Color.White else VividPurple))
                                            }
                                        }
                                    }
                                }
                                repeat(7 - row.size) { Spacer(Modifier.weight(1f)) }
                            }
                        }
                    }
                }
            }
        }

        item {
            SectionCard {
                Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text(DateUtils.formatReadableDate(selectedDate, lang.code), style = MaterialTheme.typography.titleMedium)
                    if (dayDeadlines.isEmpty() && dayTasks.isEmpty() && dayHabits.isEmpty()) {
                        Text(s.nothingScheduled, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                    if (dayDeadlines.isNotEmpty()) {
                        Text(s.deadlinesOnDate, style = MaterialTheme.typography.labelLarge, color = RoseDanger)
                        dayDeadlines.forEach { g ->
                            Text("• ${g.title} (${g.progressPercent}%)", style = MaterialTheme.typography.bodyMedium)
                        }
                    }
                    if (dayTasks.isNotEmpty()) {
                        Text(s.tasksOnDate, style = MaterialTheme.typography.labelLarge, color = VividPurple)
                        dayTasks.forEach { t ->
                            Text("${if (t.done) "✓" else "○"} ${t.title} ${t.startTime}", style = MaterialTheme.typography.bodyMedium)
                        }
                    }
                    if (dayHabits.isNotEmpty()) {
                        Text(s.habitsOnDate, style = MaterialTheme.typography.labelLarge, color = EmeraldSuccess)
                        dayHabits.forEach { h ->
                            Text("${if (selectedDate in h.completedDates) "✓" else "○"} ${h.title} (${h.reminderTime})", style = MaterialTheme.typography.bodyMedium)
                        }
                    }
                }
            }
        }
        item { Spacer(Modifier.height(16.dp)) }
    }
}
