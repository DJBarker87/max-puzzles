package com.maxpuzzles.fire.game

import com.maxpuzzles.fire.data.NormalizedPoint
import com.maxpuzzles.fire.data.ScoreBreakdown
import com.maxpuzzles.fire.data.TraceAssistance
import kotlin.math.abs
import kotlin.math.hypot
import kotlin.math.max
import kotlin.math.min
import kotlin.math.roundToInt
import kotlin.math.sqrt

enum class CometCorrectionKind(val key: String) {
    START("start"),
    DIRECTION("direction"),
    TRACK("track"),
    BASELINE("baseline"),
    FINISH("finish"),
}

sealed interface CometStrokeValidation {
    data object Ready : CometStrokeValidation
    data class Advanced(val progress: Float) : CometStrokeValidation
    data object WrongStart : CometStrokeValidation
    data object OffTrack : CometStrokeValidation
    data object WrongDirection : CometStrokeValidation
    data object BelowBaseline : CometStrokeValidation
    data object Incomplete : CometStrokeValidation
    data object Complete : CometStrokeValidation
}

/** The UK Reception / Year 1 formation validator used by the iOS source of truth. */
class CometPathValidator(
    private val stroke: CometStroke,
    private val startTolerance: Float = 0.13f,
    private val corridorTolerance: Float = 0.105f,
    private val endTolerance: Float = 0.14f,
    private val reverseTolerance: Float = 0.055f,
    private val maximumForwardJump: Float = 0.28f,
    private val writingBaseline: Float = 0.82f,
    private val baselineTolerance: Float = 0.08f,
    private val enforcesBaseline: Boolean = true,
) {
    private val segmentLengths = stroke.points.zipWithNext().map { (a, b) -> a.distanceTo(b) }
    private val cumulativeLengths = buildList {
        add(0f)
        segmentLengths.forEach { add(last() + it) }
    }
    private val totalLength = cumulativeLengths.lastOrNull() ?: 0f
    private val allowsDescender = stroke.points.any { it.y > writingBaseline + baselineTolerance }

    var progress: Float = 0f
        private set
    private var started = false
    private var lastAcceptedPoint: NormalizedPoint? = null

    fun begin(point: NormalizedPoint): CometStrokeValidation {
        if (point.distanceTo(stroke.points.first()) > startTolerance) return CometStrokeValidation.WrongStart
        started = true
        progress = 0f
        lastAcceptedPoint = point
        return CometStrokeValidation.Ready
    }

    fun add(point: NormalizedPoint): CometStrokeValidation {
        if (!started) return CometStrokeValidation.WrongStart
        if (enforcesBaseline && !allowsDescender && point.y > writingBaseline + baselineTolerance) {
            return CometStrokeValidation.BelowBaseline
        }
        if (stroke.isDot || stroke.points.size == 1 || totalLength == 0f) {
            return if (point.distanceTo(stroke.points.first()) <= corridorTolerance) {
                progress = 1f
                CometStrokeValidation.Advanced(1f)
            } else {
                CometStrokeValidation.OffTrack
            }
        }

        val travelled = lastAcceptedPoint?.distanceTo(point) ?: 0f
        val expectedAdvance = travelled / totalLength
        val preferredProgress = min(1f, progress + expectedAdvance)
        val localStart = max(0f, progress - reverseTolerance)
        val forwardAllowance = min(maximumForwardJump, max(0.08f, expectedAdvance * 2.5f))
        val localEnd = min(1f, progress + forwardAllowance)
        val projection = closestProjection(point, localStart, localEnd, preferredProgress)
            ?: return CometStrokeValidation.OffTrack

        if (projection.distance > corridorTolerance) {
            val earlier = closestProjection(point, 0f, max(0f, progress - reverseTolerance), null)
            return if (earlier != null && earlier.distance <= corridorTolerance) {
                CometStrokeValidation.WrongDirection
            } else {
                CometStrokeValidation.OffTrack
            }
        }
        if (projection.progress + reverseTolerance < progress) return CometStrokeValidation.WrongDirection

        progress = max(progress, projection.progress)
        lastAcceptedPoint = point
        return CometStrokeValidation.Advanced(progress)
    }

    fun end(point: NormalizedPoint): CometStrokeValidation {
        if (!started) return CometStrokeValidation.WrongStart
        if (stroke.isDot || totalLength == 0f) {
            started = false
            return if (point.distanceTo(stroke.points.first()) <= startTolerance) {
                CometStrokeValidation.Complete
            } else {
                CometStrokeValidation.Incomplete
            }
        }

        val result = add(point)
        started = false
        if (progress >= 0.86f && point.distanceTo(stroke.points.last()) <= endTolerance) {
            progress = 1f
            return CometStrokeValidation.Complete
        }
        return when (result) {
            CometStrokeValidation.BelowBaseline,
            CometStrokeValidation.WrongDirection,
            CometStrokeValidation.OffTrack -> result
            else -> CometStrokeValidation.Incomplete
        }
    }

    private data class Projection(val distance: Float, val progress: Float)

    private fun closestProjection(
        point: NormalizedPoint,
        lowerProgress: Float,
        upperProgress: Float,
        preferredProgress: Float?,
    ): Projection? {
        if (segmentLengths.isEmpty() || totalLength <= 0f || lowerProgress > upperProgress) return null
        var best: Projection? = null
        segmentLengths.indices.forEach { index ->
            val segmentStartProgress = cumulativeLengths[index] / totalLength
            val segmentEndProgress = cumulativeLengths[index + 1] / totalLength
            if (segmentEndProgress < lowerProgress || segmentStartProgress > upperProgress) return@forEach

            val start = stroke.points[index]
            val end = stroke.points[index + 1]
            val dx = end.x - start.x
            val dy = end.y - start.y
            val squaredLength = dx * dx + dy * dy
            if (squaredLength <= 0f) return@forEach

            val amount = (((point.x - start.x) * dx + (point.y - start.y) * dy) / squaredLength)
                .coerceIn(0f, 1f)
            val projected = NormalizedPoint(start.x + dx * amount, start.y + dy * amount)
            val distance = point.distanceTo(projected)
            val projectedProgress = (cumulativeLengths[index] + segmentLengths[index] * amount) / totalLength
            if (projectedProgress !in lowerProgress..upperProgress) return@forEach

            val candidate = Projection(distance, projectedProgress)
            val current = best
            val closer = current == null || distance < current.distance - 0.002f
            val equivalent = current != null && abs(distance - current.distance) <= 0.002f
            val closerToExpected = current != null && preferredProgress != null &&
                abs(projectedProgress - preferredProgress) < abs(current.progress - preferredProgress)
            if (closer || (equivalent && closerToExpected)) best = candidate
        }
        return best
    }
}

