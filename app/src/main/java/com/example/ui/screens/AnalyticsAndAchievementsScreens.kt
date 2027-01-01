package com.example.ui.screens

import android.content.Intent
import androidx.compose.animation.animateColorAsState
import androidx.compose.foundation.background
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
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Download
import androidx.compose.material.icons.filled.EmojiEvents
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.Share
import androidx.compose.material.icons.filled.Star
import androidx.compose.material.icons.filled.Warning
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.core.DateUtils
import com.example.data.ACHIEVEMENT_CATALOG
import com.example.data.Goal
import com.example.data.GoalCategory
import com.example.data.GoalStatus
import com.example.data.Habit
import com.example.data.PlannerTask
import com.example.data.UnlockedAchievement
import com.example.data.UserProfile
import com.example.data.categoryColorHex
import com.example.i18n.AppLanguage
import com.example.i18n.LocalAppLanguage
import com.example.i18n.LocalAppStrings
import com.example.i18n.localizeCategory
import com.example.ui.components.CategoryDonutChart
import com.example.ui.components.CircularProgressRing
import com.example.ui.components.LineTrendChart
import com.example.ui.components.SectionCard
import com.example.ui.components.WeeklyBarChart
import com.example.ui.theme.AmberWarning
import com.example.ui.theme.DeepNavy
import com.example.ui.theme.EmeraldSuccess
import com.example.ui.theme.MonoFontFamily
import com.example.ui.theme.PureWhite
import com.example.ui.theme.RoseDanger
import com.example.ui.theme.RoyalPurple
import com.example.ui.theme.SoftLavender
import com.example.ui.theme.VividPurple
import com.example.ui.theme.parseColorHex
import kotlin.math.roundToInt

