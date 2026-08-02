package com.maxpuzzles.fire.game

import kotlin.math.max
import kotlin.math.abs
import kotlin.random.Random

enum class CircuitOperation(val symbol: String) {
    ADD("+"),
    SUBTRACT("−"),
    MULTIPLY("×"),
    DIVIDE("÷"),
}

data class CircuitOperationWeights(
    val addition: Int = 0,
    val subtraction: Int = 0,
    val multiplication: Int = 0,
    val division: Int = 0,
) {
    fun weight(operation: CircuitOperation): Int = when (operation) {
        CircuitOperation.ADD -> addition
        CircuitOperation.SUBTRACT -> subtraction
        CircuitOperation.MULTIPLY -> multiplication
        CircuitOperation.DIVIDE -> division
    }
}

data class CircuitSettings(
    val name: String,
    val rows: Int,
    val columns: Int,
    val operations: Set<CircuitOperation>,
    val addSubRange: Int,
    val multDivRange: Int = 0,
    val timesTables: Set<Int> = emptySet(),
    val connectorMin: Int = 5,
    val connectorMax: Int = addSubRange.coerceAtLeast(25),
    val minPathLength: Int = calculateCircuitMinPath(rows, columns),
    val maxPathLength: Int = calculateCircuitMaxPath(rows, columns),
    val weights: CircuitOperationWeights = equalCircuitWeights(operations),
    val hiddenMode: Boolean = false,
    val secondsPerStep: Int = 7,
) {
    init {
        require(rows in 3..8 && columns in 4..9)
        require(operations.isNotEmpty())
        require(addSubRange in 5..144)
        require(connectorMin <= connectorMax)
    }
}

fun calculateCircuitMinPath(rows: Int, columns: Int): Int {
    val total = rows * columns
    val percentage = when {
        total <= 16 -> 0.50
        total <= 25 -> 0.55
        total <= 42 -> 0.50
        else -> 0.45
    }
    return max(4, (total * percentage).toInt())
}

fun calculateCircuitMaxPath(rows: Int, columns: Int): Int = (rows * columns * 0.85).toInt()

private fun equalCircuitWeights(operations: Set<CircuitOperation>): CircuitOperationWeights {
    val weight = 100 / operations.size.coerceAtLeast(1)
    return CircuitOperationWeights(
        addition = if (CircuitOperation.ADD in operations) weight else 0,
        subtraction = if (CircuitOperation.SUBTRACT in operations) weight else 0,
        multiplication = if (CircuitOperation.MULTIPLY in operations) weight else 0,
        division = if (CircuitOperation.DIVIDE in operations) weight else 0,
    )
}

data class CircuitCoordinate(val row: Int, val column: Int)

data class CircuitNode(
    val coordinate: CircuitCoordinate,
    val expression: String,
    val answer: Int,
    val isStart: Boolean,
    val isFinish: Boolean,
)

data class CircuitConnector(
    val first: CircuitCoordinate,
    val second: CircuitCoordinate,
    val value: Int,
    val solution: Boolean,
) {
    fun other(coordinate: CircuitCoordinate): CircuitCoordinate =
        if (coordinate == first) second else first

    fun touches(coordinate: CircuitCoordinate): Boolean =
        coordinate == first || coordinate == second
}

data class AdvancedCircuitPuzzle(
    val settings: CircuitSettings,
    val nodes: List<CircuitNode>,
    val connectors: List<CircuitConnector>,
    val solutionPath: List<CircuitCoordinate>,
) {
    fun node(coordinate: CircuitCoordinate): CircuitNode =
        nodes.first { it.coordinate == coordinate }

    fun choices(coordinate: CircuitCoordinate, visited: Set<CircuitCoordinate>): List<CircuitConnector> =
        connectors.filter { it.touches(coordinate) && it.other(coordinate) !in visited }
}

