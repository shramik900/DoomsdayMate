package com.doomsdaymate.nativeapp.beasts

import org.junit.Assert.*
import org.junit.Test

class BeastScreenOcrParserTest {
    @Test fun parsesEnglishBeastProfileOnlyFromLabeledValues() {
        val parsed = BeastScreenOcrParser.parse(
            """
            Beast Base
            Beast Name: Ember Wolf
            Level: 78
            Tier: 9
            Fragments: 42
            CRIT: 600
            Combo: 1200
            Counter: 300
            Fire
            """.trimIndent()
        )
        assertEquals(BeastOcrScreenKind.BEAST_PROFILE, parsed.screenKind)
        assertEquals("Ember Wolf", parsed.name)
        assertEquals(78, parsed.level)
        assertEquals(9, parsed.tier)
        assertEquals(42, parsed.fragments)
        assertEquals(600, parsed.crit)
        assertEquals(1200, parsed.combo)
        assertEquals(300, parsed.counter)
        assertEquals(BeastElement.FIRE, parsed.element)
        assertTrue(parsed.requiresReview)
    }

    @Test fun parsesRussianLabelsAndChipSlots() {
        val parsed = BeastScreenOcrParser.parse(
            """
            Зверь: Лесной страж
            Уровень: 55
            Ранг: 4
            Фрагменты: 18
            Чипы
            Brain: 120
            Spine: 90
            Левая рука: 44
            Правая нога: 33
            Вода
            """.trimIndent()
        )
        assertEquals(BeastOcrScreenKind.BEAST_PROFILE, parsed.screenKind)
        assertEquals("Лесной страж", parsed.name)
        assertEquals(55, parsed.level)
        assertEquals(4, parsed.tier)
        assertEquals(120, parsed.chipValues[BeastChipSlot.BRAIN])
        assertEquals(90, parsed.chipValues[BeastChipSlot.SPINE])
        assertEquals(44, parsed.chipValues[BeastChipSlot.LEFT_ARM])
        assertEquals(33, parsed.chipValues[BeastChipSlot.RIGHT_LEG])
        assertEquals(BeastElement.WATER, parsed.element)
    }

    @Test fun parsesOnlyExplicitChipSlotStatPairsForManualTransfer() {
        val parsed = BeastScreenOcrParser.parse(
            """
            Chip Details
            Brain ATK: 125.5
            Spine HP: 2400
            Левая рука ЗАЩИТА: 18
            Правая нога CRIT: 7
            Left Arm 999
            """.trimIndent()
        )
        assertEquals(BeastOcrScreenKind.CHIP_DETAILS, parsed.screenKind)
        assertEquals(125.5, parsed.chipStats[BeastChipSlot.BRAIN]?.get("ATK") ?: 0.0, 0.0001)
        assertEquals(2400.0, parsed.chipStats[BeastChipSlot.SPINE]?.get("HP") ?: 0.0, 0.0001)
        assertEquals(18.0, parsed.chipStats[BeastChipSlot.LEFT_ARM]?.get("DEF") ?: 0.0, 0.0001)
        assertEquals(7.0, parsed.chipStats[BeastChipSlot.RIGHT_LEG]?.get("CRIT") ?: 0.0, 0.0001)
        assertFalse(parsed.chipStats[BeastChipSlot.LEFT_ARM]?.containsKey("999") == true)
    }

    @Test fun rejectsOutOfRangeAndAmbiguousValues() {
        val parsed = BeastScreenOcrParser.parse(
            """
            Beast Base
            Level: 150
            Tier: 2
            Tier: 3
            Fragments: 99999999
            """.trimIndent()
        )
        assertNull(parsed.level)
        assertNull(parsed.tier)
        assertNull(parsed.fragments)
        assertTrue(parsed.warnings.any { it.contains("вне допустимого диапазона") })
    }

    @Test fun doesNotGuessFromUnlabeledNumbers() {
        val parsed = BeastScreenOcrParser.parse("Beast Base\n1200\n600\n42")
        assertNull(parsed.level)
        assertNull(parsed.tier)
        assertNull(parsed.fragments)
        assertNull(parsed.crit)
        assertTrue(parsed.warnings.any { it.contains("Не найдено") })
    }

    @Test fun blankAndUnrecognizedScreensRemainUnknown() {
        assertEquals(BeastOcrScreenKind.UNKNOWN, BeastScreenOcrParser.parse("").screenKind)
        assertEquals(BeastOcrScreenKind.UNKNOWN, BeastScreenOcrParser.parse("Alliance ranking 12").screenKind)
    }
}
