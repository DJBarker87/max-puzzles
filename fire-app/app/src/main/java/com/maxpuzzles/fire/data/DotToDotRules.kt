package com.maxpuzzles.fire.data

import kotlin.math.ceil
import kotlin.math.floor
import kotlin.math.hypot
import kotlin.math.max
import kotlin.math.min

data class DotColourStroke(
    val id: Long,
    val regionID: Int,
    val swatchID: Int,
    val points: List<NormalizedPoint>,
    val normalizedLineWidth: Float = 0.032f,
)

data class DotColouringProgress(
    val requiredRegionIDs: Set<Int>,
    val tapFilledRegionIDs: Set<Int> = emptySet(),
    val shadedRegionIDs: Set<Int> = emptySet(),
) {
    val completedRegionIDs: Set<Int>
        get() = (tapFilledRegionIDs + shadedRegionIDs).intersect(requiredRegionIDs)
    val completedCount: Int get() = completedRegionIDs.size
    val requiredCount: Int get() = requiredRegionIDs.size
    val isComplete: Boolean
        get() = requiredRegionIDs.isNotEmpty() && completedRegionIDs == requiredRegionIDs

    fun recordTap(regionID: Int): DotColouringProgress =
        if (regionID in requiredRegionIDs) copy(tapFilledRegionIDs = tapFilledRegionIDs + regionID) else this

    fun recordStroke(regionID: Int, coverage: Float): DotColouringProgress =
        if (regionID in requiredRegionIDs && coverage >= DotCoverageEvaluator.COMPLETION_THRESHOLD) {
            copy(shadedRegionIDs = shadedRegionIDs + regionID)
        } else {
            this
        }
}

object DotColouringInteractionPolicy {
    const val MINIMUM_SHADE_SAMPLE_COUNT = 3
    const val MINIMUM_NORMALIZED_SHADE_DISTANCE = 0.012f

    fun accepts(selectedSwatchID: Int, semanticRegionID: Int?): Boolean =
        semanticRegionID == selectedSwatchID

    fun isMeaningfulStroke(stroke: DotColourStroke, contains: (NormalizedPoint) -> Boolean): Boolean {
        val inMask = stroke.points.filter(contains)
        val distance = inMask.zipWithNext().sumOf { (left, right) ->
            hypot((right.x - left.x).toDouble(), (right.y - left.y).toDouble())
        }
        return inMask.size >= MINIMUM_SHADE_SAMPLE_COUNT && distance >= MINIMUM_NORMALIZED_SHADE_DISTANCE
    }
}

object DotColourStrokeSampler {
    const val MINIMUM_NORMALIZED_POINT_DISTANCE = 0.003f
    const val MAXIMUM_POINTS_PER_STROKE = 128
    const val MAXIMUM_STROKES_PER_REGION = 36
    const val MAXIMUM_STROKES_PER_PICTURE = 160

    fun append(points: List<NormalizedPoint>, point: NormalizedPoint): List<NormalizedPoint> {
        val last = points.lastOrNull()
        if (last != null && hypot(point.x - last.x, point.y - last.y) < MINIMUM_NORMALIZED_POINT_DISTANCE) {
            return points
        }
        val bounded = if (points.size >= MAXIMUM_POINTS_PER_STROKE) {
            points.filterIndexed { index, _ -> index % 2 == 0 }
        } else {
            points
        }
        return bounded + point
    }

    fun bounded(strokes: List<DotColourStroke>): List<DotColourStroke> {
        val regionCounts = mutableMapOf<Int, Int>()
        val regionBounded = strokes.asReversed().mapNotNull { stroke ->
            val count = regionCounts[stroke.regionID] ?: 0
            if (count >= MAXIMUM_STROKES_PER_REGION) return@mapNotNull null
            regionCounts[stroke.regionID] = count + 1
            if (stroke.points.size <= MAXIMUM_POINTS_PER_STROKE) {
                stroke
            } else {
                val stride = ceil(stroke.points.size.toDouble() / MAXIMUM_POINTS_PER_STROKE).toInt()
                stroke.copy(points = stroke.points.filterIndexed { index, _ -> index % stride == 0 })
            }
        }.asReversed()
        return regionBounded.takeLast(MAXIMUM_STROKES_PER_PICTURE)
    }
}

data class DotCoverageMask(
    val gridSize: Int = 30,
    val occupied: BooleanArray,
) {
    val sampleCount: Int = occupied.count { it }

    init {
        require(occupied.size == gridSize * gridSize)
    }

    fun gridPoint(column: Int, row: Int): NormalizedPoint = NormalizedPoint(
        (column + 0.5f) / gridSize,
        (row + 0.5f) / gridSize,
    )
}

