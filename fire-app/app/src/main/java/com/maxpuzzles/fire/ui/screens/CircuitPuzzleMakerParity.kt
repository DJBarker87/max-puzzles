package com.maxpuzzles.fire.ui.screens

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Slider
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.drawIntoCanvas
import androidx.compose.ui.graphics.nativeCanvas
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.maxpuzzles.fire.game.AdvancedCircuitPuzzle
import com.maxpuzzles.fire.game.CircuitOperation
import com.maxpuzzles.fire.ui.theme.MaxColors
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.min
import kotlin.math.sin

@Composable
internal fun IosPuzzleMaker(
    selected: Int,
    customMode: Boolean,
    rows: Int,
    columns: Int,
    range: Int,
    operations: Set<CircuitOperation>,
    tables: Set<Int>,
    puzzleCount: Int,
    answerKey: Boolean,
    puzzles: List<AdvancedCircuitPuzzle>,
    isGenerating: Boolean,
    onSelected: (Int) -> Unit,
    onCustomMode: (Boolean) -> Unit,
    onRows: (Int) -> Unit,
    onColumns: (Int) -> Unit,
    onRange: (Int) -> Unit,
    onOperation: (CircuitOperation) -> Unit,
    onTable: (Int) -> Unit,
    onPuzzleCount: (Int) -> Unit,
    onAnswerKey: (Boolean) -> Unit,
    onGenerate: () -> Unit,
    onExport: () -> Unit,
    onBack: () -> Unit,
) {
    var previewIndex by remember(puzzles.size) { mutableIntStateOf(0) }
    var gateShown by remember { mutableStateOf(false) }
    var gateAnswer by remember { mutableStateOf("") }
    var gateError by remember { mutableStateOf(false) }
    val factorA = remember { (3..9).random() }
    val factorB = remember { (3..9).random() }
    val valid = operations.isNotEmpty() &&
        ((CircuitOperation.MULTIPLY !in operations && CircuitOperation.DIVIDE !in operations) || tables.isNotEmpty())

    CircuitSplashBackground(0.40f) {
        BoxWithConstraints(Modifier.fillMaxSize().navigationBarsPadding()) {
            val landscape = maxWidth > maxHeight
            CircuitParityHeader("Puzzle Maker", onBack)
            if (landscape) {
                Row(
                    Modifier.fillMaxSize().padding(top = 66.dp, start = 16.dp, end = 16.dp, bottom = 12.dp),
                    horizontalArrangement = Arrangement.spacedBy(16.dp),
                ) {
                    Column(
                        Modifier.widthIn(max = 300.dp).weight(0.85f).verticalScroll(rememberScrollState()),
                        verticalArrangement = Arrangement.spacedBy(10.dp),
                    ) {
                        MakerSettings(selected, customMode, rows, columns, range, operations, tables, puzzleCount, answerKey,
                            true, onSelected, onCustomMode, onRows, onColumns, onRange, onOperation, onTable, onPuzzleCount, onAnswerKey)
                    }
                    MakerActions(
                        puzzles, previewIndex, answerKey, puzzleCount, valid, isGenerating, true,
                        onPreview = { previewIndex = it }, onGenerate = onGenerate,
                        onExport = { gateShown = true }, modifier = Modifier.weight(1.15f),
                    )
                }
            } else {
                Column(
                    Modifier.widthIn(max = 400.dp).fillMaxWidth().fillMaxSize()
                        .padding(top = 66.dp, start = 16.dp, end = 16.dp, bottom = 16.dp)
                        .verticalScroll(rememberScrollState()).align(Alignment.TopCenter),
                    verticalArrangement = Arrangement.spacedBy(20.dp),
                ) {
                    CircuitSettingsCard {
                        Text("Create Printable Puzzles", color = Color.White, fontSize = 18.sp, fontWeight = FontWeight.Bold)
                        Text("Generate Circuit Challenge puzzles to print. Each A4 page contains 2 puzzles.", color = MaxColors.TextSecondary)
                    }
                    MakerSettings(selected, customMode, rows, columns, range, operations, tables, puzzleCount, answerKey,
                        false, onSelected, onCustomMode, onRows, onColumns, onRange, onOperation, onTable, onPuzzleCount, onAnswerKey)
                    MakerActions(
                        puzzles, previewIndex, answerKey, puzzleCount, valid, isGenerating, false,
                        onPreview = { previewIndex = it }, onGenerate = onGenerate,
                        onExport = { gateShown = true },
                    )
                }
            }
        }
    }

    if (gateShown) {
        AlertDialog(
            onDismissRequest = { gateShown = false; gateAnswer = ""; gateError = false },
            title = { Text("Parental Verification") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text(if (gateError) "Incorrect answer. Please try again.\n\nWhat is $factorA × $factorB?"
                    else "To share or print, please solve this problem:\n\nWhat is $factorA × $factorB?")
                    OutlinedTextField(
                        value = gateAnswer,
                        onValueChange = { gateAnswer = it.filter(Char::isDigit) },
                        label = { Text("Answer") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        singleLine = true,
                    )
                }
            },
            confirmButton = {
                TextButton(onClick = {
                    if (gateAnswer.toIntOrNull() == factorA * factorB) {
                        gateShown = false
                        gateAnswer = ""
                        gateError = false
                        onExport()
                    } else gateError = true
                }) { Text("Continue") }
            },
            dismissButton = { TextButton(onClick = { gateShown = false; gateAnswer = ""; gateError = false }) { Text("Cancel") } },
        )
    }
}

