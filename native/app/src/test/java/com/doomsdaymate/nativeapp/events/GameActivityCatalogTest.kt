package com.doomsdaymate.nativeapp.events

import org.junit.Assert.*
import org.junit.Test

class GameActivityCatalogTest {
    @Test fun activityIdsAreUniqueAndCatalogIsNotEmpty() {
        val ids = GameActivityCatalog.all.map { it.id }
        assertTrue(ids.isNotEmpty())
        assertEquals(ids.size, ids.toSet().size)
    }

    @Test fun importantActivitiesAreIndexed() {
        assertNotNull(GameActivityCatalog.find("water_war"))
        assertNotNull(GameActivityCatalog.find("Bounty Ground"))
        assertNotNull(GameActivityCatalog.find("Archipelago Raid"))
        assertNotNull(GameActivityCatalog.find("ежедневные задания"))
        assertNotNull(GameActivityCatalog.find("Survivor System"))
        assertNotNull(GameActivityCatalog.find("Survivor Shop"))
        assertNotNull(GameActivityCatalog.find("Doomsday Express"))
        assertNotNull(GameActivityCatalog.find("Z-Virus Expedition"))
    }

    @Test fun catalogDoesNotMarkUnverifiedActivitiesAsVerified() {
        assertTrue(GameActivityCatalog.all.none { it.evidenceStatus == EvidenceStatus.VERIFIED })
        assertEquals(EvidenceStatus.PARTIALLY_CONFIRMED, GameActivityCatalog.find("beast_invasion")?.evidenceStatus)
        assertNotNull(GameActivityCatalog.find("Biohazard Frenzy"))
        assertNotNull(GameActivityCatalog.find("Beast Exploration"))
    }

    @Test fun noAutomationWithoutExplicitUserConfirmedLevel() {
        assertFalse(ActivityActionPolicy.mayExecute(InteractionLevel.ADVICE_ONLY, false, false))
        assertFalse(ActivityActionPolicy.mayExecute(InteractionLevel.DISABLED_UNTIL_RULES_REVIEW, false, false))
    }

    @Test fun spendingAndCombatActionsAreAlwaysBlockedByThisPolicy() {
        assertFalse(ActivityActionPolicy.mayExecute(InteractionLevel.USER_CONFIRMED, true, false))
        assertFalse(ActivityActionPolicy.mayExecute(InteractionLevel.USER_CONFIRMED, false, true))
        assertTrue(ActivityActionPolicy.mayExecute(InteractionLevel.USER_CONFIRMED, false, false))
    }
}