object AdvancedCircuitGenerator {
    val presets = listOf(
        preset("Tiny Tot", 3, 4, setOf(CircuitOperation.ADD), 10, 0, 5, 10, 100, 0, 0, 0, 10),
        preset("Beginner", 4, 4, setOf(CircuitOperation.ADD), 15, 0, 5, 15, 100, 0, 0, 0, 9),
        preset("Easy", 4, 5, setOf(CircuitOperation.ADD, CircuitOperation.SUBTRACT), 15, 0, 5, 15, 60, 40, 0, 0, 8),
        preset("Getting There", 4, 5, setOf(CircuitOperation.ADD, CircuitOperation.SUBTRACT), 20, 0, 5, 20, 55, 45, 0, 0, 7),
        preset("Times Tables", 4, 5, setOf(CircuitOperation.ADD, CircuitOperation.SUBTRACT, CircuitOperation.MULTIPLY), 20, 5, 5, 25, 40, 35, 25, 0, 7),
        preset("Confident", 5, 5, setOf(CircuitOperation.ADD, CircuitOperation.SUBTRACT, CircuitOperation.MULTIPLY), 25, 6, 5, 36, 35, 30, 35, 0, 6),
        preset("Adventurous", 5, 6, setOf(CircuitOperation.ADD, CircuitOperation.SUBTRACT, CircuitOperation.MULTIPLY), 30, 8, 5, 64, 30, 30, 40, 0, 6),
        preset("Division Intro", 5, 6, CircuitOperation.entries.toSet(), 30, 6, 5, 36, 30, 25, 30, 15, 6),
        preset("Challenge", 6, 7, CircuitOperation.entries.toSet(), 50, 10, 5, 100, 25, 25, 30, 20, 5),
        preset("Expert", 6, 8, CircuitOperation.entries.toSet(), 100, 12, 5, 144, 25, 25, 30, 20, 5),
    )

    private fun preset(
        name: String,
        rows: Int,
        columns: Int,
        operations: Set<CircuitOperation>,
        addSubRange: Int,
        multDivRange: Int,
        connectorMin: Int,
        connectorMax: Int,
        addWeight: Int,
        subtractWeight: Int,
        multiplyWeight: Int,
        divideWeight: Int,
        secondsPerStep: Int,
    ) = CircuitSettings(
        name = name,
        rows = rows,
        columns = columns,
        operations = operations,
        addSubRange = addSubRange,
        multDivRange = multDivRange,
        connectorMin = connectorMin,
        connectorMax = connectorMax,
        weights = CircuitOperationWeights(addWeight, subtractWeight, multiplyWeight, divideWeight),
        secondsPerStep = secondsPerStep,
    )

    fun storySettings(chapter: Int, level: Int): CircuitSettings {
        require(chapter in 1..10 && level in 1..7)
        data class StoryChapter(
            val operations: Set<CircuitOperation>, val addSubMax: Int, val multDivMax: Int,
            val start: Pair<Int, Int>, val end: Pair<Int, Int>, val allHidden: Boolean = false,
        )
        val config = when (chapter) {
            1 -> StoryChapter(setOf(CircuitOperation.ADD), 10, 0, 3 to 4, 6 to 7)
            2 -> StoryChapter(setOf(CircuitOperation.ADD, CircuitOperation.SUBTRACT), 15, 0, 4 to 5, 6 to 7)
            3 -> StoryChapter(setOf(CircuitOperation.ADD, CircuitOperation.SUBTRACT), 20, 0, 4 to 5, 6 to 7)
            4 -> StoryChapter(setOf(CircuitOperation.ADD, CircuitOperation.SUBTRACT), 35, 0, 4 to 5, 6 to 7)
            5 -> StoryChapter(setOf(CircuitOperation.ADD, CircuitOperation.SUBTRACT, CircuitOperation.MULTIPLY), 20, 20, 4 to 5, 6 to 7)
            6 -> StoryChapter(setOf(CircuitOperation.ADD, CircuitOperation.SUBTRACT, CircuitOperation.MULTIPLY), 30, 50, 4 to 5, 6 to 7)
            7 -> StoryChapter(setOf(CircuitOperation.ADD, CircuitOperation.SUBTRACT, CircuitOperation.MULTIPLY), 40, 100, 4 to 5, 6 to 7)
            8 -> StoryChapter(CircuitOperation.entries.toSet(), 50, 100, 4 to 5, 6 to 7)
            9 -> StoryChapter(CircuitOperation.entries.toSet(), 100, 144, 6 to 7, 6 to 7)
            else -> StoryChapter(CircuitOperation.entries.toSet(), 100, 144, 8 to 9, 8 to 9, true)
        }
        var rows = config.start.first
        var columns = config.start.second
        if (level >= 6) {
            rows = config.end.first
            columns = config.end.second
        } else if (config.start != config.end) {
            val totalGrowth = (config.end.first - rows) + (config.end.second - columns)
            val growth = (level - 1) * (totalGrowth / 5)
            repeat(growth) { index ->
                if (index % 2 == 0 && rows < config.end.first) rows++
                else if (columns < config.end.second) columns++
                else if (rows < config.end.first) rows++
            }
        }
        val connectorMax = max(max(config.addSubMax, config.multDivMax), 25)
        return CircuitSettings(
            name = "Story $chapter-${('A'.code + level - 1).toChar()}",
            rows = rows,
            columns = columns,
            operations = config.operations,
            addSubRange = config.addSubMax,
            multDivRange = if (config.multDivMax > 0) kotlin.math.sqrt(config.multDivMax.toDouble()).toInt() else 0,
            connectorMin = 5,
            connectorMax = connectorMax,
            weights = equalCircuitWeights(config.operations),
            hiddenMode = config.allHidden || level == 7,
            secondsPerStep = 5,
        )
    }