/** Uniform size and translation selected by the child during a blank-canvas Fly Solo attempt. */
data class CometRecallTransform(
    val guideAnchor: NormalizedPoint,
    val childAnchor: NormalizedPoint,
    val scale: Float,
) {
    fun apply(point: NormalizedPoint): NormalizedPoint = NormalizedPoint(
        childAnchor.x + (point.x - guideAnchor.x) * scale,
        childAnchor.y + (point.y - guideAnchor.y) * scale,
    )

    companion object {
        const val MINIMUM_SCALE = 0.45f
        const val MAXIMUM_SCALE = 1.55f
    }
}

data class CometScaleAdaptiveMatch(
    val validation: CometStrokeValidation,
    val transform: CometRecallTransform?,
)

/**
 * Completion-time validator for Fly Solo.
 *
 * A blank canvas does not expose the fixed guide corridor or endpoint, so live off-track failures
 * would punish a child for an invisible rule. This matcher captures the complete stroke, fits the
 * child's translation and uniform scale, then checks shape and direction without fitting rotation
 * or mirroring.
 */
object CometScaleAdaptiveMatcher {
    private const val START_TOLERANCE = 0.13f
    private const val SAMPLE_COUNT = 33

    fun expectedStart(stroke: CometStroke, transform: CometRecallTransform?): NormalizedPoint =
        transform?.apply(stroke.points.first()) ?: stroke.points.first()

