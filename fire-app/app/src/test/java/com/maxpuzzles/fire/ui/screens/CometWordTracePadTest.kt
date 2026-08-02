package com.maxpuzzles.fire.ui.screens

import org.junit.Assert.assertEquals
import org.junit.Test

class CometWordTracePadTest {
    @Test
    fun keepsAtMostFourLettersAndOneCompletedLetterBeforeTheActiveSlot() {
        assertEquals(CometWordWindow(0, 4), cometWordWindow(10, 0))
        assertEquals(CometWordWindow(4, 4), cometWordWindow(10, 5))
        assertEquals(CometWordWindow(6, 4), cometWordWindow(10, 9))
    }

    @Test
    fun shortWordsUseEveryAvailableSlot() {
        assertEquals(CometWordWindow(0, 1), cometWordWindow(1, 0))
        assertEquals(CometWordWindow(0, 3), cometWordWindow(3, 2))
    }
}
