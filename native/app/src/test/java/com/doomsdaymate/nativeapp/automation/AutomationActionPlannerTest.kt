package com.doomsdaymate.nativeapp.automation

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class AutomationActionPlannerTest {
    private val proof = VerifiedScreen("game.pkg", "home", 0.98f, 9_000L)

    @Test fun blocksEveryRequestWhenScreenIsNotVerified() {
        val plan = AutomationActionPlanner.plan(
            listOf(AutomationActionPlanner.Request("gift", SafeActionGate.ActionType.COLLECT_FREE_REWARD, true)),
            true, null, "game.pkg", 10_000L
        )
        assertEquals(1, plan.size)
        assertFalse(plan.single().allowed)
    }

    @Test fun allowsFreeRewardOnlyAsPlanOnFreshVerifiedScreen() {
        val plan = AutomationActionPlanner.plan(
            listOf(AutomationActionPlanner.Request("gift", SafeActionGate.ActionType.COLLECT_FREE_REWARD, true)),
            true, proof, "game.pkg", 10_000L
        )
        assertTrue(plan.single().allowed)
        assertTrue(plan.single().reason.contains("отдельное подтверждение"))
    }

    @Test fun blocksPlanWhenVerifiedScreenDoesNotMatchAction() {
        val plan = AutomationActionPlanner.plan(
            listOf(AutomationActionPlanner.Request("gift", SafeActionGate.ActionType.COLLECT_FREE_REWARD, true)),
            true, proof.copy(screenId = "world_map"), "game.pkg", 10_000L
        )
        assertFalse(plan.single().allowed)
        assertEquals("Это действие запрещено на текущем экране", plan.single().reason)
    }

    @Test fun blocksPremiumSpendAndBusySquadIndependently() {
        val plan = AutomationActionPlanner.plan(
            listOf(
                AutomationActionPlanner.Request("premium", SafeActionGate.ActionType.COLLECT_FREE_REWARD, false, true),
                AutomationActionPlanner.Request("march", SafeActionGate.ActionType.START_RESOURCE_MARCH, true, squadIsBusy = true)
            ),
            true, proof, "game.pkg", 10_000L
        )
        assertEquals(2, plan.size)
        assertFalse(plan[0].allowed)
        assertFalse(plan[1].allowed)
    }

    @Test fun preservesRequestOrderAndIds() {
        val requests = listOf(
            AutomationActionPlanner.Request("a", SafeActionGate.ActionType.COLLECT_FREE_REWARD, true),
            AutomationActionPlanner.Request("b", SafeActionGate.ActionType.RECALL_SQUAD, true)
        )
        val plan = AutomationActionPlanner.plan(requests, true, proof, "game.pkg", 10_000L)
        assertEquals(listOf("a", "b"), plan.map { it.id })
        assertTrue(plan[0].allowed)
        assertFalse(plan[1].allowed)
    }
}
