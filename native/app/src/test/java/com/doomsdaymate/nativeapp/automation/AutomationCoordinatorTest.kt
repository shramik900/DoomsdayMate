package com.doomsdaymate.nativeapp.automation

import org.junit.Assert.assertEquals
import org.junit.Test

class AutomationCoordinatorTest {
    private fun input() = AutomationCoordinator.Input(
        gamePackage = "com.example.doomsday",
        foregroundPackage = "com.example.doomsday",
        screenPermissionGranted = true,
        captureRunning = true,
        ocrCandidate = false,
        nowElapsedMs = 11_000L
    )

    @Test fun idleWhenNoGameSelected() {
        assertEquals(AutomationCoordinator.State.IDLE,
            AutomationCoordinator.update(input().copy(gamePackage = null)).state)
    }

    @Test fun waitsUntilGameIsForeground() {
        assertEquals(AutomationCoordinator.State.WAITING_FOR_GAME,
            AutomationCoordinator.update(input().copy(foregroundPackage = "other.app")).state)
    }

    @Test fun requestsScreenPermission() {
        assertEquals(AutomationCoordinator.State.NEED_SCREEN_PERMISSION,
            AutomationCoordinator.update(input().copy(screenPermissionGranted = false)).state)
    }

    @Test fun waitsForCaptureService() {
        assertEquals(AutomationCoordinator.State.ANALYZING,
            AutomationCoordinator.update(input().copy(captureRunning = false)).state)
    }

    @Test fun ocrCandidateNeverAuthorizesActions() {
        val result = AutomationCoordinator.update(input().copy(ocrCandidate = true))
        assertEquals(AutomationCoordinator.State.HOME_CANDIDATE, result.state)
        assertEquals(false, result.mayPlanActions)
    }

    @Test fun unknownScreenFailsClosed() {
        val result = AutomationCoordinator.update(input())
        assertEquals(AutomationCoordinator.State.PAUSED_UNKNOWN, result.state)
        assertEquals(false, result.mayPlanActions)
    }

    @Test fun onlyFreshVerifiedScreenCanPlanActions() {
        val proof = VerifiedScreen("com.example.doomsday", "home", 0.98f, 10_000L)
        val result = AutomationCoordinator.update(input().copy(verifiedScreen = proof))
        assertEquals(AutomationCoordinator.State.VERIFIED_SCREEN, result.state)
        assertEquals(true, result.mayPlanActions)
    }

    @Test fun staleProofCannotPlanActions() {
        val proof = VerifiedScreen("com.example.doomsday", "home", 0.98f, 1_000L)
        val result = AutomationCoordinator.update(input().copy(verifiedScreen = proof))
        assertEquals(AutomationCoordinator.State.PAUSED_UNKNOWN, result.state)
        assertEquals(false, result.mayPlanActions)
    }

    @Test fun proofForAnotherAppCannotPlanActions() {
        val proof = VerifiedScreen("other.app", "home", 0.99f, 10_000L)
        val result = AutomationCoordinator.update(input().copy(verifiedScreen = proof))
        assertEquals(AutomationCoordinator.State.PAUSED_UNKNOWN, result.state)
        assertEquals(false, result.mayPlanActions)
    }

    @Test fun futureDatedProofCannotPlanActions() {
        val proof = VerifiedScreen("com.example.doomsday", "home", 0.99f, 11_001L)
        val result = AutomationCoordinator.update(input().copy(verifiedScreen = proof))
        assertEquals(AutomationCoordinator.State.PAUSED_UNKNOWN, result.state)
        assertEquals(false, result.mayPlanActions)
    }

    @Test fun nonFiniteConfidenceCannotPlanActions() {
        for (confidence in listOf(Float.NaN, Float.POSITIVE_INFINITY, Float.NEGATIVE_INFINITY)) {
            val proof = VerifiedScreen("com.example.doomsday", "home", confidence, 10_000L)
            val result = AutomationCoordinator.update(input().copy(verifiedScreen = proof))
            assertEquals(AutomationCoordinator.State.PAUSED_UNKNOWN, result.state)
            assertEquals(false, result.mayPlanActions)
        }
    }
}
