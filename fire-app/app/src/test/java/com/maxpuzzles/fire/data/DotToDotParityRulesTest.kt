package com.maxpuzzles.fire.data

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class DotToDotParityRulesTest {
    @Test
    fun traceMustStartAtPreviousDotAndEndAtExpectedDot() {
        val previous = NormalizedPoint(0.20f, 0.30f)
        val target = NormalizedPoint(0.70f, 0.80f)

        assertTrue(
            DotTracePolicy.completesSegment(
                start = NormalizedPoint(0.21f, 0.29f),
                end = NormalizedPoint(0.69f, 0.81f),
                previous = previous,
                target = target,
                startTolerance = 0.05f,
                endTolerance = 0.05f,
            ),
        )
        assertFalse(
            DotTracePolicy.completesSegment(
                start = NormalizedPoint(0.40f, 0.30f),
                end = target,
                previous = previous,
                target = target,
                startTolerance = 0.05f,
                endTolerance = 0.05f,
            ),
        )
        assertFalse(
            DotTracePolicy.completesSegment(
                start = previous,
                end = NormalizedPoint(0.55f, 0.60f),
                previous = previous,
                target = target,
                startTolerance = 0.05f,
                endTolerance = 0.05f,
            ),
        )
    }

    @Test
    fun colouringOnlyAcceptsTheMatchingNumberedPot() {
        assertTrue(DotColouringInteractionPolicy.accepts(3, 3))
        assertFalse(DotColouringInteractionPolicy.accepts(3, 2))
        assertFalse(DotColouringInteractionPolicy.accepts(3, null))
    }

    @Test
    fun shadingRequiresARealStrokeInsideTheSelectedMask() {
        val valid = DotColourStroke(
            id = 1,
            regionID = 2,
            swatchID = 2,
            points = listOf(
                NormalizedPoint(0.20f, 0.20f),
                NormalizedPoint(0.24f, 0.22f),
                NormalizedPoint(0.29f, 0.25f),
            ),
        )
        val tapLikeStroke = valid.copy(points = listOf(NormalizedPoint(0.20f, 0.20f)))

        assertTrue(DotColouringInteractionPolicy.isMeaningfulStroke(valid) { true })
        assertFalse(DotColouringInteractionPolicy.isMeaningfulStroke(tapLikeStroke) { true })
        assertFalse(DotColouringInteractionPolicy.isMeaningfulStroke(valid) { it.x < 0.23f })
    }

    @Test
    fun tapAndShadeContributeToOneSemanticCompletion() {
        var progress = DotColouringProgress(requiredRegionIDs = setOf(1, 2, 3))
        progress = progress.recordTap(1)
        progress = progress.recordStroke(2, DotCoverageEvaluator.COMPLETION_THRESHOLD - 0.01f)
        assertEquals(setOf(1), progress.completedRegionIDs)

        progress = progress.recordStroke(2, DotCoverageEvaluator.COMPLETION_THRESHOLD)
        progress = progress.recordTap(3)
        assertTrue(progress.isComplete)
        assertEquals(3, progress.completedCount)
    }

    @Test
    fun coverageUsesTheUnionOfRealStrokeSamples() {
        val mask = DotCoverageMask(10, BooleanArray(100) { true })
        val strokes = (1..5).map { row ->
            DotColourStroke(
                id = row.toLong(),
                regionID = 1,
                swatchID = 1,
                normalizedLineWidth = 0.08f,
                points = listOf(
                    NormalizedPoint(0.05f, row * 0.15f),
                    NormalizedPoint(0.95f, row * 0.15f),
                ),
            )
        }

        assertTrue(DotCoverageEvaluator.coverage(strokes, mask) >= DotCoverageEvaluator.COMPLETION_THRESHOLD)
    }

    @Test
    fun strokeHistoryIsBoundedLikeIos() {
        val strokes = (0 until 220).map { index ->
            DotColourStroke(
                id = index.toLong(),
                regionID = index % 4,
                swatchID = index % 4,
                points = List(180) { point -> NormalizedPoint(point / 180f, index / 220f) },
            )
        }
        val bounded = DotColourStrokeSampler.bounded(strokes)

        assertTrue(bounded.size <= DotColourStrokeSampler.MAXIMUM_STROKES_PER_PICTURE)
        assertTrue(bounded.groupingBy(DotColourStroke::regionID).eachCount().values.all {
            it <= DotColourStrokeSampler.MAXIMUM_STROKES_PER_REGION
        })
        assertTrue(bounded.all { it.points.size <= DotColourStrokeSampler.MAXIMUM_POINTS_PER_STROKE })
    }

    @Test
    fun subitizingChoicesContainTheCorrectAnswer() {
        val puzzleID = "reference-d3-01-cherries"
        val quantity = DotSubitizingChallenge.quantity(puzzleID)
        val choices = DotSubitizingChallenge.choices(quantity, puzzleID)

        assertTrue(quantity in 1..5)
        assertEquals(3, choices.size)
        assertTrue(quantity in choices)
        assertEquals(3, choices.toSet().size)
    }
}
