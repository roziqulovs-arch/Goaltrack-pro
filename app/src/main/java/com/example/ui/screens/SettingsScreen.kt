package com.example.ui.screens

import android.content.Intent
import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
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
import androidx.compose.material.icons.automirrored.filled.Logout
import androidx.compose.material.icons.filled.AddAPhoto
import androidx.compose.material.icons.filled.CloudDone
import androidx.compose.material.icons.filled.DeleteForever
import androidx.compose.material.icons.filled.Download
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Switch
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
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import coil.compose.AsyncImage
import com.example.core.DateUtils
import com.example.data.UserProfile
import com.example.i18n.AppLanguage
import com.example.i18n.LocalAppStrings
import com.example.ui.components.LanguagePickerRow
import com.example.ui.components.SectionCard
import com.example.ui.theme.EmeraldSuccess
import com.example.ui.theme.RoseDanger

@Composable
fun SettingsScreen(
    profile: UserProfile?,
    selectedLanguage: AppLanguage,
    themeMode: String,
    onLanguageChange: (AppLanguage) -> Unit,
    onThemeChange: (String) -> Unit,
    onSaveProfile: (name: String, tz: String, photoUrl: String?, notif: Boolean, habitRem: Boolean, deadlineAlert: Boolean, msg: String) -> Unit,
    onBuildCsv: () -> String,
    onBuildJson: () -> String,
    onSignOut: () -> Unit,
    onResetData: () -> Unit,
) {
    val s = LocalAppStrings.current
    val context = LocalContext.current

    var name by remember(profile?.fullName) { mutableStateOf(profile?.fullName.orEmpty()) }
    var timezone by remember(profile?.timezone) { mutableStateOf(profile?.timezone?.ifBlank { DateUtils.defaultTimezone() } ?: DateUtils.defaultTimezone()) }
    var photoUri by remember(profile?.photoUrl) { mutableStateOf(profile?.photoUrl) }
    var notifEnabled by remember(profile?.notificationsEnabled) { mutableStateOf(profile?.notificationsEnabled ?: true) }
    var habitRem by remember(profile?.habitRemindersEnabled) { mutableStateOf(profile?.habitRemindersEnabled ?: true) }
    var deadlineAlert by remember(profile?.deadlineAlertsEnabled) { mutableStateOf(profile?.deadlineAlertsEnabled ?: true) }
    var showResetConfirm by remember { mutableStateOf(false) }

    val picker = rememberLauncherForActivityResult(ActivityResultContracts.PickVisualMedia()) { uri: Uri? ->
        if (uri != null) photoUri = uri.toString()
    }

    fun share(subject: String, text: String) {
        context.startActivity(
            Intent.createChooser(
                Intent(Intent.ACTION_SEND).apply {
                    type = "text/plain"
                    putExtra(Intent.EXTRA_SUBJECT, subject)
                    putExtra(Intent.EXTRA_TEXT, text)
                },
                subject,
            )
        )
    }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 12.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        item { Text(s.navSettings, style = MaterialTheme.typography.headlineMedium) }

        // Profile Card
        item {
            SectionCard {
                Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(14.dp),
                        modifier = Modifier.clickable {
                            picker.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly))
                        },
                    ) {
                        Box(
                            modifier = Modifier.size(64.dp).clip(CircleShape).background(MaterialTheme.colorScheme.primaryContainer),
                            contentAlignment = Alignment.Center,
                        ) {
                            if (!photoUri.isNullOrBlank()) {
                                AsyncImage(
                                    model = photoUri,
                                    contentDescription = "Profile photo",
                                    modifier = Modifier.fillMaxSize(),
                                    contentScale = ContentScale.Crop,
                                )
                            } else {
                                Icon(Icons.Filled.AddAPhoto, contentDescription = s.addPhotoOptional, tint = MaterialTheme.colorScheme.primary)
                            }
                        }
                        Column(modifier = Modifier.weight(1f)) {
                            Text(profile?.fullName?.ifBlank { "GoalTrack User" } ?: "GoalTrack User", style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold))
                            Text(profile?.email.orEmpty(), style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        }
                    }

                    OutlinedTextField(name, { name = it }, label = { Text(s.fullName) }, singleLine = true, modifier = Modifier.fillMaxWidth())
                    OutlinedTextField(timezone, { timezone = it }, label = { Text(s.timezone) }, singleLine = true, modifier = Modifier.fillMaxWidth())
                    Button(
                        onClick = { onSaveProfile(name, timezone, photoUri, notifEnabled, habitRem, deadlineAlert, s.profileUpdated) },
                        modifier = Modifier.fillMaxWidth().testTag("save_profile_button"),
                    ) { Text(s.save) }
                }
            }
        }

        // Language
        item {
            SectionCard {
                Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text(s.preferredLanguage, style = MaterialTheme.typography.titleMedium)
                    LanguagePickerRow(selected = selectedLanguage, onSelect = onLanguageChange)
                }
            }
        }

        // Appearance Theme
        item {
            SectionCard {
                Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text(s.theme, style = MaterialTheme.typography.titleMedium)
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        listOf("system" to s.themeSystem, "light" to s.themeLight, "dark" to s.themeDark).forEach { (key, label) ->
                            FilterChip(selected = themeMode == key, onClick = { onThemeChange(key) }, label = { Text(label) })
                        }
                    }
                }
            }
        }

        // Notifications
        item {
            SectionCard {
                Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text(s.notifSettings, style = MaterialTheme.typography.titleMedium)
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                        Text(s.enableNotifications, style = MaterialTheme.typography.bodyMedium)
                        Switch(checked = notifEnabled, onCheckedChange = { notifEnabled = it })
                    }
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                        Text(s.habitReminders, style = MaterialTheme.typography.bodyMedium)
                        Switch(checked = habitRem, onCheckedChange = { habitRem = it })
                    }
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                        Text(s.deadlineAlerts, style = MaterialTheme.typography.bodyMedium)
                        Switch(checked = deadlineAlert, onCheckedChange = { deadlineAlert = it })
                    }
                }
            }
        }

        // Cloud Backup & Export
        item {
            SectionCard {
                Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        Icon(Icons.Filled.CloudDone, contentDescription = null, tint = EmeraldSuccess)
                        Text(s.dataBackup, style = MaterialTheme.typography.titleMedium)
                    }
                    Text(s.backupSummary, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        OutlinedButton(onClick = { share("GoalTrack Pro CSV", onBuildCsv()) }, modifier = Modifier.weight(1f)) {
                            Icon(Icons.Filled.Download, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(Modifier.width(4.dp))
                            Text(s.exportCsv)
                        }
                        OutlinedButton(onClick = { share("GoalTrack Pro JSON", onBuildJson()) }, modifier = Modifier.weight(1f)) {
                            Text(s.exportJson)
                        }
                    }
                }
            }
        }

        // Sign out & Reset
        item {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                OutlinedButton(
                    onClick = onSignOut,
                    modifier = Modifier.fillMaxWidth().height(50.dp).testTag("sign_out_button"),
                    shape = RoundedCornerShape(14.dp),
                ) {
                    Icon(Icons.AutoMirrored.Filled.Logout, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(8.dp))
                    Text(s.signOut)
                }
                Button(
                    onClick = { showResetConfirm = true },
                    colors = ButtonDefaults.buttonColors(containerColor = RoseDanger.copy(alpha = 0.14f), contentColor = RoseDanger),
                    modifier = Modifier.fillMaxWidth().height(50.dp),
                    shape = RoundedCornerShape(14.dp),
                ) {
                    Icon(Icons.Filled.DeleteForever, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(8.dp))
                    Text(s.deleteAllData)
                }
            }
        }
        item { Spacer(Modifier.height(20.dp)) }
    }

    if (showResetConfirm) {
        AlertDialog(
            onDismissRequest = { showResetConfirm = false },
            title = { Text(s.deleteConfirmTitle) },
            text = { Text(s.deleteConfirmMessage) },
            confirmButton = {
                Button(
                    onClick = {
                        onResetData()
                        showResetConfirm = false
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = RoseDanger),
                ) { Text(s.confirmDelete) }
            },
            dismissButton = { TextButton(onClick = { showResetConfirm = false }) { Text(s.cancel) } },
        )
    }
}
