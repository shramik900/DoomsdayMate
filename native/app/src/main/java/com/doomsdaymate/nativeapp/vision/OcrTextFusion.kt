package com.doomsdaymate.nativeapp.vision

/**
 * Combines ML Kit's Latin recognizer with Tesseract's Russian recognizer.
 * When Cyrillic is present, prefer the Russian pass and retain only independent
 * Latin-only or numeric lines from ML Kit.
 */
internal object OcrTextFusion {
    fun merge(latinText: String, russianText: String): String {
        val latinLines = normalizedLines(latinText)
        val russianLines = normalizedLines(russianText)
        if (russianLines.isEmpty()) return latinLines.joinToString("\n")
        if (russianLines.none(::containsCyrillic)) return deduplicate(latinLines + russianLines).joinToString("\n")

        val supplementalLatin = latinLines.filter { line ->
            !containsCyrillic(line) && (line.any(::isLatinLetter) || line.any(Char::isDigit))
        }
        return deduplicate(russianLines + supplementalLatin).joinToString("\n")
    }

    private fun normalizedLines(text: String): List<String> =
        text.lineSequence().map(String::trim).filter(String::isNotEmpty).toList()

    private fun deduplicate(lines: List<String>): List<String> {
        val seen = mutableSetOf<String>()
        return lines.filter { line ->
            val key = line.lowercase().replace('ё', 'е').replace(Regex("\\s+"), " ")
            seen.add(key)
        }
    }

    private fun containsCyrillic(value: String): Boolean = value.any { it in '\u0400'..'\u04FF' }
    private fun isLatinLetter(value: Char): Boolean = value in 'A'..'Z' || value in 'a'..'z'
}
