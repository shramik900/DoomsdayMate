package com.doomsdaymate.nativeapp.vision

import java.util.Locale

/**
 * Conservative OCR-only screen classifier.
 * It never authorizes taps; HOME_CANDIDATE is only a hint for later visual verification.
 */
object GameScreenClassifier {
    enum class State {
        LOADING,
        HOME_CANDIDATE,
        UNKNOWN
    }

    private val loadingSignals = listOf(
        "инициализац",
        "обработано данных",
        "загрузка",
        "loading",
        "connecting",
        "подключение"
    )

    // Match word stems, not arbitrary substrings (e.g. "карта" inside an unrelated word).
    // Each expression represents one independent menu label and can count only once.
    private val homeSignalPatterns = listOf(
        Regex("""\bальянс\w*\b"""),
        Regex("""\bгеро\w*\b"""),
        Regex("""\bкарт\w*\b"""),
        Regex("""\bубежищ\w*\b"""),
        Regex("""\bстро\w*\b"""),
        Regex("""\bотряд\w*\b"""),
        Regex("""\bпочт\w*\b"""),
        Regex("""\bзадан\w*\b""")
    )

    fun classify(rawText: String): State {
        val text = rawText.lowercase(Locale.ROOT)
            .replace('ё', 'е')
            .replace(Regex("""[^\p{L}\p{N}%]+"""), " ")
            .replace(Regex("""\s+"""), " ")
            .trim()

        if (text.isBlank()) return State.UNKNOWN

        val hasProgress = Regex("""\b\d{1,3}\s*%""").containsMatchIn(text)
        if (loadingSignals.any(text::contains) || (hasProgress && text.length < 180)) {
            return State.LOADING
        }

        val matchedHomeSignals = homeSignalPatterns.count { it.containsMatchIn(text) }
        return if (matchedHomeSignals >= 2) State.HOME_CANDIDATE else State.UNKNOWN
    }
}
