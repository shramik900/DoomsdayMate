package com.doomsdaymate.nativeapp.automation

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class ScreenTemplateVerifierTest {
    private val profile = ScreenTemplateVerifier.Profile(
        screenId = "home",
        requiredAnchorIds = setOf("top", "bottom", "panel"),
        minimumMatchedAnchors = 2
    )

    @Test fun twoIndependentHighConfidenceAnchorsVerifyScreen() {
        val result = ScreenTemplateVerifier.verify(
            "com.example.game",
            listOf(
                ScreenTemplateVerifier.Evidence("home", "top", 0.98f),
                ScreenTemplateVerifier.Evidence("home", "bottom", 0.96f)
            ),
            5_000L,
            listOf(profile)
        )
        assertEquals("home", result?.screenId)
        assertEquals("com.example.game", result?.packageName)
        assertEquals(0.97f, result?.confidence ?: 0f, 0.0001f)
    }

    @Test fun oneAnchorIsNotEnough() {
        val result = ScreenTemplateVerifier.verify(
            "com.example.game",
            listOf(ScreenTemplateVerifier.Evidence("home", "top", 0.99f)),
            5_000L,
            listOf(profile)
        )
        assertNull(result)
    }

    @Test fun duplicateMatchesOfSameAnchorDoNotCountTwice() {
        val result = ScreenTemplateVerifier.verify(
            "com.example.game",
            listOf(
                ScreenTemplateVerifier.Evidence("home", "top", 0.99f),
                ScreenTemplateVerifier.Evidence("home", "top", 0.98f)
            ),
            5_000L,
            listOf(profile)
        )
        assertNull(result)
    }

    @Test fun lowConfidenceAndInvalidScoresAreIgnored() {
        val result = ScreenTemplateVerifier.verify(
            "com.example.game",
            listOf(
                ScreenTemplateVerifier.Evidence("home", "top", 0.94f),
                ScreenTemplateVerifier.Evidence("home", "bottom", Float.NaN),
                ScreenTemplateVerifier.Evidence("home", "panel", 1.01f)
            ),
            5_000L,
            listOf(profile)
        )
        assertNull(result)
    }

    @Test fun evidenceFromDifferentScreensCannotBeCombined() {
        val result = ScreenTemplateVerifier.verify(
            "com.example.game",
            listOf(
                ScreenTemplateVerifier.Evidence("home", "top", 0.99f),
                ScreenTemplateVerifier.Evidence("alliance", "bottom", 0.99f)
            ),
            5_000L,
            listOf(profile)
        )
        assertNull(result)
    }

    @Test fun unknownAnchorAndUnknownProfileCannotVerify() {
        val result = ScreenTemplateVerifier.verify(
            "com.example.game",
            listOf(
                ScreenTemplateVerifier.Evidence("home", "random_text", 0.99f),
                ScreenTemplateVerifier.Evidence("unlisted", "top", 0.99f)
            ),
            5_000L,
            listOf(profile)
        )
        assertNull(result)
    }

    @Test fun blankPackageAndInvalidTimestampCannotVerify() {
        val evidence = listOf(
            ScreenTemplateVerifier.Evidence("home", "top", 0.99f),
            ScreenTemplateVerifier.Evidence("home", "bottom", 0.99f)
        )
        assertNull(ScreenTemplateVerifier.verify(" ", evidence, 5_000L, listOf(profile)))
        assertNull(ScreenTemplateVerifier.verify("com.example.game", evidence, 0L, listOf(profile)))
    }

    @Test fun profileCannotLowerSafetyThresholdOrUseSingleAnchor() {
        val unsafeProfile = profile.copy(minimumConfidence = 0.80f, minimumMatchedAnchors = 1)
        val result = ScreenTemplateVerifier.verify(
            "com.example.game",
            listOf(
                ScreenTemplateVerifier.Evidence("home", "top", 0.99f),
                ScreenTemplateVerifier.Evidence("home", "bottom", 0.99f)
            ),
            5_000L,
            listOf(unsafeProfile)
        )
        assertNull(result)
    }
}
