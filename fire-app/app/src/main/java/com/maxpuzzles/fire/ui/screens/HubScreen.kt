package com.maxpuzzles.fire.ui.screens

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.People
import androidx.compose.material.icons.rounded.Timer
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.IconButtonDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.maxpuzzles.fire.R
import com.maxpuzzles.fire.data.PlayerProfile
import com.maxpuzzles.fire.ui.LandscapeAwarePane
import com.maxpuzzles.fire.ui.ModuleButton
import com.maxpuzzles.fire.ui.ProfileAvatar
import com.maxpuzzles.fire.ui.SettingsShortcut
import com.maxpuzzles.fire.ui.SpaceBackground
import com.maxpuzzles.fire.ui.theme.MaxColors

private data class HubModule(
    val title: String,
    val description: String,
    val image: Int,
    val accent: Color,
    val open: () -> Unit,
)

@Composable
fun HubScreen(
    profile: PlayerProfile?,
    playTimerStatus: String,
    onProfiles: () -> Unit,
    onPlayTimer: () -> Unit,
    onSettings: () -> Unit,
    onCircuit: () -> Unit,
    onDotToDot: () -> Unit,
    onStarSpeller: () -> Unit,
    onCometWriter: () -> Unit,
) {
    val modules = listOf(
        HubModule(
            "Circuit Challenge",
            "Build paths and practise arithmetic",
            R.drawable.circuit_challenge_icon,
            MaxColors.Primary,
            onCircuit,
        ),
        HubModule(
            "Dot-to-Dot Discovery",
            "Recognise numbers, then colour 84 real pictures",
            R.drawable.dot_to_dot_icon,
            MaxColors.Teal,
            onDotToDot,
        ),
        HubModule(
            "Star Speller",
            "Listen, type, then handwrite each word",
            R.drawable.star_speller_icon,
            MaxColors.Purple,
            onStarSpeller,
        ),
        HubModule(
            "Comet Writer",
            "Write letters and numbers",
            R.drawable.comet_writer_icon,
            MaxColors.Cyan,
            onCometWriter,
        ),
    )

    SpaceBackground {
        LandscapeAwarePane { isWide ->
            if (isWide) {
                Row(
                    Modifier.fillMaxSize().padding(horizontal = 24.dp, vertical = 18.dp),
                    horizontalArrangement = Arrangement.spacedBy(24.dp),
                ) {
                    Column(
                        Modifier.width(170.dp).fillMaxSize(),
                        horizontalAlignment = Alignment.CenterHorizontally,
                    ) {
                        Text(
                            "Maxi’s Mighty Mindgames",
                            style = MaterialTheme.typography.titleLarge,
                            textAlign = TextAlign.Center,
                            maxLines = 2,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.semantics { heading() },
                        )
                        Spacer(Modifier.size(14.dp))
                        ProfileControl(profile, true, onProfiles)
                        Spacer(Modifier.weight(1f))
                        TimerShortcut(playTimerStatus, onPlayTimer)
                        Spacer(Modifier.size(10.dp))
                        SettingsShortcut(onSettings)
                    }
                    HubModuleGrid(modules, true, Modifier.weight(1f).fillMaxSize())
                }
            } else {
                Column(Modifier.fillMaxSize()) {
                    Row(
                        modifier = Modifier.fillMaxWidth().padding(horizontal = 20.dp, vertical = 12.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                    ) {
                        Column(Modifier.weight(1f)) {
                            Text(
                                "Maxi’s Mighty Mindgames",
                                style = MaterialTheme.typography.headlineMedium,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                                modifier = Modifier.semantics { heading() },
                            )
                            Text(
                                "Playing as ${profile?.name ?: "Explorer"}",
                                color = MaxColors.TextSecondary,
                                style = MaterialTheme.typography.bodyMedium,
                            )
                        }
                        ProfileControl(profile, false, onProfiles)
                        TimerShortcut(playTimerStatus, onPlayTimer)
                        SettingsShortcut(onSettings)
                    }
                    HubModuleGrid(modules, false, Modifier.fillMaxSize())
                }
            }
        }
    }
}

@Composable
private fun ProfileControl(profile: PlayerProfile?, showsName: Boolean, onProfiles: () -> Unit) {
    IconButton(
        onClick = onProfiles,
        modifier = Modifier.size(if (showsName) 96.dp else 52.dp).semantics {
            contentDescription = "Switch player. Current player ${profile?.name ?: "Explorer"}"
        },
        colors = IconButtonDefaults.iconButtonColors(containerColor = Color.Transparent),
    ) {
        if (profile != null) {
            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                ProfileAvatar(profile.name, size = if (showsName) 52 else 48)
                if (showsName) Text(profile.name, style = MaterialTheme.typography.labelLarge, maxLines = 1)
            }
        } else {
            Icon(Icons.Rounded.People, contentDescription = null)
        }
    }
}

@Composable
private fun TimerShortcut(status: String, onClick: () -> Unit) {
    IconButton(
        onClick = onClick,
        modifier = Modifier.size(52.dp).semantics { contentDescription = "Parent play timer. $status" },
        colors = IconButtonDefaults.iconButtonColors(containerColor = MaxColors.SpaceRaised),
    ) {
        Icon(Icons.Rounded.Timer, contentDescription = null, tint = MaxColors.Cyan)
    }
}

@Composable
private fun HubModuleGrid(modules: List<HubModule>, isWide: Boolean, modifier: Modifier) {
    Column(modifier) {
        Text(
            "Choose a Puzzle",
            style = MaterialTheme.typography.titleLarge,
            color = MaxColors.TextSecondary,
            textAlign = TextAlign.Center,
            modifier = Modifier.fillMaxWidth().padding(top = 6.dp, bottom = 12.dp),
        )
        LazyVerticalGrid(
            columns = GridCells.Fixed(if (isWide) 4 else 2),
            horizontalArrangement = Arrangement.spacedBy(14.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp),
            modifier = Modifier.fillMaxSize().widthIn(max = 1100.dp).align(Alignment.CenterHorizontally)
                .padding(horizontal = 18.dp, vertical = 8.dp),
        ) {
            items(modules, key = { it.title }) { module ->
                ModuleButton(
                    title = module.title,
                    description = module.description,
                    image = module.image,
                    accent = module.accent,
                    onClick = module.open,
                )
            }
        }
    }
}