@Composable
private fun MakerSettings(
    selected: Int, customMode: Boolean, rows: Int, columns: Int, range: Int,
    operations: Set<CircuitOperation>, tables: Set<Int>, puzzleCount: Int, answerKey: Boolean,
    compact: Boolean, onSelected: (Int) -> Unit, onCustomMode: (Boolean) -> Unit,
    onRows: (Int) -> Unit, onColumns: (Int) -> Unit, onRange: (Int) -> Unit,
    onOperation: (CircuitOperation) -> Unit, onTable: (Int) -> Unit,
    onPuzzleCount: (Int) -> Unit, onAnswerKey: (Boolean) -> Unit,
) {
    QuickDifficultyCard(selected, customMode, compact, onSelected)
    QuickToggleCard("Custom Settings", null, customMode, onCustomMode)
    if (customMode) QuickCustomCard(rows, columns, range, operations, tables, compact, onRows, onColumns, onRange, onOperation, onTable)
    CircuitSettingsCard {
        Text(if (compact) "Puzzles: $puzzleCount" else "Puzzle Count", color = Color.White, fontSize = if (compact) 14.sp else 18.sp, fontWeight = FontWeight.SemiBold)
        if (!compact) Text("Number of Puzzles: $puzzleCount", color = Color.White)
        Slider(puzzleCount.toFloat(), { onPuzzleCount(((it.toInt() / 2) * 2).coerceIn(2, 50)) }, valueRange = 2f..50f, steps = 23)
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
            Text("2", color = MaxColors.TextSecondary, fontSize = 12.sp)
            Text("50", color = MaxColors.TextSecondary, fontSize = 12.sp)
        }
        Row(verticalAlignment = Alignment.CenterVertically) {
            Text(if (compact) "Answer key" else "Include answer key pages", color = Color.White, modifier = Modifier.weight(1f))
            Switch(answerKey, onAnswerKey, colors = SwitchDefaults.colors(checkedTrackColor = MaxColors.Primary))
        }
    }
}

@Composable
private fun MakerActions(
    puzzles: List<AdvancedCircuitPuzzle>, previewIndex: Int, answerKey: Boolean, puzzleCount: Int, valid: Boolean, isGenerating: Boolean, compact: Boolean,
    onPreview: (Int) -> Unit, onGenerate: () -> Unit, onExport: () -> Unit, modifier: Modifier = Modifier,
) {
    Column(modifier, verticalArrangement = Arrangement.spacedBy(12.dp)) {
        Button(
            onClick = onGenerate, enabled = valid && !isGenerating, modifier = Modifier.fillMaxWidth().height(56.dp),
            colors = ButtonDefaults.buttonColors(containerColor = MaxColors.Primary), shape = RoundedCornerShape(12.dp),
        ) { Text(if (isGenerating) "Generating Puzzles..." else "Generate $puzzleCount Puzzles", color = Color.White, fontSize = 18.sp, fontWeight = FontWeight.SemiBold) }
        if (puzzles.isNotEmpty()) {
            CircuitSettingsCard {
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                    Text("Preview", color = Color.White, fontSize = 18.sp, fontWeight = FontWeight.SemiBold)
                    Text("${puzzles.size} puzzles • ${(puzzles.size + 1) / 2 * if (answerKey) 2 else 1} pages", color = MaxColors.TextSecondary, fontSize = 12.sp)
                }
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                    TextButton(onClick = { onPreview((previewIndex - 1).coerceAtLeast(0)) }, enabled = previewIndex > 0) { Text("‹") }
                    Text("Puzzle ${previewIndex + 1} of ${puzzles.size}", color = Color.White)
                    TextButton(onClick = { onPreview((previewIndex + 1).coerceAtMost(puzzles.lastIndex)) }, enabled = previewIndex < puzzles.lastIndex) { Text("›") }
                }
                CircuitPrintPreview(puzzles[previewIndex], Modifier.fillMaxWidth().height(if (compact) 160.dp else 200.dp))
            }
            Button(
                onClick = onExport, modifier = Modifier.fillMaxWidth().height(52.dp),
                colors = ButtonDefaults.buttonColors(containerColor = MaxColors.Primary), shape = RoundedCornerShape(12.dp),
            ) { Text("Share / Print PDF", color = Color.White, fontWeight = FontWeight.SemiBold) }
        }
        Spacer(Modifier.height(4.dp))
    }
}