    fun canBegin(
        point: NormalizedPoint,
        stroke: CometStroke,
        transform: CometRecallTransform?,
    ): Boolean {
        if (transform == null) return true
        val scale = max(transform.scale, .75f)
        return point.distanceTo(expectedStart(stroke, transform)) <= START_TOLERANCE * scale
    }

    fun match(
        sourceTrace: List<NormalizedPoint>,
        stroke: CometStroke,
        glyphOrigin: NormalizedPoint,
        existingTransform: CometRecallTransform?,
    ): CometScaleAdaptiveMatch {
        val trace = removeDuplicateNeighbours(sourceTrace)
        val first = trace.firstOrNull()
            ?: return CometScaleAdaptiveMatch(CometStrokeValidation.Incomplete, existingTransform)
        if (existingTransform != null && !canBegin(first, stroke, existingTransform)) {
            return CometScaleAdaptiveMatch(CometStrokeValidation.WrongStart, existingTransform)
        }

        if (stroke.isDot || stroke.length == 0f) {
            val resolvedTransform = existingTransform ?: CometRecallTransform(
                guideAnchor = glyphOrigin,
                childAnchor = first,
                scale = 1f,
            )
            val expected = resolvedTransform.apply(stroke.points.first())
            val tolerance = START_TOLERANCE * max(resolvedTransform.scale, .75f)
            val stayedNearDot = trace.all { it.distanceTo(expected) <= tolerance }
            return CometScaleAdaptiveMatch(
                if (stayedNearDot) CometStrokeValidation.Complete else CometStrokeValidation.OffTrack,
                if (stayedNearDot) resolvedTransform else existingTransform,
            )
        }
        if (trace.size < 3) {
            return CometScaleAdaptiveMatch(CometStrokeValidation.Incomplete, existingTransform)
        }

        val guideSamples = (0 until SAMPLE_COUNT).map { sample ->
            stroke.pointAt(sample.toFloat() / (SAMPLE_COUNT - 1).toFloat())
        }
        val traceSamples = resample(trace, SAMPLE_COUNT)
        val transform = existingTransform ?: run {
            val scale = fittedScale(guideSamples, traceSamples)
            if (scale !in CometRecallTransform.MINIMUM_SCALE..CometRecallTransform.MAXIMUM_SCALE) {
                return CometScaleAdaptiveMatch(CometStrokeValidation.OffTrack, null)
            }
            CometRecallTransform(
                guideAnchor = glyphOrigin,
                childAnchor = NormalizedPoint(
                    first.x - (stroke.points.first().x - glyphOrigin.x) * scale,
                    first.y - (stroke.points.first().y - glyphOrigin.y) * scale,
                ),
                scale = scale,
            )
        }

        val expectedSamples = guideSamples.map(transform::apply)
        val deviations = traceSamples.zip(expectedSamples).map { (actual, expected) ->
            actual.distanceTo(expected)
        }
        val averageDeviation = deviations.average().toFloat()
        val sorted = deviations.sorted()
        val highDeviation = sorted[((sorted.lastIndex * .90f).toInt()).coerceIn(0, sorted.lastIndex)]
        val endpointDeviation = traceSamples.last().distanceTo(expectedSamples.last())
        val toleranceScale = max(transform.scale, .75f)

        if (startsInWrongDirection(traceSamples, expectedSamples)) {
            return CometScaleAdaptiveMatch(CometStrokeValidation.WrongDirection, existingTransform)
        }

        val expectedLength = stroke.length * transform.scale
        if (polylineLength(trace) < expectedLength * .52f) {
            return CometScaleAdaptiveMatch(CometStrokeValidation.Incomplete, existingTransform)
        }
        if (averageDeviation > .13f * toleranceScale || highDeviation > .22f * toleranceScale) {
            return CometScaleAdaptiveMatch(CometStrokeValidation.OffTrack, existingTransform)
        }
        if (endpointDeviation > .20f * toleranceScale) {
            return CometScaleAdaptiveMatch(CometStrokeValidation.Incomplete, existingTransform)
        }

        return CometScaleAdaptiveMatch(CometStrokeValidation.Complete, transform)
    }

