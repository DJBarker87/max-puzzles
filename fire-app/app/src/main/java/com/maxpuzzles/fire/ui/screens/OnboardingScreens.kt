package com.maxpuzzles.fire.ui.screens

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.background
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
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalSoftwareKeyboardController
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.maxpuzzles.fire.R
import com.maxpuzzles.fire.data.PlayerProfile
import com.maxpuzzles.fire.data.PlayerStore
import com.maxpuzzles.fire.data.WritingHand
import com.maxpuzzles.fire.ui.GameCard
import com.maxpuzzles.fire.ui.PrimaryAction
import com.maxpuzzles.fire.ui.ProfileAvatar
import com.maxpuzzles.fire.ui.ScreenHeader
import com.maxpuzzles.fire.ui.SpaceBackground
import com.maxpuzzles.fire.ui.theme.MaxColors
import kotlinx.coroutines.delay
import java.text.Normalizer
import java.util.Locale

@Composable
fun AppSplashScreen(onComplete: () -> Unit) {
    LaunchedEffect(Unit) {
        // Matches the brief branded hand-off used by the shipping iOS app.
        delay(100)
        onComplete()
    }
    Box(Modifier.fillMaxSize()) {
        androidx.compose.foundation.Image(
            painter = androidx.compose.ui.res.painterResource(R.drawable.splash_background),
            contentDescription = null,
            contentScale = ContentScale.Crop,
            modifier = Modifier.fillMaxSize(),
        )
        Box(Modifier.fillMaxSize().background(MaxColors.SpaceDark.copy(alpha = 0.3f)))
        Column(
            Modifier.fillMaxSize().padding(24.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center,
        ) {
            Text(
                "Maxi’s Mighty\nMindgames",
                style = MaterialTheme.typography.displaySmall,
                textAlign = TextAlign.Center,
                modifier = Modifier.semantics { heading() },
            )
            Text(
                "Brain Training for Kids",
                style = MaterialTheme.typography.titleMedium,
                color = MaxColors.TextSecondary,
                textAlign = TextAlign.Center,
            )
        }
    }
}

@Composable
fun OnboardingScreen(onContinue: (String) -> Unit) {
    var name by rememberSaveable { mutableStateOf("") }
    val welcomeAlien = remember {
        listOf(
            R.drawable.alien_bibomic,
            R.drawable.alien_blink,
            R.drawable.alien_bob,
            R.drawable.alien_bolt,
            R.drawable.alien_clicker,
            R.drawable.alien_drift,
            R.drawable.alien_fuzz,
            R.drawable.alien_nova,
            R.drawable.alien_prism,
            R.drawable.alien_sage,
        ).random()
    }
    val focusRequester = remember { FocusRequester() }
    val keyboard = LocalSoftwareKeyboardController.current
    val valid = name.trim().isNotEmpty()

    SpaceBackground {
        Column(
            modifier = Modifier.fillMaxSize().padding(horizontal = 24.dp, vertical = 32.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center,
        ) {
            androidx.compose.foundation.Image(
                painter = androidx.compose.ui.res.painterResource(welcomeAlien),
                contentDescription = "A friendly space explorer",
                modifier = Modifier.size(190.dp),
            )
            Text(
                "Let’s set up your players",
                style = MaterialTheme.typography.displaySmall,
                textAlign = TextAlign.Center,
                modifier = Modifier.semantics { heading() },
            )
            Spacer(Modifier.height(8.dp))
            Text(
                "Start with one child. You can add another on the next screen.",
                style = MaterialTheme.typography.bodyLarge,
                color = MaxColors.TextSecondary,
                textAlign = TextAlign.Center,
            )
            Spacer(Modifier.height(24.dp))
            OutlinedTextField(
                value = name,
                onValueChange = { name = it.take(PlayerStore.MAX_NAME_LENGTH) },
                label = { Text("Child’s name") },
                singleLine = true,
                keyboardOptions = KeyboardOptions(
                    capitalization = KeyboardCapitalization.Words,
                    imeAction = ImeAction.Done,
                ),
                keyboardActions = KeyboardActions(onDone = {
                    keyboard?.hide()
                    if (valid) onContinue(name)
                }),
                colors = OutlinedTextFieldDefaults.colors(
                    focusedBorderColor = MaxColors.Primary,
                    unfocusedBorderColor = MaxColors.TextSecondary,
                    focusedLabelColor = MaxColors.Cyan,
                    cursorColor = Color.White,
                ),
                modifier = Modifier.fillMaxWidth().focusRequester(focusRequester),
            )
            Spacer(Modifier.height(16.dp))
            PrimaryAction(
                text = "Continue",
                enabled = valid,
                onClick = { onContinue(name) },
                modifier = Modifier.fillMaxWidth(),
            )
        }
    }

    LaunchedEffect(Unit) { focusRequester.requestFocus() }
}

@Composable
fun ProfilePickerScreen(
    profiles: List<PlayerProfile>,
    activeId: String?,
    canGoBack: Boolean,
    onSelect: (String) -> Unit,
    onAdd: (String, WritingHand) -> Unit,
    onBack: () -> Unit,
) {
    var adding by rememberSaveable { mutableStateOf(false) }
    SpaceBackground {
        Column(Modifier.fillMaxSize()) {
            ScreenHeader("Who’s playing?", if (canGoBack) onBack else null)
            Text(
                "Choose a profile so every child keeps their own progress.",
                style = MaterialTheme.typography.bodyLarge,
                color = MaxColors.TextSecondary,
                textAlign = TextAlign.Center,
                modifier = Modifier.fillMaxWidth().padding(horizontal = 24.dp, vertical = 8.dp),
            )
            LazyVerticalGrid(
                columns = GridCells.Adaptive(160.dp),
                contentPadding = PaddingValues(24.dp),
                horizontalArrangement = Arrangement.spacedBy(16.dp),
                verticalArrangement = Arrangement.spacedBy(16.dp),
                modifier = Modifier.fillMaxSize(),
            ) {
                items(profiles, key = { it.id }) { profile ->
                    Button(
                        onClick = { onSelect(profile.id) },
                        shape = RoundedCornerShape(24.dp),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = if (profile.id == activeId) MaxColors.SpaceRaised else MaxColors.SpaceMid,
                            contentColor = Color.White,
                        ),
                        contentPadding = PaddingValues(16.dp),
                        modifier = Modifier.height(180.dp),
                    ) {
                        Column(horizontalAlignment = Alignment.CenterHorizontally) {
                            ProfileAvatar(profile.name, size = 84)
                            Spacer(Modifier.height(12.dp))
                            Text(profile.name, style = MaterialTheme.typography.titleMedium)
                            Text(
                                if (profile.id == activeId) "Last played" else "Tap to play",
                                color = MaxColors.TextSecondary,
                            )
                        }
                    }
                }
                item {
                    Button(
                        onClick = { adding = true },
                        shape = RoundedCornerShape(24.dp),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = MaxColors.SpaceDark.copy(alpha = 0.9f),
                            contentColor = MaxColors.Cyan,
                        ),
                        modifier = Modifier.height(180.dp),
                    ) {
                        Column(horizontalAlignment = Alignment.CenterHorizontally) {
                            Icon(Icons.Rounded.Add, contentDescription = null, modifier = Modifier.size(64.dp))
                            Text("Add a child", style = MaterialTheme.typography.titleMedium)
                        }
                    }
                }
            }
        }
    }
    if (adding) {
        AddProfileDialog(profiles, onDismiss = { adding = false }, onAdd = onAdd)
    }
}

