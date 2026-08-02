package com.maxpuzzles.fire.ui.screens

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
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
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.shape.GenericShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.scale
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.maxpuzzles.fire.game.CircuitCell
import com.maxpuzzles.fire.game.CircuitPuzzleGenerator
import com.maxpuzzles.fire.ui.GameCard
import com.maxpuzzles.fire.ui.LandscapeAwarePane
import com.maxpuzzles.fire.ui.PrimaryAction
import com.maxpuzzles.fire.ui.ScreenHeader
import com.maxpuzzles.fire.ui.SecondaryAction
import com.maxpuzzles.fire.ui.SpaceBackground
import com.maxpuzzles.fire.ui.rememberGameFeedback
import com.maxpuzzles.fire.ui.theme.MaxColors

@Composable
fun CircuitMenuScreen(onPlay: (Int) -> Unit, onBack: () -> Unit) {
    var size by rememberSaveable { mutableIntStateOf(4) }
    SpaceBackground {
        Column(Modifier.fillMaxSize()) {
            ScreenHeader("Circuit Challenge", onBack)
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .widthIn(max = 640.dp)
                    .align(Alignment.CenterHorizontally)
                    .padding(24.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(20.dp),
            ) {
                Icon(Icons.Rounded.AutoAwesome, contentDescription = null, tint = MaxColors.Primary, modifier = Modifier.size(76.dp))
                Text("Power up the path", style = MaterialTheme.typography.headlineMedium, textAlign = TextAlign.Center)
                Text(
                    "Solve each expression, then move to the next answer in a neighbouring hex.",
                    style = MaterialTheme.typography.bodyLarge,
                    color = MaxColors.TextSecondary,
                    textAlign = TextAlign.Center,
                )
                GameCard(Modifier.fillMaxWidth()) {
                    Column(Modifier.padding(20.dp), verticalArrangement = Arrangement.spacedBy(14.dp)) {
                        Text("Choose a grid", style = MaterialTheme.typography.titleLarge)
                        listOf(3 to "Explorer", 4 to "Navigator", 5 to "Commander").forEach { (option, label) ->
                            Button(
                                onClick = { size = option },
                                colors = ButtonDefaults.buttonColors(
                                    containerColor = if (size == option) MaxColors.Primary else MaxColors.SpaceRaised,
                                    contentColor = if (size == option) MaxColors.SpaceDark else Color.White,
                                ),
                                shape = RoundedCornerShape(16.dp),
                                modifier = Modifier.fillMaxWidth().height(54.dp),
                            ) {
                                Text("$label · $option × $option", style = MaterialTheme.typography.labelLarge)
                            }
                        }
                    }
                }
                PrimaryAction("Start puzzle", { onPlay(size) }, Modifier.fillMaxWidth())
            }
        }
    }
}

private val Hexagon: Shape = GenericShape { size, _ ->
    moveTo(size.width * 0.25f, 0f)
    lineTo(size.width * 0.75f, 0f)
    lineTo(size.width, size.height * 0.5f)
    lineTo(size.width * 0.75f, size.height)
    lineTo(size.width * 0.25f, size.height)
    lineTo(0f, size.height * 0.5f)
    close()
}

