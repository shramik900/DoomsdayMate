package com.doomsdaymate.nativeapp.vision

/** Scores Russian OCR candidates without changing the recognized words. */
internal object RussianOcrTextQuality {
    fun best(vararg candidates: String): String =
        candidates.filter { it.isNotBlank() }
            .maxByOrNull(::score)
            .orEmpty()
            .trim()

    internal fun score(text: String): Int {
        val cyrillic = text.count { it in '\u0400'..'\u04FF' }
        val letters = text.count { it.isLetter() }
        val replacement = text.count { it == '\uFFFD' }
        return cyrillic * 4 + letters - replacement * 8
    }
}
