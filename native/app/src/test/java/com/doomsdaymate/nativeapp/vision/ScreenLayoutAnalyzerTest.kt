package com.doomsdaymate.nativeapp.vision

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class ScreenLayoutAnalyzerTest {
    private fun candidate(label: String, x: Int, y: Int) = ButtonCandidate(
        label, x, y, x - 10, y - 8, x + 10, y + 8
    )

    @Test
    fun groupsCandidatesIntoTopCenterBottomAndSideZones() {
        val result = ScreenLayoutAnalyzer.summarize(
            listOf(
                candidate("Профиль", 500, 50),
                candidate("Собрать", 500, 500),
                candidate("Карта", 500, 950),
                candidate("Задания", 30, 500),
                candidate("Почта", 970, 500)
            ), 1000, 1000
        )
        assertEquals(
            listOf(
                ScreenLayoutAnalyzer.Zone.TOP_BAR,
                ScreenLayoutAnalyzer.Zone.LEFT_SIDE,
                ScreenLayoutAnalyzer.Zone.CENTER,
                ScreenLayoutAnalyzer.Zone.RIGHT_SIDE,
                ScreenLayoutAnalyzer.Zone.BOTTOM_BAR
            ), result.map { it.zone }
        )
        assertEquals(5, result.sumOf { it.count })
    }

    @Test
    fun combinesLabelsInSameZone() {
        val result = ScreenLayoutAnalyzer.summarize(
            listOf(candidate("Почта", 300, 50), candidate("Профиль", 700, 70)),
            1000, 1000
        )
        assertEquals(1, result.size)
        assertEquals(2, result.single().count)
        assertEquals(listOf("Почта", "Профиль"), result.single().labels)
    }

    @Test
    fun ignoresCandidatesOutsideScreenBounds() {
        val result = ScreenLayoutAnalyzer.summarize(
            listOf(candidate("Собрать", 500, 500), candidate("Почта", 1100, 500)),
            1000, 1000
        )
        assertEquals(1, result.single().count)
        assertEquals(listOf("Собрать"), result.single().labels)
    }

    @Test
    fun invalidDimensionsAndEmptyCandidatesReturnNoZones() {
        assertTrue(ScreenLayoutAnalyzer.summarize(listOf(candidate("A", 20, 20)), 0, 100).isEmpty())
        assertTrue(ScreenLayoutAnalyzer.summarize(emptyList(), 100, 100).isEmpty())
    }
}
