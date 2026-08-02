package com.maxpuzzles.fire.game

import kotlin.random.Random

data class CircuitCell(
    val row: Int,
    val column: Int,
    val answer: Int,
    val expression: String,
)

data class CircuitPuzzle(
    val size: Int,
    val cells: List<CircuitCell>,
) {
    fun cell(row: Int, column: Int): CircuitCell = cells.first { it.row == row && it.column == column }
}

object CircuitPuzzleGenerator {
    fun generate(size: Int, seed: Int = Random.nextInt()): CircuitPuzzle {
        require(size in 3..5)
        val random = Random(seed)
        val basePath = buildList {
            repeat(size) { row ->
                val columns = if (row % 2 == 0) (0 until size) else (size - 1 downTo 0)
                columns.forEach { column -> add(row to column) }
            }
        }
        val transform = random.nextInt(8)
        val transformed = basePath.map { (row, column) ->
            when (transform) {
                0 -> row to column
                1 -> column to row
                2 -> (size - 1 - row) to column
                3 -> row to (size - 1 - column)
                4 -> (size - 1 - row) to (size - 1 - column)
                5 -> (size - 1 - column) to row
                6 -> column to (size - 1 - row)
                else -> (size - 1 - column) to (size - 1 - row)
            }
        }
        val cells = transformed.mapIndexed { index, (row, column) ->
            val answer = index + 1
            CircuitCell(row, column, answer, expression(answer, random))
        }.sortedWith(compareBy(CircuitCell::row, CircuitCell::column))
        return CircuitPuzzle(size, cells)
    }

    private fun expression(answer: Int, random: Random): String {
        if (answer == 1) return "1"
        return when (random.nextInt(3)) {
            0 -> {
                val left = random.nextInt(1, answer)
                "$left+${answer - left}"
            }
            1 -> {
                val right = random.nextInt(1, 7)
                "${answer + right}−$right"
            }
            else -> if (answer % 2 == 0) "${answer / 2}×2" else "$answer"
        }
    }

    fun areAdjacent(first: CircuitCell, second: CircuitCell): Boolean {
        val rowDistance = kotlin.math.abs(first.row - second.row)
        val columnDistance = kotlin.math.abs(first.column - second.column)
        return rowDistance <= 1 && columnDistance <= 1 && rowDistance + columnDistance > 0
    }
}
