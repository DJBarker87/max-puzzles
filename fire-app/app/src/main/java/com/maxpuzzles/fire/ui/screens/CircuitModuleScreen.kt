package com.maxpuzzles.fire.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.Image
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.automirrored.rounded.ArrowForward
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.Build
import androidx.compose.material.icons.rounded.AddCircle
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.MusicNote
import androidx.compose.material.icons.rounded.MusicOff
import androidx.compose.material.icons.rounded.Print
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.RestartAlt
import androidx.compose.material.icons.rounded.RocketLaunch
import androidx.compose.material.icons.rounded.Visibility
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Slider
import androidx.compose.material3.Text
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.maxpuzzles.fire.data.PlayerStore
import com.maxpuzzles.fire.game.AdvancedCircuitGenerator
import com.maxpuzzles.fire.game.AdvancedCircuitPuzzle
import com.maxpuzzles.fire.game.CircuitCoordinate
import com.maxpuzzles.fire.game.CircuitOperation
import com.maxpuzzles.fire.game.CircuitSettings
import com.maxpuzzles.fire.ui.GameCard
import com.maxpuzzles.fire.ui.MaxIconButton
import com.maxpuzzles.fire.ui.PrimaryAction
import com.maxpuzzles.fire.ui.ScreenHeader
import com.maxpuzzles.fire.ui.SecondaryAction
import com.maxpuzzles.fire.ui.SpaceBackground
import com.maxpuzzles.fire.ui.VictoryMusic
import com.maxpuzzles.fire.ui.rememberGameFeedback
import com.maxpuzzles.fire.ui.theme.MaxColors
import kotlinx.coroutines.delay
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

private enum class CircuitPage { MENU, STORY, LEVELS, QUICK, MAKER, GAME, SUMMARY }
private enum class CircuitPlayType { QUICK, QUICK_CUSTOM, STORY, MAKER_PREVIEW }