@Composable
fun AnalyticsScreen(
    goals: List<Goal>,
    categories: List<GoalCategory>,
    tasks: List<PlannerTask>,
    habits: List<Habit>,
    onBuildCsv: () -> String,
    onBuildJson: () -> String,
) {
    val s = LocalAppStrings.current
    val lang = LocalAppLanguage.current
    val context = LocalContext.current
    var rangeDays by remember { mutableStateOf(30) }

    val activeDates = remember(rangeDays) {
        if (rangeDays >= 999) DateUtils.lastNDatesIso(30) else DateUtils.lastNDatesIso(rangeDays.coerceAtMost(30))
    }
    val nonArchived = remember(goals) { goals.filter { it.status != GoalStatus.ARCHIVED.name } }
    val completionRate = remember(nonArchived) {
        if (nonArchived.isEmpty()) 0 else ((nonArchived.count { it.status == GoalStatus.COMPLETED.name }.toFloat() / nonArchived.size) * 100f).roundToInt()
    }
    val delayedGoals = remember(nonArchived) {
        nonArchived.filter { it.status != GoalStatus.COMPLETED.name && DateUtils.isOverdue(it.deadline) }
    }

    val barDates = remember { DateUtils.lastNDatesIso(7) }
    val barLabels = remember(lang) { barDates.map { DateUtils.formatShortDay(it, lang.code) } }
    val barVals = remember(tasks, habits, barDates) {
        barDates.map { d -> (tasks.count { it.date == d && it.done } + habits.count { d in it.completedDates }).toFloat() }
    }
    val mostProductiveIdx = barVals.indices.maxByOrNull { barVals[it] } ?: 0
    val trendVals = remember(tasks, habits, activeDates) {
        activeDates.map { d -> ((tasks.count { it.date == d && it.done } + habits.count { d in it.completedDates }) * 18f).coerceAtMost(100f) }
    }
    val catSlices = remember(nonArchived, categories, lang) {
        nonArchived.groupBy { it.category }.entries.sortedByDescending { it.value.size }.map { (cat, list) ->
            localizeCategory(cat, lang) to (list.size to parseColorHex(categoryColorHex(cat, categories)))
        }
    }

    fun shareText(title: String, body: String) {
        val intent = Intent(Intent.ACTION_SEND).apply {
            type = "text/plain"
            putExtra(Intent.EXTRA_SUBJECT, title)
            putExtra(Intent.EXTRA_TEXT, body)
        }
        context.startActivity(Intent.createChooser(intent, title))
    }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 12.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        item {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Text(s.navAnalytics, style = MaterialTheme.typography.headlineMedium)
                Row(
                    modifier = Modifier.horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    listOf(
                        7 to s.last7Days,
                        30 to s.last30Days,
                        90 to s.last90Days,
                        180 to s.last6Months,
                        365 to s.lastYear,
                        999 to s.allTime,
                    ).forEach { (days, label) ->
                        FilterChip(selected = rangeDays == days, onClick = { rangeDays = days }, label = { Text(label) })
                    }
                }
                Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    Button(
                        onClick = { shareText("GoalTrack Pro CSV Report", onBuildCsv()) },
                        modifier = Modifier.weight(1f).testTag("export_csv_button"),
                    ) {
                        Icon(Icons.Filled.Download, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(Modifier.width(6.dp))
                        Text(s.exportCsv)
                    }
                    OutlinedButton(
                        onClick = { shareText("GoalTrack Pro JSON Backup", onBuildJson()) },
                        modifier = Modifier.weight(1f),
                    ) {
                        Icon(Icons.Filled.Share, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(Modifier.width(6.dp))
                        Text(s.exportJson)
                    }
                }
            }
        }

        item {
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                SectionCard(modifier = Modifier.weight(1f)) {
                    Column(modifier = Modifier.padding(14.dp), horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        CircularProgressRing(progress = completionRate / 100f, size = 64.dp, strokeWidth = 6.dp, activeColor = EmeraldSuccess, centerText = "$completionRate%")
                        Text(s.completedGoals, style = MaterialTheme.typography.labelMedium)
                    }
                }
                SectionCard(modifier = Modifier.weight(1f)) {
                    Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        Text(s.mostProductiveDay, style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        Text(barLabels.getOrElse(mostProductiveIdx) { "-" }, style = MaterialTheme.typography.headlineSmall, color = MaterialTheme.colorScheme.primary)
                        Text("${barVals.getOrElse(mostProductiveIdx) { 0f }.toInt()} ${s.completedTasks}", style = MaterialTheme.typography.bodySmall)
                    }
                }
            }
        }

        item {
            SectionCard {
                Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(s.weeklyProductivity, style = MaterialTheme.typography.titleMedium)
                    WeeklyBarChart(labels = barLabels, values = barVals, barColor = VividPurple)
                }
            }
        }

        item {
            SectionCard {
                Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(s.monthlyProgress, style = MaterialTheme.typography.titleMedium)
                    LineTrendChart(values = trendVals, lineColor = EmeraldSuccess)
                }
            }
        }

        item {
            SectionCard {
                Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text(s.categoryPerformance, style = MaterialTheme.typography.titleMedium)
                    CategoryDonutChart(slices = catSlices)
                }
            }
        }

        item {
            SectionCard {
                Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        Icon(Icons.Filled.Warning, contentDescription = null, tint = RoseDanger, modifier = Modifier.size(18.dp))
                        Text("${s.delayedGoals} (${delayedGoals.size})", style = MaterialTheme.typography.titleMedium)
                    }
                    if (delayedGoals.isEmpty()) {
                        Text("All active goals are on schedule.", style = MaterialTheme.typography.bodyMedium, color = EmeraldSuccess)
                    } else {
                        delayedGoals.forEach { g ->
                            Text("• ${g.title} — ${g.deadline} (${g.progressPercent}%)", style = MaterialTheme.typography.bodySmall, color = RoseDanger)
                        }
                    }
                }
            }
        }

        item { Spacer(Modifier.height(16.dp)) }
    }
}

