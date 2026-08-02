package com.maxpuzzles.fire.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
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
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.ArrowDropDown
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.Icon
import androidx.compose.material3.Slider
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.maxpuzzles.fire.game.AdvancedCircuitGenerator
import com.maxpuzzles.fire.game.CircuitOperation
import com.maxpuzzles.fire.ui.theme.MaxColors

@Composable
internal fun IosQuickPlayPicker(
    selected: Int,
    customMode: Boolean,
    hiddenMode: Boolean,
    rows: Int,
    columns: Int,
    range: Int,
    operations: Set<CircuitOperation>,
    tables: Set<Int>,
    onSelected: (Int) -> Unit,
    onCustomMode: (Boolean) -> Unit,
    onHiddenMode: (Boolean) -> Unit,
    onRows: (Int) -> Unit,
    onColumns: (Int) -> Unit,
    onRange: (Int) -> Unit,
    onOperation: (CircuitOperation) -> Unit,
    onTable: (Int) -> Unit,
    onPlay: () -> Unit,
    onBack: () -> Unit,
) {
    val valid = operations.isNotEmpty() &&
        ((CircuitOperation.MULTIPLY !in operations && CircuitOperation.DIVIDE !in operations) || tables.isNotEmpty())
    CircuitSplashBackground(0.40f) {
        BoxWithConstraints(Modifier.fillMaxSize().navigationBarsPadding()) {
            val landscape = maxWidth > maxHeight
            CircuitParityHeader("Quick Play", onBack)
            if (landscape) {
                Row(
                    Modifier.fillMaxSize().padding(top = 66.dp, start = 16.dp, end = 16.dp, bottom = 12.dp),
                    horizontalArrangement = Arrangement.spacedBy(16.dp),
                    verticalAlignment = Alignment.Top,
                ) {
                    Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                        QuickDifficultyCard(selected, customMode, true, onSelected)
                    }
                    Column(Modifier.weight(1f).fillMaxSize(), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                        QuickToggleCard("Hidden Mode", "Mistakes revealed at end", hiddenMode, onHiddenMode)
                        QuickToggleCard("Custom Settings", null, customMode, onCustomMode)
                        Spacer(Modifier.weight(1f))
                        QuickStartButton(valid, onPlay)
                    }
                    if (customMode) {
                        Column(
                            Modifier.weight(1f).fillMaxSize().verticalScroll(rememberScrollState()),
                            verticalArrangement = Arrangement.spacedBy(8.dp),
                        ) {
                            QuickCustomCard(rows, columns, range, operations, tables, true, onRows, onColumns, onRange, onOperation, onTable)
                        }
                    }
                }
            } else {
                Column(
                    Modifier.widthIn(max = 400.dp).fillMaxWidth().fillMaxSize()
                        .padding(top = 66.dp, start = 16.dp, end = 16.dp, bottom = 16.dp)
                        .verticalScroll(rememberScrollState()).align(Alignment.TopCenter),
                    verticalArrangement = Arrangement.spacedBy(20.dp),
                ) {
                    QuickDifficultyCard(selected, customMode, false, onSelected)
                    QuickToggleCard("Customise Settings", null, customMode, onCustomMode)
                    if (customMode) QuickCustomCard(rows, columns, range, operations, tables, false, onRows, onColumns, onRange, onOperation, onTable)
                    QuickToggleCard("Hidden Mode", "Mistakes aren't revealed until the end. No lives - always reach FINISH.", hiddenMode, onHiddenMode)
                    QuickStartButton(valid, onPlay)
                }
            }
        }
    }
}

@Composable
internal fun QuickDifficultyCard(selected: Int, disabled: Boolean, compact: Boolean, onSelected: (Int) -> Unit) {
    var expanded by remember { mutableStateOf(false) }
    val preset = AdvancedCircuitGenerator.presets[selected.coerceIn(0, 9)]
    CircuitSettingsCard {
        Text("Difficulty", color = Color.White, fontSize = if (compact) 14.sp else 18.sp, fontWeight = FontWeight.SemiBold)
        Column {
            Row(
                Modifier.fillMaxWidth().background(MaxColors.SpaceDark, RoundedCornerShape(10.dp))
                    .border(1.dp, Color.White.copy(alpha = 0.2f), RoundedCornerShape(10.dp))
                    .clickable(enabled = !disabled, role = Role.Button) { expanded = true }.padding(14.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(
                    if (compact) "Level ${selected + 1}" else "Level ${selected + 1}: ${preset.name}",
                    color = if (disabled) MaxColors.TextSecondary else Color.White,
                    modifier = Modifier.weight(1f),
                )
                Icon(Icons.Rounded.ArrowDropDown, "Choose difficulty", tint = if (disabled) MaxColors.TextSecondary else Color.White)
            }
            DropdownMenu(expanded, { expanded = false }) {
                AdvancedCircuitGenerator.presets.forEachIndexed { index, choice ->
                    DropdownMenuItem(
                        text = { Text("Level ${index + 1}: ${choice.name}") },
                        onClick = { onSelected(index); expanded = false },
                    )
                }
            }
        }
        if (compact) Text(preset.name, color = MaxColors.TextSecondary, fontSize = 12.sp)
        else Text(circuitPresetDescription(preset.operations, preset.addSubRange, preset.rows, preset.columns), color = MaxColors.TextSecondary, fontSize = 14.sp)
    }
}

@Composable
internal fun QuickToggleCard(title: String, detail: String?, checked: Boolean, onChecked: (Boolean) -> Unit) {
    CircuitSettingsCard {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Column(Modifier.weight(1f)) {
                Text(title, color = Color.White, fontSize = 16.sp, fontWeight = FontWeight.Medium)
                if (detail != null) Text(detail, color = MaxColors.TextSecondary, fontSize = 12.sp)
            }
            Switch(
                checked,
                onCheckedChange = onChecked,
                colors = SwitchDefaults.colors(checkedThumbColor = Color.White, checkedTrackColor = MaxColors.Primary),
            )
        }
    }
}

