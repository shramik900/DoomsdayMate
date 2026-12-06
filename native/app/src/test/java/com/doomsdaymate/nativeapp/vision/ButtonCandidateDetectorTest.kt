package com.doomsdaymate.nativeapp.vision

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class ButtonCandidateDetectorTest {
    @Test
    fun findsCollectLabelAndReturnsCenterCoordinates() {
        val result = ButtonCandidateDetector.detect(
            listOf(DetectedTextRegion("Collect", 100, 200, 220, 260)),
            screenWidth = 500,
            screenHeight = 900
        )

        assertEquals(1, result.size)
        assertEquals("Collect", result.single().label)
        assertEquals(160, result.single().centerX)
        assertEquals(230, result.single().centerY)
    }

    @Test
    fun recognizesRussianLabelAndYoNormalization() {
        val result = ButtonCandidateDetector.detect(
            listOf(DetectedTextRegion("Забрать", 10, 20, 110, 60)),
            500,
            900
        )
        assertEquals("Забрать", result.single().label)
    }

    @Test
    fun recognizesRussianCollectAndClaimButtons() {
        val result = ButtonCandidateDetector.detect(
            listOf(
                DetectedTextRegion("Собрать", 10, 20, 110, 60),
                DetectedTextRegion("Получить", 120, 20, 240, 60)
            ),
            500,
            900
        )
        assertEquals(listOf("Собрать", "Получить"), result.map { it.label })
    }

    @Test
    fun recognizesRussianLabelWithLatinLookalikeGlyphs() {
        val result = ButtonCandidateDetector.detect(
            listOf(DetectedTextRegion("Cобpaть", 10, 20, 110, 60)),
            500,
            900
        )
        assertEquals(listOf("Собрать"), result.map { it.label })
    }

    @Test
    fun keepsEnglishLabelsUnchangedByCyrillicLookalikeNormalization() {
        val result = ButtonCandidateDetector.detect(
            listOf(DetectedTextRegion("Collect", 10, 20, 110, 60)),
            500,
            900
        )
        assertEquals(listOf("Collect"), result.map { it.label })
    }

    @Test
    fun recognizesExpandedGameActions() {
        val result = ButtonCandidateDetector.detect(
            listOf(
                DetectedTextRegion("Исследовать", 10, 20, 110, 60),
                DetectedTextRegion("Upgrade", 120, 20, 240, 60),
                DetectedTextRegion("Speed Up", 250, 20, 350, 60)
            ),
            500,
            900
        )
        assertEquals(listOf("Исследовать", "Upgrade", "Speed Up"), result.map { it.label })
    }

    @Test
    fun toleratesOneOcrCharacterErrorInLongButtonLabel() {
        val result = ButtonCandidateDetector.detect(
            listOf(DetectedTextRegion("Исследоватъ", 10, 20, 150, 60)),
            500,
            900
        )
        assertEquals(listOf("Исследовать"), result.map { it.label })
    }

    @Test
    fun ignoresWordsEmbeddedInsideOtherWords() {
        val result = ButtonCandidateDetector.detect(
            listOf(DetectedTextRegion("Collected", 10, 20, 110, 60)),
            500,
            900
        )
        assertTrue(result.isEmpty())
    }

    @Test
    fun doesNotFuzzyMatchShortLabelsOrMultipleErrors() {
        val result = ButtonCandidateDetector.detect(
            listOf(
                DetectedTextRegion("Clalm", 10, 20, 110, 60),
                DetectedTextRegion("Исслдовать", 120, 20, 240, 60)
            ),
            500,
            900
        )
        assertTrue(result.isEmpty())
    }

    @Test
    fun ignoresOutOfScreenAndInvalidBounds() {
        val result = ButtonCandidateDetector.detect(
            listOf(
                DetectedTextRegion("Collect", -1, 20, 110, 60),
                DetectedTextRegion("Claim", 10, 20, 600, 60),
                DetectedTextRegion("Gather", 50, 50, 50, 60)
            ),
            500,
            900
        )
        assertTrue(result.isEmpty())
    }

    @Test
    fun invalidScreenSizeReturnsNoCandidates() {
        assertTrue(
            ButtonCandidateDetector.detect(
                listOf(DetectedTextRegion("Collect", 10, 20, 110, 60)),
                0,
                900
            ).isEmpty()
        )
    }
}
