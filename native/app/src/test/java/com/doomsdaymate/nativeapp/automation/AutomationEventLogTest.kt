package com.doomsdaymate.nativeapp.automation

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class AutomationEventLogTest {
    @Test fun newestEntryIsFirstAndOldEntriesArePreserved() {
        val first = AutomationEventLog.append(emptyList(), "Старт", "Игра открыта", 10L)
        val second = AutomationEventLog.append(first, "Экран", "Не распознан", 20L)
        assertEquals(listOf("Экран", "Старт"), second.map { it.title })
        assertEquals(10L, second[1].timestampMs)
    }

    @Test fun historyIsBoundedToMaximumSize() {
        val entries = (0..AutomationEventLog.MAX_ENTRIES).fold(emptyList<AutomationEventLog.Entry>()) { acc, i ->
            AutomationEventLog.append(acc, "Событие $i", "Тест", i.toLong())
        }
        assertEquals(AutomationEventLog.MAX_ENTRIES, entries.size)
        assertEquals("Событие ${AutomationEventLog.MAX_ENTRIES}", entries.first().title)
    }

    @Test fun blankTitleIsIgnoredAndTextIsTrimmedAndBounded() {
        val ignored = AutomationEventLog.append(emptyList(), "   ", "detail", 1L)
        assertTrue(ignored.isEmpty())
        val title = "x".repeat(100)
        val detail = "y".repeat(300)
        val result = AutomationEventLog.append(emptyList(), title, detail, -5L).single()
        assertEquals(80, result.title.length)
        assertEquals(240, result.detail.length)
        assertEquals(0L, result.timestampMs)
    }
}