@Composable
internal fun QuickCustomCard(
    rows: Int,
    columns: Int,
    range: Int,
    operations: Set<CircuitOperation>,
    tables: Set<Int>,
    compact: Boolean,
    onRows: (Int) -> Unit,
    onColumns: (Int) -> Unit,
    onRange: (Int) -> Unit,
    onOperation: (CircuitOperation) -> Unit,
    onTable: (Int) -> Unit,
) {
    CircuitSettingsCard {
        Text("Operations", color = Color.White, fontSize = if (compact) 12.sp else 14.sp, fontWeight = FontWeight.Medium)
        Row(horizontalArrangement = Arrangement.spacedBy(if (compact) 6.dp else 12.dp)) {
            CircuitOperation.entries.forEach { operation ->
                val selected = operation in operations
                Box(
                    Modifier.size(if (compact) 44.dp else 48.dp).background(if (selected) MaxColors.Primary else MaxColors.SpaceDark, RoundedCornerShape(9.dp))
                        .border(1.dp, if (selected) MaxColors.Primary else Color.White.copy(alpha = 0.2f), RoundedCornerShape(9.dp))
                        .clickable(role = Role.Button) { onOperation(operation) },
                    contentAlignment = Alignment.Center,
                ) { Text(operation.symbol, color = Color.White, fontSize = 20.sp, fontWeight = FontWeight.Bold) }
            }
        }
        if (operations.isEmpty()) Text("At least one operation must be enabled", color = Color(0xFFEF4444), fontSize = 12.sp)
        Text("+/− Number Range: $range", color = Color.White, fontSize = 14.sp)
        Slider(range.toFloat(), { onRange((it / 5).toInt() * 5) }, valueRange = 5f..100f, steps = 18)
        if (CircuitOperation.MULTIPLY in operations || CircuitOperation.DIVIDE in operations) {
            Text("Times tables", color = Color.White, fontSize = 14.sp, fontWeight = FontWeight.Medium)
            repeat(if (compact) 3 else 2) { row ->
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    val perRow = if (compact) 4 else 6
                    (1..12).drop(row * perRow).take(perRow).forEach { table ->
                        val picked = table in tables
                        Text(
                            table.toString(),
                            color = if (picked) MaxColors.SpaceDark else Color.White,
                            fontWeight = FontWeight.Bold,
                            modifier = Modifier.size(44.dp).background(if (picked) MaxColors.Primary else MaxColors.SpaceDark, RoundedCornerShape(9.dp))
                                .border(1.dp, if (picked) MaxColors.Primary else Color.White.copy(alpha = 0.2f), RoundedCornerShape(9.dp))
                                .clickable(role = Role.Button) { onTable(table) }.padding(top = 12.dp),
                            textAlign = androidx.compose.ui.text.style.TextAlign.Center,
                        )
                    }
                }
            }
            Text(if (tables.isEmpty()) "Choose at least one table" else tables.sorted().joinToString(", ") + " selected", color = if (tables.isEmpty()) Color(0xFFEF4444) else MaxColors.TextSecondary, fontSize = 12.sp)
        }
        Text("Rows", color = Color.White, fontSize = 12.sp)
        Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) { (3..6).forEach { CircuitSizeButton(it, rows == it) { onRows(it) } } }
        Text("Columns", color = Color.White, fontSize = 12.sp)
        Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) { (4..if (compact) 7 else 8).forEach { CircuitSizeButton(it, columns == it) { onColumns(it) } } }
    }
}

@Composable
private fun CircuitSizeButton(value: Int, selected: Boolean, onClick: () -> Unit) {
    Text(
        value.toString(), color = Color.White, textAlign = androidx.compose.ui.text.style.TextAlign.Center,
        modifier = Modifier.size(44.dp).background(if (selected) MaxColors.Primary else MaxColors.SpaceDark, RoundedCornerShape(8.dp))
            .clickable(role = Role.Button, onClick = onClick).padding(top = 12.dp),
    )
}

@Composable
private fun QuickStartButton(enabled: Boolean, onPlay: () -> Unit) {
    Button(
        onClick = onPlay,
        enabled = enabled,
        modifier = Modifier.fillMaxWidth().height(56.dp),
        shape = RoundedCornerShape(12.dp),
        colors = ButtonDefaults.buttonColors(containerColor = MaxColors.Primary, disabledContainerColor = Color.Gray.copy(alpha = 0.5f)),
    ) { Text("Start Puzzle", color = Color.White, fontSize = 18.sp, fontWeight = FontWeight.SemiBold) }
}

@Composable
internal fun CircuitSettingsCard(content: @Composable ColumnScope.() -> Unit) {
    Column(
        Modifier.fillMaxWidth().background(MaxColors.SpaceRaised.copy(alpha = 0.82f), RoundedCornerShape(12.dp)).padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
        content = content,
    )
}

private fun circuitPresetDescription(operations: Set<CircuitOperation>, range: Int, rows: Int, columns: Int): String {
    val names = operations.map { operation -> when (operation) {
        CircuitOperation.ADD -> "addition"
        CircuitOperation.SUBTRACT -> "subtraction"
        CircuitOperation.MULTIPLY -> "multiplication"
        CircuitOperation.DIVIDE -> "division"
    } }
    val joined = if (names.size == 1) names.first() else names.dropLast(1).joinToString(", ") + " & " + names.last()
    return "${joined.replaceFirstChar(Char::uppercase)}, numbers up to $range, $rows×$columns grid"
}