    private fun fittedScale(
        guide: List<NormalizedPoint>,
        trace: List<NormalizedPoint>,
    ): Float {
        val guideStart = guide.first()
        val traceStart = trace.first()
        var numerator = 0f
        var denominator = 0f
        guide.zip(trace).forEach { (guidePoint, tracePoint) ->
            val guideX = guidePoint.x - guideStart.x
            val guideY = guidePoint.y - guideStart.y
            val traceX = tracePoint.x - traceStart.x
            val traceY = tracePoint.y - traceStart.y
            numerator += guideX * traceX + guideY * traceY
            denominator += guideX * guideX + guideY * guideY
        }
        return if (denominator > .000001f) numerator / denominator else 1f
    }

    private fun startsInWrongDirection(
        trace: List<NormalizedPoint>,
        expected: List<NormalizedPoint>,
    ): Boolean {
        if (trace.size <= 6 || trace.size != expected.size) return false
        val index = max(2, ((trace.lastIndex) * .18f).toInt())
        val traceX = trace[index].x - trace[0].x
        val traceY = trace[index].y - trace[0].y
        val expectedX = expected[index].x - expected[0].x
        val expectedY = expected[index].y - expected[0].y
        val lengths = hypot(traceX, traceY) * hypot(expectedX, expectedY)
        if (lengths <= .0001f) return false
        return (traceX * expectedX + traceY * expectedY) / lengths < -.10f
    }

    private fun resample(points: List<NormalizedPoint>, count: Int): List<NormalizedPoint> {
        if (count <= 1 || points.size <= 1) return List(max(count, 1)) { points.first() }
        val lengths = points.zipWithNext().map { (first, second) -> first.distanceTo(second) }
        val total = lengths.sum()
        if (total <= .000001f) return List(count) { points.first() }

        var segmentIndex = 0
        var segmentStartDistance = 0f
        return (0 until count).map { sample ->
            val target = total * sample.toFloat() / (count - 1).toFloat()
            while (segmentIndex < lengths.lastIndex &&
                segmentStartDistance + lengths[segmentIndex] < target
            ) {
                segmentStartDistance += lengths[segmentIndex]
                segmentIndex++
            }
            val segmentLength = lengths[segmentIndex]
            val amount = if (segmentLength > 0f) {
                ((target - segmentStartDistance) / segmentLength).coerceIn(0f, 1f)
            } else {
                0f
            }
            val start = points[segmentIndex]
            val end = points[segmentIndex + 1]
            NormalizedPoint(
                start.x + (end.x - start.x) * amount,
                start.y + (end.y - start.y) * amount,
            )
        }
    }

    private fun removeDuplicateNeighbours(points: List<NormalizedPoint>): List<NormalizedPoint> =
        buildList {
            points.forEach { point ->
                if (lastOrNull()?.distanceTo(point)?.let { it <= .002f } != true) add(point)
            }
        }

    private fun polylineLength(points: List<NormalizedPoint>): Float =
        points.zipWithNext().sumOf { (first, second) -> first.distanceTo(second).toDouble() }.toFloat()
}

fun CometStroke.recallTransformed(transform: CometRecallTransform?): CometStroke =
    if (transform == null) this else copy(points = points.map(transform::apply))

data class CometStrokeQuality(
    val averageDeviation: Float,
    val deviationSpread: Float,
    val lengthRatio: Float,
)

fun cometStrokeQuality(trace: List<NormalizedPoint>, stroke: CometStroke): CometStrokeQuality {
    if (trace.isEmpty()) return CometStrokeQuality(0.105f, 0.055f, 2f)
    val deviations = trace.map { sample ->
        stroke.points.minOf { guide -> sample.distanceTo(guide) }
    }
    val average = deviations.average().toFloat()
    val variance = deviations.sumOf { value ->
        val delta = value - average
        (delta * delta).toDouble()
    }.toFloat() / deviations.size
    val traceLength = trace.zipWithNext().sumOf { (a, b) -> a.distanceTo(b).toDouble() }.toFloat()
    val guideLength = stroke.points.zipWithNext().sumOf { (a, b) -> a.distanceTo(b).toDouble() }.toFloat()
    return CometStrokeQuality(average, sqrt(variance), if (guideLength > 0f) traceLength / guideLength else 1f)
}

