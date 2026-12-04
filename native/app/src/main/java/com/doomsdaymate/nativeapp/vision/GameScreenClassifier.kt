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

    // Independent menu labels; each pattern contributes at most one signal.
    private val homeSignalPatterns = listOf(
        Regex("""(?<![\\p{L}\\p{N}])альянс[\\p{L}\\p{N}]*"""),
        Regex("""(?<![\\p{L}\\p{N}])геро[\\p{L}\\p{N}]*"""),
        Regex("""(?<![\\p{L}\\p{N}])карт[\\p{L}\\p{N}]*"""),
        Regex("""(?<![\\p{L}\\p{N}])убежищ[\\p{L}\\p{N}]*"""),
        Regex("""(?<![\\p{L}\\p{N}])стро[\\p{L}\\p{N}]*"""),
        Regex("""(?<![\\p{L}\\p{N}])отряд[\\p{L}\\p{N}]*"""),
        Regex("""(?<![\\p{L}\\p{N}])почт[\\p{L}\\p{N}]*"""),
        Regex("""(?<![\\p{L}\\p{N}])задан[\\p{L}\\p{N}]*"""),
        Regex("""(?<![\\p{L}\\p{N}])магазин[\\p{L}\\p{N}]*"""),
        Regex("""(?<![\\p{L}\\p{N}])мисс[\\p{L}\\p{N}]*"""),
        Regex("""(?<![\\p{L}\\p{N}])событи[\\p{L}\\p{N}]*"""),
        Regex("""(?<![\\p{L}\\p{N}])наград[\\p{L}\\p{N}]*""")
    )

    fun classify(rawText: String): State {
        val text = rawText.lowercase(Locale.ROOT)
            .replace('ё', 'е')
            .replace(Regex("""[^\\p{L}\\p{N}%]+"""), " ")
            .replace(Regex("""\\s+"""), " ")
            .trim()

        if (text.isBlank()) return State.UNKNOWN

        val hasProgress = Regex("""\\b\\d{1,3}\\s*%""").containsMatchIn(text)
        if (loadingSignals.any(text::contains) || (hasProgress && text.length < 180)) {
            return State.LOADING
        }

        val matchedHomeSignals = homeSignalPatterns.count { it.containsMatchIn(text) }
        return if (matchedHomeSignals >= 2) State.HOME_CANDIDATE else State.UNKNOWN
    }
}
