package com.maxpuzzles.fire.game

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class CircuitPuzzleTest {
    @Test
    fun everyGeneratedPuzzleContainsOneValidCompletePath() {
        for (size in 3..5) {
            repeat(100) { seed ->
                val puzzle = CircuitPuzzleGenerator.generate(size, seed)
                val ordered = puzzle.cells.sortedBy { it.answer }
                assertEquals((1..size * size).toList(), ordered.map { it.answer })
                ordered.zipWithNext().forEach { (first, second) ->
                    assertTrue("$size grid seed $seed broke at ${first.answer}", CircuitPuzzleGenerator.areAdjacent(first, second))
                }
            }
        }
    }
}