object DotCoverageEvaluator {
    const val COMPLETION_THRESHOLD = 0.18f

    fun coverage(strokes: List<DotColourStroke>, mask: DotCoverageMask): Float {
        if (mask.sampleCount == 0) return 0f
        val covered = BooleanArray(mask.occupied.size)
        strokes.forEach { stroke ->
            val radius = max(stroke.normalizedLineWidth / 2f, 0.012f) + 0.006f
            if (stroke.points.size == 1) {
                mark(stroke.points.first(), stroke.points.first(), radius, mask, covered)
            } else {
                stroke.points.zipWithNext().forEach { (start, end) ->
                    mark(start, end, radius, mask, covered)
                }
            }
        }
        val count = covered.indices.count { mask.occupied[it] && covered[it] }
        return count.toFloat() / mask.sampleCount
    }

    private fun mark(
        start: NormalizedPoint,
        end: NormalizedPoint,
        radius: Float,
        mask: DotCoverageMask,
        covered: BooleanArray,
    ) {
        val lowerColumn = max(0, ceil((min(start.x, end.x) - radius) * mask.gridSize - 0.5f).toInt())
        val upperColumn = min(mask.gridSize - 1, floor((max(start.x, end.x) + radius) * mask.gridSize - 0.5f).toInt())
        val lowerRow = max(0, ceil((min(start.y, end.y) - radius) * mask.gridSize - 0.5f).toInt())
        val upperRow = min(mask.gridSize - 1, floor((max(start.y, end.y) + radius) * mask.gridSize - 0.5f).toInt())
        if (lowerColumn > upperColumn || lowerRow > upperRow) return
        val squaredRadius = radius * radius
        for (row in lowerRow..upperRow) {
            for (column in lowerColumn..upperColumn) {
                val index = row * mask.gridSize + column
                if (!mask.occupied[index] || covered[index]) continue
                if (squaredDistance(mask.gridPoint(column, row), start, end) <= squaredRadius) {
                    covered[index] = true
                }
            }
        }
    }

    private fun squaredDistance(
        point: NormalizedPoint,
        start: NormalizedPoint,
        end: NormalizedPoint,
    ): Float {
        val dx = end.x - start.x
        val dy = end.y - start.y
        val length = dx * dx + dy * dy
        if (length <= 0f) {
            val px = point.x - start.x
            val py = point.y - start.y
            return px * px + py * py
        }
        val projection = (((point.x - start.x) * dx + (point.y - start.y) * dy) / length).coerceIn(0f, 1f)
        val nearestX = start.x + projection * dx
        val nearestY = start.y + projection * dy
        val px = point.x - nearestX
        val py = point.y - nearestY
        return px * px + py * py
    }
}

object DotTracePolicy {
    fun completesSegment(
        start: NormalizedPoint,
        end: NormalizedPoint,
        previous: NormalizedPoint,
        target: NormalizedPoint,
        startTolerance: Float,
        endTolerance: Float,
    ): Boolean = hypot(start.x - previous.x, start.y - previous.y) <= startTolerance &&
        hypot(end.x - target.x, end.y - target.y) <= endTolerance
}

object DotSubitizingChallenge {
    fun quantity(puzzleID: String): Int = puzzleID.sumOf(Char::code) % 5 + 1

    fun choices(quantity: Int, puzzleID: String): List<Int> {
        val raw = listOf(quantity, quantity % 5 + 1, (quantity + 2) % 5 + 1)
        val rotation = puzzleID.length % raw.size
        return raw.drop(rotation) + raw.take(rotation)
    }

    fun pattern(quantity: Int): List<NormalizedPoint> = when (quantity) {
        1 -> listOf(NormalizedPoint(0.50f, 0.50f))
        2 -> listOf(NormalizedPoint(0.30f, 0.30f), NormalizedPoint(0.70f, 0.70f))
        3 -> listOf(NormalizedPoint(0.28f, 0.28f), NormalizedPoint(0.50f, 0.50f), NormalizedPoint(0.72f, 0.72f))
        4 -> listOf(
            NormalizedPoint(0.28f, 0.28f), NormalizedPoint(0.72f, 0.28f),
            NormalizedPoint(0.28f, 0.72f), NormalizedPoint(0.72f, 0.72f),
        )
        else -> listOf(
            NormalizedPoint(0.25f, 0.25f), NormalizedPoint(0.75f, 0.25f),
            NormalizedPoint(0.50f, 0.50f), NormalizedPoint(0.25f, 0.75f),
            NormalizedPoint(0.75f, 0.75f),
        )
    }
}
