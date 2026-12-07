package com.doomsdaymate.nativeapp.beasts

import org.junit.Assert.*
import org.junit.Test

class BeastPlannerTest {
    @Test fun chanceFormulaHasDiminishingReturns() {
        assertEquals(0.0, BeastPlanner.chancePercent(0), 0.0001)
        assertEquals(50.0, BeastPlanner.chancePercent(600), 0.0001)
        assertEquals(66.6667, BeastPlanner.chancePercent(1200), 0.001)
    }
    @Test fun fragmentCostsMatchPromotionTable() {
        assertEquals(60, BeastPlanner.fragmentsForNextTier(0))
        assertEquals(60, BeastPlanner.fragmentsForNextTier(6))
        assertEquals(120, BeastPlanner.fragmentsForNextTier(7))
        assertEquals(120, BeastPlanner.fragmentsForNextTier(11))
        assertEquals(180, BeastPlanner.fragmentsForNextTier(12))
        assertNull(BeastPlanner.fragmentsForNextTier(13))
        assertEquals(1200, BeastPlanner.totalFragmentsSpent(13))
    }
    @Test fun elementalCycleAndPhysicalNeutrality() {
        assertTrue(BeastPlanner.hasElementAdvantage(BeastElement.FIRE, BeastElement.GRASS))
        assertTrue(BeastPlanner.hasElementAdvantage(BeastElement.WATER, BeastElement.FIRE))
        assertTrue(BeastPlanner.hasElementAdvantage(BeastElement.GRASS, BeastElement.WATER))
        assertFalse(BeastPlanner.hasElementAdvantage(BeastElement.PHYSICAL, BeastElement.FIRE))
        assertFalse(BeastPlanner.hasElementAdvantage(BeastElement.FIRE, BeastElement.WATER))
    }
    @Test fun inheritanceIsClampedAtSeventyPercent() {
        assertEquals(70, BeastPlanner.supportInheritancePercent(100))
        assertEquals(350.0, BeastPlanner.inheritedValue(500.0, 70), 0.001)
    }
}
