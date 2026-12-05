package com.doomsdaymate.nativeapp.vision

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class VisualEvidenceFusionTest {
    @Test
    fun associatesButtonTextWithNearbyYellowRegion() {
        val button = ButtonCandidate("Собрать", 100, 100, 75, 90, 125, 110)
        val color = ColorCueDetector.Candidate(
            ColorCueDetector.Kind.YELLOW, 55, 75, 145, 125, 0.82f, 30
        )

        val result = VisualEvidenceFusion.associate(listOf(button), listOf(color))

        assertEquals(1, result.size)
        assertEquals("Собрать", result.single().label)
        assertEquals(ColorCueDetector.Kind.YELLOW, result.single().colorKind)
        assertTrue(result.single().proximity > 0f)
    }

    @Test
    fun ignoresColorRegionsThatAreTooFarAway() {
        val button = ButtonCandidate("Улучшить", 100, 100, 75, 90, 125, 110)
        val color = ColorCueDetector.Candidate(
            ColorCueDetector.Kind.RED, 500, 500, 550, 550, 0.9f, 20
        )

        assertTrue(VisualEvidenceFusion.associate(listOf(button), listOf(color)).isEmpty())
    }

    @Test
    fun invalidButtonBoundsAreIgnored() {
        val button = ButtonCandidate("Открыть", 10, 10, 20, 20, 10, 10)
        val color = ColorCueDetector.Candidate(
            ColorCueDetector.Kind.WHITE, 0, 0, 30, 30, 0.8f, 10
        )

        assertTrue(VisualEvidenceFusion.associate(listOf(button), listOf(color)).isEmpty())
    }

    @Test
    fun limitsResultCountAndRejectsInvalidLimit() {
        val buttons = (0..3).map { index ->
            ButtonCandidate("Кнопка$index", 50, 50 + index * 2, 40, 45 + index * 2, 60, 55 + index * 2)
        }
        val colors = listOf(
            ColorCueDetector.Candidate(ColorCueDetector.Kind.RED, 20, 20, 80, 80, 0.8f, 20)
        )

        assertEquals(2, VisualEvidenceFusion.associate(buttons, colors, 2).size)
        assertTrue(VisualEvidenceFusion.associate(buttons, colors, 0).isEmpty())
    }
    @Test
    fun ignoresNearbyButSeparateColorPatchOutsideTightTolerance() {
        val button = ButtonCandidate("Улучшить", 100, 100, 75, 90, 125, 110)
        val color = ColorCueDetector.Candidate(
            ColorCueDetector.Kind.RED, 145, 90, 175, 110, 0.9f, 20
        )
        assertTrue(VisualEvidenceFusion.associate(listOf(button), listOf(color)).isEmpty())
    }

    @Test
    fun ignoresLowConfidenceColorNoise() {
        val button = ButtonCandidate("Собрать", 100, 100, 75, 90, 125, 110)
        val color = ColorCueDetector.Candidate(
            ColorCueDetector.Kind.YELLOW, 70, 85, 130, 115, 0.2f, 20
        )
        assertTrue(VisualEvidenceFusion.associate(listOf(button), listOf(color)).isEmpty())
    }

}