    fun generate(settings: CircuitSettings, seed: Int = Random.nextInt()): AdvancedCircuitPuzzle {
        var lastFailure: Throwable? = null
        repeat(20) { attempt ->
            runCatching { generateAttempt(settings, seed + attempt * 7_919) }
                .onSuccess { return it }
                .onFailure { lastFailure = it }
        }
        error(lastFailure?.message ?: "Failed to generate a valid Circuit Challenge puzzle")
    }

    private fun generateAttempt(settings: CircuitSettings, seed: Int): AdvancedCircuitPuzzle {
        val random = Random(seed)
        val all = buildList {
            repeat(settings.rows) { row ->
                val columns = if (row % 2 == 0) {
                    0 until settings.columns
                } else {
                    settings.columns - 1 downTo 0
                }
                columns.forEach { column -> add(CircuitCoordinate(row, column)) }
            }
        }
        val targetLength = if (settings.minPathLength >= settings.maxPathLength) {
            settings.minPathLength
        } else {
            random.nextInt(settings.minPathLength, settings.maxPathLength + 1)
        }.coerceIn(max(settings.rows, settings.columns), all.size)
        val path = buildSolutionPath(settings.rows, settings.columns, targetLength, random)

        // Commit each 2x2 block to a single diagonal direction. A crossed X makes
        // connector values unreadable and is not part of the iOS puzzle model.
        val diagonalDirections = mutableMapOf<Pair<Int, Int>, Boolean>()
        path.zipWithNext().forEach { (first, second) ->
            if (first.row != second.row && first.column != second.column) {
                diagonalDirections[minOf(first.row, second.row) to minOf(first.column, second.column)] =
                    (second.row - first.row) * (second.column - first.column) > 0
            }
        }
        repeat(settings.rows - 1) { row ->
            repeat(settings.columns - 1) { column ->
                val block = row to column
                if (block !in diagonalDirections) {
                    diagonalDirections[block] = random.nextBoolean()
                }
            }
        }

        val edgePairs = buildList {
            repeat(settings.rows) { row ->
                repeat(settings.columns) { column ->
                    val coordinate = CircuitCoordinate(row, column)
                    if (column + 1 < settings.columns) {
                        add(coordinate to CircuitCoordinate(row, column + 1))
                    }
                    if (row + 1 < settings.rows) {
                        add(coordinate to CircuitCoordinate(row + 1, column))
                    }
                }
            }
            repeat(settings.rows - 1) { row ->
                repeat(settings.columns - 1) { column ->
                    if (diagonalDirections.getValue(row to column)) {
                        add(CircuitCoordinate(row, column) to CircuitCoordinate(row + 1, column + 1))
                    } else {
                        add(CircuitCoordinate(row, column + 1) to CircuitCoordinate(row + 1, column))
                    }
                }
            }
        }
        val solutionKeys = path.zipWithNext().map { (first, second) -> edgeKey(first, second) }.toSet()
        check(edgePairs.all { (first, second) ->
            first.row in 0 until settings.rows && first.column in 0 until settings.columns &&
                second.row in 0 until settings.rows && second.column in 0 until settings.columns
        })
        check(solutionKeys.all { solutionKey ->
            edgePairs.any { (first, second) -> edgeKey(first, second) == solutionKey }
        })

        // Connector values are unique around both endpoint cells. That makes every
        // expression resolve to exactly one physical connector from its hex.
        val preferredValues = buildAnswerRange(settings)
            .filter { it in settings.connectorMin..settings.connectorMax }
            .distinct()
            .sorted()
        val connectorValues = solveConnectorValues(edgePairs, preferredValues, random)
            ?: error("No unique connector-value assignment exists for this graph and range")
        val connectors = edgePairs.mapIndexed { index, (first, second) ->
            CircuitConnector(
                first = first,
                second = second,
                value = connectorValues[index],
                solution = edgeKey(first, second) in solutionKeys,
            )
        }

        val solutionAnswer = path.zipWithNext().associate { (first, second) ->
            first to connectors.first {
                edgeKey(it.first, it.second) == edgeKey(first, second)
            }.value
        }
        val finish = CircuitCoordinate(settings.rows - 1, settings.columns - 1)
        val nodeMap = all.associateWith { coordinate ->
            val answer = when {
                coordinate == finish -> 0
                coordinate in solutionAnswer -> solutionAnswer.getValue(coordinate)
                // Off-path cells still need a usable exit for Hidden Mode. Point
                // them toward FINISH so an imperfect route does not strand a child.
                else -> connectors.filter { it.touches(coordinate) }
                    .minWith(
                        compareBy<CircuitConnector> {
                            val other = it.other(coordinate)
                            abs(finish.row - other.row) + abs(finish.column - other.column)
                        }.thenBy { it.value },
                    ).value
            }
            CircuitNode(
                coordinate = coordinate,
                expression = if (coordinate == finish) "FINISH" else expressionFor(answer, settings, random),
                answer = answer,
                isStart = coordinate == CircuitCoordinate(0, 0),
                isFinish = coordinate == finish,
            )
        }
        return AdvancedCircuitPuzzle(
            settings = settings,
            nodes = nodeMap.values.sortedWith(compareBy({ it.coordinate.row }, { it.coordinate.column })),
            connectors = connectors,
            solutionPath = path,
        )
    }

