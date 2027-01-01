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
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Archive
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.ContentCopy
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.Flag
import androidx.compose.material.icons.filled.Pause
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.RadioButtonUnchecked
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Share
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
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.core.DateUtils
import com.example.data.DEFAULT_CATEGORIES
import com.example.data.GOAL_TEMPLATES
import com.example.data.Goal
import com.example.data.GoalCategory
import com.example.data.GoalPriority
import com.example.data.GoalStatus
import com.example.data.calculateSmartScore
import com.example.data.categoryColorHex
import com.example.i18n.LocalAppLanguage
import com.example.i18n.LocalAppStrings
import com.example.i18n.localizeCategory
import com.example.ui.components.EmptyStateCard
import com.example.ui.components.PriorityPill
import com.example.ui.components.SectionCard
import com.example.ui.components.StatusPill
import com.example.ui.theme.AmberWarning
import com.example.ui.theme.EmeraldSuccess
import com.example.ui.theme.MonoFontFamily
import com.example.ui.theme.RoseDanger
import com.example.ui.theme.VividPurple
import com.example.ui.theme.parseColorHex

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun GoalsScreen(
    goals: List<Goal>,
    customCategories: List<GoalCategory>,
    openCreateInitially: Boolean = false,
    onCreateDialogConsumed: () -> Unit = {},
    onSaveGoal: (Goal) -> Unit,
    onDuplicateGoal: (Goal) -> Unit,
    onDeleteGoal: (String) -> Unit,
    onShareGoal: (Goal, (String) -> Unit) -> Unit,
    onAddCategory: (String, String) -> Unit,
) {
    val s = LocalAppStrings.current
    val lang = LocalAppLanguage.current
    val clipboard = LocalClipboardManager.current

    var searchQuery by remember { mutableStateOf("") }
    var statusFilter by remember { mutableStateOf("ALL") }
    var sortMode by remember { mutableStateOf("PRIORITY") }
    var editingGoal by remember { mutableStateOf<Goal?>(if (openCreateInitially) Goal(deadline = DateUtils.offsetDaysIso(60)) else null) }
    var showTemplates by remember { mutableStateOf(false) }
    var showAddCategory by remember { mutableStateOf(false) }
    var shareInfo by remember { mutableStateOf<String?>(null) }

    if (openCreateInitially) {
        onCreateDialogConsumed()
    }

    val allCategoryNames = remember(customCategories) {
        (DEFAULT_CATEGORIES.map { it.name } + customCategories.map { it.name }).distinct()
    }

    val filteredGoals = remember(goals, searchQuery, statusFilter, sortMode) {
        goals
            .filter { g ->
                val matchesSearch = searchQuery.isBlank() ||
                    g.title.contains(searchQuery, true) ||
                    g.description.contains(searchQuery, true) ||
                    g.category.contains(searchQuery, true)
                val matchesStatus = when (statusFilter) {
                    "ALL" -> g.status != GoalStatus.ARCHIVED.name
                    else -> g.status == statusFilter
                }
                matchesSearch && matchesStatus
            }
            .let { list ->
                when (sortMode) {
                    "DEADLINE" -> list.sortedBy { it.deadline.ifBlank { "9999-12-31" } }
                    "PROGRESS" -> list.sortedByDescending { it.progressPercent }
                    else -> list.sortedByDescending { GoalPriority.safeParse(it.priority).rank }
                }
            }
    }

    Scaffold(
        floatingActionButton = {
            FloatingActionButton(
                onClick = { editingGoal = Goal(startDate = DateUtils.todayIso(), deadline = DateUtils.offsetDaysIso(60)) },
                containerColor = MaterialTheme.colorScheme.primary,
                modifier = Modifier.testTag("add_goal_fab"),
            ) {
                Icon(Icons.Filled.Add, contentDescription = s.newGoal)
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
                        Text(s.navGoals, style = MaterialTheme.typography.headlineMedium)
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            OutlinedButton(onClick = { showTemplates = true }, contentPadding = PaddingValues(horizontal = 12.dp, vertical = 8.dp)) {
                                Icon(Icons.Filled.AutoAwesome, contentDescription = null, modifier = Modifier.size(16.dp))
                                Spacer(Modifier.width(4.dp))
                                Text(s.templates)
                            }
                            OutlinedButton(onClick = { showAddCategory = true }, contentPadding = PaddingValues(horizontal = 12.dp, vertical = 8.dp)) {
                                Text("+ ${s.category}")
                            }
                        }
                    }

                    OutlinedTextField(
                        value = searchQuery,
                        onValueChange = { searchQuery = it },
                        leadingIcon = { Icon(Icons.Filled.Search, contentDescription = null) },
                        placeholder = { Text(s.searchGoals) },
                        singleLine = true,
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier.fillMaxWidth().testTag("search_goals_input"),
                    )

                    Row(
                        modifier = Modifier.horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        listOf(
                            "ALL" to s.all,
                            "IN_PROGRESS" to s.statusInProgress,
                            "NOT_STARTED" to s.statusNotStarted,
                            "COMPLETED" to s.statusCompleted,
                            "PAUSED" to s.statusPaused,
                            "OVERDUE" to s.statusOverdue,
                            "ARCHIVED" to s.statusArchived,
                        ).forEach { (key, label) ->
                            FilterChip(
                                selected = statusFilter == key,
                                onClick = { statusFilter = key },
                                label = { Text(label) },
                            )
                        }
                    }

                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                        Text("${s.sortBy}:", style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        listOf("PRIORITY" to s.sortPriority, "DEADLINE" to s.sortDeadline, "PROGRESS" to s.sortProgress).forEach { (key, label) ->
                            FilterChip(
                                selected = sortMode == key,
                                onClick = { sortMode = key },
                                label = { Text(label) },
                            )
                        }
                    }
                }
            }

            if (filteredGoals.isEmpty()) {
                item {
                    EmptyStateCard(
                        icon = Icons.Filled.Flag,
                        title = s.noGoalsYet,
                        subtitle = s.noGoalsHint,
                        actionLabel = s.newGoal,
                        onAction = { editingGoal = Goal(startDate = DateUtils.todayIso(), deadline = DateUtils.offsetDaysIso(60)) },
                    )
                }
            } else {
                items(filteredGoals, key = { it.id }) { goal ->
                    val accent = parseColorHex(categoryColorHex(goal.category, customCategories))
                    val effectiveStatus = if (goal.status != GoalStatus.COMPLETED.name && goal.status != GoalStatus.ARCHIVED.name && DateUtils.isOverdue(goal.deadline)) {
                        GoalStatus.OVERDUE.name
                    } else goal.status

                    SectionCard {
                        Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(10.dp),
                            ) {
                                Box(
                                    modifier = Modifier
                                        .size(12.dp)
                                        .clip(CircleShape)
                                        .background(accent)
                                )
                                Text(
                                    text = localizeCategory(goal.category, lang),
                                    style = MaterialTheme.typography.labelMedium,
                                    color = accent,
                                    modifier = Modifier.weight(1f),
                                )
                                PriorityPill(goal.priority)
                                StatusPill(effectiveStatus)
                            }

                            Text(goal.title, style = MaterialTheme.typography.titleMedium)
                            if (goal.description.isNotBlank()) {
                                Text(
                                    text = goal.description,
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    maxLines = 2,
                                    overflow = TextOverflow.Ellipsis,
                                )
                            }

                            Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                ) {
                                    Text(
                                        text = "${goal.currentValue.toInt()} / ${goal.targetValue.toInt()} ${goal.unit}",
                                        style = MaterialTheme.typography.labelSmall.copy(fontFamily = MonoFontFamily),
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    )
                                    Text(
                                        text = "${goal.progressPercent}%  •  SMART ${goal.smartScore}%",
                                        style = MaterialTheme.typography.labelSmall.copy(fontFamily = MonoFontFamily, fontWeight = FontWeight.Bold),
                                        color = if (goal.smartScore >= 80) EmeraldSuccess else MaterialTheme.colorScheme.primary,
                                    )
                                }
                                LinearProgressIndicator(
                                    progress = { goal.progressPercent / 100f },
                                    color = accent,
                                    modifier = Modifier.fillMaxWidth().height(8.dp).clip(RoundedCornerShape(4.dp)),
                                )
                            }

                            if (goal.deadline.isNotBlank()) {
                                val days = DateUtils.daysBetween(DateUtils.todayIso(), goal.deadline)
                                Text(
                                    text = "${DateUtils.formatReadableDate(goal.deadline, lang.code)}  •  " +
                                        if (days < 0) "${s.overdueBy} ${-days}d" else "$days ${s.daysLeft}",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = if (days < 0 && goal.status != GoalStatus.COMPLETED.name) RoseDanger else MaterialTheme.colorScheme.onSurfaceVariant,
                                )
                            }

                            // Interactive milestones preview
                            if (goal.milestones.isNotEmpty()) {
                                Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                    goal.milestones.take(4).forEach { ms ->
                                        val done = ms in goal.completedMilestones
                                        Row(
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .clickable {
                                                    val updated = if (done) goal.completedMilestones - ms else goal.completedMilestones + ms
                                                    onSaveGoal(goal.copy(completedMilestones = updated))
                                                }
                                                .padding(vertical = 4.dp),
                                        ) {
                                            Icon(
                                                if (done) Icons.Filled.CheckCircle else Icons.Filled.RadioButtonUnchecked,
                                                contentDescription = ms,
                                                tint = if (done) EmeraldSuccess else MaterialTheme.colorScheme.onSurfaceVariant,
                                                modifier = Modifier.size(18.dp),
                                            )
                                            Text(
                                                text = ms,
                                                style = MaterialTheme.typography.bodySmall,
                                                textDecoration = if (done) TextDecoration.LineThrough else null,
                                                color = if (done) MaterialTheme.colorScheme.onSurfaceVariant else MaterialTheme.colorScheme.onSurface,
                                            )
                                        }
                                    }
                                }
                            }

                            // Action bar (unsized IconButtons for >= 48dp touch targets)
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                            ) {
                                IconButton(onClick = { editingGoal = goal }) {
                                    Icon(Icons.Filled.Edit, contentDescription = s.edit, modifier = Modifier.size(20.dp))
                                }
                                IconButton(
                                    onClick = {
                                        val next = if (goal.status == GoalStatus.PAUSED.name) GoalStatus.IN_PROGRESS.name else GoalStatus.PAUSED.name
                                        onSaveGoal(goal.copy(status = next))
                                    }
                                ) {
                                    Icon(
                                        if (goal.status == GoalStatus.PAUSED.name) Icons.Filled.PlayArrow else Icons.Filled.Pause,
                                        contentDescription = if (goal.status == GoalStatus.PAUSED.name) s.resume else s.pause,
                                        tint = AmberWarning,
                                        modifier = Modifier.size(20.dp),
                                    )
                                }
                                IconButton(
                                    onClick = {
                                        onSaveGoal(goal.copy(status = GoalStatus.COMPLETED.name, currentValue = goal.targetValue))
                                    }
                                ) {
                                    Icon(Icons.Filled.CheckCircle, contentDescription = s.complete, tint = EmeraldSuccess, modifier = Modifier.size(20.dp))
                                }
                                IconButton(onClick = { onDuplicateGoal(goal) }) {
                                    Icon(Icons.Filled.ContentCopy, contentDescription = s.duplicate, modifier = Modifier.size(18.dp))
                                }
                                IconButton(
                                    onClick = {
                                        onShareGoal(goal) { code ->
                                            clipboard.setText(AnnotatedString(code))
                                            shareInfo = code
                                        }
                                    }
                                ) {
                                    Icon(Icons.Filled.Share, contentDescription = s.shareGoal, tint = VividPurple, modifier = Modifier.size(18.dp))
                                }
                                IconButton(onClick = { onSaveGoal(goal.copy(status = GoalStatus.ARCHIVED.name)) }) {
                                    Icon(Icons.Filled.Archive, contentDescription = s.archive, modifier = Modifier.size(18.dp))
                                }
                                IconButton(onClick = { onDeleteGoal(goal.id) }) {
                                    Icon(Icons.Filled.Delete, contentDescription = s.delete, tint = RoseDanger, modifier = Modifier.size(18.dp))
                                }
                            }
                        }
                    }
                }
            }
            item { Spacer(Modifier.height(72.dp)) }
        }
    }

    editingGoal?.let { initial ->
        GoalEditorSheet(
            initialGoal = initial,
            categoryNames = allCategoryNames,
            onDismiss = { editingGoal = null },
            onSave = { updated ->
                onSaveGoal(updated)
                editingGoal = null
            },
        )
    }

    if (showTemplates) {
        AlertDialog(
            onDismissRequest = { showTemplates = false },
            title = { Text(s.templates) },
            text = {
                Column(
                    modifier = Modifier.verticalScroll(rememberScrollState()),
                    verticalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    GOAL_TEMPLATES.forEach { tpl ->
                        Surface(
                            shape = RoundedCornerShape(14.dp),
                            color = MaterialTheme.colorScheme.surfaceVariant,
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable {
                                    onSaveGoal(
                                        Goal(
                                            title = tpl.title,
                                            description = tpl.description,
                                            category = tpl.category,
                                            priority = GoalPriority.HIGH.name,
                                            status = GoalStatus.IN_PROGRESS.name,
                                            startDate = DateUtils.todayIso(),
                                            deadline = DateUtils.offsetDaysIso(tpl.durationDays),
                                            targetValue = tpl.targetValue,
                                            currentValue = 0.0,
                                            unit = tpl.unit,
                                            milestones = tpl.milestones,
                                            smartSpecific = tpl.title,
                                            smartMeasurable = "${tpl.targetValue} ${tpl.unit}",
                                            smartAchievable = "Structured milestone plan",
                                            smartRelevant = tpl.description,
                                            smartTimeBound = "${tpl.durationDays} days",
                                        )
                                    )
                                    showTemplates = false
                                },
                        ) {
                            Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                Text(tpl.title, style = MaterialTheme.typography.titleSmall)
                                Text(
                                    "${localizeCategory(tpl.category, lang)} • ${tpl.durationDays}d",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.primary,
                                )
                                Text(tpl.description, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            }
                        }
                    }
                }
            },
            confirmButton = { TextButton(onClick = { showTemplates = false }) { Text(s.cancel) } },
        )
    }

    if (showAddCategory) {
        var catName by remember { mutableStateOf("") }
        val colors = listOf("#7C3AED", "#10B981", "#0EA5E9", "#EF4444", "#F97316", "#EC4899")
        var chosenColor by remember { mutableStateOf(colors.first()) }
        AlertDialog(
            onDismissRequest = { showAddCategory = false },
            title = { Text(s.customCategory) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    OutlinedTextField(
                        value = catName,
                        onValueChange = { catName = it },
                        label = { Text(s.category) },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth(),
                    )
                    Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        colors.forEach { hex ->
                            Box(
                                modifier = Modifier
                                    .size(34.dp)
                                    .clip(CircleShape)
                                    .background(parseColorHex(hex))
                                    .clickable { chosenColor = hex },
                                contentAlignment = Alignment.Center,
                            ) {
                                if (chosenColor == hex) {
                                    Icon(Icons.Filled.CheckCircle, contentDescription = null, tint = Color.White, modifier = Modifier.size(18.dp))
                                }
                            }
                        }
                    }
                }
            },
            confirmButton = {
                Button(onClick = {
                    if (catName.isNotBlank()) {
                        onAddCategory(catName, chosenColor)
                        showAddCategory = false
                    }
                }) { Text(s.save) }
            },
            dismissButton = { TextButton(onClick = { showAddCategory = false }) { Text(s.cancel) } },
        )
    }

    shareInfo?.let { code ->
        AlertDialog(
            onDismissRequest = { shareInfo = null },
            title = { Text(s.shareGoal) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(s.shareLinkCopied)
                    Surface(shape = RoundedCornerShape(10.dp), color = MaterialTheme.colorScheme.surfaceVariant) {
                        Text(code, style = MaterialTheme.typography.bodySmall.copy(fontFamily = MonoFontFamily), modifier = Modifier.padding(10.dp))
                    }
                }
            },
            confirmButton = { Button(onClick = { shareInfo = null }) { Text("OK") } },
        )
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun GoalEditorSheet(
    initialGoal: Goal,
    categoryNames: List<String>,
    onDismiss: () -> Unit,
    onSave: (Goal) -> Unit,
) {
    val s = LocalAppStrings.current
    val lang = LocalAppLanguage.current
    var title by remember { mutableStateOf(initialGoal.title) }
    var description by remember { mutableStateOf(initialGoal.description) }
    var category by remember { mutableStateOf(initialGoal.category) }
    var priority by remember { mutableStateOf(initialGoal.priority) }
    var status by remember { mutableStateOf(initialGoal.status) }
    var deadline by remember { mutableStateOf(initialGoal.deadline) }
    var targetStr by remember { mutableStateOf(initialGoal.targetValue.toInt().toString()) }
    var currentStr by remember { mutableStateOf(initialGoal.currentValue.toInt().toString()) }
    var unit by remember { mutableStateOf(initialGoal.unit) }
    var notes by remember { mutableStateOf(initialGoal.notes) }
    var specific by remember { mutableStateOf(initialGoal.smartSpecific) }
    var measurable by remember { mutableStateOf(initialGoal.smartMeasurable) }
    var achievable by remember { mutableStateOf(initialGoal.smartAchievable) }
    var relevant by remember { mutableStateOf(initialGoal.smartRelevant) }
    var timeBound by remember { mutableStateOf(initialGoal.smartTimeBound) }
    val milestones = remember { mutableStateListOf(*initialGoal.milestones.toTypedArray()) }
    var newMilestone by remember { mutableStateOf("") }

    val targetVal = targetStr.toDoubleOrNull() ?: 100.0
    val currentVal = currentStr.toDoubleOrNull() ?: 0.0
    val smartScore = calculateSmartScore(title, deadline, targetVal, specific, measurable, achievable, relevant, timeBound)

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true),
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 20.dp, vertical = 8.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Text(if (initialGoal.id.isBlank()) s.newGoal else s.editGoal, style = MaterialTheme.typography.headlineSmall)

            OutlinedTextField(
                value = title,
                onValueChange = { title = it },
                label = { Text(s.goalTitle) },
                singleLine = true,
                modifier = Modifier.fillMaxWidth().testTag("goal_title_input"),
            )
            OutlinedTextField(
                value = description,
                onValueChange = { description = it },
                label = { Text(s.description) },
                modifier = Modifier.fillMaxWidth(),
                minLines = 2,
            )

            Text(s.category, style = MaterialTheme.typography.labelLarge)
            Row(modifier = Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                categoryNames.forEach { cat ->
                    FilterChip(
                        selected = category == cat,
                        onClick = { category = cat },
                        label = { Text(localizeCategory(cat, lang)) },
                    )
                }
            }

            Text(s.priority, style = MaterialTheme.typography.labelLarge)
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                GoalPriority.entries.forEach { p ->
                    FilterChip(
                        selected = priority == p.name,
                        onClick = { priority = p.name },
                        label = {
                            Text(
                                when (p) {
                                    GoalPriority.LOW -> s.priorityLow
                                    GoalPriority.MEDIUM -> s.priorityMedium
                                    GoalPriority.HIGH -> s.priorityHigh
                                    GoalPriority.CRITICAL -> s.priorityCritical
                                }
                            )
                        },
                    )
                }
            }

            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                OutlinedTextField(
                    value = currentStr,
                    onValueChange = { currentStr = it.filter { ch -> ch.isDigit() || ch == '.' } },
                    label = { Text(s.currentValue) },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                    modifier = Modifier.weight(1f),
                )
                OutlinedTextField(
                    value = targetStr,
                    onValueChange = { targetStr = it.filter { ch -> ch.isDigit() || ch == '.' } },
                    label = { Text(s.targetValue) },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                    modifier = Modifier.weight(1f),
                )
                OutlinedTextField(
                    value = unit,
                    onValueChange = { unit = it },
                    label = { Text(s.unit) },
                    modifier = Modifier.weight(0.9f),
                )
            }

            OutlinedTextField(
                value = deadline,
                onValueChange = { deadline = it },
                label = { Text(s.deadline) },
                placeholder = { Text("2027-06-30") },
                singleLine = true,
                modifier = Modifier.fillMaxWidth(),
            )

            // SMART Methodology Evaluator
            Surface(
                shape = RoundedCornerShape(16.dp),
                color = MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.6f),
            ) {
                Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                        Text(s.smartEvaluation, style = MaterialTheme.typography.titleSmall)
                        Text(
                            "${s.smartScoreLabel}: $smartScore%",
                            style = MaterialTheme.typography.labelLarge.copy(fontFamily = MonoFontFamily),
                            color = if (smartScore >= 80) EmeraldSuccess else AmberWarning,
                        )
                    }
                    LinearProgressIndicator(
                        progress = { smartScore / 100f },
                        color = if (smartScore >= 80) EmeraldSuccess else AmberWarning,
                        modifier = Modifier.fillMaxWidth().height(6.dp).clip(RoundedCornerShape(3.dp)),
                    )
                    Text(
                        if (smartScore >= 80) s.smartTipStrong else s.smartTipWeak,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                    OutlinedTextField(specific, { specific = it }, label = { Text(s.smartSpecific) }, modifier = Modifier.fillMaxWidth(), singleLine = true)
                    OutlinedTextField(measurable, { measurable = it }, label = { Text(s.smartMeasurable) }, modifier = Modifier.fillMaxWidth(), singleLine = true)
                    OutlinedTextField(achievable, { achievable = it }, label = { Text(s.smartAchievable) }, modifier = Modifier.fillMaxWidth(), singleLine = true)
                    OutlinedTextField(relevant, { relevant = it }, label = { Text(s.smartRelevant) }, modifier = Modifier.fillMaxWidth(), singleLine = true)
                    OutlinedTextField(timeBound, { timeBound = it }, label = { Text(s.smartTimeBound) }, modifier = Modifier.fillMaxWidth(), singleLine = true)
                }
            }

            // Milestones
            Text(s.milestones, style = MaterialTheme.typography.labelLarge)
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedTextField(
                    value = newMilestone,
                    onValueChange = { newMilestone = it },
                    placeholder = { Text(s.addMilestone) },
                    singleLine = true,
                    modifier = Modifier.weight(1f),
                )
                Button(onClick = {
                    if (newMilestone.isNotBlank()) {
                        milestones.add(newMilestone.trim())
                        newMilestone = ""
                    }
                }) { Text("+") }
            }
            milestones.forEach { ms ->
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.SpaceBetween, modifier = Modifier.fillMaxWidth()) {
                    Text("• $ms", style = MaterialTheme.typography.bodySmall, modifier = Modifier.weight(1f))
                    TextButton(onClick = { milestones.remove(ms) }) { Text(s.delete, color = RoseDanger) }
                }
            }

            OutlinedTextField(
                value = notes,
                onValueChange = { notes = it },
                label = { Text(s.personalNotes) },
                modifier = Modifier.fillMaxWidth(),
                minLines = 2,
            )

            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                OutlinedButton(onClick = onDismiss, modifier = Modifier.weight(1f).height(50.dp)) {
                    Text(s.cancel)
                }
                Button(
                    onClick = {
                        if (title.isNotBlank()) {
                            onSave(
                                initialGoal.copy(
                                    title = title.trim(),
                                    description = description.trim(),
                                    category = category,
                                    priority = priority,
                                    status = status,
                                    deadline = deadline.trim(),
                                    targetValue = targetVal,
                                    currentValue = currentVal,
                                    unit = unit.trim(),
                                    notes = notes.trim(),
                                    smartSpecific = specific.trim(),
                                    smartMeasurable = measurable.trim(),
                                    smartAchievable = achievable.trim(),
                                    smartRelevant = relevant.trim(),
                                    smartTimeBound = timeBound.trim(),
                                    milestones = milestones.toList(),
                                )
                            )
                        }
                    },
                    modifier = Modifier.weight(1f).height(50.dp).testTag("save_goal_button"),
                ) {
                    Text(s.save)
                }
            }
            Spacer(Modifier.height(24.dp))
        }
    }
}