@Composable
fun CircuitModuleScreen(
    store: PlayerStore,
    soundEnabled: Boolean,
    soundVolume: Float,
    musicEnabled: Boolean,
    onMusicChanged: (Boolean) -> Unit,
    onBackgroundMusicPaused: (Boolean) -> Unit,
    onPuzzleComplete: (Int) -> Unit,
    onPrintPuzzle: (AdvancedCircuitPuzzle) -> Unit,
    onPrintBatch: (List<AdvancedCircuitPuzzle>, Boolean) -> Unit,
    onBack: () -> Unit,
) {
    var pageName by rememberSaveable { mutableStateOf(CircuitPage.MENU.name) }
    var playTypeName by rememberSaveable { mutableStateOf(CircuitPlayType.QUICK.name) }
    var chapter by rememberSaveable { mutableIntStateOf(1) }
    var level by rememberSaveable { mutableIntStateOf(1) }
    var presetIndex by rememberSaveable { mutableIntStateOf(0) }
    var quickCustomMode by rememberSaveable { mutableStateOf(false) }
    var quickHidden by rememberSaveable { mutableStateOf(false) }
    var customRows by rememberSaveable { mutableIntStateOf(4) }
    var customColumns by rememberSaveable { mutableIntStateOf(5) }
    var customRange by rememberSaveable { mutableIntStateOf(20) }
    var customHidden by rememberSaveable { mutableStateOf(false) }
    var operationNames by rememberSaveable {
        mutableStateOf(listOf(CircuitOperation.ADD, CircuitOperation.SUBTRACT).joinToString(",") { it.name })
    }
    var tableNames by rememberSaveable { mutableStateOf("2,5,10") }
    var makerPresetIndex by rememberSaveable { mutableIntStateOf(3) }
    var makerCustomMode by rememberSaveable { mutableStateOf(false) }
    var makerRows by rememberSaveable { mutableIntStateOf(4) }
    var makerColumns by rememberSaveable { mutableIntStateOf(5) }
    var makerRange by rememberSaveable { mutableIntStateOf(20) }
    var makerOperationNames by rememberSaveable {
        mutableStateOf(listOf(CircuitOperation.ADD, CircuitOperation.SUBTRACT).joinToString(",") { it.name })
    }
    var makerTableNames by rememberSaveable { mutableStateOf("2,5,10") }
    var makerPuzzleCount by rememberSaveable { mutableIntStateOf(10) }
    var makerAnswerKey by rememberSaveable { mutableStateOf(false) }
    var makerGeneration by rememberSaveable { mutableIntStateOf(0) }
    var makerPuzzles by remember { mutableStateOf<List<AdvancedCircuitPuzzle>>(emptyList()) }
    var makerGenerating by remember { mutableStateOf(false) }
    var seed by rememberSaveable { mutableIntStateOf(1) }
    var lastMistakes by rememberSaveable { mutableIntStateOf(0) }
    var lastElapsed by rememberSaveable { mutableLongStateOf(0L) }
    var lastPoints by rememberSaveable { mutableIntStateOf(0) }
    var lastWon by rememberSaveable { mutableStateOf(false) }
    var solutionReview by rememberSaveable { mutableStateOf(false) }
    var gamePuzzle by remember { mutableStateOf<AdvancedCircuitPuzzle?>(null) }
    var gameGenerationError by remember { mutableStateOf<String?>(null) }
    var gameGenerating by remember { mutableStateOf(false) }
    val page = CircuitPage.entries.firstOrNull { it.name == pageName } ?: CircuitPage.MENU
    val playType = CircuitPlayType.entries.firstOrNull { it.name == playTypeName } ?: CircuitPlayType.QUICK
    LaunchedEffect(page) { onBackgroundMusicPaused(page == CircuitPage.SUMMARY) }
    DisposableEffect(Unit) { onDispose { onBackgroundMusicPaused(false) } }
    val operations = operationNames.split(",").mapNotNull { name ->
        CircuitOperation.entries.firstOrNull { it.name == name }
    }.toSet().ifEmpty { setOf(CircuitOperation.ADD) }
    val tables = tableNames.split(",").mapNotNull(String::toIntOrNull).toSet()
    val makerOperations = makerOperationNames.split(",").mapNotNull { name ->
        CircuitOperation.entries.firstOrNull { it.name == name }
    }.toSet().ifEmpty { setOf(CircuitOperation.ADD) }
    val makerTables = makerTableNames.split(",").mapNotNull(String::toIntOrNull).toSet()
    val makerSettings = if (makerCustomMode) {
        CircuitSettings(
            name = "Custom",
            rows = makerRows,
            columns = makerColumns,
            operations = makerOperations,
            addSubRange = makerRange,
            multDivRange = 12,
            connectorMax = maxOf(makerRange, (makerTables.maxOrNull() ?: 1) * 12),
            timesTables = makerTables,
        )
    } else {
        AdvancedCircuitGenerator.presets[makerPresetIndex.coerceIn(0, 9)]
    }
    LaunchedEffect(makerGeneration) {
        if (makerGeneration > 0) {
            makerGenerating = true
            val requestedSettings = makerSettings
            val requestedCount = makerPuzzleCount
            makerPuzzles = withContext(Dispatchers.Default) {
                List(requestedCount) { index -> AdvancedCircuitGenerator.generate(requestedSettings, makerGeneration * 10_000 + index + 1) }
            }
            makerGenerating = false
        }
    }
    val settings = when (playType) {
        CircuitPlayType.QUICK -> AdvancedCircuitGenerator.presets[presetIndex.coerceIn(0, 9)].copy(hiddenMode = quickHidden)
        CircuitPlayType.QUICK_CUSTOM -> CircuitSettings(
            name = "Custom",
            rows = customRows,
            columns = customColumns,
            operations = operations,
            addSubRange = customRange,
            multDivRange = 12,
            connectorMax = maxOf(customRange, (tables.maxOrNull() ?: 1) * 12),
            timesTables = tables,
            hiddenMode = quickHidden,
        )
        CircuitPlayType.STORY -> AdvancedCircuitGenerator.storySettings(chapter, level)
        CircuitPlayType.MAKER_PREVIEW -> CircuitSettings(
            name = "My Puzzle",
            rows = customRows,
            columns = customColumns,
            operations = operations,
            addSubRange = customRange,
            timesTables = tables,
            hiddenMode = customHidden,
        )
    }
    fun start(type: CircuitPlayType) {
        playTypeName = type.name
        solutionReview = false
        seed++
        gamePuzzle = null
        gameGenerationError = null
        pageName = CircuitPage.GAME.name
    }

    LaunchedEffect(pageName, settings, seed) {
        if (page == CircuitPage.GAME && gamePuzzle == null && gameGenerationError == null) {
            gameGenerating = true
            val generated = withContext(Dispatchers.Default) {
                var lastFailure: Throwable? = null
                var result: AdvancedCircuitPuzzle? = null
                repeat(20) { attempt ->
                    if (result == null) {
                        runCatching { AdvancedCircuitGenerator.generate(settings, seed * 31 + attempt) }
                            .onSuccess { result = it }
                            .onFailure { lastFailure = it }
                    }
                }
                result to lastFailure
            }
            gamePuzzle = generated.first
            gameGenerationError = if (generated.first == null) {
                generated.second?.message ?: "Failed to generate a puzzle. Please try again."
            } else null
            gameGenerating = false
        }
    }

    when (page) {
        CircuitPage.MENU -> IosCircuitHome(
            musicEnabled = musicEnabled,
            onMusicChanged = onMusicChanged,
            onQuick = { pageName = CircuitPage.QUICK.name },
            onStory = { pageName = CircuitPage.STORY.name },
            onMaker = { pageName = CircuitPage.MAKER.name },
            onBack = onBack,
        )
        CircuitPage.STORY -> IosStoryChapterPicker(
            store = store,
            onChapter = {
                chapter = it
                pageName = CircuitPage.LEVELS.name
            },
            onBack = { pageName = CircuitPage.MENU.name },
        )
        CircuitPage.LEVELS -> IosStoryLevelPicker(
            chapter = chapter,
            store = store,
            onPlay = {
                level = it
                start(CircuitPlayType.STORY)
            },
            onBack = { pageName = CircuitPage.STORY.name },
        )
        CircuitPage.QUICK -> IosQuickPlayPicker(
            selected = presetIndex,
            customMode = quickCustomMode,
            hiddenMode = quickHidden,
            rows = customRows,
            columns = customColumns,
            range = customRange,
            operations = operations,
            tables = tables,
            onSelected = { presetIndex = it },
            onCustomMode = { quickCustomMode = it },
            onHiddenMode = { quickHidden = it },
            onRows = { customRows = it },
            onColumns = { customColumns = it },
            onRange = { customRange = it },
            onOperation = { operation ->
                val updated = if (operation in operations) operations - operation else operations + operation
                operationNames = updated.joinToString(",") { it.name }
            },
            onTable = { table ->
                val updated = if (table in tables) tables - table else tables + table
                tableNames = updated.sorted().joinToString(",")
            },
            onPlay = { start(if (quickCustomMode) CircuitPlayType.QUICK_CUSTOM else CircuitPlayType.QUICK) },
            onBack = { pageName = CircuitPage.MENU.name },
        )
        CircuitPage.MAKER -> IosPuzzleMaker(
            selected = makerPresetIndex,
            customMode = makerCustomMode,
            rows = makerRows,
            columns = makerColumns,
            range = makerRange,
            operations = makerOperations,
            tables = makerTables,
            puzzleCount = makerPuzzleCount,
            answerKey = makerAnswerKey,
            puzzles = makerPuzzles,
            isGenerating = makerGenerating,
            onSelected = { makerPresetIndex = it; makerPuzzles = emptyList(); makerGeneration = 0 },
            onCustomMode = { makerCustomMode = it; makerPuzzles = emptyList(); makerGeneration = 0 },
            onRows = { makerRows = it; makerPuzzles = emptyList(); makerGeneration = 0 },
            onColumns = { makerColumns = it; makerPuzzles = emptyList(); makerGeneration = 0 },
            onRange = { makerRange = it; makerPuzzles = emptyList(); makerGeneration = 0 },
            onOperation = { operation ->
                val updated = if (operation in makerOperations) makerOperations - operation else makerOperations + operation
                makerOperationNames = updated.joinToString(",") { it.name }
                makerPuzzles = emptyList()
                makerGeneration = 0
            },
            onTable = { table ->
                val updated = if (table in makerTables) makerTables - table else makerTables + table
                makerTableNames = updated.sorted().joinToString(",")
                makerPuzzles = emptyList()
                makerGeneration = 0
            },
            onPuzzleCount = { makerPuzzleCount = it; makerPuzzles = emptyList(); makerGeneration = 0 },
            onAnswerKey = { makerAnswerKey = it },
            onGenerate = { makerGeneration = if (makerGeneration == 0) 1 else makerGeneration + 1 },
            onExport = { onPrintBatch(makerPuzzles, makerAnswerKey) },
            onBack = { pageName = CircuitPage.MENU.name },
        )
        CircuitPage.GAME -> if (gamePuzzle == null) {
            CircuitGameLoading(
                error = gameGenerationError,
                generating = gameGenerating,
                onRetry = { gameGenerationError = null; seed++ },
                onBack = {
                    pageName = when (playType) {
                        CircuitPlayType.STORY -> CircuitPage.LEVELS.name
                        CircuitPlayType.QUICK, CircuitPlayType.QUICK_CUSTOM -> CircuitPage.QUICK.name
                        CircuitPlayType.MAKER_PREVIEW -> CircuitPage.MAKER.name
                    }
                },
            )
        } else AdvancedCircuitGame(
            puzzle = requireNotNull(gamePuzzle),
            title = when {
                playType == CircuitPlayType.STORY -> "${circuitAlien(chapter).name} $level"
                requireNotNull(gamePuzzle).settings.hiddenMode -> "Hidden Mode"
                else -> "Quick Play"
            },
            playerName = store.activeProfile()?.name.orEmpty(),
            isStoryMode = playType == CircuitPlayType.STORY,
            reviewSolution = solutionReview,
            store = store,
            soundEnabled = soundEnabled,
            soundVolume = soundVolume,
            musicEnabled = musicEnabled,
            onMusicChanged = onMusicChanged,
            onFinished = { won, mistakes, elapsed, points ->
                lastWon = won
                lastMistakes = mistakes
                lastElapsed = elapsed
                lastPoints = points
                if (playType == CircuitPlayType.STORY) {
                    store.recordCircuitAttempt(
                        chapter,
                        level,
                        AdvancedCircuitGenerator.calculateStars(mistakes),
                        elapsed,
                        won,
                    )
                }
                if (points > 0) onPuzzleComplete(points)
                pageName = CircuitPage.SUMMARY.name
            },
            onPrint = { onPrintPuzzle(requireNotNull(gamePuzzle)) },
            onNewPuzzle = { seed++; gamePuzzle = null; gameGenerationError = null },
            onBack = {
                pageName = when (playType) {
                    CircuitPlayType.STORY -> CircuitPage.LEVELS.name
                    CircuitPlayType.QUICK, CircuitPlayType.QUICK_CUSTOM -> CircuitPage.QUICK.name
                    CircuitPlayType.MAKER_PREVIEW -> CircuitPage.MAKER.name
                }
            },
        )
        CircuitPage.SUMMARY -> CircuitSummary(
            won = lastWon,
            mistakes = lastMistakes,
            elapsedMillis = lastElapsed,
            points = lastPoints,
            hiddenMode = gamePuzzle?.settings?.hiddenMode ?: settings.hiddenMode,
            playerName = store.activeProfile()?.name.orEmpty(),
            stars = AdvancedCircuitGenerator.calculateStars(lastMistakes),
            musicEnabled = musicEnabled,
            musicVolume = store.musicVolume,
            storyChapter = chapter.takeIf { playType == CircuitPlayType.STORY },
            storyLevel = level.takeIf { playType == CircuitPlayType.STORY },
            onReplay = {
                solutionReview = false
                seed++
                gamePuzzle = null
                gameGenerationError = null
                pageName = CircuitPage.GAME.name
            },
            onSeeSolution = if (!lastWon) ({
                solutionReview = true
                pageName = CircuitPage.GAME.name
            }) else null,
            onChangeDifficulty = {
                solutionReview = false
                pageName = CircuitPage.QUICK.name
            },
            onExit = {
                solutionReview = false
                pageName = if (playType == CircuitPlayType.STORY) CircuitPage.LEVELS.name else CircuitPage.MENU.name
            },
            onContinue = {
                solutionReview = false
                if (playType == CircuitPlayType.STORY && lastWon && level < 6) {
                    level += 1
                    seed += 1
                    gamePuzzle = null
                    gameGenerationError = null
                    pageName = CircuitPage.GAME.name
                } else if (playType == CircuitPlayType.STORY && lastWon && level == 7 && chapter < 10) {
                    chapter += 1
                    level = 1
                    seed += 1
                    gamePuzzle = null
                    gameGenerationError = null
                    pageName = CircuitPage.GAME.name
                } else if (playType == CircuitPlayType.STORY) {
                    pageName = CircuitPage.LEVELS.name
                } else {
                    pageName = CircuitPage.QUICK.name
                }
            },
        )
    }
}

