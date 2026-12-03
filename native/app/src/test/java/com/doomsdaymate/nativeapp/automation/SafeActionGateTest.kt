package com.doomsdaymate.nativeapp.automation

import org.junit.Assert.assertEquals
import org.junit.Test

class SafeActionGateTest {
    private fun safeContext() = SafeActionGate.Context(
        gameIsForeground = true,
        homeScreenVerified = true,
        isFreeAction = true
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
    fun blocksUnverifiedScreenEvenWhenOcrLooksPromising() {
        val result = SafeActionGate.evaluate(
            SafeActionGate.ActionType.COLLECT_FREE_REWARD,
            safeContext().copy(homeScreenVerified = false)
        )
        assertEquals(SafeActionGate.Decision.Block("Экран игры не подтверждён"), result)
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
            assertEquals(
                SafeActionGate.Decision.Block("Отряд занят — действие пропущено"),
                SafeActionGate.evaluate(action, safeContext().copy(squadIsBusy = true))
            )
        }
    }

    @Test
    fun allowsVerifiedFreeRewardCollection() {
        assertEquals(
            SafeActionGate.Decision.Allow,
            SafeActionGate.evaluate(
                SafeActionGate.ActionType.COLLECT_FREE_REWARD,
                safeContext()
            )
        )
    }
}
