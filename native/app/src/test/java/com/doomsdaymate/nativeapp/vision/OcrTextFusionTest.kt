package com.doomsdaymate.nativeapp.vision

import org.junit.Assert.assertEquals
import org.junit.Test

class OcrTextFusionTest {
    @Test
    fun prefersRussianReadingInsteadOfAppendingLatinGibberish() {
        assertEquals("Улучшить исследовательскую лабораторию", OcrTextFusion.merge(
            "loBЫСМТЬ МCChenOBa Tenbckyio", "Улучшить исследовательскую лабораторию"
        ))
    }

    @Test
    fun keepsIndependentEnglishLabelsAndNumbersBesideRussianText() {
        assertEquals("Улучшить лабораторию\nVIP 101\n83,559,216", OcrTextFusion.merge(
            "loBЫСМТЬ\nVIP 101\n83,559,216", "Улучшить лабораторию"
        ))
    }

    @Test
    fun usesLatinRecognizerWhenRussianPassIsEmpty() {
        assertEquals("VIP 101\nResearch", OcrTextFusion.merge("VIP 101\nResearch", ""))
    }

    @Test
    fun deduplicatesEquivalentLinesWhenBothPassesAreLatin() {
        assertEquals("VIP 101\nResearch", OcrTextFusion.merge("VIP 101\nResearch", "VIP 101"))
    }

    @Test
    fun returnsEmptyForEmptyRecognizers() {
        assertEquals("", OcrTextFusion.merge("  ", ""))
    }
}
