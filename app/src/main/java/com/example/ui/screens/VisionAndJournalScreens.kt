package com.example.ui.screens

import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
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
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.AddPhotoAlternate
import androidx.compose.material.icons.filled.AutoStories
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.PhotoLibrary
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import coil.compose.AsyncImage
import com.example.R
import com.example.core.DateUtils
import com.example.data.DEFAULT_CATEGORIES
import com.example.data.JournalEntry
import com.example.data.VisionItem
import com.example.i18n.LocalAppLanguage
import com.example.i18n.LocalAppStrings
import com.example.i18n.localizeCategory
import com.example.ui.components.BundledImage
import com.example.ui.components.EmptyStateCard
import com.example.ui.components.SectionCard
import com.example.ui.theme.MonoFontFamily
import com.example.ui.theme.RoseDanger

@Composable
fun VisionBoardScreen(
    items: List<VisionItem>,
    onSaveItem: (VisionItem) -> Unit,
    onDeleteItem: (String) -> Unit,
) {
    val s = LocalAppStrings.current
    val lang = LocalAppLanguage.current
    var showAdd by remember { mutableStateOf(false) }

    Scaffold(
        floatingActionButton = {
            FloatingActionButton(
                onClick = { showAdd = true },
                containerColor = MaterialTheme.colorScheme.primary,
                modifier = Modifier.testTag("add_vision_fab"),
            ) {
                Icon(Icons.Filled.Add, contentDescription = s.addVision)
            }
        }
    ) { innerPad ->
        LazyColumn(
            modifier = Modifier.fillMaxSize().padding(bottom = innerPad.calculateBottomPadding()),
            contentPadding = PaddingValues(horizontal = 16.dp, vertical = 12.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            item { Text(s.navVisionBoard, style = MaterialTheme.typography.headlineMedium) }

            if (items.isEmpty()) {
                item {
                    SectionCard {
                        Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                            BundledImage(
                                drawableRes = R.drawable.img_vision_summit_1798823951711,
                                contentDescription = "Vision summit artwork",
                                modifier = Modifier.fillMaxWidth().aspectRatio(4f / 3f),
                            )
                            Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                Text(s.noVisionYet, style = MaterialTheme.typography.titleMedium)
                                Button(onClick = { showAdd = true }) {
                                    Icon(Icons.Filled.AddPhotoAlternate, contentDescription = null, modifier = Modifier.size(18.dp))
                                    Spacer(Modifier.width(6.dp))
                                    Text(s.addVision)
                                }
                            }
                        }
                    }
                }
            } else {
                items(items.chunked(2)) { pair ->
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                        pair.forEach { item ->
                            SectionCard(modifier = Modifier.weight(1f)) {
                                Column {
                                    if (item.imageUri.isNotBlank() && item.imageUri != "summit") {
                                        AsyncImage(
                                            model = item.imageUri,
                                            contentDescription = item.title,
                                            modifier = Modifier.fillMaxWidth().aspectRatio(4f / 3f),
                                            contentScale = ContentScale.Crop,
                                        )
                                    } else {
                                        BundledImage(
                                            drawableRes = R.drawable.img_vision_summit_1798823951711,
                                            contentDescription = item.title,
                                            modifier = Modifier.fillMaxWidth().aspectRatio(4f / 3f),
                                        )
                                    }
                                    Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.SpaceBetween, modifier = Modifier.fillMaxWidth()) {
                                            Text(item.title, style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold), modifier = Modifier.weight(1f), maxLines = 1)
                                            IconButton(onClick = { onDeleteItem(item.id) }) {
                                                Icon(Icons.Filled.Delete, contentDescription = s.delete, tint = RoseDanger, modifier = Modifier.size(18.dp))
                                            }
                                        }
                                        if (item.caption.isNotBlank()) {
                                            Text(item.caption, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant, maxLines = 2)
                                        }
                                        Text(localizeCategory(item.category, lang), style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.primary)
                                    }
                                }
                            }
                        }
                        if (pair.size == 1) Spacer(Modifier.weight(1f))
                    }
                }
            }
            item { Spacer(Modifier.height(72.dp)) }
        }
    }

    if (showAdd) {
        var title by remember { mutableStateOf("") }
        var caption by remember { mutableStateOf("") }
        var category by remember { mutableStateOf("Travel") }
        var imageUri by remember { mutableStateOf("summit") }

        val picker = rememberLauncherForActivityResult(ActivityResultContracts.PickVisualMedia()) { uri: Uri? ->
            if (uri != null) imageUri = uri.toString()
        }

        AlertDialog(
            onDismissRequest = { showAdd = false },
            title = { Text(s.addVision) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    OutlinedButton(
                        onClick = { picker.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)) },
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        Icon(Icons.Filled.PhotoLibrary, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(6.dp))
                        Text(s.chooseImage)
                    }
                    OutlinedTextField(title, { title = it }, label = { Text(s.visionTitle) }, singleLine = true, modifier = Modifier.fillMaxWidth())
                    OutlinedTextField(caption, { caption = it }, label = { Text(s.visionCaption) }, modifier = Modifier.fillMaxWidth())
                    Row(modifier = Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        DEFAULT_CATEGORIES.take(6).forEach { cat ->
                            FilterChip(selected = category == cat.name, onClick = { category = cat.name }, label = { Text(localizeCategory(cat.name, lang)) })
                        }
                    }
                }
            },
            confirmButton = {
                Button(onClick = {
                    if (title.isNotBlank()) {
                        onSaveItem(VisionItem(title = title.trim(), caption = caption.trim(), category = category, imageUri = imageUri))
                        showAdd = false
                    }
                }) { Text(s.save) }
            },
            dismissButton = { TextButton(onClick = { showAdd = false }) { Text(s.cancel) } },
        )
    }
}

