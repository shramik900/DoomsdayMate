package com.doomsdaymate.nativeapp.vision

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class GameUiElementCatalogTest {
    @Test
    fun russianAndEnglishButtonAliasesResolveToSameElement() {
        assertEquals("button_march", GameUiElementCatalog.find("МАРШ")?.id)
        assertEquals("button_march", GameUiElementCatalog.find("march")?.id)
        assertEquals("button_pickup", GameUiElementCatalog.find("Подбор")?.id)
    }

    @Test
    fun ambiguousAliasDoesNotGuessBetweenDifferentElements() {
        assertNull(GameUiElementCatalog.find("лечение"))
    }

    @Test
    fun screenLookupReturnsOnlyElementsForThatScreen() {
        val homeIds = GameUiElementCatalog.forScreen("home").map { it.id }
        assertTrue(homeIds.contains("button_use"))
        assertTrue(homeIds.contains("icon_notification"))
        assertFalse(homeIds.contains("button_march"))
    }

    @Test
    fun yoloLabelsAreStableIdsAndIncludeVisualTargets() {
        val labels = GameUiElementCatalog.detectorLabels()
        assertTrue(labels.contains("icon_zombie"))
        assertTrue(labels.contains("icon_resource_food"))
        assertFalse(labels.contains("button_march"))
    }

    @Test
    fun recognitionCatalogNeverAuthorizesTapsByItself() {
        val march = GameUiElementCatalog.find("button_march")
        assertNotNull(march)
        assertFalse(GameUiElementCatalog.mayTap(march!!))
    }

    @Test
    fun allEntriesHaveUniqueIdsAndValidConfidence() {
        val ids = GameUiElementCatalog.all.map { it.id }
        assertEquals(ids.size, ids.distinct().size)
        assertTrue(GameUiElementCatalog.all.all { it.minimumConfidence in 0.60f..1.0f })
    }
}