@Composable
fun AchievementsScreen(
    profile: UserProfile?,
    unlocked: List<UnlockedAchievement>,
    isEligible: (String) -> Boolean,
    onClaim: (String) -> Unit,
) {
    val s = LocalAppStrings.current
    val lang = LocalAppLanguage.current
    val xp = profile?.xp ?: 0L
    val level = (xp / 250L).toInt() + 1
    val xpInLevel = (xp % 250L).toFloat() / 250f
    val unlockedKeys = remember(unlocked) { unlocked.map { it.badgeKey }.toSet() }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 12.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        item {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(22.dp))
                    .background(Brush.linearGradient(listOf(DeepNavy, RoyalPurple)))
                    .padding(20.dp),
            ) {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Column {
                            Text("${s.level} $level", style = MaterialTheme.typography.headlineMedium, color = PureWhite)
                            Text(s.achievementsSubtitle, style = MaterialTheme.typography.bodySmall, color = SoftLavender)
                        }
                        Surface(shape = RoundedCornerShape(50), color = Color.White.copy(alpha = 0.16f)) {
                            Text(
                                "$xp ${s.xpPoints}",
                                style = MaterialTheme.typography.titleMedium.copy(fontFamily = MonoFontFamily),
                                color = PureWhite,
                                modifier = Modifier.padding(horizontal = 14.dp, vertical = 6.dp),
                            )
                        }
                    }
                    LinearProgressIndicator(
                        progress = { xpInLevel },
                        color = SoftLavender,
                        trackColor = Color.White.copy(alpha = 0.2f),
                        modifier = Modifier.fillMaxWidth().height(8.dp).clip(RoundedCornerShape(4.dp)),
                    )
                    Text(
                        "${xp % 250L} / 250 ${s.xpPoints} → ${s.level} ${level + 1}",
                        style = MaterialTheme.typography.labelSmall.copy(fontFamily = MonoFontFamily),
                        color = SoftLavender,
                    )
                }
            }
        }

        items(ACHIEVEMENT_CATALOG, key = { it.key }) { def ->
            val isClaimed = def.key in unlockedKeys
            val eligible = isEligible(def.key)
            val title = when (lang) {
                AppLanguage.UZ -> def.titleUz
                AppLanguage.RU -> def.titleRu
                else -> def.titleEn
            }
            val desc = when (lang) {
                AppLanguage.UZ -> def.descUz
                AppLanguage.RU -> def.descRu
                else -> def.descEn
            }
            val badgeBg by animateColorAsState(
                targetValue = when {
                    isClaimed -> EmeraldSuccess.copy(alpha = 0.16f)
                    eligible -> AmberWarning.copy(alpha = 0.18f)
                    else -> MaterialTheme.colorScheme.surfaceVariant
                },
                label = "ach_bg",
            )

            SectionCard {
                Row(
                    modifier = Modifier.fillMaxWidth().padding(14.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                ) {
                    Box(
                        modifier = Modifier.size(48.dp).clip(CircleShape).background(badgeBg),
                        contentAlignment = Alignment.Center,
                    ) {
                        Icon(
                            imageVector = if (isClaimed) Icons.Filled.EmojiEvents else if (eligible) Icons.Filled.Star else Icons.Filled.Lock,
                            contentDescription = title,
                            tint = when {
                                isClaimed -> EmeraldSuccess
                                eligible -> AmberWarning
                                else -> MaterialTheme.colorScheme.onSurfaceVariant
                            },
                        )
                    }
                    Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                        Text(title, style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold))
                        Text(desc, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        Text("+${def.xp} ${s.xpPoints}", style = MaterialTheme.typography.labelSmall.copy(fontFamily = MonoFontFamily), color = MaterialTheme.colorScheme.primary)
                    }
                    when {
                        isClaimed -> Text(s.claimed, style = MaterialTheme.typography.labelLarge, color = EmeraldSuccess)
                        eligible -> Button(
                            onClick = { onClaim(def.key) },
                            colors = ButtonDefaults.buttonColors(containerColor = AmberWarning, contentColor = DeepNavy),
                        ) { Text(s.claimReward) }
                        else -> Text(s.locked, style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                }
            }
        }
        item { Spacer(Modifier.height(16.dp)) }
    }
}