@Composable
private fun CircuitHome(
    totalStars: Int,
    onQuick: () -> Unit,
    onStory: () -> Unit,
    onMaker: () -> Unit,
    onBack: () -> Unit,
) {
    SpaceBackground {
        Column(Modifier.fillMaxSize().navigationBarsPadding()) {
            ScreenHeader("Circuit Challenge", onBack)
            LazyColumn(
                Modifier.fillMaxSize().widthIn(max = 680.dp).align(Alignment.CenterHorizontally),
                contentPadding = PaddingValues(24.dp),
                verticalArrangement = Arrangement.spacedBy(16.dp),
            ) {
                item {
                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        Icon(Icons.Rounded.AutoAwesome, null, tint = MaxColors.Primary)
                        Text("Power up the path", style = MaterialTheme.typography.headlineMedium)
                        Text(
                            "Solve the expression in your current cell, then choose the connector with the matching answer.",
                            color = MaxColors.TextSecondary,
                            textAlign = TextAlign.Center,
                        )
                    }
                }
                item { CircuitMenuCard("Story Mode", "10 chapters · 7 levels each · $totalStars stars", Icons.Rounded.RocketLaunch, onStory) }
                item { CircuitMenuCard("Quick Play", "Ten carefully stepped difficulty presets", Icons.Rounded.AutoAwesome, onQuick) }
                item { CircuitMenuCard("Puzzle Maker", "Choose operations, range, tables and grid", Icons.Rounded.Build, onMaker) }
            }
        }
    }
}

