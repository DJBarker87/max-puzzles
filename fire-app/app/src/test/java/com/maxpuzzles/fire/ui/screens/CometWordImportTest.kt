package com.maxpuzzles.fire.ui.screens

import org.junit.Assert.assertEquals
import org.junit.Test

class CometWordImportTest {
    @Test
    fun importsCsvHeadersWithContextLikeIos() {
        assertEquals(
            listOf("there" to "Put it over there", "their" to "Their rocket is red"),
            cometImportCandidates(
                """
                word,context
                there,Put it over there
                their,Their rocket is red
                """.trimIndent(),
            ),
        )
    }

    @Test
    fun importsPlainTextDoubleColonTabsAndSeparatorsLikeIos() {
        assertEquals(
            listOf(
                "max" to "Max has a rocket",
                "moon" to "The moon is bright",
                "star" to null,
                "comet" to null,
            ),
            cometImportCandidates("max :: Max has a rocket\nmoon\tThe moon is bright\nstar,comet"),
        )
    }
}
