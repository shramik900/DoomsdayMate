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

    fun classify(rawText: String): State {
        val text = rawText.lowercase(Locale.ROOT)
            .replace('ё', 'е')
            .replace(Regex("\\s+"), " ")
            .trim()

        if (text.isBlank()) return State.UNKNOWN

        val loadingSignals = listOf(
            "инициализац",
            "обработано данных",
            "загрузка",
            "loading",
            "connecting",
            "подключение"
        )
        val hasProgress = Regex("""\\b\\d{1,3}\\s*%""").containsMatchIn(text)
        if (loadingSignals.any(text::contains) || (hasProgress && text.length < 180)) {
            return State.LOADING
        }

        val homeSignals = listOf(
            "альянс", "герои", "карта", "убежище",
            "стройка", "отряды", "почта", "задания"
        )
        val matchedHomeSignals = homeSignals.count(text::contains)
        return if (matchedHomeSignals >= 2) State.HOME_CANDIDATE else State.UNKNOWN
    }
}