@Composable
fun JournalScreen(
    entries: List<JournalEntry>,
    onSaveEntry: (JournalEntry) -> Unit,
    onDeleteEntry: (String) -> Unit,
) {
    val s = LocalAppStrings.current
    val lang = LocalAppLanguage.current
    var showAdd by remember { mutableStateOf(false) }

    Scaffold(
        floatingActionButton = {
            FloatingActionButton(
                onClick = { showAdd = true },
                containerColor = MaterialTheme.colorScheme.primary,
                modifier = Modifier.testTag("add_journal_fab"),
            ) {
                Icon(Icons.Filled.Add, contentDescription = s.newEntry)
            }
        }
    ) { innerPad ->
        LazyColumn(
            modifier = Modifier.fillMaxSize().padding(bottom = innerPad.calculateBottomPadding()),
            contentPadding = PaddingValues(horizontal = 16.dp, vertical = 12.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            item { Text(s.navJournal, style = MaterialTheme.typography.headlineMedium) }

            if (entries.isEmpty()) {
                item {
                    EmptyStateCard(
                        icon = Icons.Filled.AutoStories,
                        title = s.noJournalYet,
                        subtitle = s.entryContent,
                        actionLabel = s.newEntry,
                        onAction = { showAdd = true },
                    )
                }
            } else {
                items(entries.sortedByDescending { it.date }, key = { it.id }) { entry ->
                    SectionCard {
                        Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(entry.title, style = MaterialTheme.typography.titleMedium)
                                    Text(
                                        "${DateUtils.formatReadableDate(entry.date, lang.code)}  •  ${entry.mood}",
                                        style = MaterialTheme.typography.labelSmall.copy(fontFamily = MonoFontFamily),
                                        color = MaterialTheme.colorScheme.primary,
                                    )
                                }
                                IconButton(onClick = { onDeleteEntry(entry.id) }) {
                                    Icon(Icons.Filled.Delete, contentDescription = s.delete, tint = RoseDanger, modifier = Modifier.size(18.dp))
                                }
                            }
                            Text(entry.content, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        }
                    }
                }
            }
            item { Spacer(Modifier.height(72.dp)) }
        }
    }

    if (showAdd) {
        var title by remember { mutableStateOf("") }
        var content by remember { mutableStateOf("") }
        val moods = listOf("Focused", "Grateful", "Energized", "Calm", "Challenged")
        var mood by remember { mutableStateOf(moods.first()) }

        AlertDialog(
            onDismissRequest = { showAdd = false },
            title = { Text(s.newEntry) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    OutlinedTextField(title, { title = it }, label = { Text(s.entryTitle) }, singleLine = true, modifier = Modifier.fillMaxWidth())
                    Row(modifier = Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        moods.forEach { m ->
                            FilterChip(selected = mood == m, onClick = { mood = m }, label = { Text(m) })
                        }
                    }
                    OutlinedTextField(content, { content = it }, label = { Text(s.entryContent) }, minLines = 4, modifier = Modifier.fillMaxWidth())
                }
            },
            confirmButton = {
                Button(onClick = {
                    if (title.isNotBlank() && content.isNotBlank()) {
                        onSaveEntry(JournalEntry(title = title.trim(), content = content.trim(), mood = mood, date = DateUtils.todayIso()))
                        showAdd = false
                    }
                }) { Text(s.save) }
            },
            dismissButton = { TextButton(onClick = { showAdd = false }) { Text(s.cancel) } },
        )
    }
}
