package com.maxpuzzles.fire.data

import android.content.Context
import org.json.JSONArray
import org.json.JSONObject
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.hypot
import kotlin.math.sin

enum class DotTier(val title: String, val subtitle: String, val maxNumber: Int) {
    FIRST_DOTS("First Dots", "A gentle start · 1–10", 10),
    NUMBER_TRAIL("Number Trail", "Growing confidence · 1–15", 15),
    NUMBER_EXPLORER("Number Explorer", "Numbers to 20", 20),
    BIG_NUMBER_ADVENTURE("Big Number Adventure", "A special challenge · 1–25", 25),
}

enum class DotInteractionMode(val label: String) {
    TAP("Tap dots"),
    TRACE("Trace lines"),
}

enum class DotColourMode(val label: String) {
    TAP("Tap to colour"),
    SHADE("Shade to colour"),
}

data class DotColourRegion(
    val id: Int,
    val name: String,
    val hex: String,
    val maskResource: String,
    val labelPoints: List<NormalizedPoint>,
    val isBackground: Boolean,
)

data class DotPuzzle(
    val id: String,
    val title: String,
    val emoji: String,
    val tier: DotTier,
    val palette: String,
    val artResource: String,
    val points: List<NormalizedPoint>,
    val colours: List<DotColourRegion>,
)

object DotNumberLabelLayout {
    fun positions(
        anchors: List<NormalizedPoint>,
        width: Float,
        height: Float,
        badgeDiameter: Float,
    ): List<NormalizedPoint> {
        if (width <= 0f || height <= 0f) return anchors
        val edgeInset = badgeDiameter / 2f + 4f
        val minimumSpacing = badgeDiameter + 4f
        val anchorClearance = badgeDiameter * 0.66f
        val radii = listOf(minimumSpacing * 0.88f, minimumSpacing * 1.38f, minimumSpacing * 1.92f)
        val anchorPixels = anchors.map { NormalizedPoint(it.x * width, it.y * height) }
        val placed = mutableListOf<NormalizedPoint>()

        anchorPixels.forEachIndexed { index, anchor ->
            val candidates = mutableListOf(clamp(anchor, width, height, edgeInset))
            val angularOffset = (index % 4) * PI / 8.0
            radii.forEach { radius ->
                repeat(16) { step ->
                    val angle = angularOffset + step * PI / 8.0
                    candidates += clamp(
                        NormalizedPoint(
                            anchor.x + cos(angle).toFloat() * radius,
                            anchor.y + sin(angle).toFloat() * radius,
                        ),
                        width,
                        height,
                        edgeInset,
                    )
                }
            }
            placed += candidates.minByOrNull { candidate ->
                score(
                    candidate,
                    anchor,
                    index,
                    anchorPixels,
                    placed,
                    minimumSpacing,
                    anchorClearance,
                )
            } ?: anchor
        }
        return placed.map { NormalizedPoint(it.x / width, it.y / height) }
    }

    private fun score(
        candidate: NormalizedPoint,
        anchor: NormalizedPoint,
        anchorIndex: Int,
        allAnchors: List<NormalizedPoint>,
        placed: List<NormalizedPoint>,
        minimumSpacing: Float,
        anchorClearance: Float,
    ): Float {
        var result = hypot(candidate.x - anchor.x, candidate.y - anchor.y) * 0.12f
        placed.forEach { prior ->
            val separation = hypot(candidate.x - prior.x, candidate.y - prior.y)
            if (separation < minimumSpacing) {
                result += 10_000f + (minimumSpacing - separation) * 1_000f
            }
        }
        allAnchors.forEachIndexed { index, other ->
            if (index == anchorIndex) return@forEachIndexed
            val separation = hypot(candidate.x - other.x, candidate.y - other.y)
            if (separation < anchorClearance) {
                result += 9_000f + (anchorClearance - separation) * 900f
            }
        }
        return result
    }

    private fun clamp(
        point: NormalizedPoint,
        width: Float,
        height: Float,
        inset: Float,
    ): NormalizedPoint = NormalizedPoint(
        point.x.coerceIn(inset, (width - inset).coerceAtLeast(inset)),
        point.y.coerceIn(inset, (height - inset).coerceAtLeast(inset)),
    )
}

object DotCatalog {
    @Volatile
    private var cached: List<DotPuzzle>? = null

    fun load(context: Context): List<DotPuzzle> =
        cached ?: synchronized(this) {
            cached ?: context.assets.open("dot_catalog.json").bufferedReader().use { reader ->
                val root = JSONObject(reader.readText())
                root.getJSONArray("puzzles").objects().map(::decodePuzzle).also { puzzles ->
                    check(puzzles.size == 84) { "The audited Dot catalog must contain 84 pictures" }
                    check(puzzles.all { it.points.size == it.tier.maxNumber })
                    cached = puzzles
                }
            }
        }

    private fun decodePuzzle(json: JSONObject): DotPuzzle = DotPuzzle(
        id = json.getString("id"),
        title = json.getString("title"),
        emoji = json.getString("emoji"),
        tier = when (json.getString("tier")) {
            "firstDots" -> DotTier.FIRST_DOTS
            "numberTrail" -> DotTier.NUMBER_TRAIL
            "numberExplorer" -> DotTier.NUMBER_EXPLORER
            "bigNumberAdventure" -> DotTier.BIG_NUMBER_ADVENTURE
            else -> error("Unknown Dot tier")
        },
        palette = json.getString("palette"),
        artResource = json.getString("art"),
        points = json.getJSONArray("points").points(),
        colours = json.getJSONArray("colours").objects().map { region ->
            DotColourRegion(
                id = region.getInt("id"),
                name = region.getString("name"),
                hex = region.getString("hex"),
                maskResource = region.getString("mask"),
                labelPoints = region.getJSONArray("labelPoints").points(),
                isBackground = region.getBoolean("background"),
            )
        },
    )

    private fun JSONArray.objects(): List<JSONObject> =
        (0 until length()).map(::getJSONObject)

    private fun JSONArray.points(): List<NormalizedPoint> =
        (0 until length()).map { index ->
            val pair = getJSONArray(index)
            NormalizedPoint(pair.getDouble(0).toFloat(), pair.getDouble(1).toFloat())
        }
}