@Composable
private fun CircuitPrintPreview(puzzle: AdvancedCircuitPuzzle, modifier: Modifier) {
    Canvas(modifier.background(Color.White, RoundedCornerShape(8.dp)).padding(8.dp)) {
        val pitchX = size.width / (puzzle.settings.columns + 0.5f)
        val pitchY = size.height / (puzzle.settings.rows + 0.35f)
        val radius = min(pitchX * 0.38f, pitchY * 0.36f)
        fun center(row: Int, col: Int) = Offset(pitchX * (col + 0.75f), pitchY * (row + 0.68f))
        val textPaint = android.graphics.Paint(android.graphics.Paint.ANTI_ALIAS_FLAG).apply {
            color = android.graphics.Color.BLACK
            textAlign = android.graphics.Paint.Align.CENTER
            typeface = android.graphics.Typeface.create("sans-serif", android.graphics.Typeface.BOLD)
        }
        puzzle.connectors.forEach { connector ->
            val first = center(connector.first.row, connector.first.column)
            val second = center(connector.second.row, connector.second.column)
            drawLine(Color.Gray, first, second, 1.5f)
            val mid = Offset((first.x + second.x) / 2f, (first.y + second.y) / 2f)
            drawIntoCanvas { canvas ->
                val badge = android.graphics.RectF(mid.x - 10f, mid.y - 8f, mid.x + 10f, mid.y + 8f)
                textPaint.style = android.graphics.Paint.Style.FILL
                textPaint.color = android.graphics.Color.WHITE
                canvas.nativeCanvas.drawRoundRect(badge, 3f, 3f, textPaint)
                textPaint.style = android.graphics.Paint.Style.STROKE
                textPaint.strokeWidth = 1f
                textPaint.color = android.graphics.Color.DKGRAY
                canvas.nativeCanvas.drawRoundRect(badge, 3f, 3f, textPaint)
                textPaint.style = android.graphics.Paint.Style.FILL
                textPaint.textSize = 8f
                textPaint.color = android.graphics.Color.BLACK
                canvas.nativeCanvas.drawText(connector.value.toString(), mid.x, mid.y + 3f, textPaint)
            }
        }
        puzzle.nodes.forEach { node ->
            val c = center(node.coordinate.row, node.coordinate.column)
            val path = Path()
            repeat(6) { index ->
                val angle = (index * 60f - 90f) * PI.toFloat() / 180f
                val point = Offset(c.x + radius * cos(angle), c.y + radius * sin(angle))
                if (index == 0) path.moveTo(point.x, point.y) else path.lineTo(point.x, point.y)
            }
            path.close()
            drawPath(path, Color.Black, style = Stroke(if (node.isStart || node.isFinish) 3f else 1.5f))
            drawIntoCanvas { canvas ->
                textPaint.style = android.graphics.Paint.Style.FILL
                textPaint.color = android.graphics.Color.BLACK
                textPaint.textSize = min(radius * 0.34f, 11f)
                val label = when {
                    node.isFinish -> "FINISH"
                    node.isStart -> "START · ${node.expression}"
                    else -> node.expression
                }
                canvas.nativeCanvas.drawText(label, c.x, c.y + textPaint.textSize * 0.35f, textPaint)
            }
        }
    }
}
