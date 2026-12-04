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
    fun marksMultipleIndependentGameMenuSignalsAsHomeCandidate() {
        assertEquals(
            GameScreenClassifier.State.HOME_CANDIDATE,
            GameScreenClassifier.classify("Альянс! Герои, Карта")
        )
    }

    @Test
    fun repeatedSingleSignalDoesNotLookLikeHomeScreen() {
        assertEquals(
            GameScreenClassifier.State.UNKNOWN,
            GameScreenClassifier.classify("Альянс альянс альянс")
        )
    }

    @Test
    fun doesNotMatchMenuWordsInsideUnrelatedWords() {
        assertEquals(
            GameScreenClassifier.State.UNKNOWN,
            GameScreenClassifier.classify("Некарта герметичный аллея")
        )
    }

    @Test
    fun supportsRussianInflectionsAndYoNormalization() {
        assertEquals(
            GameScreenClassifier.State.HOME_CANDIDATE,
            GameScreenClassifier.classify("Почта задания убежище")
        )
    }

    @Test
    fun recognizesRussianMainScreenVocabulary() {
        assertEquals(
            GameScreenClassifier.State.HOME_CANDIDATE,
            GameScreenClassifier.classify("Магазин Миссии События Награды")
        )
    }

    @Test
    fun blankTextIsUnknown() {
        assertEquals(GameScreenClassifier.State.UNKNOWN, GameScreenClassifier.classify("  ...  "))
    }
}
