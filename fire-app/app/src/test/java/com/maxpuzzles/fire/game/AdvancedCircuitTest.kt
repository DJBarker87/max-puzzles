package com.maxpuzzles.fire.game

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Test

class AdvancedCircuitTest {
    @Test
    fun everyStoryLevelBuildsOneValidAnswerPath() {
        for (chapter in 1..10) {
            for (level in 1..7) {
                val puzzle = AdvancedCircuitGenerator.generate(
                    AdvancedCircuitGenerator.storySettings(chapter, level),
                    seed = chapter * 100 + level,
                )
                assertTrue(puzzle.solutionPath.size >= 4)
                assertEquals(CircuitCoordinate(0, 0), puzzle.solutionPath.first())
                assertEquals(
                    CircuitCoordinate(puzzle.settings.rows - 1, puzzle.settings.columns - 1),
                    puzzle.solutionPath.last(),
                )
                assertEquals(chapter == 10 || level == 7, puzzle.settings.hiddenMode)
                puzzle.solutionPath.zipWithNext().forEach { (current, next) ->
                    val node = puzzle.node(current)
                    val connector = puzzle.connectors.firstOrNull {
                        it.solution && it.touches(current) && it.other(current) == next
                    }
                    assertNotNull(connector)
                    assertEquals(node.answer, connector?.value)
                    puzzle.connectors
                        .filter { !it.solution && it.touches(current) }
                        .forEach { assertFalse(it.value == node.answer) }
                }
            }
        }
    }

    @Test
    fun starsCelebrateAccuracy() {
        assertEquals(3, AdvancedCircuitGenerator.calculateStars(0))
        assertEquals(2, AdvancedCircuitGenerator.calculateStars(2))
        assertEquals(1, AdvancedCircuitGenerator.calculateStars(3))
    }

    @Test
    fun exactTimesTablePuzzleUsesSelectedFacts() {
        val settings = CircuitSettings(
            name = "Sixes",
            rows = 3,
            columns = 4,
            operations = setOf(CircuitOperation.MULTIPLY),
            addSubRange = 72,
            multDivRange = 12,
            timesTables = setOf(6),
        )
        val puzzle = AdvancedCircuitGenerator.generate(settings, seed = 42)
        puzzle.solutionPath.dropLast(1).forEach { coordinate ->
            assertTrue(puzzle.node(coordinate).expression.contains("6"))
        }
    }

    @Test
    fun connectorGraphNeverCrossesDiagonalsAndEveryCellHasOneAnswerExit() {
        AdvancedCircuitGenerator.presets.forEachIndexed { presetIndex, settings ->
            repeat(40) { seed ->
                val puzzle = AdvancedCircuitGenerator.generate(settings, presetIndex * 1_000 + seed)
                assertTrue(
                    "Every connector must stay inside ${settings.connectorMin}..${settings.connectorMax}",
                    puzzle.connectors.all { it.value in settings.connectorMin..settings.connectorMax },
                )

                repeat(settings.rows - 1) { row ->
                    repeat(settings.columns - 1) { column ->
                        val downRight = setOf(
                            CircuitCoordinate(row, column),
                            CircuitCoordinate(row + 1, column + 1),
                        )
                        val downLeft = setOf(
                            CircuitCoordinate(row, column + 1),
                            CircuitCoordinate(row + 1, column),
                        )
                        val hasDownRight = puzzle.connectors.any { setOf(it.first, it.second) == downRight }
                        val hasDownLeft = puzzle.connectors.any { setOf(it.first, it.second) == downLeft }
                        assertFalse("Crossed diagonal at $row,$column", hasDownRight && hasDownLeft)
                    }
                }

                puzzle.nodes.filterNot(CircuitNode::isFinish).forEach { node ->
                    assertEquals("Expression must evaluate at ${node.coordinate}", node.answer, evaluate(node.expression))
                    val touching = puzzle.connectors.filter { it.touches(node.coordinate) }
                    assertEquals(
                        "Connector values must be unique at ${node.coordinate}",
                        touching.size,
                        touching.map(CircuitConnector::value).distinct().size,
                    )
                    assertEquals(
                        "${node.coordinate} must have exactly one answer connector",
                        1,
                        touching.count { it.value == node.answer },
                    )
                }
            }
        }
    }

    @Test
    fun customDivisionUsesOnlySelectedTables() {
        val settings = CircuitSettings(
            name = "Sixes division",
            rows = 4,
            columns = 5,
            operations = setOf(CircuitOperation.DIVIDE),
            addSubRange = 20,
            multDivRange = 12,
            connectorMin = 1,
            connectorMax = 12,
            timesTables = setOf(6),
            weights = CircuitOperationWeights(division = 100),
        )
        repeat(20) { seed ->
            val puzzle = AdvancedCircuitGenerator.generate(settings, seed)
            puzzle.nodes.filterNot(CircuitNode::isFinish).forEach { node ->
                val parts = node.expression.split(" ÷ ")
                assertEquals("Every division fact should use the selected sixes table", 2, parts.size)
                assertEquals(6, parts.last().toInt())
                assertEquals(node.answer, evaluate(node.expression))
            }
        }
    }

    private fun evaluate(expression: String): Int {
        listOf(" + ", " − ", " × ", " ÷ ").forEach { separator ->
            if (separator in expression) {
                val (left, right) = expression.split(separator).map(String::toInt)
                return when (separator) {
                    " + " -> left + right
                    " − " -> left - right
                    " × " -> left * right
                    else -> left / right
                }
            }
        }
        return expression.toInt()
    }
}