    fun calculateStars(mistakes: Int): Int = when {
        mistakes == 0 -> 3
        mistakes <= 2 -> 2
        else -> 1
    }

    private fun buildAnswerRange(settings: CircuitSettings): List<Int> {
        val onlyTimesTables = settings.timesTables.isNotEmpty() &&
            CircuitOperation.ADD !in settings.operations &&
            CircuitOperation.SUBTRACT !in settings.operations
        if (!onlyTimesTables) return (settings.connectorMin..settings.connectorMax).toList()
        val values = buildSet {
            if (CircuitOperation.MULTIPLY in settings.operations) {
                settings.timesTables.forEach { table ->
                    (1..12).forEach { factor -> add(table * factor) }
                }
            }
            if (CircuitOperation.DIVIDE in settings.operations) addAll(1..12)
        }
        return values.sorted().ifEmpty { (5..25).toList() }
    }

    /** Exact port of iOS ConnectorBuilder's constrained edge-colouring solver. */
    private fun solveConnectorValues(
        edges: List<Pair<CircuitCoordinate, CircuitCoordinate>>,
        palette: List<Int>,
        random: Random,
    ): List<Int>? {
        if (edges.isEmpty()) return emptyList()
        if (palette.isEmpty()) return null
        val touching = mutableMapOf<CircuitCoordinate, MutableList<Int>>()
        edges.forEachIndexed { index, (first, second) ->
            touching.getOrPut(first, ::mutableListOf) += index
            touching.getOrPut(second, ::mutableListOf) += index
        }
        if (touching.values.any { it.size > palette.size }) return null

        val values = arrayOfNulls<Int>(edges.size)
        val usedByCell = touching.keys.associateWith { mutableSetOf<Int>() }.toMutableMap()
        val unassigned = edges.indices.toMutableSet()
        var explored = 0
        val nodeBudget = max(250_000, edges.size * 5_000)

        fun available(index: Int): List<Int> {
            val (first, second) = edges[index]
            val forbidden = usedByCell.getValue(first) + usedByCell.getValue(second)
            return palette.filterNot(forbidden::contains)
        }

        fun solve(): Boolean {
            if (unassigned.isEmpty()) return true
            explored++
            if (explored > nodeBudget) return false
            var selected = -1
            var selectedAvailable = emptyList<Int>()
            var selectedDegree = -1
            for (index in unassigned) {
                val choices = available(index)
                if (choices.isEmpty()) return false
                val (first, second) = edges[index]
                val degree = touching.getValue(first).size + touching.getValue(second).size
                if (selected < 0 || choices.size < selectedAvailable.size ||
                    (choices.size == selectedAvailable.size && degree > selectedDegree)
                ) {
                    selected = index
                    selectedAvailable = choices
                    selectedDegree = degree
                }
            }
            val (first, second) = edges[selected]
            unassigned.remove(selected)
            for (value in selectedAvailable.shuffled(random)) {
                values[selected] = value
                usedByCell.getValue(first) += value
                usedByCell.getValue(second) += value
                if (solve()) return true
                usedByCell.getValue(first) -= value
                usedByCell.getValue(second) -= value
                values[selected] = null
            }
            unassigned += selected
            return false
        }

        return if (solve()) values.map { requireNotNull(it) } else null
    }

