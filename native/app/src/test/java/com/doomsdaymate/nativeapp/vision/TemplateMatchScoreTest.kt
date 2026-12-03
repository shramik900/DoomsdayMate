package com.doomsdaymate.nativeapp.vision

import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class TemplateMatchScoreTest {
    @Test fun acceptsFiniteScoresAtOrAboveThreshold() {
        assertTrue(TemplateMatchScore.isAccepted(0.88, 0.88))
        assertTrue(TemplateMatchScore.isAccepted(1.0, 0.88))
    }

    @Test fun rejectsScoresBelowThreshold() {
        assertFalse(TemplateMatchScore.isAccepted(0.8799, 0.88))
    }

    @Test fun rejectsNonFiniteScores() {
        assertFalse(TemplateMatchScore.isAccepted(Double.NaN, 0.88))
        assertFalse(TemplateMatchScore.isAccepted(Double.POSITIVE_INFINITY, 0.88))
        assertFalse(TemplateMatchScore.isAccepted(Double.NEGATIVE_INFINITY, 0.88))
    }

    @Test fun rejectsInvalidThresholds() {
        assertFalse(TemplateMatchScore.isAccepted(0.99, Double.NaN))
        assertFalse(TemplateMatchScore.isAccepted(0.99, Double.POSITIVE_INFINITY))
        assertFalse(TemplateMatchScore.isAccepted(0.99, -0.01))
        assertFalse(TemplateMatchScore.isAccepted(0.99, 1.01))
    }
}
