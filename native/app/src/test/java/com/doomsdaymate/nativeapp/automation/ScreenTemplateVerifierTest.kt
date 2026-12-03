package com.doomsdaymate.nativeapp.automation

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class ScreenTemplateVerifierTest {
    private fun evidence(screenId: String = "home") = listOf(
        ScreenTemplateVerifier.Evidence(screenId, "home_top_bar", 0.98f),
        ScreenTemplateVerifier.Evidence(screenId, "home_bottom_navigation", 0.96f)
    )

    @Test fun twoIndependentHighConfidenceAnchorsVerifyScreen() {
        val result = ScreenTemplateVerifier.verify("com.example.game", evidence(), 5_000L)
        assertEquals("home", result?.screenId)
        assertEquals("com.example.game", result?.packageName)
        assertEquals(0.97f, result?.confidence ?: 0f, 0.0001f)
    }

    @Test fun oneAnchorIsNotEnough() {
        val result = ScreenTemplateVerifier.verify(
            "com.example.game",
            listOf(ScreenTemplateVerifier.Evidence("home", "home_top_bar", 0.99f)),
            5_000L
        )
        assertNull(result)
    }

    @Test fun duplicateMatchesOfSameAnchorDoNotCountTwice() {
        val result = ScreenTemplateVerifier.verify(
            "com.example.game",
            listOf(
                ScreenTemplateVerifier.Evidence("home", "home_top_bar", 0.99f),
                ScreenTemplateVerifier.Evidence("home", "home_top_bar", 0.98f)
            ),
            5_000L
        )
        assertNull(result)
    }

    @Test fun lowConfidenceAndInvalidScoresAreIgnored() {
        val result = ScreenTemplateVerifier.verify(
            "com.example.game",
            listOf(
                ScreenTemplateVerifier.Evidence("home", "home_top_bar", 0.94f),
                ScreenTemplateVerifier.Evidence("home", "home_bottom_navigation", Float.NaN),
                ScreenTemplateVerifier.Evidence("home", "home_base_panel", 1.01f)
            ),
            5_000L
        )
        assertNull(result)
    }

    @Test fun evidenceFromDifferentScreensCannotBeCombined() {
        val result = ScreenTemplateVerifier.verify(
            "com.example.game",
            listOf(
                ScreenTemplateVerifier.Evidence("home", "home_top_bar", 0.99f),
                ScreenTemplateVerifier.Evidence("alliance", "alliance_member_panel", 0.99f)
            ),
            5_000L
        )
        assertNull(result)
    }

    @Test fun unknownAnchorAndUnknownProfileCannotVerify() {
        val result = ScreenTemplateVerifier.verify(
            "com.example.game",
            listOf(
                ScreenTemplateVerifier.Evidence("home", "random_text", 0.99f),
                ScreenTemplateVerifier.Evidence("unlisted", "home_top_bar", 0.99f)
            ),
            5_000L
        )
        assertNull(result)
    }

    @Test fun blankPackageAndInvalidTimestampCannotVerify() {
        assertNull(ScreenTemplateVerifier.verify(" ", evidence(), 5_000L))
        assertNull(ScreenTemplateVerifier.verify("com.example.game", evidence(), 0L))
    }

    @Test fun everyRegisteredScreenNeedsTwoIndependentAnchors() {
        val screenIds = listOf("home", "alliance", "world_map", "shelter")
        screenIds.forEach { screenId ->
            val singleAnchor = when (screenId) {
                "home" -> "home_top_bar"
                "alliance" -> "alliance_header"
                "world_map" -> "map_header"
                else -> "shelter_header"
            }
            assertNull(
                "One anchor must never verify $screenId",
                ScreenTemplateVerifier.verify(
                    "com.example.game",
                    listOf(ScreenTemplateVerifier.Evidence(screenId, singleAnchor, 0.99f)),
                    5_000L
                )
            )
        }
    }
}
