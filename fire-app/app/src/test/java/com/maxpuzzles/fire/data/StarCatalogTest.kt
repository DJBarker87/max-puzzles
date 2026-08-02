package com.maxpuzzles.fire.data

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Assert.assertNull
import org.junit.Test

class StarCatalogTest {
    @Test
    fun hintKeyboardAlwaysIncludesTheNextCorrectLetter() {
        "rabbit".indices.forEach { typedCount ->
            val choices = StarCatalog.hintLetters("rabbit", typedCount)
            assertEquals(3, choices.size)
            assertTrue("rabbit"[typedCount] in choices)
        }
    }

    @Test
    fun hintKeyboardIsDeterministic() {
        assertEquals(
            StarCatalog.hintLetters("school", 2),
            StarCatalog.hintLetters("school", 2),
        )
    }

    @Test
    fun everyHintUseReducesTheWordScoreAndStopsAtTen() {
        assertEquals(100, StarSpellerPolicy.points(0))
        assertEquals(90, StarSpellerPolicy.points(1))
        assertEquals(70, StarSpellerPolicy.points(3))
        assertEquals(0, StarSpellerPolicy.points(10))
        assertEquals(0, StarSpellerPolicy.points(20))
        assertTrue(StarSpellerPolicy.canUseAnotherHint(9))
        assertTrue(!StarSpellerPolicy.canUseAnotherHint(10))
    }

    @Test
    fun oneLetterNonWordsUseSafePhonemeDescriptions() {
        assertEquals("the one-letter sound at the start of cat", StarSpellerPolicy.oneLetterSoundDescription("c"))
        assertEquals("the one-letter sound at the end of box", StarSpellerPolicy.oneLetterSoundDescription("x"))
        assertNull(StarSpellerPolicy.oneLetterSoundDescription("a"))
        assertNull(StarSpellerPolicy.oneLetterSoundDescription("I"))
    }

    @Test
    fun hostileBareLetterContextIsDiscarded() {
        assertNull(StarSpellerPolicy.sanitizedContext("c"))
        assertNull(StarSpellerPolicy.sanitizedContext("C is for cat"))
        assertEquals("I saw a cat.", StarSpellerPolicy.sanitizedContext("I saw a cat."))
    }

    @Test
    fun weekdaysDisplayInCapitalsWithoutChangingOtherWords() {
        val library = StarWordLibrary(
            groups = mapOf(StarPracticeGroup.DAYS to listOf("Monday")),
            contexts = emptyMap(),
        )
        assertEquals("MONDAY", library.displayForm("monday"))
        assertEquals("friend", library.displayForm("friend"))
    }

    @Test
    fun spokenPromptIncludesSafeAuthoredContext() {
        val library = StarWordLibrary(emptyMap(), mapOf("there" to "The red ball is over there."))
        assertEquals("Spell the word there. The red ball is over there.", library.spokenPrompt("there"))
        assertEquals("Spell the word cat.", library.spokenPrompt("cat", "c"))
        assertEquals("Spell the one-letter sound at the start of cat.", library.spokenPrompt("c"))
    }
}
