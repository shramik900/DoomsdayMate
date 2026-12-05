package com.doomsdaymate.nativeapp.automation

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class SafeActionGateTest {
    private fun safeContext() = SafeActionGate.Context(
        gameIsForeground = true,
        homeScreenVerified = true,
        isFreeAction = true,
        verifiedScreen = VerifiedScreen(
            packageName = "com.example.doomsday",
            screenId = "home",
            confidence = 0.98f,
            capturedAtElapsedMs = 10_000L
        ),
        foregroundPackage = "com.example.doomsday",
        nowElapsedMs = 11_000L,
        userConfirmed = true
    )

    @Test
    fun blocksWhenGameIsNotForeground() {
        val result = SafeActionGate.evaluate(
            SafeActionGate.ActionType.COLLECT_FREE_REWARD,
            safeContext().copy(gameIsForeground = false)
        )
        assertEquals(SafeActionGate.Decision.Block("Игра не на переднем плане"), result)
    }

    @Test
    fun blocksTapWithoutExplicitUserConfirmation() {
        assertEquals(
            SafeActionGate.Decision.Block("Нужно явное подтверждение пользователя"),
            SafeActionGate.evaluate(
                SafeActionGate.ActionType.COLLECT_FREE_REWARD,
                safeContext().copy(userConfirmed = false)
            )
        )
    }

    @Test
    fun blocksOcrCandidateWithoutVerifiedScreenToken() {
        val result = SafeActionGate.evaluate(
            SafeActionGate.ActionType.COLLECT_FREE_REWARD,
            safeContext().copy(verifiedScreen = null)
        )
        assertEquals(
            SafeActionGate.Decision.Block("Экран игры не подтверждён или проверка устарела"),
            result
        )
    }

    @Test
    fun blocksExpiredVerification() {
        val result = SafeActionGate.evaluate(
            SafeActionGate.ActionType.COLLECT_FREE_REWARD,
            safeContext().copy(nowElapsedMs = 13_000L)
        )
        assertEquals(
            SafeActionGate.Decision.Block("Экран игры не подтверждён или проверка устарела"),
            result
        )
    }

    @Test
    fun blocksVerificationForDifferentForegroundPackage() {
        val result = SafeActionGate.evaluate(
            SafeActionGate.ActionType.COLLECT_FREE_REWARD,
            safeContext().copy(foregroundPackage = "com.other.app")
        )
        assertEquals(
            SafeActionGate.Decision.Block("Экран игры не подтверждён или проверка устарела"),
            result
        )
    }

    @Test
    fun blocksLowConfidenceVerification() {
        val result = SafeActionGate.evaluate(
            SafeActionGate.ActionType.COLLECT_FREE_REWARD,
            safeContext().copy(
                verifiedScreen = safeContext().verifiedScreen!!.copy(confidence = 0.90f)
            )
        )
        assertEquals(
            SafeActionGate.Decision.Block("Экран игры не подтверждён или проверка устарела"),
            result
        )
    }

    @Test
    fun blocksNanAndInfiniteVerificationConfidence() {
        for (invalidConfidence in listOf(Float.NaN, Float.POSITIVE_INFINITY, Float.NEGATIVE_INFINITY)) {
            val proof = safeContext().verifiedScreen!!.copy(confidence = invalidConfidence)
            assertFalse(proof.isFreshFor("com.example.doomsday", 11_000L))
            assertEquals(
                SafeActionGate.Decision.Block("Экран игры не подтверждён или проверка устарела"),
                SafeActionGate.evaluate(
                    SafeActionGate.ActionType.COLLECT_FREE_REWARD,
                    safeContext().copy(verifiedScreen = proof)
                )
            )
        }
    }

    @Test
    fun blocksNegativeVerificationLifetime() {
        assertFalse(
            safeContext().verifiedScreen!!.isFreshFor(
                "com.example.doomsday", 11_000L, maxAgeMs = -1L
            )
        )
    }

    @Test
    fun acceptsConfidenceAtExactMinimumAndMaximum() {
        val proof = safeContext().verifiedScreen!!
        assertTrue(proof.copy(confidence = VerifiedScreen.MIN_CONFIDENCE)
            .isFreshFor("com.example.doomsday", 11_000L))
        assertTrue(proof.copy(confidence = 1f)
            .isFreshFor("com.example.doomsday", 11_000L))
    }

    @Test
    fun blocksPremiumSpendingAndNonFreeActions() {
        assertEquals(
            SafeActionGate.Decision.Block("Действие может потратить ресурсы"),
            SafeActionGate.evaluate(
                SafeActionGate.ActionType.COLLECT_FREE_REWARD,
                safeContext().copy(usesPremiumCurrency = true)
            )
        )
        assertEquals(
            SafeActionGate.Decision.Block("Действие может потратить ресурсы"),
            SafeActionGate.evaluate(
                SafeActionGate.ActionType.COLLECT_FREE_REWARD,
                safeContext().copy(isFreeAction = false)
            )
        )
    }

    @Test
    fun neverAllowsSquadRecall() {
        assertEquals(
            SafeActionGate.Decision.Block("Отзыв отряда запрещён"),
            SafeActionGate.evaluate(SafeActionGate.ActionType.RECALL_SQUAD, safeContext())
        )
    }

    @Test
    fun skipsBusySquadForZombieAndResourceMarches() {
        for (action in listOf(
            SafeActionGate.ActionType.START_RESOURCE_MARCH,
            SafeActionGate.ActionType.START_ZOMBIE_HUNT
        )) {
            val mapContext = safeContext().copy(
                verifiedScreen = safeContext().verifiedScreen!!.copy(screenId = "world_map"),
                squadIsBusy = true
            )
            assertEquals(
                SafeActionGate.Decision.Block("Отряд занят — действие пропущено"),
                SafeActionGate.evaluate(action, mapContext)
            )
        }
    }

    @Test
    fun blocksActionOnWrongVerifiedScreen() {
        assertEquals(
            SafeActionGate.Decision.Block("Это действие запрещено на текущем экране"),
            SafeActionGate.evaluate(
                SafeActionGate.ActionType.COLLECT_FREE_REWARD,
                safeContext().copy(
                    verifiedScreen = safeContext().verifiedScreen!!.copy(screenId = "world_map")
                )
            )
        )
    }

    @Test
    fun allowsFreshVerifiedFreeRewardCollection() {
        assertEquals(
            SafeActionGate.Decision.Allow,
            SafeActionGate.evaluate(
                SafeActionGate.ActionType.COLLECT_FREE_REWARD,
                safeContext()
            )
        )
    }
}