@Composable
private fun CircuitMenuCard(
    title: String,
    subtitle: String,
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    action: () -> Unit,
) {
    GameCard(Modifier.fillMaxWidth().clickable(onClick = action)) {
        Row(
            Modifier.padding(20.dp),
            horizontalArrangement = Arrangement.spacedBy(16.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Icon(icon, null, tint = MaxColors.Cyan)
            Column(Modifier.weight(1f)) {
                Text(title, style = MaterialTheme.typography.titleLarge)
                Text(subtitle, color = MaxColors.TextSecondary)
            }
        }
    }
}

@Composable
private fun StoryChapterPicker(store: PlayerStore, onChapter: (Int) -> Unit, onBack: () -> Unit) {
    SpaceBackground {
        Column(Modifier.fillMaxSize().navigationBarsPadding()) {
            ScreenHeader("Story Mode", onBack)
            LazyVerticalGrid(
                columns = GridCells.Adaptive(170.dp),
                contentPadding = PaddingValues(18.dp),
                horizontalArrangement = Arrangement.spacedBy(12.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                items((1..10).toList()) { chapter ->
                    val unlocked = chapter == 1 || store.circuitLevelRecord(chapter - 1, 7).stars > 0
                    val stars = (1..7).sumOf { store.circuitLevelRecord(chapter, it).stars }
                    GameCard(
                        Modifier
                            .fillMaxWidth()
                            .clickable(enabled = unlocked) { onChapter(chapter) }
                            .semantics {
                                contentDescription = if (unlocked) {
                                    "Chapter $chapter, $stars of 21 stars"
                                } else {
                                    "Chapter $chapter, locked"
                                }
                            },
                    ) {
                        Column(
                            Modifier.padding(18.dp),
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(6.dp),
                        ) {
                            Text(if (unlocked) chapterAlien(chapter) else "🔒", style = MaterialTheme.typography.displaySmall)
                            Text("Chapter $chapter", fontWeight = FontWeight.ExtraBold)
                            Text("★ $stars / 21", color = if (unlocked) MaxColors.Gold else MaxColors.TextSecondary)
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun StoryLevelPicker(
    chapter: Int,
    store: PlayerStore,
    onPlay: (Int) -> Unit,
    onBack: () -> Unit,
) {
    SpaceBackground {
        Column(Modifier.fillMaxSize()) {
            ScreenHeader("Chapter $chapter ${chapterAlien(chapter)}", onBack)
            LazyVerticalGrid(
                columns = GridCells.Adaptive(140.dp),
                contentPadding = PaddingValues(22.dp),
                horizontalArrangement = Arrangement.spacedBy(14.dp),
                verticalArrangement = Arrangement.spacedBy(14.dp),
            ) {
                items((1..7).toList()) { level ->
                    val record = store.circuitLevelRecord(chapter, level)
                    val unlocked = store.isCircuitLevelUnlocked(chapter, level)
                    GameCard(
                        Modifier.fillMaxWidth().clickable(enabled = unlocked) { onPlay(level) },
                    ) {
                        Column(
                            Modifier.padding(18.dp),
                            horizontalAlignment = Alignment.CenterHorizontally,
                        ) {
                            if (!unlocked) Icon(Icons.Rounded.Lock, "Locked", tint = MaxColors.TextSecondary)
                            Text(
                                "${('A'.code + level - 1).toChar()}",
                                style = MaterialTheme.typography.headlineMedium,
                                color = if (unlocked) Color.White else MaxColors.TextSecondary,
                            )
                            Text(
                                if (record.stars > 0) "★".repeat(record.stars) else "Not played",
                                color = if (record.stars > 0) MaxColors.Gold else MaxColors.TextSecondary,
                            )
                            if (level == 7) Text("Hidden", color = MaxColors.Purple)
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun QuickPlayPicker(
    selected: Int,
    onSelected: (Int) -> Unit,
    onPlay: () -> Unit,
    onBack: () -> Unit,
) {
    SpaceBackground {
        Column(Modifier.fillMaxSize().navigationBarsPadding()) {
            ScreenHeader("Quick Play", onBack)
            LazyColumn(
                Modifier.weight(1f).fillMaxWidth().widthIn(max = 680.dp).align(Alignment.CenterHorizontally),
                contentPadding = PaddingValues(18.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                items(AdvancedCircuitGenerator.presets.indices.toList()) { index ->
                    val preset = AdvancedCircuitGenerator.presets[index]
                    OutlinedButton(
                        onClick = { onSelected(index) },
                        border = BorderStroke(if (selected == index) 3.dp else 1.dp, if (selected == index) MaxColors.Cyan else MaxColors.TextSecondary),
                        shape = RoundedCornerShape(18.dp),
                        modifier = Modifier.fillMaxWidth().height(64.dp),
                    ) {
                        Text("${index + 1}. ${preset.name}", modifier = Modifier.weight(1f), textAlign = TextAlign.Start)
                        Text("${preset.rows}×${preset.columns}", color = MaxColors.TextSecondary)
                    }
                }
            }
            PrimaryAction("Start ${AdvancedCircuitGenerator.presets[selected].name}", onPlay, Modifier.fillMaxWidth().padding(18.dp))
        }
    }
}

@Composable
private fun PuzzleMaker(
    rows: Int,
    columns: Int,
    range: Int,
    operations: Set<CircuitOperation>,
    tables: Set<Int>,
    hiddenMode: Boolean,
    onRows: (Int) -> Unit,
    onColumns: (Int) -> Unit,
    onRange: (Int) -> Unit,
    onOperation: (CircuitOperation) -> Unit,
    onTable: (Int) -> Unit,
    onHidden: (Boolean) -> Unit,
    onPlay: () -> Unit,
    onBack: () -> Unit,
) {
    SpaceBackground {
        Column(Modifier.fillMaxSize().navigationBarsPadding()) {
            ScreenHeader("Puzzle Maker", onBack)
            LazyColumn(
                Modifier.weight(1f).fillMaxWidth().widthIn(max = 720.dp).align(Alignment.CenterHorizontally),
                contentPadding = PaddingValues(20.dp),
                verticalArrangement = Arrangement.spacedBy(18.dp),
            ) {
                item {
                    GameCard(Modifier.fillMaxWidth()) {
                        Column(Modifier.padding(18.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                            Text("Operations", style = MaterialTheme.typography.titleLarge)
                            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                CircuitOperation.entries.forEach { operation ->
                                    FilterChip(
                                        selected = operation in operations,
                                        onClick = { onOperation(operation) },
                                        label = { Text(operation.symbol) },
                                    )
                                }
                            }
                        }
                    }
                }
                item {
                    GameCard(Modifier.fillMaxWidth()) {
                        FilterChip(
                            selected = hiddenMode,
                            onClick = { onHidden(!hiddenMode) },
                            label = {
                                Column(Modifier.padding(vertical = 6.dp)) {
                                    Text("Hidden mode", fontWeight = FontWeight.Bold)
                                    Text("Save all feedback until the finish", color = MaxColors.TextSecondary)
                                }
                            },
                            modifier = Modifier.fillMaxWidth().padding(10.dp),
                        )
                    }
                }
                item {
                    GameCard(Modifier.fillMaxWidth()) {
                        Column(Modifier.padding(18.dp)) {
                            Text("Number range: 1–$range", style = MaterialTheme.typography.titleLarge)
                            Slider(
                                value = range.toFloat(),
                                onValueChange = { onRange(it.toInt()) },
                                valueRange = 10f..144f,
                                steps = 133,
                            )
                        }
                    }
                }
                if (CircuitOperation.MULTIPLY in operations || CircuitOperation.DIVIDE in operations) {
                    item {
                        GameCard(Modifier.fillMaxWidth()) {
                            Column(Modifier.padding(18.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                Text("Times tables", style = MaterialTheme.typography.titleLarge)
                                Text("Leave all clear to mix tables 2–12.", color = MaxColors.TextSecondary)
                                repeat(2) { row ->
                                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                        (2..12).drop(row * 6).take(if (row == 0) 6 else 5).forEach { table ->
                                            FilterChip(
                                                selected = table in tables,
                                                onClick = { onTable(table) },
                                                label = { Text("$table") },
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
                item {
                    GameCard(Modifier.fillMaxWidth()) {
                        Column(Modifier.padding(18.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                            Text("Grid: $rows × $columns", style = MaterialTheme.typography.titleLarge)
                            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                (3..6).forEach { option ->
                                    FilterChip(selected = rows == option, onClick = { onRows(option) }, label = { Text("$option rows") })
                                }
                            }
                            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                (4..8).forEach { option ->
                                    FilterChip(selected = columns == option, onClick = { onColumns(option) }, label = { Text("$option") })
                                }
                            }
                        }
                    }
                }
            }
            PrimaryAction("Build my puzzle", onPlay, Modifier.fillMaxWidth().padding(18.dp))
        }
    }
}

@Composable
private fun CircuitGameLoading(
    error: String?,
    generating: Boolean,
    onRetry: () -> Unit,
    onBack: () -> Unit,
) {
    SpaceBackground {
        Column(
            Modifier.fillMaxSize().navigationBarsPadding(),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center,
        ) {
            if (error != null) {
                Text("⚠️", fontSize = 48.sp)
                Spacer(Modifier.height(12.dp))
                Text(error, color = Color(0xFFEF4444), textAlign = TextAlign.Center, modifier = Modifier.padding(horizontal = 24.dp))
                Spacer(Modifier.height(16.dp))
                PrimaryAction("Try Again", onRetry, Modifier.widthIn(min = 180.dp))
                TextButton(onClick = onBack) { Text("Back", color = MaxColors.TextSecondary) }
            } else {
                androidx.compose.material3.CircularProgressIndicator(color = MaxColors.Primary, modifier = Modifier.size(48.dp))
                Spacer(Modifier.height(16.dp))
                Text(if (generating) "Generating puzzle..." else "Preparing puzzle...", color = MaxColors.TextSecondary)
            }
        }
    }
}

@Composable
private fun AdvancedCircuitGame(
    puzzle: AdvancedCircuitPuzzle,
    title: String,
    playerName: String,
    isStoryMode: Boolean,
    reviewSolution: Boolean,
    store: PlayerStore,
    soundEnabled: Boolean,
    soundVolume: Float,
    musicEnabled: Boolean,
    onMusicChanged: (Boolean) -> Unit,
    onFinished: (Boolean, Int, Long, Int) -> Unit,
    onPrint: () -> Unit,
    onNewPuzzle: () -> Unit,
    onBack: () -> Unit,
) {
    val feedback = rememberGameFeedback(soundEnabled, soundVolume)
    val puzzleKey = puzzle.hashCode()
    var currentRow by rememberSaveable(puzzleKey) { mutableIntStateOf(0) }
    var currentColumn by rememberSaveable(puzzleKey) { mutableIntStateOf(0) }
    var visitedValue by rememberSaveable(puzzleKey) { mutableStateOf("0,0") }
    var traversedValue by rememberSaveable(puzzleKey) { mutableStateOf("") }
    var mistakes by rememberSaveable(puzzle.hashCode()) { mutableIntStateOf(0) }
    var lives by rememberSaveable(puzzle.hashCode()) { mutableIntStateOf(5) }
    var puzzlePoints by rememberSaveable(puzzle.hashCode()) { mutableIntStateOf(0) }
    var startedAt by rememberSaveable(puzzle.hashCode()) { mutableLongStateOf(0L) }
    var elapsedMillis by rememberSaveable(puzzle.hashCode()) { mutableLongStateOf(0L) }
    var message by rememberSaveable(puzzle.hashCode()) {
        mutableStateOf(
            if (puzzle.settings.hiddenMode) {
                "Hidden mode: choose a route. Results stay hidden until FINISH."
            } else {
                "Solve the glowing hex, then tap the hex beyond its answer."
            },
        )
    }
    var finished by rememberSaveable(puzzle.hashCode(), reviewSolution) { mutableStateOf(reviewSolution) }
    var won by rememberSaveable(puzzle.hashCode()) { mutableStateOf(false) }
    var showSolution by rememberSaveable(puzzle.hashCode(), reviewSolution) { mutableStateOf(reviewSolution) }
    var showRestartDialog by rememberSaveable(puzzle.hashCode()) { mutableStateOf(false) }
    var showNewPuzzleDialog by rememberSaveable(puzzle.hashCode()) { mutableStateOf(false) }
    var showExitDialog by rememberSaveable(puzzle.hashCode()) { mutableStateOf(false) }
    var confirmationStartedAt by rememberSaveable(puzzle.hashCode()) { mutableLongStateOf(0L) }
    var showTutorial by rememberSaveable(puzzle.hashCode()) { mutableStateOf(!reviewSolution && !store.hasCompletedCircuitTutorial) }
    var showStoryIntro by rememberSaveable(puzzle.hashCode()) { mutableStateOf(isStoryMode && !reviewSolution) }
    var completionReported by rememberSaveable(puzzle.hashCode(), reviewSolution) { mutableStateOf(reviewSolution) }
    var wrongCellValue by rememberSaveable(puzzle.hashCode()) { mutableStateOf("") }
    var wrongEdgeValue by rememberSaveable(puzzle.hashCode()) { mutableStateOf("") }
    val current = CircuitCoordinate(currentRow, currentColumn)
    val visited = decodeCircuitCoordinates(visitedValue)
    val traversed = traversedValue.split(';').filter(String::isNotBlank).toSet()
    val wrongCell = wrongCellValue.takeIf(String::isNotBlank)?.let(::decodeCircuitCoordinate)

    LaunchedEffect(startedAt, finished, showExitDialog, showNewPuzzleDialog) {
        if (startedAt == 0L) {
            elapsedMillis = 0L
            return@LaunchedEffect
        }
        while (!finished && !showExitDialog && !showNewPuzzleDialog) {
            elapsedMillis = android.os.SystemClock.elapsedRealtime() - startedAt
            delay(250)
        }
        elapsedMillis = android.os.SystemClock.elapsedRealtime() - startedAt
    }

    LaunchedEffect(wrongEdgeValue) {
        if (wrongEdgeValue.isNotBlank()) {
            delay(550)
            wrongCellValue = ""
            wrongEdgeValue = ""
        }
    }

    LaunchedEffect(finished, won, showSolution) {
        if (finished && !showSolution && !completionReported) {
            delay(if (puzzle.settings.hiddenMode) 500 else 1_200)
            completionReported = true
            onFinished(won, mistakes, elapsedMillis, puzzlePoints)
        }
    }

    LaunchedEffect(showStoryIntro) {
        if (showStoryIntro) {
            delay(2_500)
            showStoryIntro = false
        }
    }

    fun resetPuzzle() {
        currentRow = 0
        currentColumn = 0
        visitedValue = "0,0"
        traversedValue = ""
        mistakes = 0
        lives = 5
        puzzlePoints = 0
        startedAt = 0L
        elapsedMillis = 0L
        finished = false
        won = false
        showSolution = false
        completionReported = false
        wrongCellValue = ""
        wrongEdgeValue = ""
        message = if (puzzle.settings.hiddenMode) {
            "Hidden mode: choose a route. Results stay hidden until FINISH."
        } else {
            "Solve the glowing hex, then tap the hex beyond its answer."
        }
    }

    fun pauseForConfirmation() {
        if (startedAt != 0L && confirmationStartedAt == 0L) {
            confirmationStartedAt = android.os.SystemClock.elapsedRealtime()
        }
    }

    fun resumeAfterConfirmation() {
        if (confirmationStartedAt != 0L && startedAt != 0L) {
            startedAt += android.os.SystemClock.elapsedRealtime() - confirmationStartedAt
        }
        confirmationStartedAt = 0L
    }

    fun choose(target: CircuitCoordinate) {
        if (finished) return
        // Read the saveable state inside the callback. Compose may retain an existing
        // click modifier while the current-cell value rendered above has changed.
        val activeCurrent = CircuitCoordinate(currentRow, currentColumn)
        val activeNode = puzzle.node(activeCurrent)
        val activeVisited = decodeCircuitCoordinates(visitedValue)
        val activeTraversed = traversedValue.split(';').filter(String::isNotBlank).toSet()
        if (!isCircuitAdjacent(activeCurrent, target) || target in activeVisited) return
        val connector = puzzle.connectors.firstOrNull {
            it.touches(activeCurrent) && it.other(activeCurrent) == target
        } ?: return
        if (startedAt == 0L) startedAt = android.os.SystemClock.elapsedRealtime()
        val correct = connector.value == activeNode.answer
        if (!correct) {
            mistakes++
            if (!puzzle.settings.hiddenMode) {
                lives--
                feedback.incorrect()
                wrongCellValue = "${target.row},${target.column}"
                wrongEdgeValue = circuitEdgeKey(activeCurrent, target)
                message = "That connector is ${connector.value}. Solve ${activeNode.expression} again."
                if (lives <= 0) {
                    finished = true
                    won = false
                    message = "Out of lives. Reveal the route, then continue."
                }
                return
            }
        } else {
            puzzlePoints += 10
            if (!puzzle.settings.hiddenMode) feedback.correct()
        }

        val updatedVisited = activeVisited + target
        val updatedTraversed = activeTraversed + circuitEdgeKey(activeCurrent, target)
        currentRow = target.row
        currentColumn = target.column
        visitedValue = encodeCircuitCoordinates(updatedVisited)
        traversedValue = updatedTraversed.joinToString(";")

        if (puzzle.node(target).isFinish) {
            finished = true
            won = if (puzzle.settings.hiddenMode) mistakes == 0 else true
            if (won) {
                feedback.complete()
                message = "Circuit complete!"
            } else {
                feedback.incorrect()
                message = "Route checked. Reveal the correct circuit, then continue."
            }
        } else {
            message = if (puzzle.settings.hiddenMode) {
                "Route saved. Solve the new hex."
            } else {
                "Powered! Solve the glowing hex."
            }
        }
    }

    SpaceBackground {
        BoxWithConstraints(Modifier.fillMaxSize().navigationBarsPadding()) {
            val landscape = maxWidth > maxHeight
            if (landscape) {
                Row(Modifier.fillMaxSize()) {
                    CircuitControlRail(
                        onBack = { pauseForConfirmation(); showExitDialog = true },
                        musicEnabled = musicEnabled,
                        onMusicChanged = onMusicChanged,
                        onReset = if (isStoryMode) null else ::resetPuzzle,
                        onNewPuzzle = { if (isStoryMode) { pauseForConfirmation(); showNewPuzzleDialog = true } else onNewPuzzle() },
                        showSolution = finished && !won && !showSolution,
                        showingSolution = showSolution,
                        onShowSolution = {
                            showSolution = true
                            message = "Correct route revealed. Follow the green circuit."
                        },
                        onContinue = {
                            if (!completionReported) {
                                completionReported = true
                                onFinished(false, mistakes, elapsedMillis, puzzlePoints)
                            }
                        },
                    )
                    Box(Modifier.weight(1f).fillMaxSize()) {
                        CircuitPuzzleBoard(
                            puzzle = puzzle,
                            current = current,
                            visited = visited,
                            traversedEdges = traversed,
                            wrongCell = wrongCell,
                            wrongEdge = wrongEdgeValue.takeIf(String::isNotBlank),
                            showSolution = showSolution,
                            disabled = finished,
                            onCellTap = ::choose,
                            modifier = Modifier.fillMaxSize().padding(vertical = 6.dp),
                        )
                        Text(
                            message,
                            color = Color.White,
                            textAlign = TextAlign.Center,
                            style = MaterialTheme.typography.bodyMedium,
                            modifier = Modifier
                                .align(Alignment.BottomCenter)
                                .padding(horizontal = 14.dp, vertical = 8.dp),
                        )
                    }
                    CircuitStatusRail(
                        hiddenMode = puzzle.settings.hiddenMode,
                        lives = lives,
                        elapsedMillis = elapsedMillis,
                        points = puzzlePoints,
                    )
                }
            } else {
                Column(Modifier.fillMaxSize()) {
                    CircuitGameHeader(
                        title = title,
                        onBack = { pauseForConfirmation(); showExitDialog = true },
                        musicEnabled = musicEnabled,
                        onMusicChanged = onMusicChanged,
                        hiddenMode = puzzle.settings.hiddenMode,
                        lives = lives,
                        elapsedMillis = elapsedMillis,
                        points = puzzlePoints,
                    )
                    CircuitPuzzleBoard(
                        puzzle = puzzle,
                        current = current,
                        visited = visited,
                        traversedEdges = traversed,
                        wrongCell = wrongCell,
                        wrongEdge = wrongEdgeValue.takeIf(String::isNotBlank),
                        showSolution = showSolution,
                        disabled = finished,
                        onCellTap = ::choose,
                        modifier = Modifier.weight(1f).fillMaxWidth(),
                    )
                    CircuitActionBar(
                        onReset = if (isStoryMode) null else ::resetPuzzle,
                        onNewPuzzle = { if (isStoryMode) { pauseForConfirmation(); showNewPuzzleDialog = true } else onNewPuzzle() },
                        showSolution = finished && !won && !showSolution,
                        showingSolution = showSolution,
                        onShowSolution = {
                            showSolution = true
                            message = "Correct route revealed. Follow the green circuit."
                        },
                        onContinue = {
                            if (!completionReported) {
                                completionReported = true
                                onFinished(false, mistakes, elapsedMillis, puzzlePoints)
                            }
                        },
                    )
                }
            }
            if (finished && !showSolution && !completionReported) {
                Box(Modifier.fillMaxSize().background(Color.Black.copy(alpha = 0.5f)), contentAlignment = Alignment.Center) {
                    Column(horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(12.dp)) {
                        Text(if (won) "✓" else "✕", color = if (won) MaxColors.Primary else Color(0xFFE94560), fontSize = 64.sp, fontWeight = FontWeight.Bold)
                        Text(
                            when {
                                won -> "Puzzle Complete!"
                                puzzle.settings.hiddenMode -> "Check Your Route"
                                else -> "Out of Lives"
                            },
                            color = Color.White,
                            fontSize = 24.sp,
                            fontWeight = FontWeight.Bold,
                        )
                    }
                }
            }
        }
    }
    if (showTutorial) {
        CircuitTutorialOverlay(
            expression = puzzle.node(CircuitCoordinate(0, 0)).expression,
            answer = puzzle.node(CircuitCoordinate(0, 0)).answer,
            onDismiss = {
                store.completeCircuitTutorial()
                showTutorial = false
            },
        )
    }
    if (showStoryIntro) {
        CircuitStoryIntroOverlay(
            alien = circuitAlien((1..10).firstOrNull { circuitAlien(it).name == title.substringBeforeLast(" ") } ?: 1),
            title = title,
            hiddenMode = puzzle.settings.hiddenMode,
            playerName = playerName,
            onDismiss = { showStoryIntro = false },
        )
    }
    if (showExitDialog) {
        CircuitConfirmationOverlay(
            title = "Exit Puzzle?",
            message = "Your progress on this puzzle will be lost.",
            primaryLabel = "Continue Playing",
            primaryColor = MaxColors.SpaceDark,
            onPrimary = { resumeAfterConfirmation(); showExitDialog = false },
            secondaryLabel = "Exit",
            secondaryColor = Color(0xFFE94560),
            onSecondary = onBack,
        )
    }
    if (showRestartDialog) {
        AlertDialog(
            onDismissRequest = { showRestartDialog = false },
            title = { Text("Restart this circuit?") },
            text = { Text("The current route will return to START.") },
            confirmButton = {
                TextButton(onClick = {
                    resetPuzzle()
                    showRestartDialog = false
                }) { Text("Restart") }
            },
            dismissButton = { TextButton(onClick = { showRestartDialog = false }) { Text("Keep playing") } },
        )
    }
    if (showNewPuzzleDialog) {
        CircuitConfirmationOverlay(
            title = "Try a New Puzzle?",
            message = "You will leave this puzzle and start a fresh one.",
            primaryLabel = "Keep This One",
            primaryColor = MaxColors.Primary,
            onPrimary = { resumeAfterConfirmation(); showNewPuzzleDialog = false },
            secondaryLabel = "Start New",
            secondaryColor = MaxColors.SpaceDark,
            onSecondary = { showNewPuzzleDialog = false; onNewPuzzle() },
        )
    }
}

@Composable
private fun CircuitGameHeader(
    title: String,
    onBack: () -> Unit,
    musicEnabled: Boolean,
    onMusicChanged: (Boolean) -> Unit,
    hiddenMode: Boolean,
    lives: Int,
    elapsedMillis: Long,
    points: Int,
) {
    Row(
        Modifier.fillMaxWidth().background(MaxColors.SpaceDark.copy(alpha = 0.95f)).padding(horizontal = 12.dp, vertical = 8.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        MaxIconButton(Icons.AutoMirrored.Rounded.ArrowBack, "Back", onBack)
        MaxIconButton(
            if (musicEnabled) Icons.Rounded.MusicNote else Icons.Rounded.MusicOff,
            if (musicEnabled) "Mute music" else "Play music",
        ) { onMusicChanged(!musicEnabled) }
        Text(title, color = Color.White, fontSize = 16.sp, fontWeight = FontWeight.Bold, maxLines = 1, modifier = Modifier.weight(1f))
        if (!hiddenMode) {
            Text((0 until 5).joinToString("") { if (it < lives) "♥" else "♡" }, color = Color(0xFFFF3366), fontWeight = FontWeight.Bold)
        }
        Text("◷ ${formatCircuitTime(elapsedMillis)}", color = Color.White, fontWeight = FontWeight.ExtraBold,
            modifier = Modifier.background(MaxColors.SpaceRaised, RoundedCornerShape(8.dp)).padding(horizontal = 8.dp, vertical = 6.dp))
        if (!hiddenMode) {
            Text("⚡ $points", color = MaxColors.Gold, fontWeight = FontWeight.ExtraBold,
                modifier = Modifier.background(MaxColors.SpaceRaised, RoundedCornerShape(8.dp)).padding(horizontal = 8.dp, vertical = 6.dp))
        }
    }
}

@Composable
private fun CircuitTutorialOverlay(expression: String, answer: Int, onDismiss: () -> Unit) {
    Box(
        Modifier.fillMaxSize().background(Color.Black.copy(alpha = 0.72f)).clickable(enabled = false) {},
        contentAlignment = Alignment.Center,
    ) {
        Column(
            Modifier.padding(24.dp).widthIn(max = 480.dp).background(MaxColors.SpaceRaised, RoundedCornerShape(20.dp)).padding(28.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(18.dp),
        ) {
            Text("⚡", fontSize = 36.sp, color = MaxColors.Primary)
            Text("How to play", color = Color.White, fontSize = 24.sp, fontWeight = FontWeight.Bold)
            Column(horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Text("1. Solve the glowing hex: $expression", color = Color.White, fontSize = 17.sp, fontWeight = FontWeight.SemiBold, textAlign = TextAlign.Center)
                Text("2. Find the connector marked $answer", color = Color.White, fontSize = 17.sp, fontWeight = FontWeight.SemiBold, textAlign = TextAlign.Center)
                Text("3. Tap the hex at the other end", color = Color.White, fontSize = 17.sp, fontWeight = FontWeight.SemiBold, textAlign = TextAlign.Center)
            }
            Text("Keep matching answers until you reach FINISH.", color = MaxColors.TextSecondary, textAlign = TextAlign.Center)
            Button(onClick = onDismiss, modifier = Modifier.widthIn(min = 180.dp).height(48.dp), colors = ButtonDefaults.buttonColors(containerColor = MaxColors.Primary)) {
                Text("Let me try", color = Color.White, fontWeight = FontWeight.Bold)
            }
        }
    }
}

@Composable
private fun CircuitStoryIntroOverlay(
    alien: CircuitAlien,
    title: String,
    hiddenMode: Boolean,
    playerName: String,
    onDismiss: () -> Unit,
) {
    CircuitSplashBackground(0.55f) {
        Column(
            Modifier.fillMaxSize().clickable(onClick = onDismiss).padding(24.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center,
        ) {
            Image(painterResource(alien.image), alien.name, Modifier.size(200.dp), contentScale = ContentScale.Fit)
            Text(
                alien.intro(playerName = playerName, hiddenMode = hiddenMode),
                color = MaxColors.SpaceDark,
                fontSize = 18.sp,
                fontWeight = FontWeight.Medium,
                textAlign = TextAlign.Center,
                modifier = Modifier.widthIn(max = 430.dp).background(Color.White, RoundedCornerShape(18.dp)).padding(18.dp),
            )
            Spacer(Modifier.height(20.dp))
            Text(title, color = Color.White, fontSize = 24.sp, fontWeight = FontWeight.Bold)
            Spacer(Modifier.height(24.dp))
            Text("Tap to start", color = MaxColors.TextSecondary)
        }
    }
}

@Composable
private fun CircuitConfirmationOverlay(
    title: String,
    message: String,
    primaryLabel: String,
    primaryColor: Color,
    onPrimary: () -> Unit,
    secondaryLabel: String,
    secondaryColor: Color,
    onSecondary: () -> Unit,
) {
    Box(
        Modifier.fillMaxSize().background(Color.Black.copy(alpha = 0.60f)).clickable(enabled = false) {},
        contentAlignment = Alignment.Center,
    ) {
        Column(
            Modifier.padding(24.dp).widthIn(max = 500.dp).background(MaxColors.SpaceRaised, RoundedCornerShape(20.dp)).padding(32.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(20.dp),
        ) {
            Text(title, color = Color.White, fontSize = 22.sp, fontWeight = FontWeight.Bold, textAlign = TextAlign.Center)
            Text(message, color = MaxColors.TextSecondary, fontSize = 15.sp, textAlign = TextAlign.Center)
            Row(horizontalArrangement = Arrangement.spacedBy(16.dp)) {
                Button(onClick = onPrimary, colors = ButtonDefaults.buttonColors(containerColor = primaryColor), modifier = Modifier.height(48.dp)) {
                    Text(primaryLabel, color = Color.White, fontWeight = FontWeight.SemiBold)
                }
                Button(onClick = onSecondary, colors = ButtonDefaults.buttonColors(containerColor = secondaryColor), modifier = Modifier.height(48.dp)) {
                    Text(secondaryLabel, color = Color.White, fontWeight = FontWeight.SemiBold)
                }
            }
        }
    }
}

@Composable
private fun CircuitControlRail(
    onBack: () -> Unit,
    musicEnabled: Boolean,
    onMusicChanged: (Boolean) -> Unit,
    onReset: (() -> Unit)?,
    onNewPuzzle: () -> Unit,
    showSolution: Boolean,
    showingSolution: Boolean,
    onShowSolution: () -> Unit,
    onContinue: () -> Unit,
) {
    Column(
        modifier = Modifier
            .fillMaxHeight()
            .width(68.dp)
            .background(MaxColors.SpaceDark.copy(alpha = 0.94f))
            .padding(horizontal = 8.dp, vertical = 8.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(6.dp),
    ) {
        CircuitRailButton(Icons.AutoMirrored.Rounded.ArrowBack, "Back", onBack)
        CircuitRailButton(
            if (musicEnabled) Icons.Rounded.MusicNote else Icons.Rounded.MusicOff,
            if (musicEnabled) "Music" else "Muted",
        ) { onMusicChanged(!musicEnabled) }
        Spacer(Modifier.weight(1f))
        when {
            showingSolution -> CircuitRailButton(Icons.AutoMirrored.Rounded.ArrowForward, "Results", onContinue)
            showSolution -> CircuitRailButton(Icons.Rounded.Visibility, "Solution", onShowSolution)
        }
        if (onReset != null) CircuitRailButton(Icons.Rounded.RestartAlt, "Reset", onReset)
        CircuitRailButton(Icons.Rounded.AddCircle, "New", onNewPuzzle)
    }
}

@Composable
private fun CircuitRailButton(
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    label: String,
    onClick: () -> Unit,
) {
    Column(horizontalAlignment = Alignment.CenterHorizontally) {
        androidx.compose.material3.IconButton(
            onClick = onClick,
            modifier = Modifier.size(48.dp),
            colors = androidx.compose.material3.IconButtonDefaults.iconButtonColors(
                containerColor = MaxColors.SpaceRaised.copy(alpha = 0.94f),
                contentColor = Color.White,
            ),
        ) {
            Icon(
                icon,
                contentDescription = label,
                modifier = Modifier.size(23.dp),
            )
        }
        Text(
            label,
            color = MaxColors.TextSecondary,
            fontSize = 11.sp,
            fontWeight = FontWeight.Bold,
            maxLines = 1,
        )
    }
}

@Composable
private fun CircuitStatusRail(
    hiddenMode: Boolean,
    lives: Int,
    elapsedMillis: Long,
    points: Int,
) {
    Column(
        modifier = Modifier
            .fillMaxHeight()
            .width(80.dp)
            .background(MaxColors.SpaceDark.copy(alpha = 0.94f))
            .padding(horizontal = 6.dp, vertical = 10.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center,
    ) {
        if (hiddenMode) {
            Icon(Icons.Rounded.Visibility, contentDescription = null, tint = MaxColors.Purple)
            Text("HIDDEN", color = MaxColors.Purple, fontSize = 11.sp, fontWeight = FontWeight.ExtraBold)
        } else {
            Text("LIVES", color = MaxColors.TextSecondary, fontSize = 11.sp, fontWeight = FontWeight.Bold)
            repeat(5) { index ->
                Text(
                    "♥",
                    color = if (index < lives) Color(0xFFFF3366) else Color(0xFF2A2A3A),
                    fontSize = 21.sp,
                    lineHeight = 22.sp,
                )
            }
        }
        Spacer(Modifier.height(14.dp))
        Text("TIME", color = MaxColors.TextSecondary, fontSize = 11.sp, fontWeight = FontWeight.Bold)
        Text(formatCircuitTime(elapsedMillis), color = MaxColors.Teal, fontSize = 16.sp, fontWeight = FontWeight.ExtraBold)
        Spacer(Modifier.height(14.dp))
        if (!hiddenMode) {
            Text("POINTS", color = MaxColors.TextSecondary, fontSize = 10.sp, fontWeight = FontWeight.Bold)
            Text("⚡ $points", color = MaxColors.Gold, fontSize = 15.sp, fontWeight = FontWeight.ExtraBold)
        }
    }
}

@Composable
private fun CircuitStatusStrip(
    hiddenMode: Boolean,
    lives: Int,
    elapsedMillis: Long,
    points: Int,
) {
    Row(
        modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 4.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(
            if (hiddenMode) "◉ HIDDEN" else (0 until 5).joinToString("") { index -> if (index < lives) "♥" else "♡" },
            color = if (hiddenMode) MaxColors.Purple else Color(0xFFFF3366),
            fontWeight = FontWeight.ExtraBold,
        )
        Text(formatCircuitTime(elapsedMillis), color = MaxColors.Teal, fontWeight = FontWeight.ExtraBold)
        if (!hiddenMode) Text("⚡ $points", color = MaxColors.Gold, fontWeight = FontWeight.ExtraBold)
    }
}

@Composable
private fun CircuitActionBar(
    onReset: (() -> Unit)?,
    onNewPuzzle: () -> Unit,
    showSolution: Boolean,
    showingSolution: Boolean,
    onShowSolution: () -> Unit,
    onContinue: () -> Unit,
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .background(MaxColors.SpaceDark.copy(alpha = 0.94f))
            .padding(horizontal = 16.dp, vertical = 16.dp),
        horizontalArrangement = Arrangement.spacedBy(16.dp, Alignment.CenterHorizontally),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        if (onReset != null) CircuitInlineAction(Icons.Rounded.Refresh, "Reset", false, onReset)
        CircuitInlineAction(Icons.Rounded.AutoAwesome, "New", false, onNewPuzzle)
        if (showSolution) CircuitInlineAction(Icons.Rounded.Visibility, "Solution", true, onShowSolution)
        if (showingSolution) CircuitInlineAction(Icons.AutoMirrored.Rounded.ArrowForward, "Continue", true, onContinue)
    }
}

@Composable
private fun CircuitInlineAction(
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    label: String,
    highlighted: Boolean,
    onClick: () -> Unit,
) {
    Row(
        Modifier
            .height(44.dp)
            .background(if (highlighted) MaxColors.Primary.copy(alpha = 0.20f) else MaxColors.SpaceRaised, RoundedCornerShape(10.dp))
            .border(1.dp, if (highlighted) MaxColors.Primary.copy(alpha = 0.5f) else MaxColors.TextSecondary.copy(alpha = 0.3f), RoundedCornerShape(10.dp))
            .clickable(role = androidx.compose.ui.semantics.Role.Button, onClick = onClick)
            .padding(horizontal = 16.dp),
        horizontalArrangement = Arrangement.spacedBy(6.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Icon(icon, contentDescription = null, tint = if (highlighted) MaxColors.Primary else Color.White, modifier = Modifier.size(18.dp))
        Text(label, color = if (highlighted) MaxColors.Primary else Color.White, fontWeight = FontWeight.SemiBold)
    }
}

private fun formatCircuitTime(elapsedMillis: Long): String {
    val totalSeconds = elapsedMillis.coerceAtLeast(0L) / 1000L
    val minutes = totalSeconds / 60L
    val seconds = totalSeconds % 60L
    return "%d:%02d".format(minutes, seconds)
}

private fun encodeCircuitCoordinates(coordinates: Set<CircuitCoordinate>): String =
    coordinates.sortedWith(compareBy({ it.row }, { it.column }))
        .joinToString(";") { "${it.row},${it.column}" }

private fun decodeCircuitCoordinates(value: String): Set<CircuitCoordinate> =
    value.split(';').mapNotNull { encoded ->
        encoded.takeIf(String::isNotBlank)?.let(::decodeCircuitCoordinate)
    }.toSet()

private fun decodeCircuitCoordinate(value: String): CircuitCoordinate? {
    val parts = value.split(',')
    if (parts.size != 2) return null
    val row = parts[0].toIntOrNull() ?: return null
    val column = parts[1].toIntOrNull() ?: return null
    return CircuitCoordinate(row, column)
}

@Composable
private fun CircuitSummary(
    won: Boolean,
    mistakes: Int,
    elapsedMillis: Long,
    points: Int,
    hiddenMode: Boolean,
    playerName: String,
    stars: Int,
    musicEnabled: Boolean,
    musicVolume: Float,
    storyChapter: Int?,
    storyLevel: Int?,
    onReplay: () -> Unit,
    onSeeSolution: (() -> Unit)?,
    onChangeDifficulty: () -> Unit,
    onExit: () -> Unit,
    onContinue: () -> Unit,
) {
    if (won) VictoryMusic(musicEnabled, musicVolume)
    val isStory = storyChapter != null && storyLevel != null
    val isChapterComplete = isStory && won && storyLevel == 7
    val alien = storyChapter?.let(::circuitAlien)
    var phase by rememberSaveable(storyChapter, storyLevel, won, hiddenMode) {
        mutableIntStateOf(when {
            isChapterComplete -> 0
            hiddenMode -> 2
            else -> 1
        })
    }
    LaunchedEffect(phase) {
        when (phase) {
            0 -> { delay(4_500); phase = 2 }
            1 -> { delay(2_000); phase = 2 }
        }
    }
    SpaceBackground {
        BoxWithConstraints(Modifier.fillMaxSize().navigationBarsPadding()) {
            val compact = maxHeight < 700.dp
            val revealCharacterSize = minOf(maxWidth, maxHeight) * 0.56f
            when (phase) {
                0 -> Column(
                    Modifier.fillMaxSize().padding(20.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.Center,
                ) {
                    Text("Chapter Complete!", color = Color.White, fontSize = 32.sp, fontWeight = FontWeight.ExtraBold, textAlign = TextAlign.Center)
                    Text("You finished Chapter $storyChapter!", color = MaxColors.TextSecondary, fontSize = 18.sp)
                    Spacer(Modifier.height(16.dp))
                    alien?.let { Image(painterResource(it.image), it.name, Modifier.size(if (compact) 90.dp else 130.dp)) }
                    Spacer(Modifier.height(10.dp))
                    if (storyChapter != null && storyChapter < 10) {
                        val next = circuitAlien(storyChapter + 1)
                        Text("New Friend Unlocked!", color = MaxColors.Gold, fontWeight = FontWeight.Bold)
                        Image(painterResource(next.image), next.name, Modifier.size(if (compact) 140.dp else 220.dp))
                        Text("Meet ${next.name}!", color = Color.White, fontSize = 24.sp, fontWeight = FontWeight.Bold)
                        Text(next.words.joinToString("  •  "), color = next.accent, textAlign = TextAlign.Center)
                    } else {
                        Text("🏆", fontSize = 72.sp)
                        Text("You completed ALL chapters!", color = MaxColors.Gold, fontSize = 22.sp, fontWeight = FontWeight.Bold)
                        Text("You're a Puzzle Master!", color = Color.White, fontSize = 18.sp)
                    }
                    Spacer(Modifier.height(18.dp))
                    PrimaryAction("Continue", { phase = 2 }, Modifier.widthIn(min = 220.dp))
                }
                1 -> Column(
                    Modifier.fillMaxSize().clickable { phase = 2 }.padding(24.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.Center,
                ) {
                    if (alien != null) {
                        Image(painterResource(alien.image), alien.name, Modifier.size(revealCharacterSize), contentScale = ContentScale.Fit)
                        Text(
                            if (won) alien.win(playerName)
                            else if (playerName.isBlank()) "Don't give up! Try again!"
                            else "$playerName, don't give up! Try again!",
                            color = MaxColors.SpaceDark,
                            fontSize = 18.sp,
                            fontWeight = FontWeight.Medium,
                            textAlign = TextAlign.Center,
                            modifier = Modifier.widthIn(max = 440.dp).background(Color.White, RoundedCornerShape(18.dp)).padding(16.dp),
                        )
                    } else {
                        Text(if (won) "🥊" else "🐙", fontSize = if (compact) 110.sp else 190.sp)
                    }
                    Spacer(Modifier.height(20.dp))
                    PrimaryAction("Continue", { phase = 2 }, Modifier.widthIn(min = 220.dp))
                }
                else -> CircuitResultsContent(
                    won = won,
                    mistakes = mistakes,
                    elapsedMillis = elapsedMillis,
                    points = points,
                    hiddenMode = hiddenMode,
                    stars = stars,
                    alien = alien,
                    isStory = isStory,
                    compact = compact,
                    onReplay = onReplay,
                    onSeeSolution = onSeeSolution,
                    onChangeDifficulty = onChangeDifficulty,
                    onExit = onExit,
                    onContinue = onContinue,
                )
            }
        }
    }
}

private fun chapterAlien(chapter: Int): String = circuitAlien(chapter).name

@Composable
private fun CircuitResultsContent(
    won: Boolean,
    mistakes: Int,
    elapsedMillis: Long,
    points: Int,
    hiddenMode: Boolean,
    stars: Int,
    alien: CircuitAlien?,
    isStory: Boolean,
    compact: Boolean,
    onReplay: () -> Unit,
    onSeeSolution: (() -> Unit)?,
    onChangeDifficulty: () -> Unit,
    onExit: () -> Unit,
    onContinue: () -> Unit,
) {
    val correct = points / 10
    val accuracy = if (correct + mistakes == 0) 100 else (correct * 100) / (correct + mistakes)
    Column(
        Modifier.fillMaxSize().padding(if (compact) 12.dp else 24.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(if (compact) 8.dp else 16.dp, Alignment.CenterVertically),
    ) {
        if (!hiddenMode) {
            if (alien != null) Image(painterResource(alien.image), alien.name, Modifier.size(if (compact) 58.dp else 100.dp))
            else Text(if (won) "🥊" else "🐙", fontSize = if (compact) 52.sp else 90.sp)
        }
        GameCard(Modifier.fillMaxWidth().widthIn(max = 520.dp)) {
            Column(
                Modifier.padding(if (compact) 14.dp else 28.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(if (compact) 7.dp else 14.dp),
            ) {
                Text(
                    when {
                        hiddenMode && won -> "Perfect Route!"
                        hiddenMode -> "Try That Route Again"
                        won -> "Puzzle Complete!"
                        else -> "Out of Lives"
                    },
                    color = Color.White,
                    fontSize = if (compact) 22.sp else 28.sp,
                    fontWeight = FontWeight.Bold,
                    textAlign = TextAlign.Center,
                )
                if (hiddenMode) {
                    Text(if (won) "Every move was correct." else "Reach FINISH without a mistake to pass.", color = MaxColors.TextSecondary, textAlign = TextAlign.Center)
                    Text("✓  Correct:  $correct", color = MaxColors.Primary, fontWeight = FontWeight.Bold)
                    Text("✕  Mistakes:  $mistakes", color = Color(0xFFEF4444), fontWeight = FontWeight.Bold)
                    Text("Accuracy:  $accuracy%", color = Color.White)
                    Text("Time:  ${formatCircuitTime(elapsedMillis)}", color = Color.White)
                    Text("Points:  +$points", color = MaxColors.Gold, fontSize = 20.sp, fontWeight = FontWeight.Bold)
                    Text("Mistakes never take away points", color = MaxColors.TextSecondary, fontSize = 13.sp)
                } else if (won) {
                    Text("★".repeat(stars) + "☆".repeat((3 - stars).coerceAtLeast(0)), color = MaxColors.Gold, fontSize = if (compact) 30.sp else 44.sp)
                    Text("Time:  ${formatCircuitTime(elapsedMillis)}", color = Color.White)
                    Text("Points:  +$points", color = MaxColors.Gold, fontWeight = FontWeight.Bold)
                    Text("Mistakes:  $mistakes", color = Color.White)
                } else {
                    Text("You made $correct correct moves before running out of lives.", color = MaxColors.TextSecondary, textAlign = TextAlign.Center)
                    Text("Points:  +$points", color = MaxColors.Gold, fontSize = 20.sp, fontWeight = FontWeight.Bold)
                }
            }
        }
        Column(Modifier.fillMaxWidth().widthIn(max = 520.dp), verticalArrangement = Arrangement.spacedBy(if (compact) 6.dp else 10.dp)) {
            when {
                !won -> {
                    PrimaryAction("Try Again", onReplay, Modifier.fillMaxWidth())
                    if (onSeeSolution != null) SecondaryAction("See Solution", onSeeSolution, Modifier.fillMaxWidth())
                }
                isStory -> {
                    PrimaryAction("Next Level", onContinue, Modifier.fillMaxWidth())
                    SecondaryAction("Retry", onReplay, Modifier.fillMaxWidth())
                }
                else -> {
                    PrimaryAction("Play Again", onReplay, Modifier.fillMaxWidth())
                    SecondaryAction("Change Difficulty", onChangeDifficulty, Modifier.fillMaxWidth())
                }
            }
            TextButton(onClick = onExit, modifier = Modifier.fillMaxWidth().height(44.dp)) { Text("Exit", color = MaxColors.TextSecondary, fontWeight = FontWeight.SemiBold) }
        }
    }
}