    private fun buildSolutionPath(
        rows: Int,
        columns: Int,
        requestedLength: Int,
        random: Random,
    ): List<CircuitCoordinate> {
        val start = CircuitCoordinate(0, 0)
        val finish = CircuitCoordinate(rows - 1, columns - 1)
        val minimum = max(rows, columns)
        val target = requestedLength.coerceIn(minimum, rows * columns)
        val path = mutableListOf(start)
        val visited = mutableSetOf(start)
        val diagonalCommitments = mutableMapOf<Pair<Int, Int>, Boolean>()

        fun search(): Boolean {
            val current = path.last()
            if (path.size == target) return current == finish
            if (current == finish) return false
            val remainingMoves = target - path.size
            val minimumMoves = max(abs(finish.row - current.row), abs(finish.column - current.column))
            if (minimumMoves > remainingMoves) return false

            val candidates = buildList {
                for (rowDelta in -1..1) {
                    for (columnDelta in -1..1) {
                        if (rowDelta == 0 && columnDelta == 0) continue
                        val next = CircuitCoordinate(current.row + rowDelta, current.column + columnDelta)
                        if (next.row in 0 until rows && next.column in 0 until columns && next !in visited) {
                            add(next)
                        }
                    }
                }
            }.shuffled(random).sortedBy { next ->
                val distance = max(abs(finish.row - next.row), abs(finish.column - next.column))
                if (path.size + 1 == target) distance else -distance
            }

            for (next in candidates) {
                val diagonalBlock = if (next.row != current.row && next.column != current.column) {
                    minOf(next.row, current.row) to minOf(next.column, current.column)
                } else {
                    null
                }
                val diagonalDirection = if (diagonalBlock != null) {
                    (next.row - current.row) * (next.column - current.column) > 0
                } else {
                    null
                }
                val existingDirection = diagonalBlock?.let(diagonalCommitments::get)
                if (existingDirection != null && existingDirection != diagonalDirection) continue
                val addedCommitment = diagonalBlock != null && existingDirection == null
                if (addedCommitment) diagonalCommitments[diagonalBlock] = requireNotNull(diagonalDirection)
                path += next
                visited += next
                if (search()) return true
                visited -= next
                path.removeAt(path.lastIndex)
                if (addedCommitment) diagonalCommitments.remove(diagonalBlock)
            }
            return false
        }

        if (search()) return path
        // A direct diagonal/orthogonal route is a safe fallback for an unusually unlucky search.
        return buildList {
            var row = 0
            var column = 0
            add(CircuitCoordinate(row, column))
            while (row != finish.row || column != finish.column) {
                if (row < finish.row) row++
                if (column < finish.column) column++
                add(CircuitCoordinate(row, column))
            }
        }
    }

    private fun expressionFor(answer: Int, settings: CircuitSettings, random: Random): String {
        val weighted = settings.operations.flatMap { operation ->
            List(settings.weights.weight(operation).coerceAtLeast(1)) { operation }
        }
        val preferred = weighted.randomOrNull(random)
        val allowed = buildList {
            preferred?.let(::add)
            addAll(settings.operations.shuffled(random).filterNot { it == preferred })
        }
        for (operation in allowed) {
            when (operation) {
                CircuitOperation.ADD -> {
                    val left = random.nextInt(1, answer.coerceAtLeast(2))
                    return "$left + ${answer - left}"
                }
                CircuitOperation.SUBTRACT -> {
                    val right = random.nextInt(1, 10)
                    return "${answer + right} − $right"
                }
                CircuitOperation.MULTIPLY -> {
                    val upper = settings.multDivRange.coerceAtLeast(2)
                    val factors = (settings.timesTables.ifEmpty { (2..upper).toSet() })
                        .filter { answer % it == 0 && answer / it in 1..upper }
                    if (factors.isNotEmpty()) {
                        val factor = factors.random(random)
                        return "$factor × ${answer / factor}"
                    }
                }
                CircuitOperation.DIVIDE -> {
                    if (answer <= settings.multDivRange) {
                        val possibleDivisors = settings.timesTables
                            .ifEmpty { (2..settings.multDivRange.coerceAtLeast(2)).toSet() }
                            .filter { it in 1..settings.multDivRange.coerceAtLeast(2) }
                        if (possibleDivisors.isNotEmpty()) {
                            val divisor = possibleDivisors.random(random)
                            return "${answer * divisor} ÷ $divisor"
                        }
                    }
                }
            }
        }
        return "$answer"
    }

    private fun edgeKey(first: CircuitCoordinate, second: CircuitCoordinate): String =
        listOf(first, second)
            .sortedWith(compareBy({ it.row }, { it.column }))
            .joinToString("|") { "${it.row},${it.column}" }
}
