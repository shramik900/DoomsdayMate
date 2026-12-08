package com.doomsdaymate.nativeapp.survivors

import org.junit.Assert.*
import org.junit.Test

class SurvivorPlannerTest {
    private val a = SurvivorProfile("a", "Alpha", "Support", mapOf("atk" to 100.0, "hp" to 50.0))
    private val b = SurvivorProfile("b", "Bravo", "Frontline", mapOf("atk" to 20.0, "hp" to 150.0))
    private val c = SurvivorProfile("c", "Charlie", stats = mapOf("atk" to 40.0))
    private val verifiedPair = SurvivorSynergyRule("pair_ab", setOf("a", "b"), "Связь A+B", 25.0, true)
    private val unverifiedPair = SurvivorSynergyRule("pair_ac", setOf("a", "c"), "Непроверенная связь", 99.0, false)

    @Test fun aggregatesOnlySelectedMembersAndAppliesVerifiedSynergies() {
        val result = SurvivorPlanner.evaluate(listOf(a, b, c), setOf("a", "b"),
            mapOf("atk" to 1.0, "hp" to 0.1), listOf(verifiedPair, unverifiedPair))
        assertEquals(120.0, result.statTotals["atk"]!!, 0.001)
        assertEquals(200.0, result.statTotals["hp"]!!, 0.001)
        assertEquals(25.0, result.synergyBonus, 0.001)
        assertEquals(165.0, result.weightedScore, 0.001)
        assertEquals(listOf("pair_ab"), result.appliedSynergies.map { it.id })
    }

    @Test fun unverifiedSynergyIsExcludedByDefaultAndWarned() {
        val result = SurvivorPlanner.evaluate(listOf(a, c), setOf("a", "c"),
            mapOf("atk" to 1.0), listOf(unverifiedPair))
        assertEquals(0.0, result.synergyBonus, 0.001)
        assertTrue(result.warnings.any { it.contains("неподтвержд") })
        val optedIn = SurvivorPlanner.evaluate(listOf(a, c), setOf("a", "c"),
            mapOf("atk" to 1.0), listOf(unverifiedPair), includeUnverifiedSynergies = true)
        assertEquals(99.0, optedIn.synergyBonus, 0.001)
    }

    @Test fun missingMembersAreReportedRatherThanGuessed() {
        val result = SurvivorPlanner.evaluate(listOf(a), setOf("a", "missing"),
            emptyMap(), emptyList())
        assertEquals(1, result.members.size)
        assertTrue(result.warnings.any { it.contains("missing") })
    }

    @Test fun comparisonUsesOnlyStatsPresentOnBothTeams() {
        val left = SurvivorPlanner.evaluate(listOf(a), setOf("a"), emptyMap(), emptyList())
        val right = SurvivorPlanner.evaluate(listOf(c), setOf("c"), emptyMap(), emptyList())
        val delta = SurvivorPlanner.compare(left, right)
        assertEquals(-60.0, delta["atk"]!!, 0.001)
        assertFalse(delta.containsKey("hp"))
    }

    @Test(expected = IllegalArgumentException::class)
    fun duplicateSurvivorIdsAreRejected() {
        SurvivorPlanner.evaluate(listOf(a, a.copy(name = "Duplicate")), setOf("a"), emptyMap(), emptyList())
    }

    @Test fun savedTeamComparisonReportsSharedAndExclusiveStats() {
        val left = SurvivorPlanner.evaluate(listOf(a), setOf("a"), mapOf("atk" to 1.0), emptyList())
        val right = SurvivorPlanner.evaluate(listOf(b), setOf("b"), mapOf("atk" to 1.0), emptyList())
        val comparison = SurvivorTeamLibrary.compare(left, right)
        assertEquals(-80.0, comparison.statDeltas["atk"]!!, 0.001)
        assertTrue(comparison.leftOnlyStats.contains("hp"))
        assertTrue(comparison.rightOnlyStats.contains("hp"))
        assertEquals(-80.0, comparison.scoreDelta, 0.001)
    }

    @Test(expected = IllegalArgumentException::class)
    fun savedTeamRequiresName() {
        SavedSurvivorTeam("id", " ", setOf("a"), 1L)
    }

    @Test(expected = IllegalArgumentException::class)
    fun invalidStatWeightsAreRejected() {
        SurvivorPlanner.evaluate(listOf(a), setOf("a"), mapOf("atk" to Double.NaN), emptyList())
    }
}