@Composable
fun CircuitGameScreen(gridSize: Int, soundEnabled: Boolean, onPuzzleComplete: (Int) -> Unit, onBack: () -> Unit) {
    val feedback = rememberGameFeedback(soundEnabled)
    var seed by rememberSaveable { mutableIntStateOf(1) }
    val puzzle = remember(gridSize, seed) { CircuitPuzzleGenerator.generate(gridSize, seed) }
    var nextAnswer by rememberSaveable(seed) { mutableIntStateOf(1) }
    var mistakes by rememberSaveable(seed) { mutableIntStateOf(0) }
    var message by rememberSaveable(seed) { mutableStateOf("Begin on the green 1") }
    var completionRecorded by rememberSaveable(seed) { mutableStateOf(false) }
    val complete = nextAnswer > gridSize * gridSize

    fun choose(cell: CircuitCell) {
        if (complete) return
        if (cell.answer == nextAnswer) {
            nextAnswer++
            if (nextAnswer > gridSize * gridSize) feedback.complete() else feedback.correct()
            message = if (nextAnswer > gridSize * gridSize) "Circuit complete!" else "Now find $nextAnswer"
        } else {
            mistakes++
            feedback.incorrect()
            message = "That makes ${cell.answer}. Find $nextAnswer next."
        }
    }

    LaunchedEffect(complete) {
        if (complete && !completionRecorded) {
            completionRecorded = true
            onPuzzleComplete((20 - mistakes * 2).coerceAtLeast(4))
        }
    }

    SpaceBackground {
        Column(Modifier.fillMaxSize()) {
            ScreenHeader("Circuit Challenge", onBack)
            LandscapeAwarePane { isWide ->
                if (isWide) {
                    Row(
                        Modifier.fillMaxSize().padding(horizontal = 20.dp, vertical = 8.dp),
                        horizontalArrangement = Arrangement.spacedBy(20.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        CircuitBoard(
                            cells = puzzle.cells,
                            size = gridSize,
                            nextAnswer = nextAnswer,
                            onChoose = ::choose,
                            modifier = Modifier.weight(1f),
                        )
                        CircuitStatus(message, nextAnswer, gridSize, mistakes, complete, { seed++ }, Modifier.widthIn(max = 320.dp))
                    }
                } else {
                    Column(
                        Modifier.fillMaxSize().padding(horizontal = 16.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                    ) {
                        Text(message, style = MaterialTheme.typography.titleMedium, textAlign = TextAlign.Center)
                        Spacer(Modifier.height(8.dp))
                        CircuitBoard(
                            cells = puzzle.cells,
                            size = gridSize,
                            nextAnswer = nextAnswer,
                            onChoose = ::choose,
                            modifier = Modifier.weight(1f),
                        )
                        CircuitStatus(message, nextAnswer, gridSize, mistakes, complete, { seed++ }, Modifier.fillMaxWidth())
                    }
                }
            }
        }
    }
}

@Composable
private fun CircuitBoard(
    cells: List<CircuitCell>,
    size: Int,
    nextAnswer: Int,
    onChoose: (CircuitCell) -> Unit,
    modifier: Modifier = Modifier,
) {
    LazyVerticalGrid(
        columns = GridCells.Fixed(size),
        userScrollEnabled = false,
        contentPadding = PaddingValues(8.dp),
        horizontalArrangement = Arrangement.spacedBy(6.dp),
        verticalArrangement = Arrangement.spacedBy(6.dp),
        modifier = modifier.widthIn(max = 620.dp),
    ) {
        items(cells, key = { "${it.row}-${it.column}" }) { cell ->
            val visited = cell.answer < nextAnswer
            val current = cell.answer == nextAnswer
            val pulse = rememberInfiniteTransition(label = "current hex pulse")
            val pulseScale by pulse.animateFloat(
                initialValue = 0.97f,
                targetValue = 1.03f,
                animationSpec = infiniteRepeatable(tween(750), RepeatMode.Reverse),
                label = "hex scale",
            )
            val background = when {
                cell.answer == 1 -> Color(0xFF15803D)
                cell.answer == size * size -> Color(0xFF9A6700)
                visited -> Color(0xFF1A5C38)
                current -> Color(0xFF0D9488)
                else -> Color(0xFF303044)
            }
            val border = when {
                cell.answer == size * size -> MaxColors.Gold
                visited || cell.answer == 1 -> MaxColors.Primary
                current -> MaxColors.Cyan
                else -> Color(0xFF6B6B7D)
            }
            Button(
                onClick = { onChoose(cell) },
                enabled = cell.answer >= nextAnswer,
                shape = Hexagon,
                border = BorderStroke(if (current) 3.dp else 2.dp, border),
                colors = ButtonDefaults.buttonColors(
                    containerColor = background,
                    contentColor = Color.White,
                    disabledContainerColor = background,
                    disabledContentColor = Color.White,
                ),
                contentPadding = PaddingValues(2.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .height(if (size == 5) 68.dp else 78.dp)
                    .scale(if (current) pulseScale else 1f)
                    .semantics {
                        contentDescription = when {
                            cell.answer == 1 -> "Start, ${cell.expression}, answer 1"
                            cell.answer == size * size -> "Finish, ${cell.expression}"
                            else -> "${cell.expression}, answer ${cell.answer}"
                        }
                    },
            ) {
                Text(
                    cell.expression,
                    fontWeight = FontWeight.ExtraBold,
                    style = if (size == 5) MaterialTheme.typography.bodyMedium else MaterialTheme.typography.titleMedium,
                    textAlign = TextAlign.Center,
                )
            }
        }
    }
}

@Composable
private fun CircuitStatus(
    message: String,
    next: Int,
    size: Int,
    mistakes: Int,
    complete: Boolean,
    onNewPuzzle: () -> Unit,
    modifier: Modifier = Modifier,
) {
    GameCard(modifier.padding(vertical = 10.dp)) {
        Column(Modifier.padding(18.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            if (!complete) {
                Text("Next answer: $next", style = MaterialTheme.typography.titleLarge, color = MaxColors.Cyan)
                Text("$mistakes mistakes · ${next - 1} of ${size * size} powered", color = MaxColors.TextSecondary)
            } else {
                Text("Circuit complete!", style = MaterialTheme.typography.headlineMedium, color = MaxColors.Gold)
                Text("You powered every hex with $mistakes mistakes.", color = MaxColors.TextSecondary)
            }
            PrimaryAction(
                if (complete) "Play another" else "New puzzle",
                onNewPuzzle,
                Modifier.fillMaxWidth(),
            )
        }
    }
}
