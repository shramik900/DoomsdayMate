package com.doomsdaymate.nativeapp.vision

/** Scores Russian OCR candidates without rewriting or guessing recognized words. */
internal object RussianOcrTextQuality {
    fun best(vararg candidates: String): String =
        candidates.filter { it.isNotBlank() }
            .maxByOrNull(::score)
            .orEmpty()
            .trim()

    internal fun score(text: String): Int {
        val cyrillic = text.count { it in '\u0400'..'\u04FF' }
        val latin = text.count { it in 'A'..'Z' || it in 'a'..'z' }
        val letters = text.count { it.isLetter() }
        val digits = text.count { it.isDigit() }
        val replacement = text.count { it == '\uFFFD' }
        val cyrillicWords = Regex("[\\u0400-\\u04FF]{2,}").findAll(text).count()
        val mixedScriptWords = text.split(Regex("\\s+")).count { word ->
            word.any { it in '\u0400'..'\u04FF' } &&
                word.any { it in 'A'..'Z' || it in 'a'..'z' }
        }

        // Prefer coherent Cyrillic runs while retaining useful numeric counters
        // and allowing occasional English game terms such as VIP.
        return cyrillic * 3 + cyrillicWords * 5 + digits * 2 + letters -
            latin - mixedScriptWords * 4 - replacement * 12
    }
}
