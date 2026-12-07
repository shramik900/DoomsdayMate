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
    fun recognizesGameSplashWhenOcrMisreadsTitleAndMissesProgressLine() {
        assertEquals(
            GameScreenClassifier.State.LOADING,
            GameScreenClassifier.classify(
                "DOOMISDAY LAST SURVIYORS aT7-REE LEGENDARY TM © 2026 Legendary. All rights reserved."
            )
        )
    }

    @Test
    fun doesNotTreatPartialGameTitleAsLoadingWithoutPublisherMark() {
        assertEquals(
            GameScreenClassifier.State.UNKNOWN,
            GameScreenClassifier.classify("DOOMISDAY LAST SURVIYORS")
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
    fun recognizesMysteriousTraderFromDistinctiveRussianTitle() {
        assertEquals(GameScreenClassifier.State.MYSTERIOUS_TRADER_CANDIDATE,
            GameScreenClassifier.classify("Таинственный торговец"))
    }

    @Test
    fun recognizesMysteriousTraderFromOfferCaptionsWhenTitleIsPartial() {
        assertEquals(GameScreenClassifier.State.MYSTERIOUS_TRADER_CANDIDATE,
            GameScreenClassifier.classify("торговец Ограничение исцеления тренировка"))
    }

    @Test
    fun blankTextIsUnknown() {
        assertEquals(GameScreenClassifier.State.UNKNOWN, GameScreenClassifier.classify("  ...  "))
    }

    @Test
    fun recognizesShelterScreenFromIndependentBuildingLabels() {
        assertEquals(GameScreenClassifier.State.SHELTER_CANDIDATE,
            GameScreenClassifier.classify("Убежище Строительство Казармы"))
    }

    @Test
    fun recognizesWorldMapFromMapAndExplorationLabels() {
        assertEquals(GameScreenClassifier.State.WORLD_MAP_CANDIDATE,
            GameScreenClassifier.classify("Карта Разведка Заражённая территория"))
    }

    @Test
    fun recognizesHeroScreenFromHeroProgressLabels() {
        assertEquals(GameScreenClassifier.State.HEROES_CANDIDATE,
            GameScreenClassifier.classify("Герои Навыки Таланты"))
    }

    @Test
    fun recognizesAllianceScreenFromIndependentAllianceLabels() {
        assertEquals(GameScreenClassifier.State.ALLIANCE_CANDIDATE,
            GameScreenClassifier.classify("Альянс Участники Помощь"))
    }

    @Test
    fun recognizesResearchScreenFromTechnologyLabels() {
        assertEquals(GameScreenClassifier.State.RESEARCH_CANDIDATE,
            GameScreenClassifier.classify("Исследование Технологии Лаборатория"))
    }

    @Test
    fun recognizesEventScreenFromSeasonAndChallengeLabels() {
        assertEquals(GameScreenClassifier.State.EVENTS_CANDIDATE,
            GameScreenClassifier.classify("События Сезон Испытания"))
    }

    @Test
    fun ambiguousSpecificScreenEvidenceStaysUnknown() {
        assertEquals(GameScreenClassifier.State.UNKNOWN,
            GameScreenClassifier.classify("Герои Навыки Альянс Участники"))
    }

    @Test
    fun oneSpecificLabelIsNotEnoughToClassify() {
        assertEquals(GameScreenClassifier.State.UNKNOWN, GameScreenClassifier.classify("Разведка"))
    }
    @Test
    fun hudPercentageAloneIsNotMistakenForLoading() {
        assertEquals(GameScreenClassifier.State.UNKNOWN, GameScreenClassifier.classify("Здоровье 45%"))
    }

    @Test
    fun unrelatedTextWithPercentageAndNumbersIsNotLoading() {
        assertEquals(GameScreenClassifier.State.UNKNOWN, GameScreenClassifier.classify("Уровень 45% Сила 1200"))
    }

    @Test
    fun twoGenericMenuWordsAreNotEnoughForHomeScreen() {
        assertEquals(GameScreenClassifier.State.UNKNOWN, GameScreenClassifier.classify("Герои Карта"))
    }

    @Test
    fun loadingKeywordWithProgressIsRecognized() {
        assertEquals(GameScreenClassifier.State.LOADING, GameScreenClassifier.classify("Загрузка ресурсов 45%"))
    }

}
