package com.doomsdaymate.nativeapp.accessibility

import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class SafeTapBoundsTest {
    @Test fun acceptsPointsInsideDisplay() {
        assertTrue(SafeTapBounds.contains(0f, 0f, 1080, 2400))
        assertTrue(SafeTapBounds.contains(1079.9f, 2399.9f, 1080, 2400))
    }

    @Test fun rejectsPointsOutsideDisplay() {
        assertFalse(SafeTapBounds.contains(-0.1f, 10f, 1080, 2400))
        assertFalse(SafeTapBounds.contains(10f, -0.1f, 1080, 2400))
        assertFalse(SafeTapBounds.contains(1080f, 10f, 1080, 2400))
        assertFalse(SafeTapBounds.contains(10f, 2400f, 1080, 2400))
    }

    @Test fun rejectsNonFiniteCoordinates() {
        assertFalse(SafeTapBounds.contains(Float.NaN, 10f, 1080, 2400))
        assertFalse(SafeTapBounds.contains(10f, Float.POSITIVE_INFINITY, 1080, 2400))
        assertFalse(SafeTapBounds.contains(Float.NEGATIVE_INFINITY, 10f, 1080, 2400))
    }

    @Test fun rejectsInvalidDisplaySize() {
        assertFalse(SafeTapBounds.contains(1f, 1f, 0, 2400))
        assertFalse(SafeTapBounds.contains(1f, 1f, 1080, -1))
    }
}
