package com.doomsdaymate.nativeapp.vision

import android.graphics.Bitmap
import android.graphics.Color
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner

@RunWith(RobolectricTestRunner::class)
class ColorCueDetectorTest {
    @Test
    fun classifiesRedYellowAndWhiteWithoutAssigningMeaning() {
        assertEquals(ColorCueDetector.Kind.RED, ColorCueDetector.classifyPixel(Color.rgb(230, 45, 35)))
        assertEquals(ColorCueDetector.Kind.YELLOW, ColorCueDetector.classifyPixel(Color.rgb(245, 205, 35)))
        assertEquals(ColorCueDetector.Kind.WHITE, ColorCueDetector.classifyPixel(Color.rgb(245, 245, 245)))
    }

    @Test
    fun classifiesBlueGreenPurpleAndOrangeGameAccents() {
        assertEquals(ColorCueDetector.Kind.BLUE, ColorCueDetector.classifyPixel(Color.rgb(35, 95, 220)))
        assertEquals(ColorCueDetector.Kind.GREEN, ColorCueDetector.classifyPixel(Color.rgb(35, 190, 65)))
        assertEquals(ColorCueDetector.Kind.PURPLE, ColorCueDetector.classifyPixel(Color.rgb(155, 55, 190)))
        assertEquals(ColorCueDetector.Kind.ORANGE, ColorCueDetector.classifyPixel(Color.rgb(230, 125, 35)))
    }

    @Test
    fun ignoresNeutralAndAmbiguousPixels() {
        assertEquals(null, ColorCueDetector.classifyPixel(Color.rgb(80, 110, 145)))
        assertEquals(null, ColorCueDetector.classifyPixel(Color.rgb(170, 130, 115)))
        assertEquals(null, ColorCueDetector.classifyPixel(Color.rgb(105, 125, 150)))
        assertEquals(null, ColorCueDetector.classifyPixel(Color.BLACK))
    }

    @Test
    fun detectsCompactRedRegionAndReturnsScreenCoordinates() {
        val bitmap = Bitmap.createBitmap(120, 120, Bitmap.Config.ARGB_8888)
        try {
            bitmap.eraseColor(Color.rgb(35, 45, 55))
            for (y in 30..65) for (x in 42..77) {
                bitmap.setPixel(x, y, Color.rgb(230, 35, 30))
            }
            val candidates = ColorCueDetector.detect(bitmap)
            assertTrue(candidates.isNotEmpty())
            val red = candidates.first()
            assertEquals(ColorCueDetector.Kind.RED, red.kind)
            assertTrue(red.left in 36..48)
            assertTrue(red.top in 24..36)
            assertTrue(red.right in 72..84)
            assertTrue(red.bottom in 60..72)
            assertTrue(red.confidence >= 0.38f)
        } finally {
            bitmap.recycle()
        }
    }

    @Test
    fun rejectsLargeWhiteBackgroundAndInvalidLimits() {
        val bitmap = Bitmap.createBitmap(120, 120, Bitmap.Config.ARGB_8888)
        try {
            bitmap.eraseColor(Color.WHITE)
            assertTrue(ColorCueDetector.detect(bitmap).isEmpty())
            assertTrue(ColorCueDetector.detect(bitmap, 0).isEmpty())
        } finally {
            bitmap.recycle()
        }
    }

    @Test
    fun colorCandidateIsOnlyEvidenceAndHasNoTapAuthorizationField() {
        val candidate = ColorCueDetector.Candidate(
            ColorCueDetector.Kind.RED, 10, 10, 30, 30, 0.9f, 10
        )
        assertFalse(candidate.toString().contains("tap", ignoreCase = true))
    }
}
