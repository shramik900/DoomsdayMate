package com.doomsdaymate.nativeapp.vision

import org.junit.Assert.assertEquals
import org.junit.Test

class GameScreenClassifierTest {
    @Test
    fun recognizesRussianLoadingScreen() {
        assertEquals(
            GameScreenClassifier.State.LOADING,
            GameScreenClassifier.classify("Инициализация... Обработано данных: 10 1%")
        )
    }

    @Test
    fun recognizesEnglishLoadingScreen() {
        assertEquals(
            GameScreenClassifier.State.LOADING,
            GameScreenClassifier.classify("Loading 45%")
        )
    }

    @Test
    fun doesNotGuessHomeScreenFromSingleWord() {
        assertEquals(
            GameScreenClassifier.State.UNKNOWN,
            GameScreenClassifier.classify("Герои")
        )
    }

    @Test
    fun marksMultipleGameMenuSignalsAsHomeCandidate() {
        assertEquals(
            GameScreenClassifier.State.HOME_CANDIDATE,
            GameScreenClassifier.classify("Альянс Герои Карта")
        )
    }
}
