package com.doomsdaymate.nativeapp.vision

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertNotNull
import org.junit.Test

class TemplateMatchSelectionTest {
    @Test
    fun createsSuppressionRegionAroundMatchedIcon() {
        val region = TemplateMatchSelection.suppressionRegion(
            left = 20, top = 30, templateWidth = 16, templateHeight = 12,
            responseWidth = 100, responseHeight = 80
        )
        assertNotNull(region)
        assertEquals(12, region?.left)
        assertEquals(24, region?.top)
        assertEquals(44, region?.right)
        assertEquals(48, region?.bottom)
    }

    @Test
    fun clipsSuppressionRegionAtTopLeftEdge() {
        val region = TemplateMatchSelection.suppressionRegion(
            left = 0, top = 0, templateWidth = 20, templateHeight = 20,
            responseWidth = 40, responseHeight = 40
        )
        assertEquals(0, region?.left)
        assertEquals(0, region?.top)
        assertEquals(30, region?.right)
        assertEquals(30, region?.bottom)
    }

    @Test
    fun clipsSuppressionRegionAtBottomRightEdge() {
        val region = TemplateMatchSelection.suppressionRegion(
            left = 35, top = 35, templateWidth = 10, templateHeight = 10,
            responseWidth = 40, responseHeight = 40
        )
        assertEquals(30, region?.left)
        assertEquals(30, region?.top)
        assertEquals(40, region?.right)
        assertEquals(40, region?.bottom)
    }

    @Test
    fun rejectsInvalidDimensionsAndCoordinates() {
        assertNull(TemplateMatchSelection.suppressionRegion(-1, 0, 10, 10, 40, 40))
        assertNull(TemplateMatchSelection.suppressionRegion(0, 0, 0, 10, 40, 40))
        assertNull(TemplateMatchSelection.suppressionRegion(0, 0, 10, 10, 0, 40))
    }

    @Test
    fun safelyHandlesLargeCoordinatesWithoutIntegerOverflow() {
        val region = TemplateMatchSelection.suppressionRegion(
            left = Int.MAX_VALUE, top = Int.MAX_VALUE,
            templateWidth = 10, templateHeight = 10,
            responseWidth = 100, responseHeight = 100
        )
        assertNull(region)
    }
}
