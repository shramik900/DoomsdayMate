package com.doomsdaymate.nativeapp.vision

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class VisualObjectHeuristicsTest {
    private fun region(kind: ColorCueDetector.Kind, l: Int, t: Int, r: Int, b: Int) =
        ColorCueDetector.Candidate(kind, l, t, r, b, 0.9f, 20)

    @Test
    fun groupsTallColoredMapMarkersByShapeOnly() {
        val result = VisualObjectHeuristics.classify(
            listOf(region(ColorCueDetector.Kind.PURPLE, 400, 200, 450, 300)),
            1000, 800
        )
        assertEquals(VisualObjectHeuristics.ShapeKind.TALL_MARKER_LIKE, result.single().shapeKind)
        assertEquals(ColorCueDetector.Kind.PURPLE, result.single().colorKind)
    }

    @Test
    fun groupsCompactColoredRegionsWithoutGuessingTheirMeaning() {
        val result = VisualObjectHeuristics.classify(
            listOf(region(ColorCueDetector.Kind.GREEN, 100, 100, 150, 150)),
            1000, 800
        )
        assertEquals(VisualObjectHeuristics.ShapeKind.COMPACT_ICON_LIKE, result.single().shapeKind)
        assertTrue(result.single().confidence <= 0.75f)
    }

    @Test
    fun rejectsOutOfBoundsAndInvalidScreenDimensions() {
        val outside = region(ColorCueDetector.Kind.RED, 990, 10, 1010, 30)
        assertTrue(VisualObjectHeuristics.classify(listOf(outside), 1000, 800).isEmpty())
        assertTrue(VisualObjectHeuristics.classify(listOf(outside), 0, 800).isEmpty())
    }
}
