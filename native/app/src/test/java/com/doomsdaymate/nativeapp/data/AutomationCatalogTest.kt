package com.doomsdaymate.nativeapp.data

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class AutomationCatalogTest {
    @Test
    fun everyEventHasItsOwnUniqueSettingId() {
        assertEquals(12, AutomationCatalog.events.size)
        assertEquals(AutomationCatalog.events.size, AutomationCatalog.events.map { it.id }.toSet().size)
    }

    @Test
    fun allAutomationModulesHaveSafeDefaultsAndValidIntervals() {
        assertTrue(AutomationCatalog.allModules.all { it.defaultIntervalSeconds in 1..86400 })
        assertTrue(AutomationCatalog.allModules.all { !it.defaultEnabled })
    }

    @Test
    fun eventIdsDoNotOverlapWithRegularModules() {
        val regularIds = AutomationCatalog.modules.map { it.id }.toSet()
        assertFalse(AutomationCatalog.events.any { it.id in regularIds })
    }
}