data class CometPerformanceMetrics(
    val qualities: List<CometStrokeQuality>,
    val correctionCounts: Map<CometCorrectionKind, Int>,
    val assistance: TraceAssistance,
    val usedHint: Boolean,
)

data class CometReward(
    val score: Int,
    val characterPoints: Int,
    val wordBonusPoints: Int,
    val breakdown: ScoreBreakdown,
) {
    val points: Int get() = characterPoints + wordBonusPoints
    val encouragement: String
        get() = when (score) {
            100 -> "Brilliant formation!"
            in 90..99 -> "Excellent control!"
            in 80..89 -> "Strong writing!"
            in 70..79 -> "Good progress!"
            else -> "Mission complete!"
        }
}

object CometRewardCalculator {
    const val MINIMUM_COMPLETION_SCORE = 50
    const val COMPLETED_WORD_POINTS = 25

    fun reward(metrics: CometPerformanceMetrics, completedWord: Boolean = false): CometReward {
        val qualities = metrics.qualities
        val averageDeviation = qualities.map(CometStrokeQuality::averageDeviation).averageOr(0.105)
        val averageSpread = qualities.map(CometStrokeQuality::deviationSpread).averageOr(0.055)
        val averageLengthRatio = qualities.map(CometStrokeQuality::lengthRatio).averageOr(1.0)
        val pathScore = ((1.0 - (averageDeviation / 0.105).coerceIn(0.0, 1.0)) * 40).roundToInt()
        val corrections = metrics.correctionCounts
        val formationPenalty =
            corrections.count(CometCorrectionKind.START) * 5 +
                corrections.count(CometCorrectionKind.DIRECTION) * 6 +
                corrections.count(CometCorrectionKind.FINISH) * 4 +
                corrections.count(CometCorrectionKind.TRACK) * 2
        val formationScore = max(0, 25 - formationPenalty)
        val lineScore = max(0, 15 - corrections.count(CometCorrectionKind.BASELINE) * 6)
        val excessLength = abs(averageLengthRatio - 1.0)
        val smoothnessRatio = 1.0 -
            (excessLength / 0.65).coerceIn(0.0, 1.0) * 0.65 -
            (averageSpread / 0.055).coerceIn(0.0, 1.0) * 0.35
        val smoothnessScore = (max(0.0, smoothnessRatio) * 10).roundToInt()
        val independenceScore = when (metrics.assistance) {
            TraceAssistance.FLY_SOLO -> if (metrics.usedHint) 2 else 10
            TraceAssistance.CONNECT_STARS -> if (metrics.usedHint) 2 else 5
            TraceAssistance.FOLLOW_GLOW -> if (metrics.usedHint) 0 else 2
        }
        val raw = intArrayOf(pathScore, formationScore, lineScore, smoothnessScore, independenceScore)
        val caps = intArrayOf(40, 25, 15, 10, 10)
        var remaining = max(0, MINIMUM_COMPLETION_SCORE - raw.sum())
        raw.indices.forEach { index ->
            val boost = min(remaining, caps[index] - raw[index])
            raw[index] += boost
            remaining -= boost
        }
        val breakdown = ScoreBreakdown(raw[0], raw[1], raw[2], raw[3], raw[4])
        val score = min(100, breakdown.total)
        return CometReward(
            score = score,
            characterPoints = score.coerceIn(50, 100) / 10,
            wordBonusPoints = if (completedWord) COMPLETED_WORD_POINTS else 0,
            breakdown = breakdown,
        )
    }

    fun rewardForMistakes(mistakes: Int): CometReward {
        val score = max(MINIMUM_COMPLETION_SCORE, 100 - max(0, mistakes) * 8)
        return CometReward(score, score / 10, 0, legacyBreakdown(score))
    }
}

