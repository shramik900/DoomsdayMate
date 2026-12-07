package com.doomsdaymate.nativeapp.vision

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class GameVisualScreenClassifierTest {
    private fun icon(label: String, confidence: Float = 0.94f, x: Int = 10) =
        ScreenIcon(label, ScreenRect(x, 10, x + 24, 34), confidence)

    @Test
    fun recognizesShelterFromIndependentBuildingIcons() {
        val result = GameVisualScreenClassifier.classify(listOf(
            icon("building_hq"), icon("icon_garage")
        ))
        assertEquals(GameVisualScreenClassifier.Screen.SHELTER, result.screen)
        assertTrue(result.confidence > 0f)
        assertEquals(2, result.matchedSignals.size)
    }

    @Test
    fun recognizesWorldMapFromMapAndResourceNodeMarkers() {
        val result = GameVisualScreenClassifier.classify(listOf(
            icon("map_marker"), icon("resource_node")
        ))
        assertEquals(GameVisualScreenClassifier.Screen.WORLD_MAP, result.screen)
    }

    @Test
    fun recognizesHeroCollectionFromPortraitAndSkillIcons() {
        assertEquals(
            GameVisualScreenClassifier.Screen.HEROES,
            GameVisualScreenClassifier.classify(listOf(
                icon("hero_portrait"), icon("hero_skill")
            )).screen
        )
    }

    @Test
    fun recognizesAllianceFromGiftAndMemberIcons() {
        assertEquals(
            GameVisualScreenClassifier.Screen.ALLIANCE,
            GameVisualScreenClassifier.classify(listOf(
                icon("alliance_gift"), icon("alliance_member")
            )).screen
        )
    }

    @Test
    fun recognizesRefineryFromFurnaceAndSmeltingIcons() {
        assertEquals(
            GameVisualScreenClassifier.Screen.REFINERY,
            GameVisualScreenClassifier.classify(listOf(
                icon("furnace"), icon("smelting")
            )).screen
        )
    }

    @Test
    fun recognizesTrainingFromQueueAndSoldierTrainingIcons() {
        assertEquals(
            GameVisualScreenClassifier.Screen.TROOP_TRAINING,
            GameVisualScreenClassifier.classify(listOf(
                icon("training_queue"), icon("soldier_training")
            )).screen
        )
    }

    @Test
    fun recognizesResourcesFromTwoDifferentResourceIcons() {
        assertEquals(
            GameVisualScreenClassifier.Screen.RESOURCES,
            GameVisualScreenClassifier.classify(listOf(
                icon("icon_resource_food"), icon("icon_resource_oil")
            )).screen
        )
    }

    @Test
    fun recognizesRewardChestsFromDistinctChestTypes() {
        assertEquals(
            GameVisualScreenClassifier.Screen.REWARD_CHESTS,
            GameVisualScreenClassifier.classify(listOf(
                icon("chest_gold"), icon("chest_silver")
            )).screen
        )
    }

    @Test
    fun recognizesBeastHuntFromTwoBeastMarkers() {
        assertEquals(
            GameVisualScreenClassifier.Screen.BEAST_HUNT,
            GameVisualScreenClassifier.classify(listOf(
                icon("beast_marker"), icon("infected_beast")
            )).screen
        )
    }

    @Test
    fun recognizesEventsFromBannerAndRewardIcons() {
        assertEquals(
            GameVisualScreenClassifier.Screen.EVENTS,
            GameVisualScreenClassifier.classify(listOf(
                icon("event_banner"), icon("event_reward")
            )).screen
        )
    }

    @Test
    fun recognizesTraderFromOfferAndDiscountVisuals() {
        assertEquals(
            GameVisualScreenClassifier.Screen.MYSTERIOUS_TRADER,
            GameVisualScreenClassifier.classify(listOf(
                icon("trader_offer"), icon("offer_discount")
            )).screen
        )
    }

    @Test
    fun recognizesRadarFromStationAndScanIcons() {
        assertEquals(
            GameVisualScreenClassifier.Screen.RADAR,
            GameVisualScreenClassifier.classify(listOf(
                icon("radar_station"), icon("radar_scan")
            )).screen
        )
    }

    @Test
    fun oneIconIsNotEnoughToGuessAScreen() {
        val result = GameVisualScreenClassifier.classify(listOf(icon("hero_portrait")))
        assertEquals(GameVisualScreenClassifier.Screen.UNKNOWN, result.screen)
        assertFalse(result.recognized)
    }

    @Test
    fun duplicateDetectionsOfSameLabelDoNotInflateEvidence() {
        val result = GameVisualScreenClassifier.classify(listOf(
            icon("hero_portrait", x = 10),
            icon("hero_portrait", x = 50),
            icon("hero_portrait", x = 90)
        ))
        assertEquals(GameVisualScreenClassifier.Screen.UNKNOWN, result.screen)
    }

    @Test
    fun lowConfidenceIconsAreIgnored() {
        val result = GameVisualScreenClassifier.classify(listOf(
            icon("hero_portrait", 0.60f),
            icon("hero_skill", 0.60f)
        ))
        assertEquals(GameVisualScreenClassifier.Screen.UNKNOWN, result.screen)
    }

    @Test
    fun ambiguousVisualEvidenceRemainsUnknown() {
        val result = GameVisualScreenClassifier.classify(listOf(
            icon("map_marker"),
            icon("resource_node"),
            icon("icon_resource_food"),
            icon("icon_resource_oil")
        ))
        assertEquals(GameVisualScreenClassifier.Screen.UNKNOWN, result.screen)
    }

    @Test
    fun recognizesKnownClassWithAQualifiedSuffix() {
        val result = GameVisualScreenClassifier.classify(listOf(
            icon("building_hq_gold"),
            icon("icon_garage_large")
        ))
        assertEquals(GameVisualScreenClassifier.Screen.SHELTER, result.screen)
    }

    @Test
    fun invalidMinimumConfidenceFailsClosed() {
        assertEquals(
            GameVisualScreenClassifier.Screen.UNKNOWN,
            GameVisualScreenClassifier.classify(
                listOf(icon("hero_portrait"), icon("hero_skill")),
                Float.NaN
            ).screen
        )
    }
}
