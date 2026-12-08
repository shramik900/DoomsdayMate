package com.doomsdaymate.nativeapp.beasts

import org.junit.Assert.*
import org.junit.Test

class BeastChipLoadoutTest {
    private fun chip(slot: BeastChipSlot, stat: Double = 10.0, setId: String? = null) =
        BeastChip(
            slot = slot,
            name = "${slot.name} chip",
            primaryStat = "ATK",
            primaryStatValue = stat,
            setId = setId
        )

    @Test fun sixUniqueSlotsFormACompleteLoadout() {
        val loadout = BeastChipLoadout(BeastChipSlot.values().map { chip(it) })
        assertTrue(loadout.isComplete)
        assertTrue(loadout.duplicateSlots.isEmpty())
        assertTrue(loadout.missingSlots.isEmpty())
        assertTrue(loadout.validationErrors().isEmpty())
    }

    @Test fun sixEmptySlotPlaceholdersAreNotACompleteLoadout() {
        val loadout = BeastChipLoadout(BeastChipSlot.values().map { BeastChip(it) })
        assertFalse(loadout.isComplete)
        assertEquals(6, loadout.validationErrors().size)
    }

    @Test fun missingAndDuplicateSlotsAreReported() {
        val incomplete = BeastChipLoadout(listOf(chip(BeastChipSlot.BRAIN)))
        assertFalse(incomplete.isComplete)
        assertEquals(5, incomplete.missingSlots.size)

        val duplicated = BeastChipLoadout(
            listOf(chip(BeastChipSlot.BRAIN), chip(BeastChipSlot.BRAIN, 12.0))
        )
        assertFalse(duplicated.isComplete)
        assertEquals(setOf(BeastChipSlot.BRAIN), duplicated.duplicateSlots)
        assertTrue(duplicated.validationErrors().any { it.contains("Повторяются слоты") })
    }

    @Test fun totalsUseOnlyExplicitlyEnteredStats() {
        val loadout = BeastChipLoadout(
            listOf(
                chip(BeastChipSlot.BRAIN, 12.5),
                BeastChip(
                    slot = BeastChipSlot.SPINE,
                    name = "Spine chip",
                    secondaryStats = mapOf("HP" to 250.0, "DEF" to 7.5)
                )
            )
        )
        assertEquals(12.5, loadout.statTotals()["ATK"] ?: 0.0, 0.0001)
        assertEquals(250.0, loadout.statTotals()["HP"] ?: 0.0, 0.0001)
        assertEquals(7.5, loadout.statTotals()["DEF"] ?: 0.0, 0.0001)
    }

    @Test fun comparisonReportsRawPerStatDeltasWithoutWeightedScore() {
        val left = BeastChipLoadout(listOf(chip(BeastChipSlot.BRAIN, 10.0)))
        val right = BeastChipLoadout(
            listOf(
                BeastChip(BeastChipSlot.BRAIN, name = "Brain", primaryStat = "ATK", primaryStatValue = 15.0),
                BeastChip(BeastChipSlot.SPINE, name = "Spine", secondaryStats = mapOf("HP" to 30.0))
            )
        )
        val comparison = BeastChipLoadoutComparison.compare(left, right)
        assertEquals(10.0, comparison.leftTotals["ATK"] ?: 0.0, 0.0001)
        assertEquals(15.0, comparison.rightTotals["ATK"] ?: 0.0, 0.0001)
        assertEquals(5.0, comparison.deltas["ATK"] ?: 0.0, 0.0001)
        assertFalse(comparison.deltas.containsKey("HP"))
        assertTrue("HP" in comparison.onlyRightStats)
    }

    @Test fun setPiecesAreCountedButBonusRemainsDescriptive() {
        val loadout = BeastChipLoadout(
            listOf(chip(BeastChipSlot.BRAIN, setId = "alpha"), chip(BeastChipSlot.SPINE, setId = "alpha")),
            setBonuses = listOf(BeastChipSetBonus("alpha", "Alpha set", "User-confirmed effect", 2))
        )
        assertEquals(2, loadout.piecesForSet("alpha"))
        assertTrue(loadout.validationErrors().isEmpty())
    }

    @Test fun invalidConfidenceAndStatValuesAreRejected() {
        val invalid = BeastChip(
            slot = BeastChipSlot.BRAIN,
            name = "Chip",
            confidence = 1.5,
            primaryStat = "ATK",
            primaryStatValue = Double.NaN
        )
        assertEquals(2, invalid.validationErrors().size)
    }
}