private fun legacyBreakdown(total: Int): ScoreBreakdown {
    val clamped = total.coerceIn(0, 100)
    val path = (clamped * 0.40).roundToInt()
    val formation = (clamped * 0.25).roundToInt()
    val line = (clamped * 0.15).roundToInt()
    val smooth = (clamped * 0.10).roundToInt()
    return ScoreBreakdown(path, formation, line, smooth, clamped - path - formation - line - smooth)
}

private fun Map<CometCorrectionKind, Int>.count(kind: CometCorrectionKind): Int = this[kind] ?: 0
private fun List<Float>.averageOr(fallback: Double): Double = if (isEmpty()) fallback else average()
private fun NormalizedPoint.distanceTo(other: NormalizedPoint): Float = hypot(x - other.x, y - other.y)

fun appendCometPoint(trace: List<NormalizedPoint>, point: NormalizedPoint, minimumDistance: Float = .006f): List<NormalizedPoint> =
    if (trace.lastOrNull()?.distanceTo(point)?.let { it <= minimumDistance } == true) trace else trace + point

val CometStroke.length: Float
    get() = points.zipWithNext().sumOf { (a, b) -> a.distanceTo(b).toDouble() }.toFloat()

fun CometStroke.pointAt(progress: Float): NormalizedPoint {
    if (points.size < 2) return points.first()
    val total = length
    if (total <= 0f) return points.first()
    val target = progress.coerceIn(0f, 1f) * total
    var travelled = 0f
    points.zipWithNext().forEach { (start, end) ->
        val segment = start.distanceTo(end)
        if (travelled + segment >= target) {
            val amount = if (segment == 0f) 0f else (target - travelled) / segment
            return NormalizedPoint(
                start.x + (end.x - start.x) * amount,
                start.y + (end.y - start.y) * amount,
            )
        }
        travelled += segment
    }
    return points.last()
}

fun CometStroke.pointsUpTo(progress: Float): List<NormalizedPoint> {
    if (points.size < 2) return listOf(points.first())
    val total = length
    if (total <= 0f) return listOf(points.first())
    val target = progress.coerceIn(0f, 1f) * total
    if (target <= 0f) return listOf(points.first())
    val result = mutableListOf(points.first())
    var travelled = 0f
    points.zipWithNext().forEach { (start, end) ->
        val segment = start.distanceTo(end)
        val next = travelled + segment
        if (next < target) {
            result += end
            travelled = next
        } else {
            val amount = if (segment == 0f) 0f else (target - travelled) / segment
            result += NormalizedPoint(start.x + (end.x - start.x) * amount, start.y + (end.y - start.y) * amount)
            return result
        }
    }
    return result
}

data class CometDemonstrationFrame(
    val completedStrokeCount: Int,
    val activeStrokeIndex: Int?,
    val activeProgress: Float,
)

class CometDemonstrationTimeline(val strokes: List<CometStroke>) {
    private val gapDuration = 0.18f
    val totalDuration: Float
        get() = strokes.sumOf { duration(it).toDouble() }.toFloat() + gapDuration * max(0, strokes.size - 1)

    fun frame(elapsed: Float): CometDemonstrationFrame {
        if (strokes.isEmpty()) return CometDemonstrationFrame(0, null, 0f)
        var remaining = max(0f, elapsed)
        strokes.forEachIndexed { index, stroke ->
            val duration = duration(stroke)
            if (remaining <= duration) {
                return CometDemonstrationFrame(index, index, (remaining / duration).coerceIn(0f, 1f))
            }
            remaining -= duration
            if (index < strokes.lastIndex) {
                if (remaining < gapDuration) return CometDemonstrationFrame(index + 1, null, 0f)
                remaining -= gapDuration
            }
        }
        return CometDemonstrationFrame(strokes.size, null, 1f)
    }

    private fun duration(stroke: CometStroke): Float =
        if (stroke.isDot) 0.30f else (stroke.length / 0.90f).coerceIn(0.65f, 1.35f)
}

