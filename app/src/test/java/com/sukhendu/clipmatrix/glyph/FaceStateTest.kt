package com.sukhendu.clipmatrix.glyph

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class FaceStateTest {
    @Test
    fun chargingOnlyInterruptsForAnActiveMilestone() {
        assertEquals(FaceState.CHARGING, selectFace(charging = true, milestoneActive = true))
        assertEquals(FaceState.CLOCK, selectFace(charging = true, milestoneActive = false))
        assertEquals(FaceState.CLOCK, selectFace(charging = false, milestoneActive = true))
    }

    @Test
    fun milestoneTriggersOnlyWhenCrossed() {
        assertEquals(50, crossedMilestone(previous = 49, current = 50, lastShown = 0))
        assertEquals(65, crossedMilestone(previous = 59, current = 66, lastShown = 50))
        assertNull(crossedMilestone(previous = 65, current = 65, lastShown = 65))
        assertNull(crossedMilestone(previous = -1, current = 80, lastShown = 0))
    }

    @Test
    fun suppliedTwelveFaceHasDigitsAndFiveSegmentBar() {
        val pixels = minimalFacePixels(value = 12, barSegments = 5)
        assertEquals(169, pixels.size)
        assertEquals(23, pixels.count { it != 0 })
    }
}