@Composable
private fun AddProfileDialog(
    profiles: List<PlayerProfile>,
    onDismiss: () -> Unit,
    onAdd: (String, WritingHand) -> Unit,
) {
    var name by rememberSaveable { mutableStateOf("") }
    var handName by rememberSaveable { mutableStateOf(WritingHand.RIGHT.name) }
    val cleanedName = name.trim().take(PlayerStore.MAX_NAME_LENGTH)
    val duplicate = profiles.any { profileNameKey(it.name) == profileNameKey(cleanedName) }
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Add a child") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                OutlinedTextField(
                    value = name,
                    onValueChange = { name = it.take(PlayerStore.MAX_NAME_LENGTH) },
                    label = { Text("Child’s name") },
                    isError = duplicate,
                    supportingText = if (duplicate) ({ Text("That name already has a profile.") })
                    else ({ Text("Use a name each child can recognise.") }),
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(capitalization = KeyboardCapitalization.Words),
                )
                Text("Writing hand", style = MaterialTheme.typography.titleSmall)
                Text(
                    "Comet Writer uses this to keep controls clear of their hand.",
                    color = MaxColors.TextSecondary,
                )
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    WritingHand.entries.forEach { hand ->
                        FilterChip(
                            selected = handName == hand.name,
                            onClick = { handName = hand.name },
                            label = { Text(hand.title) },
                            modifier = Modifier.weight(1f),
                        )
                    }
                }
            }
        },
        confirmButton = {
            TextButton(
                enabled = cleanedName.isNotEmpty() && !duplicate,
                onClick = { onAdd(cleanedName, WritingHand.valueOf(handName)) },
            ) { Text("Add profile") }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text("Cancel") } },
    )
}

private fun profileNameKey(value: String): String =
    Normalizer.normalize(value.trim(), Normalizer.Form.NFD)
        .replace(Regex("\\p{M}+"), "")
        .lowercase(Locale.UK)
