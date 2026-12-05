package com.doomsdaymate.nativeapp.vision

import org.junit.Assert.assertEquals
import org.junit.Test

class RussianOcrTextQualityTest {
    @Test
    fun prefersCandidateWithMoreCyrillicLetters() {
        assertEquals(
            "Улучшить исследовательскую лабораторию",
            RussianOcrTextQuality.best(
                "loBЫСМТЬ МCChenOBa Tenbckyio",
                "Улучшить исследовательскую лабораторию"
            )
        )
    }

    @Test
    fun keepsOnlyAvailableCandidate() {
        assertEquals("VIP 10", RussianOcrTextQuality.best("", "VIP 10"))
    }

    @Test
    fun blankCandidatesProduceBlankText() {
        assertEquals("", RussianOcrTextQuality.best("", "   "))
    }
}
