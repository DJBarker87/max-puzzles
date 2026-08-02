package com.maxpuzzles.fire.game

import android.content.Context
import com.maxpuzzles.fire.data.NormalizedPoint
import com.maxpuzzles.fire.data.ScoreBreakdown
import com.maxpuzzles.fire.data.TraceAssistance
import org.json.JSONObject
import kotlin.math.acos
import kotlin.math.hypot

data class CometStroke(
    val points: List<NormalizedPoint>,
    val isDot: Boolean,
)

data class CometGlyph(
    val character: String,
    val exampleWord: String,
    val family: String,
    val strokes: List<CometStroke>,
) {
    val formationCue: String
        get() = CometFormationCues.cue(character)
}

object CometGlyphCatalog {
    const val CANVAS_HEIGHT = 1.08f

    @Volatile
    private var cached: List<CometGlyph>? = null

    fun load(context: Context): List<CometGlyph> =
        cached ?: synchronized(this) {
            cached ?: context.assets.open("comet_glyphs.json").bufferedReader().use { reader ->
                val root = JSONObject(reader.readText())
                val values = root.getJSONArray("glyphs")
                (0 until values.length()).map { index ->
                    val json = values.getJSONObject(index)
                    val strokes = json.getJSONArray("strokes")
                    CometGlyph(
                        character = json.getString("character"),
                        exampleWord = json.getString("example"),
                        family = json.getString("family"),
                        strokes = (0 until strokes.length()).map { strokeIndex ->
                            val stroke = strokes.getJSONObject(strokeIndex)
                            val points = stroke.getJSONArray("points")
                            CometStroke(
                                points = (0 until points.length()).map { pointIndex ->
                                    val point = points.getJSONArray(pointIndex)
                                    NormalizedPoint(point.getDouble(0).toFloat(), point.getDouble(1).toFloat())
                                },
                                isDot = stroke.getBoolean("dot"),
                            )
                        },
                    )
                }.also { glyphs ->
                    check(glyphs.size == 62)
                    check(glyphs.map(CometGlyph::character).toSet().size == 62)
                    cached = glyphs
                }
            }
        }
}

data class CometEvaluation(
    val score: Int,
    val breakdown: ScoreBreakdown,
    val corrections: Set<String>,
)

object CometEvaluator {
    fun evaluate(
        glyph: CometGlyph,
        userStrokes: List<List<NormalizedPoint>>,
        assistance: TraceAssistance,
    ): CometEvaluation {
        if (userStrokes.isEmpty() || userStrokes.all(List<NormalizedPoint>::isEmpty)) {
            return CometEvaluation(
                0,
                ScoreBreakdown(0, 0, 0, 0, 0),
                setOf("Complete every stroke"),
            )
        }
        val paired = glyph.strokes.zip(userStrokes)
        val pathDistances = paired.map { (guide, user) ->
            user.filterFinite().map { point -> distanceToStroke(point, guide.points) }.averageOrOne()
        }
        val coverageDistances = paired.map { (guide, user) ->
            guide.points.map { point -> distanceToStroke(point, user.filterFinite()) }.averageOrOne()
        }
        val meanDistance = (pathDistances + coverageDistances).averageOrOne()
        val pathAccuracy = ((1f - meanDistance / 0.18f) * 25).toInt().coerceIn(0, 25)

        val strokeDifference = kotlin.math.abs(glyph.strokes.size - userStrokes.count { it.isNotEmpty() })
        val startDistance = paired.map { (guide, user) ->
            if (user.isEmpty()) 1.0 else distance(guide.points.first(), user.first())
        }.averageOrOne()
        val formation = (20 - strokeDifference * 5 - (startDistance * 35).toInt()).coerceIn(0, 20)

        val guideBounds = bounds(glyph.strokes.flatMap(CometStroke::points))
        val userBounds = bounds(userStrokes.flatten().filterFinite())
        val boundsDifference = listOf(
            kotlin.math.abs(guideBounds.first - userBounds.first),
            kotlin.math.abs(guideBounds.second - userBounds.second),
            kotlin.math.abs(guideBounds.third - userBounds.third),
            kotlin.math.abs(guideBounds.fourth - userBounds.fourth),
        ).average()
        val linePlacement = (20 - (boundsDifference * 32).toInt()).coerceIn(0, 20)

        val sharpTurns = userStrokes.sumOf(::sharpTurnCount)
        val sampleCount = userStrokes.sumOf(List<NormalizedPoint>::size).coerceAtLeast(1)
        val smoothness = (15 - sharpTurns * 45 / sampleCount).coerceIn(0, 15)
        val independence = when (assistance) {
            TraceAssistance.FOLLOW_GLOW -> 8
            TraceAssistance.CONNECT_STARS -> 14
            TraceAssistance.FLY_SOLO -> 20
        }
        val breakdown = ScoreBreakdown(pathAccuracy, formation, linePlacement, smoothness, independence)
        val corrections = buildSet {
            if (pathAccuracy < 15) add("Stay closer to the guide")
            if (formation < 13) add("Start at each star and follow the stroke order")
            if (linePlacement < 13) add("Keep the letter sitting on the writing line")
            if (smoothness < 9) add("Use one calm, flowing movement")
            if (userStrokes.size < glyph.strokes.size) add("Complete every stroke")
        }
        return CometEvaluation(breakdown.total, breakdown, corrections)
    }

    private data class Bounds(
        val first: Float,
        val second: Float,
        val third: Float,
        val fourth: Float,
    )

    private fun bounds(points: List<NormalizedPoint>): Bounds {
        if (points.isEmpty()) return Bounds(0f, 0f, 1f, 1f)
        return Bounds(
            points.minOf(NormalizedPoint::x),
            points.minOf(NormalizedPoint::y),
            points.maxOf(NormalizedPoint::x),
            points.maxOf(NormalizedPoint::y),
        )
    }

    private fun sharpTurnCount(points: List<NormalizedPoint>): Int {
        if (points.size < 3) return 0
        return points.windowed(3).count { (first, middle, last) ->
            val ax = middle.x - first.x
            val ay = middle.y - first.y
            val bx = last.x - middle.x
            val by = last.y - middle.y
            val magnitude = hypot(ax, ay) * hypot(bx, by)
            magnitude > 0.0001 && acos(((ax * bx + ay * by) / magnitude).coerceIn(-1f, 1f)) > 2.45
        }
    }

    private fun distanceToStroke(point: NormalizedPoint, stroke: List<NormalizedPoint>): Double {
        if (stroke.isEmpty()) return 1.0
        if (stroke.size == 1) return distance(point, stroke.first())
        return stroke.zipWithNext().minOf { (first, second) -> distanceToSegment(point, first, second) }
    }

    private fun distanceToSegment(
        point: NormalizedPoint,
        first: NormalizedPoint,
        second: NormalizedPoint,
    ): Double {
        val dx = second.x - first.x
        val dy = second.y - first.y
        if (dx == 0f && dy == 0f) return distance(point, first)
        val amount = (((point.x - first.x) * dx + (point.y - first.y) * dy) / (dx * dx + dy * dy))
            .coerceIn(0f, 1f)
        return hypot(point.x - (first.x + amount * dx), point.y - (first.y + amount * dy)).toDouble()
    }

    private fun distance(first: NormalizedPoint, second: NormalizedPoint): Double =
        hypot(first.x - second.x, first.y - second.y).toDouble()

    private fun List<NormalizedPoint>.filterFinite(): List<NormalizedPoint> =
        filter { it.x.isFinite() && it.y.isFinite() }

    private fun List<Double>.averageOrOne(): Double = if (isEmpty()) 1.0 else average()
}
