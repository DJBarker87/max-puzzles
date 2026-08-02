package com.maxpuzzles.fire.game

import com.maxpuzzles.fire.data.NormalizedPoint
import com.maxpuzzles.fire.data.TraceAssistance
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class CometEvaluatorTest {
    @Test
    fun oneUsesTheFlagpoleDownstrokeAndStandingLine() {
        val glyph = CometGlyph(
            character = "1",
            exampleWord = "one",
            family = "numbers",
            strokes = listOf(
                CometStroke(listOf(NormalizedPoint(0.29f, 0.25f), NormalizedPoint(0.47f, 0.08f)), false),
                CometStroke(listOf(NormalizedPoint(0.47f, 0.08f), NormalizedPoint(0.47f, 0.82f)), false),
                CometStroke(listOf(NormalizedPoint(0.25f, 0.82f), NormalizedPoint(0.69f, 0.82f)), false),
            ),
        )

        assertEquals(3, glyph.strokes.size)
        assertEquals(
            "Up the flagpole, straight down, then give it a line to stand on.",
            glyph.formationCue,
        )
    }

    private val glyph = CometGlyph(
        character = "l",
        exampleWord = "lion",
        family = "downstrokes",
        strokes = listOf(
            CometStroke(
                points = listOf(
                    NormalizedPoint(0.46f, 0.08f),
                    NormalizedPoint(0.46f, 0.28f),
                    NormalizedPoint(0.46f, 0.52f),
                    NormalizedPoint(0.46f, 0.82f),
                ),
                isDot = false,
            ),
        ),
    )

    @Test
    fun perfectSoloTraceScoresOneHundred() {
        val result = CometEvaluator.evaluate(
            glyph,
            listOf(glyph.strokes.first().points),
            TraceAssistance.FLY_SOLO,
        )
        assertEquals(100, result.score)
        assertTrue(result.corrections.isEmpty())
    }

    @Test
    fun missingTraceDoesNotPass() {
        val result = CometEvaluator.evaluate(glyph, emptyList(), TraceAssistance.FOLLOW_GLOW)
        assertEquals(0, result.score)
        assertTrue("Complete every stroke" in result.corrections)
    }
}
