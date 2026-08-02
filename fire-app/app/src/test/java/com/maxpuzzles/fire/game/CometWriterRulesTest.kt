package com.maxpuzzles.fire.game

import com.maxpuzzles.fire.data.NormalizedPoint
import com.maxpuzzles.fire.data.TraceAssistance
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class CometWriterRulesTest {
    private val downstroke = CometStroke(
        listOf(
            NormalizedPoint(.5f, .08f),
            NormalizedPoint(.5f, .30f),
            NormalizedPoint(.5f, .56f),
            NormalizedPoint(.5f, .82f),
        ),
        false,
    )

    @Test
    fun requiresTheTaughtStart() {
        val validator = CometPathValidator(downstroke)
        assertEquals(CometStrokeValidation.WrongStart, validator.begin(NormalizedPoint(.15f, .75f)))
        assertEquals(CometStrokeValidation.Ready, validator.begin(NormalizedPoint(.51f, .09f)))
    }

    @Test
    fun rejectsMovementBelowBaselineForANonDescender() {
        val validator = CometPathValidator(downstroke)
        validator.begin(downstroke.points.first())
        assertEquals(CometStrokeValidation.BelowBaseline, validator.add(NormalizedPoint(.5f, .94f)))
    }

    @Test
    fun completesOnlyWhenTheStrokeEndsAtTheEndpoint() {
        val validator = CometPathValidator(downstroke)
        assertEquals(CometStrokeValidation.Ready, validator.begin(downstroke.points.first()))
        var result: CometStrokeValidation = CometStrokeValidation.Ready
        for (step in 1..12) {
            result = validator.add(NormalizedPoint(.5f, .08f + (.74f * step / 12f)))
        }
        assertTrue(result is CometStrokeValidation.Advanced)
        assertEquals(CometStrokeValidation.Complete, validator.end(downstroke.points.last()))
    }

    @Test
    fun demonstrationTimingMatchesStrokeLengthAndShowsACompletedFrame() {
        val timeline = CometDemonstrationTimeline(listOf(downstroke))
        assertEquals((downstroke.length / .90f).coerceIn(.65f, 1.35f), timeline.totalDuration, .0001f)
        val final = timeline.frame(timeline.totalDuration + .01f)
        assertEquals(1, final.completedStrokeCount)
        assertEquals(null, final.activeStrokeIndex)
    }

    @Test
    fun ignoresTouchSamplesCloserThanTheIosSixThousandthsThreshold() {
        val start = NormalizedPoint(.5f, .5f)
        val trace = listOf(start)
        assertEquals(trace, appendCometPoint(trace, NormalizedPoint(.503f, .503f)))
        assertEquals(2, appendCometPoint(trace, NormalizedPoint(.51f, .5f)).size)
    }

    @Test
    fun flySoloAcceptsTheSameCorrectFormationAtChildChosenScales() {
        listOf(
            .55f to NormalizedPoint(.18f, .24f),
            1.35f to NormalizedPoint(.76f, .15f),
        ).forEach { (scale, childStart) ->
            val start = downstroke.points.first()
            val trace = downstroke.points.map { point ->
                NormalizedPoint(
                    childStart.x + (point.x - start.x) * scale,
                    childStart.y + (point.y - start.y) * scale,
                )
            }
            val match = CometScaleAdaptiveMatcher.match(trace, downstroke, start, null)

            assertEquals(CometStrokeValidation.Complete, match.validation)
            val transform = requireNotNull(match.transform)
            assertEquals(scale, transform.scale, .015f)
            assertEquals(childStart.x, transform.apply(start).x, .015f)
            assertEquals(childStart.y, transform.apply(start).y, .015f)
        }
    }

    @Test
    fun flySoloStillRejectsAReversedFormation() {
        val loop = CometStroke(
            listOf(
                NormalizedPoint(.5f, .2f),
                NormalizedPoint(.3f, .4f),
                NormalizedPoint(.5f, .6f),
                NormalizedPoint(.7f, .4f),
                NormalizedPoint(.5f, .2f),
            ),
            false,
        )
        val match = CometScaleAdaptiveMatcher.match(
            loop.points.reversed(),
            loop,
            loop.points.first(),
            null,
        )

        assertTrue(match.validation != CometStrokeValidation.Complete)
    }

    @Test
    fun flySoloAnchorsTheFirstTouchAndReusesItsScaleForLaterStartStars() {
        val secondStroke = CometStroke(
            listOf(
                NormalizedPoint(.35f, .45f),
                NormalizedPoint(.50f, .45f),
                NormalizedPoint(.65f, .45f),
            ),
            false,
        )
        val chosenScale = .62f
        val origin = downstroke.points.first()
        val childAnchor = NormalizedPoint(.23f, .19f)
        fun transformed(point: NormalizedPoint) = NormalizedPoint(
            childAnchor.x + (point.x - origin.x) * chosenScale,
            childAnchor.y + (point.y - origin.y) * chosenScale,
        )

        val first = CometScaleAdaptiveMatcher.match(
            downstroke.points.map(::transformed),
            downstroke,
            origin,
            null,
        )
        val transform = requireNotNull(first.transform)
        assertEquals(CometStrokeValidation.Complete, first.validation)
        assertEquals(childAnchor.x, transform.apply(origin).x, .015f)
        assertEquals(childAnchor.y, transform.apply(origin).y, .015f)
        val expectedSecondStart = transformed(secondStroke.points.first())
        val actualSecondStart = CometScaleAdaptiveMatcher.expectedStart(secondStroke, transform)
        assertEquals(expectedSecondStart.x, actualSecondStart.x, .015f)
        assertEquals(expectedSecondStart.y, actualSecondStart.y, .015f)

        val second = CometScaleAdaptiveMatcher.match(
            secondStroke.points.map(::transformed),
            secondStroke,
            origin,
            transform,
        )
        assertEquals(CometStrokeValidation.Complete, second.validation)
    }

    @Test
    fun hiddenWritingLineDoesNotCreateABaselineFailure() {
        val validator = CometPathValidator(downstroke, enforcesBaseline = false)
        validator.begin(downstroke.points.first())
        assertTrue(validator.add(NormalizedPoint(.5f, .94f)) != CometStrokeValidation.BelowBaseline)
    }

    @Test
    fun completionScoreNeverFallsBelowIosFloorAndBreakdownMatches() {
        val reward = CometRewardCalculator.reward(
            CometPerformanceMetrics(
                qualities = listOf(CometStrokeQuality(1f, 1f, 3f)),
                correctionCounts = CometCorrectionKind.entries.associateWith { 20 },
                assistance = TraceAssistance.FOLLOW_GLOW,
                usedHint = true,
            ),
        )
        assertEquals(50, reward.score)
        assertEquals(reward.score, reward.breakdown.total)
        assertEquals(5, reward.characterPoints)
    }

    @Test
    fun wordMissionUsesTheIosTwentyFivePointBonus() {
        val reward = CometRewardCalculator.rewardForMistakes(0)
        val wordReward = reward.copy(wordBonusPoints = CometRewardCalculator.COMPLETED_WORD_POINTS)
        assertEquals(35, wordReward.points)
    }
}
