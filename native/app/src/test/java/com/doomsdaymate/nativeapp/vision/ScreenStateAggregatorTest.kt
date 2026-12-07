package com.doomsdaymate.nativeapp.vision

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class ScreenStateAggregatorTest {
    @Test
    fun associatesNearbyTimerTextWithIconAndStabilizesOnSecondFrame() {
        val aggregator = ScreenStateAggregator()
        val text = listOf(DetectedTextRegion("08:51:02", 500, 120, 620, 160))
        val icons = listOf(
            ScreenIcon("radar_event", ScreenRect(470, 90, 540, 180), 0.94f)
        )

        val first = aggregator.aggregate(1_000L, 1_000, 600, text, icons)
        val second = aggregator.aggregate(1_400L, 1_000, 600, text, icons)

        assertFalse(first.stable)
        assertTrue(second.stable)
        assertEquals("08:51:02", second.elements.single().relatedTexts.single().text)
        assertEquals("radar_event", second.elements.single().icon.label)
    }

    @Test
    fun doesNotStabilizeDetectionThatDisappearsBetweenFrames() {
        val aggregator = ScreenStateAggregator()
        val icon = listOf(ScreenIcon("event_marker", ScreenRect(100, 100, 150, 160), 0.9f))

        assertFalse(aggregator.aggregate(1L, 500, 500, emptyList(), icon).stable)
        assertFalse(aggregator.aggregate(2L, 500, 500, emptyList(), emptyList()).stable)
        assertFalse(aggregator.aggregate(3L, 500, 500, emptyList(), icon).stable)
    }

    @Test
    fun rejectsOutOfFrameRectangles() {
        val aggregator = ScreenStateAggregator()
        val state = aggregator.aggregate(
            1L, 200, 200,
            listOf(DetectedTextRegion("bad", -1, 0, 20, 20)),
            listOf(ScreenIcon("bad", ScreenRect(180, 180, 220, 220), 0.8f))
        )
        assertTrue(state.texts.isEmpty())
        assertTrue(state.icons.isEmpty())
    }
}
