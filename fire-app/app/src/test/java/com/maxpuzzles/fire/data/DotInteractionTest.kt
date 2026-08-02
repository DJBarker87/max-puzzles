package com.maxpuzzles.fire.data

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import kotlin.math.hypot

class DotInteractionTest {
    @Test
    fun bumblebeeSixAndSevenReceiveSeparateLabels() {
        val anchors = listOf(
            NormalizedPoint(0.8f, 0.1098f),
            NormalizedPoint(0.63529f, 0.3451f),
            NormalizedPoint(0.51373f, 0.12549f),
            NormalizedPoint(0.38431f, 0.30588f),
            NormalizedPoint(0.2f, 0.22745f),
            NormalizedPoint(0.19608f, 0.31765f),
            NormalizedPoint(0.19608f, 0.32941f),
            NormalizedPoint(0.11765f, 0.58824f),
        )
        val labels = DotNumberLabelLayout.positions(anchors, 512f, 512f, 44f)
        val separation = hypot(
            (labels[5].x - labels[6].x) * 512f,
            (labels[5].y - labels[6].y) * 512f,
        )

        assertEquals(anchors.size, labels.size)
        assertTrue("Dots 6 and 7 must not cover one another", separation > 44f)
    }

    @Test
    fun spellingPoolsRejectTwoLetterWords() {
        val library = StarWordLibrary(
            groups = mapOf(StarPracticeGroup.MIXED to listOf("an", "rain", "to", "night")),
            contexts = emptyMap(),
        )

        assertEquals(
            listOf("rain", "night"),
            library.words(StarPracticeGroup.MIXED, emptyList()),
        )
        assertEquals(
            listOf("max"),
            library.words(StarPracticeGroup.CUSTOM, listOf("go", "max")),
        )
    }
}
