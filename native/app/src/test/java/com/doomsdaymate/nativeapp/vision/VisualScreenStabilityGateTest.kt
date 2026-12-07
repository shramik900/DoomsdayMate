package com.doomsdaymate.nativeapp.vision

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class VisualScreenStabilityGateTest {
    private fun icon(label: String, x: Int = 10) =
        ScreenIcon(label, ScreenRect(x, 10, x + 24, 34), 0.94f)

    private val shelterIcons = listOf(icon("building_hq"), icon("icon_garage", 50))

    @Test
    fun requiresTwoStableFramesBeforePublishingVisualScreen() {
        val gate = VisualScreenStabilityGate()
        val first = gate.update(shelterIcons, frameStable = true)
        val second = gate.update(shelterIcons, frameStable = true)

        assertEquals(GameVisualScreenClassifier.Screen.UNKNOWN, first.screen)
        assertEquals(GameVisualScreenClassifier.Screen.SHELTER, second.screen)
        assertTrue(second.confidence > 0f)
    }

    @Test
    fun unstableFrameResetsConsecutiveEvidence() {
        val gate = VisualScreenStabilityGate()
        gate.update(shelterIcons, frameStable = true)
        val interrupted = gate.update(shelterIcons, frameStable = false)
        val afterInterruption = gate.update(shelterIcons, frameStable = true)

        assertEquals(GameVisualScreenClassifier.Screen.UNKNOWN, interrupted.screen)
        assertEquals(GameVisualScreenClassifier.Screen.UNKNOWN, afterInterruption.screen)
    }

    @Test
    fun unknownFrameResetsConsecutiveEvidence() {
        val gate = VisualScreenStabilityGate()
        gate.update(shelterIcons, frameStable = true)
        val unknown = gate.update(listOf(icon("unrecognized")), frameStable = true)

        assertFalse(unknown.recognized)
        assertEquals(
            GameVisualScreenClassifier.Screen.UNKNOWN,
            gate.update(shelterIcons, frameStable = true).screen
        )
    }

    @Test
    fun differentScreenMustStabilizeIndependently() {
        val gate = VisualScreenStabilityGate()
        gate.update(shelterIcons, frameStable = true)
        val heroes = listOf(icon("hero_portrait"), icon("hero_skill", 50))

        assertEquals(GameVisualScreenClassifier.Screen.UNKNOWN, gate.update(heroes, true).screen)
        assertEquals(GameVisualScreenClassifier.Screen.HEROES, gate.update(heroes, true).screen)
    }
}