object CometFormationCues {
    private val cues = mapOf(
        "a" to "Back around, close the round, then straight down.",
        "b" to "Straight down, back up, then round to the line.",
        "c" to "Curve back, go round, and stop at the bottom right.",
        "d" to "Back around, then straight up and down.",
        "e" to "Across the middle, then curve back around.",
        "f" to "Curve back, go straight down below the line; lift and cross.",
        "g" to "Back around, go below the line, then curl left.",
        "h" to "Down, back up, over the hump, then down.",
        "i" to "Straight down and flick; lift, then add the dot.",
        "j" to "Down below the line and curl left; lift and dot.",
        "k" to "Straight down; lift, slant in, then slant out.",
        "l" to "Straight down, then add a small flick right.",
        "m" to "Down, back up, then over two humps.",
        "n" to "Down, back up, then over one hump.",
        "o" to "Curve back and continue all the way round.",
        "p" to "Down below the line, back up, then round.",
        "q" to "Back around, go below the line, then flick right.",
        "r" to "Down, back up, then over a short shoulder.",
        "s" to "Curve left, then right, finishing near the line.",
        "t" to "Straight down and flick; lift, then cross.",
        "u" to "Down, scoop round, up, then down to the line.",
        "v" to "Slant down to the line, then slant back up.",
        "w" to "Slant down, up, down, and up again.",
        "x" to "Slant down right; lift, then slant down left.",
        "y" to "Down, scoop up, then go well below and curve left.",
        "z" to "Across right, slant back, then across right.",
        "0" to "Go all the way around and close zero.",
        "1" to "Up the flagpole, straight down, then give it a line to stand on.",
        "2" to "Curve over, slant down left, then across right.",
        "3" to "Curve right and back twice.",
        "4" to "Slant down left and across; lift, then straight down.",
        "5" to "Down and curve around; lift, then cross the top.",
        "6" to "Curve down and around, then close the lower loop.",
        "7" to "Across to the right, then slant down to the line.",
        "8" to "Draw an s, then curve back up to close both loops.",
        "9" to "Close the loop, then go straight down to the line.",
        "A" to "Down the left, down the right, then cross.",
        "B" to "Down, then draw the top and bottom bumps.",
        "C" to "Curve back and around, leaving the right open.",
        "D" to "Down, then curve from the top back to the bottom.",
        "E" to "Down, then add top, middle and bottom bars.",
        "F" to "Down, then add the top and middle bars.",
        "G" to "Curve around like C, then add the inside bar.",
        "H" to "Down twice, then cross through the middle.",
        "I" to "Top bar, straight down, then bottom bar.",
        "J" to "Across the top, then down and curve left.",
        "K" to "Down, slant into the middle, then slant out.",
        "L" to "Straight down, then across the bottom.",
        "M" to "Down, make two middle slants, then down.",
        "N" to "Down, slant up across, then down again.",
        "O" to "Start at the top and go all the way around.",
        "P" to "Down, then curve around the top bump.",
        "Q" to "Go around like O, then add a short tail.",
        "R" to "Down, curve the top bump, then slant a leg.",
        "S" to "Curve left, then right, finishing at the bottom.",
        "T" to "Across the top, then straight down the middle.",
        "U" to "Down, curve around the bottom, then back up.",
        "V" to "Slant down to the point, then slant back up.",
        "W" to "Slant down, up, down and up again.",
        "X" to "Slant down right, then slant down left.",
        "Y" to "Two slants meet, then go straight down.",
        "Z" to "Across, slant down left, then across again.",
    )

    fun cue(character: String): String = cues[character] ?: cues[character.lowercase()]
        ?: "Start at the green star and follow the taught movement."
}

val CometGlyph.promptTitle: String
    get() = when {
        character.firstOrNull()?.isDigit() == true -> "$character is $exampleWord"
        character.lowercase() == "x" -> "$character is in $exampleWord"
        else -> "$character is for $exampleWord"
    }

val CometGlyph.formationName: String
    get() = if (character.firstOrNull()?.isDigit() == true) "number $character" else "letter $character"
