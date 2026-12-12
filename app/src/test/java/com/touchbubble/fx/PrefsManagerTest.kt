package com.touchbubble.fx

import org.junit.Assert.assertEquals
import org.junit.Test

class PrefsManagerTest {

    @Test
    fun defaultsAreWithinExpectedBounds() {
        assertEquals(40, PrefsManager.MIN_SIZE_DP)
        assertEquals(180, PrefsManager.MAX_SIZE_DP)
        assertEquals(150, PrefsManager.MIN_DURATION_MS)
        assertEquals(700, PrefsManager.MAX_DURATION_MS)
        assertEquals(20, PrefsManager.MIN_OPACITY_PERCENT)
        assertEquals(90, PrefsManager.MAX_OPACITY_PERCENT)
    }
}
