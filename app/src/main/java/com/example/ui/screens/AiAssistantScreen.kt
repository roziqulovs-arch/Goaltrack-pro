package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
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
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Send
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.DeleteSweep
import androidx.compose.material.icons.filled.ErrorOutline
import androidx.compose.material.icons.filled.RocketLaunch
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.SuggestionChip
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.data.AiMessage
import com.example.data.GeneratedGoalPlan
import com.example.i18n.AppLanguage
import com.example.i18n.LocalAppLanguage
import com.example.i18n.LocalAppStrings
import com.example.i18n.localizeCategory
import com.example.ui.components.SectionCard
import com.example.ui.theme.EmeraldSuccess
import com.example.ui.theme.RoseDanger
import com.example.viewmodel.AiUiState

@Composable
fun AiAssistantScreen(
    messages: List<AiMessage>,
    aiState: AiUiState,
    onSendPrompt: (String, AppLanguage) -> Unit,
    onGeneratePlan: (String, AppLanguage) -> Unit,
    onApplyPlan: (GeneratedGoalPlan, String) -> Unit,
    onDismissPlan: () -> Unit,
    onClearChat: () -> Unit,
) {
    val s = LocalAppStrings.current
    val lang = LocalAppLanguage.current
    var input by remember { mutableStateOf("") }
    var showPlanDialog by remember { mutableStateOf(false) }
    val listState = rememberLazyListState()

    LaunchedEffect(messages.size, aiState) {
        if (messages.isNotEmpty()) {
            listState.animateScrollToItem(messages.lastIndex)
        }
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(horizontal = 16.dp, vertical = 8.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        // Header
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text(s.aiTitle, style = MaterialTheme.typography.headlineSmall)
                Text(s.aiSubtitle, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
            IconButton(onClick = onClearChat) {
                Icon(Icons.Filled.DeleteSweep, contentDescription = s.aiClearChat)
            }
        }

        // Quick action chips + Roadmap Generator CTA
        Row(
            modifier = Modifier.horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            SuggestionChip(
                onClick = { showPlanDialog = true },
                icon = { Icon(Icons.Filled.RocketLaunch, contentDescription = null, modifier = Modifier.size(16.dp), tint = MaterialTheme.colorScheme.primary) },
                label = { Text(s.aiGeneratePlan) },
            )
            listOf(
                s.aiQuickIelts,
                s.aiQuickAnalyze,
                s.aiQuickDaily,
                s.aiQuickWeekly,
                s.aiQuickRecover,
            ).forEach { prompt ->
                SuggestionChip(
                    onClick = { onSendPrompt(prompt, lang) },
                    label = { Text(prompt) },
                )
            }
        }

        // Messages list
        LazyColumn(
            state = listState,
            modifier = Modifier.weight(1f),
            verticalArrangement = Arrangement.spacedBy(10.dp),
            contentPadding = PaddingValues(vertical = 4.dp),
        ) {
            if (messages.isEmpty() && aiState is AiUiState.Idle) {
                item {
                    SectionCard {
                        Column(
                            modifier = Modifier.fillMaxWidth().padding(20.dp),
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(8.dp),
                        ) {
                            Icon(Icons.Filled.AutoAwesome, contentDescription = null, tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(36.dp))
                            Text(s.aiTitle, style = MaterialTheme.typography.titleMedium)
                            Text(
                                s.aiSubtitle,
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                            Button(onClick = { showPlanDialog = true }) {
                                Text(s.aiGeneratePlan)
                            }
                        }
                    }
                }
            }

            items(messages, key = { it.id }) { msg ->
                val isUser = msg.role == "user"
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = if (isUser) Arrangement.End else Arrangement.Start,
                ) {
                    Surface(
                        shape = RoundedCornerShape(
                            topStart = 18.dp,
                            topEnd = 18.dp,
                            bottomStart = if (isUser) 18.dp else 4.dp,
                            bottomEnd = if (isUser) 4.dp else 18.dp,
                        ),
                        color = if (isUser) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.surface,
                        border = if (!isUser) BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant) else null,
                        modifier = Modifier.widthIn(max = 310.dp),
                    ) {
                        Text(
                            text = msg.text,
                            style = MaterialTheme.typography.bodyMedium,
                            color = if (isUser) MaterialTheme.colorScheme.onPrimary else MaterialTheme.colorScheme.onSurface,
                            modifier = Modifier.padding(12.dp),
                        )
                    }
                }
            }

            when (aiState) {
                is AiUiState.Loading -> item {
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.padding(8.dp)) {
                        CircularProgressIndicator(modifier = Modifier.size(18.dp), strokeWidth = 2.dp)
                        Text(s.aiThinking, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                }
                is AiUiState.Streaming -> item {
                    Surface(
                        shape = RoundedCornerShape(18.dp),
                        color = MaterialTheme.colorScheme.surface,
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.4f)),
                        modifier = Modifier.widthIn(max = 310.dp),
                    ) {
                        Text(aiState.partialText, style = MaterialTheme.typography.bodyMedium, modifier = Modifier.padding(12.dp))
                    }
                }
                is AiUiState.PlanReady -> item {
                    val plan = aiState.plan
                    SectionCard {
                        Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                Icon(Icons.Filled.AutoAwesome, contentDescription = null, tint = EmeraldSuccess)
                                Text(plan.goalTitle, style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold))
                            }
                            Text(
                                "${localizeCategory(plan.category, lang)} • ${plan.suggestedDeadlineDays}d",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.primary,
                            )
                            Text(plan.summary, style = MaterialTheme.typography.bodySmall)
                            Text(s.milestones, style = MaterialTheme.typography.labelLarge)
                            plan.milestones.forEach { Text("• $it", style = MaterialTheme.typography.bodySmall) }
                            Text(s.navPlanner, style = MaterialTheme.typography.labelLarge)
                            plan.tasks.forEach { Text("○ $it", style = MaterialTheme.typography.bodySmall) }
                            Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                                OutlinedButton(onClick = onDismissPlan, modifier = Modifier.weight(1f)) { Text(s.cancel) }
                                Button(
                                    onClick = { onApplyPlan(plan, s.aiPlanAdded) },
                                    modifier = Modifier.weight(1.4f),
                                ) {
                                    Icon(Icons.Filled.CheckCircle, contentDescription = null, modifier = Modifier.size(16.dp))
                                    Spacer(Modifier.width(4.dp))
                                    Text(s.aiAddPlanToApp, maxLines = 1)
                                }
                            }
                        }
                    }
                }
                is AiUiState.Error -> item {
                    Surface(
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(14.dp),
                        color = RoseDanger.copy(alpha = 0.12f),
                        border = BorderStroke(1.dp, RoseDanger.copy(alpha = 0.65f)),
                    ) {
                        Column(
                            modifier = Modifier.padding(14.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp),
                        ) {
                            Row(
                                verticalAlignment = Alignment.Top,
                                horizontalArrangement = Arrangement.spacedBy(10.dp),
                            ) {
                                Icon(
                                    imageVector = Icons.Filled.ErrorOutline,
                                    contentDescription = s.errorOccurred,
                                    tint = RoseDanger,
                                    modifier = Modifier.size(20.dp),
                                )
                                Text(
                                    text = aiState.message,
                                    color = MaterialTheme.colorScheme.onSurface,
                                    style = MaterialTheme.typography.bodySmall,
                                    modifier = Modifier.weight(1f),
                                )
                            }
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.End,
                            ) {
                                TextButton(onClick = onDismissPlan) {
                                    Text(s.cancel)
                                }
                            }
                        }
                    }
                }
                AiUiState.Idle -> {}
            }
        }

        // Input Bar
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(bottom = 8.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            OutlinedTextField(
                value = input,
                onValueChange = { input = it },
                placeholder = { Text(s.aiPlaceholder) },
                shape = RoundedCornerShape(16.dp),
                modifier = Modifier.weight(1f).testTag("ai_prompt_input"),
                maxLines = 3,
            )
            Box(
                modifier = Modifier
                    .size(48.dp)
                    .clip(RoundedCornerShape(14.dp))
                    .background(MaterialTheme.colorScheme.primary),
                contentAlignment = Alignment.Center,
            ) {
                IconButton(
                    onClick = {
                        if (input.isNotBlank() && aiState !is AiUiState.Loading) {
                            val prompt = input
                            input = ""
                            onSendPrompt(prompt, lang)
                        }
                    },
                    modifier = Modifier.testTag("ai_send_button"),
                ) {
                    Icon(Icons.AutoMirrored.Filled.Send, contentDescription = s.aiSend, tint = MaterialTheme.colorScheme.onPrimary)
                }
            }
        }
    }

    if (showPlanDialog) {
        var idea by remember { mutableStateOf("") }
        AlertDialog(
            onDismissRequest = { showPlanDialog = false },
            title = { Text(s.aiGeneratePlan) },
            text = {
                OutlinedTextField(
                    value = idea,
                    onValueChange = { idea = it },
                    placeholder = { Text(s.aiGoalInputHint) },
                    modifier = Modifier.fillMaxWidth(),
                    minLines = 2,
                )
            },
            confirmButton = {
                Button(onClick = {
                    if (idea.isNotBlank()) {
                        onGeneratePlan(idea, lang)
                        showPlanDialog = false
                    }
                }) { Text(s.aiGeneratePlan) }
            },
            dismissButton = { TextButton(onClick = { showPlanDialog = false }) { Text(s.cancel) } },
        )
    }
}
