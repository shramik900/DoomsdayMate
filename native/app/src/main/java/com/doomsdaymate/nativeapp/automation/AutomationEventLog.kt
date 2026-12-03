package com.doomsdaymate.nativeapp.automation

/**
 * Bounded, deterministic local history for automation decisions and user actions.
 * This records observations only; it never triggers game interaction.
 */
object AutomationEventLog {
    const val MAX_ENTRIES = 200

    data class Entry(
        val timestampMs: Long,
        val title: String,
        val detail: String
    )

    fun append(
        current: List<Entry>,
        title: String,
        detail: String,
        timestampMs: Long
    ): List<Entry> {
        val cleanTitle = title.trim().take(80)
        val cleanDetail = detail.trim().take(240)
        if (cleanTitle.isEmpty()) return current.take(MAX_ENTRIES)
        return (listOf(Entry(timestampMs.coerceAtLeast(0L), cleanTitle, cleanDetail)) +
            current).take(MAX_ENTRIES)
    }
}
