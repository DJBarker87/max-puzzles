package com.maxpuzzles.fire.ui.screens

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.TimerOff
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.maxpuzzles.fire.ui.PrimaryAction
import com.maxpuzzles.fire.ui.SpaceBackground
import com.maxpuzzles.fire.ui.theme.MaxColors

@Composable
fun PlayTimerExpiredScreen(
    verifyPasscode: (String) -> Boolean,
    onStartTimer: (Int) -> Unit,
    onRemoveTimer: () -> Unit,
    onRecoverPasscode: () -> Unit,
) {
    var showPasscode by rememberSaveable { mutableStateOf(false) }
    var showSetup by rememberSaveable { mutableStateOf(false) }
    var passcode by rememberSaveable { mutableStateOf("") }
    var error by rememberSaveable { mutableStateOf("") }
    var minutes by rememberSaveable { mutableIntStateOf(30) }

    SpaceBackground {
        Column(
            Modifier.fillMaxSize().padding(28.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(18.dp, Alignment.CenterVertically),
        ) {
            Icon(Icons.Rounded.TimerOff, contentDescription = null, tint = MaxColors.Gold)
            Text("Mission pause", style = MaterialTheme.typography.headlineLarge, textAlign = TextAlign.Center)
            Text(
                "Today’s play time is finished. Brilliant effort—come back after a rest.",
                color = MaxColors.TextSecondary,
                textAlign = TextAlign.Center,
            )
            PrimaryAction(
                "Grown-up access",
                { showPasscode = true },
                Modifier.fillMaxWidth().widthIn(max = 480.dp),
                color = MaxColors.Cyan,
            )
        }
    }

    if (showPasscode) {
        AlertDialog(
            onDismissRequest = { showPasscode = false },
            title = { Text("Parent passcode") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text("Enter the four-digit code to add time or remove the block.")
                    OutlinedTextField(
                        value = passcode,
                        onValueChange = { passcode = it.filter(Char::isDigit).take(4); error = "" },
                        label = { Text("Four-digit passcode") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.NumberPassword),
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth(),
                    )
                    if (error.isNotEmpty()) Text(error, color = MaxColors.Error)
                    TextButton(onClick = { showPasscode = false; onRecoverPasscode() }) {
                        Text("Forgot passcode?")
                    }
                }
            },
            confirmButton = {
                TextButton(
                    enabled = passcode.length == 4,
                    onClick = {
                        if (verifyPasscode(passcode)) {
                            showPasscode = false
                            showSetup = true
                            error = ""
                        } else {
                            passcode = ""
                            error = "That passcode isn’t right. Please try again."
                        }
                    },
                ) { Text("Continue") }
            },
            dismissButton = { TextButton(onClick = { showPasscode = false }) { Text("Cancel") } },
        )
    }

    if (showSetup) {
        AlertDialog(
            onDismissRequest = { showSetup = false },
            title = { Text("Set play time") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    Text("Choose how much play time to start now.", color = MaxColors.TextSecondary)
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        listOf(15, 30, 45, 60).forEach { option ->
                            FilterChip(
                                selected = minutes == option,
                                onClick = { minutes = option },
                                label = { Text("$option") },
                                modifier = Modifier.weight(1f),
                            )
                        }
                    }
                    TextButton(onClick = { showSetup = false; onRemoveTimer() }) {
                        Text("Remove time limit", color = MaxColors.Error)
                    }
                }
            },
            confirmButton = {
                TextButton(onClick = { showSetup = false; onStartTimer(minutes) }) {
                    Text("Start $minutes minutes")
                }
            },
            dismissButton = { TextButton(onClick = { showSetup = false }) { Text("Cancel") } },
        )
    }
}
