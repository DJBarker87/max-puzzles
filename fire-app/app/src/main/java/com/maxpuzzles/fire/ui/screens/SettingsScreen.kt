package com.maxpuzzles.fire.ui.screens

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.VolumeUp
import androidx.compose.material.icons.rounded.DeleteForever
import androidx.compose.material.icons.rounded.CloudDone
import androidx.compose.material.icons.rounded.Info
import androidx.compose.material.icons.rounded.MusicNote
import androidx.compose.material.icons.rounded.Person
import androidx.compose.material.icons.rounded.SupervisorAccount
import androidx.compose.material.icons.rounded.Timer
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Slider
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.ui.unit.dp
import com.maxpuzzles.fire.data.PlayerProfile
import com.maxpuzzles.fire.ui.GameCard
import com.maxpuzzles.fire.ui.PrimaryAction
import com.maxpuzzles.fire.ui.ScreenHeader
import com.maxpuzzles.fire.ui.SecondaryAction
import com.maxpuzzles.fire.ui.SpaceBackground
import com.maxpuzzles.fire.ui.theme.MaxColors
import kotlin.random.Random

@Composable
fun SettingsScreen(
    profile: PlayerProfile?,
    soundEnabled: Boolean,
    soundVolume: Float,
    voiceEnabled: Boolean,
    voiceVolume: Float,
    musicEnabled: Boolean,
    musicVolume: Float,
    playTimerStatus: String,
    onSoundChanged: (Boolean) -> Unit,
    onSoundVolumeChanged: (Float) -> Unit,
    onVoiceChanged: (Boolean) -> Unit,
    onVoiceVolumeChanged: (Float) -> Unit,
    onMusicChanged: (Boolean) -> Unit,
    onMusicVolumeChanged: (Float) -> Unit,
    onRename: (String) -> Boolean,
    onPlayTimer: () -> Unit,
    onMissionControl: () -> Unit,
    onClearData: () -> Unit,
    onBack: () -> Unit,
) {
    var editingName by rememberSaveable { mutableStateOf(false) }
    var name by rememberSaveable(profile?.id) { mutableStateOf(profile?.name.orEmpty()) }
    var showParentGate by rememberSaveable { mutableStateOf(false) }
    var showClearConfirmation by rememberSaveable { mutableStateOf(false) }
    var showAbout by rememberSaveable { mutableStateOf(false) }
    var renameError by rememberSaveable { mutableStateOf("") }

    SpaceBackground {
        Column(Modifier.fillMaxSize()) {
            ScreenHeader("Settings", onBack)
            Column(
                modifier = Modifier
                    .widthIn(max = 560.dp)
                    .fillMaxWidth()
                    .align(Alignment.CenterHorizontally)
                    .verticalScroll(rememberScrollState())
                    .padding(horizontal = 20.dp, vertical = 8.dp),
                verticalArrangement = Arrangement.spacedBy(16.dp),
            ) {
                SettingsCard("Profile", Icons.Rounded.Person) {
                    Text("Player name", color = MaxColors.TextSecondary)
                    Spacer(Modifier.height(8.dp))
                    if (editingName) {
                        OutlinedTextField(
                            value = name,
                            onValueChange = { name = it.take(24) },
                            label = { Text("Name") },
                            singleLine = true,
                            modifier = Modifier.fillMaxWidth(),
                        )
                        Spacer(Modifier.height(10.dp))
                        Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                            SecondaryAction("Cancel", { editingName = false }, Modifier.weight(1f))
                            PrimaryAction(
                                "Save",
                                {
                                    if (onRename(name)) {
                                        editingName = false
                                        renameError = ""
                                    } else {
                                        renameError = "That name already has a profile."
                                    }
                                },
                                Modifier.weight(1f),
                                enabled = name.trim().isNotEmpty(),
                            )
                        }
                        if (renameError.isNotEmpty()) Text(renameError, color = MaxColors.Error)
                    } else {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Text(profile?.name ?: "Explorer", style = MaterialTheme.typography.titleMedium, modifier = Modifier.weight(1f))
                            TextButton(onClick = { editingName = true }) { Text("Edit") }
                        }
                        Text(
                            "${profile?.puzzlesCompleted ?: 0} puzzles complete · ${profile?.coins ?: 0} stars",
                            color = MaxColors.TextSecondary,
                        )
                    }
                }

                SettingsCard("Play Timer", Icons.Rounded.Timer) {
                    Text(playTimerStatus, style = MaterialTheme.typography.titleMedium)
                    Text(
                        "When time runs out, play pauses without closing the child’s current game.",
                        color = MaxColors.TextSecondary,
                    )
                    PrimaryAction("Set or change play timer", onPlayTimer, Modifier.fillMaxWidth(), color = MaxColors.Cyan)
                }

                SettingsCard("Audio", Icons.AutoMirrored.Rounded.VolumeUp) {
                    SettingToggle("Sound effects", "Taps, rewards and gentle corrections", soundEnabled, onSoundChanged)
                    if (soundEnabled) VolumeControl("Effects volume", soundVolume, onSoundVolumeChanged)
                    HorizontalDivider(color = Color.White.copy(alpha = 0.12f))
                    SettingToggle("Spoken instructions", "Letters, words and formation prompts", voiceEnabled, onVoiceChanged)
                    if (voiceEnabled) VolumeControl("Voice volume", voiceVolume, onVoiceVolumeChanged)
                    HorizontalDivider(color = Color.White.copy(alpha = 0.12f))
                    SettingToggle("Music", "Background music", musicEnabled, onMusicChanged, Icons.Rounded.MusicNote)
                    if (musicEnabled) VolumeControl("Music volume", musicVolume, onMusicVolumeChanged)
                }

                SettingsCard("Device backup", Icons.Rounded.CloudDone) {
                    Text("Ready", color = MaxColors.Primary, style = MaterialTheme.typography.titleMedium)
                    Text(
                        "Profiles and compact progress are included in Android’s private backup and device-transfer channel. Detailed traces and family recordings stay on this device.",
                        color = MaxColors.TextSecondary,
                    )
                }

                SettingsCard("Grown-ups", Icons.Rounded.SupervisorAccount) {
                    Text(
                        "Profiles, family spelling words, progress, writing replay, reports and play timer.",
                        color = MaxColors.TextSecondary,
                    )
                    Spacer(Modifier.height(8.dp))
                    PrimaryAction("Open Mission Control", onMissionControl, Modifier.fillMaxWidth(), color = MaxColors.Cyan)
                }

                SettingsCard("About", Icons.Rounded.Info) {
                    Text("Maxi’s Mighty Mindgames for Amazon Fire", style = MaterialTheme.typography.titleMedium)
                    Text(
                        "Four local-first learning games for children aged 5–11. No account, adverts, analytics, or internet connection required.",
                        color = MaxColors.TextSecondary,
                    )
                        Text("Version 1.5.2 (11)", color = MaxColors.TextSecondary)
                    SecondaryAction("About Maxi’s Mighty Mindgames", { showAbout = true }, Modifier.fillMaxWidth())
                }

                SettingsCard("Data", Icons.Rounded.DeleteForever) {
                    Text(
                        "Clearing data removes every player and all progress from this device.",
                        color = MaxColors.TextSecondary,
                    )
                    Spacer(Modifier.height(8.dp))
                    PrimaryAction(
                        "Clear all data",
                        { showParentGate = true },
                        Modifier.fillMaxWidth(),
                        color = MaxColors.Error,
                    )
                }
                Spacer(Modifier.height(24.dp))
            }
        }
    }

    if (showParentGate) {
        ParentGateDialog(
            onDismiss = { showParentGate = false },
            onApproved = {
                showParentGate = false
                showClearConfirmation = true
            },
        )
    }
    if (showClearConfirmation) {
        AlertDialog(
            onDismissRequest = { showClearConfirmation = false },
            title = { Text("Clear All Data?") },
            text = { Text("This removes every profile and all progress from this device. This cannot be undone.") },
            confirmButton = {
                TextButton(onClick = { showClearConfirmation = false; onClearData() }) {
                    Text("Clear Data", color = MaxColors.Error)
                }
            },
            dismissButton = { TextButton(onClick = { showClearConfirmation = false }) { Text("Cancel") } },
        )
    }
    if (showAbout) {
        AlertDialog(
            onDismissRequest = { showAbout = false },
            title = { Text("Maxi’s Mighty Mindgames") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text("Four offline learning games for early-primary children, with optional advanced arithmetic for older learners.")
                    Text("Circuit Challenge · Dot-to-Dot Discovery · Star Speller · Comet Writer", color = MaxColors.Cyan)
                    Text("No adverts, purchases, analytics or account required.", color = MaxColors.TextSecondary)
                    Text("Built with love for Maxi", color = MaxColors.Gold)
                }
            },
            confirmButton = { TextButton(onClick = { showAbout = false }) { Text("Done") } },
        )
    }
}

@Composable
private fun SettingsCard(title: String, icon: androidx.compose.ui.graphics.vector.ImageVector, content: @Composable () -> Unit) {
    GameCard(Modifier.fillMaxWidth()) {
        Column(Modifier.padding(18.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                Icon(icon, contentDescription = null, tint = MaxColors.Cyan)
                Text(title, style = MaterialTheme.typography.titleLarge)
            }
            content()
        }
    }
}

@Composable
private fun SettingToggle(
    title: String,
    detail: String,
    checked: Boolean,
    onChecked: (Boolean) -> Unit,
    icon: androidx.compose.ui.graphics.vector.ImageVector? = null,
) {
    Row(
        modifier = Modifier.fillMaxWidth().height(56.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        if (icon != null) Icon(icon, contentDescription = null, modifier = Modifier.padding(end = 10.dp))
        Column(Modifier.weight(1f)) {
            Text(title, style = MaterialTheme.typography.bodyLarge)
            Text(detail, color = MaxColors.TextSecondary, style = MaterialTheme.typography.bodySmall)
        }
        Switch(checked = checked, onCheckedChange = onChecked)
    }
}

@Composable
private fun VolumeControl(title: String, value: Float, onValueChanged: (Float) -> Unit) {
    Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
        Text(title, color = MaxColors.TextSecondary)
        Slider(
            value = value.coerceIn(0f, 1f),
            onValueChange = onValueChanged,
            valueRange = 0f..1f,
            modifier = Modifier.fillMaxWidth().height(48.dp),
        )
    }
}

@Composable
private fun ParentGateDialog(onDismiss: () -> Unit, onApproved: () -> Unit) {
    var answer by rememberSaveable { mutableStateOf("") }
    var error by rememberSaveable { mutableStateOf(false) }
    var left by rememberSaveable { mutableStateOf(Random.nextInt(14, 30)) }
    var right by rememberSaveable { mutableStateOf(Random.nextInt(17, 39)) }
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Grown-up check") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                Text("To protect the players’ progress, what is $left + $right?")
                OutlinedTextField(
                    value = answer,
                    onValueChange = { answer = it.filter(Char::isDigit).take(3); error = false },
                    label = { Text("Answer") },
                    isError = error,
                    supportingText = if (error) ({ Text("That isn’t right. Ask a grown-up to try again.") }) else null,
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    singleLine = true,
                )
            }
        },
        confirmButton = {
            TextButton(onClick = {
                if (answer.toIntOrNull() == left + right) {
                    onApproved()
                } else {
                    error = true
                    answer = ""
                    left = Random.nextInt(14, 30)
                    right = Random.nextInt(17, 39)
                }
            }) { Text("Continue") }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text("Cancel") } },
    )
}
