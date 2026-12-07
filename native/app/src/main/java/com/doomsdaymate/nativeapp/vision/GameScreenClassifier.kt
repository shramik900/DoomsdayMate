package com.doomsdaymate.nativeapp.vision

import java.util.Locale

/**
 * Conservative OCR-only screen classifier.
 * Screen states are evidence hints only and never authorize taps or game actions.
 */
object GameScreenClassifier {
    enum class State {
        LOADING, HOME_CANDIDATE, SHELTER_CANDIDATE, WORLD_MAP_CANDIDATE,
        HEROES_CANDIDATE, ALLIANCE_CANDIDATE, RESEARCH_CANDIDATE, EVENTS_CANDIDATE,
        MYSTERIOUS_TRADER_CANDIDATE, UNKNOWN
    }

    private val loadingSignalPatterns = listOf(
        Regex("""(?<![\p{L}\p{N}])инициализац[\p{L}]*"""),
        Regex("""(?<![\p{L}\p{N}])обработано\s+данных"""),
        Regex("""(?<![\p{L}\p{N}])загрузк[\p{L}]*"""),
        Regex("""(?<![\p{L}\p{N}])loading(?![\p{L}\p{N}])"""),
        Regex("""(?<![\p{L}\p{N}])connecting(?![\p{L}\p{N}])"""),
        Regex("""(?<![\p{L}\p{N}])подключени[\p{L}]*""")
    )
    private val progressPattern = Regex("""\b\d{1,3}\s*%""")
    private val doomsdayTitlePattern = Regex("""\bdoom[a-z]*day\b""")
    private val lastSurvivorsPattern = Regex("""\blast\b""")
    private val survivorsPattern = Regex("""\bsurvi[a-z]*or[a-z]*\b""")
    private val publisherPattern = Regex("""\blegendary\b""")

    // The home screen needs three independent menu labels, not just two generic words.
    private val homeSignalPatterns = listOf(
        Regex("""(?<![\p{L}\p{N}])альянс[\p{L}\p{N}]*"""),
        Regex("""(?<![\p{L}\p{N}])геро[\p{L}\p{N}]*"""),
        Regex("""(?<![\p{L}\p{N}])карт[\p{L}\p{N}]*"""),
        Regex("""(?<![\p{L}\p{N}])убежищ[\p{L}\p{N}]*"""),
        Regex("""(?<![\p{L}\p{N}])стро[\p{L}\p{N}]*"""),
        Regex("""(?<![\p{L}\p{N}])отряд[\p{L}\p{N}]*"""),
        Regex("""(?<![\p{L}\p{N}])почт[\p{L}\p{N}]*"""),
        Regex("""(?<![\p{L}\p{N}])задан[\p{L}\p{N}]*"""),
        Regex("""(?<![\p{L}\p{N}])магазин[\p{L}\p{N}]*"""),
        Regex("""(?<![\p{L}\p{N}])мисс[\p{L}\p{N}]*"""),
        Regex("""(?<![\p{L}\p{N}])событи[\p{L}\p{N}]*"""),
        Regex("""(?<![\p{L}\p{N}])наград[\p{L}\p{N}]*""")
    )

    private val traderSignalPatterns = listOf(
        Regex("""(?<![\\p{L}\\p{N}])торговц[\\p{L}\\p{N}]*"""),
        Regex("""(?<![\\p{L}\\p{N}])предложен[\\p{L}\\p{N}]*"""),
        Regex("""(?<![\\p{L}\\p{N}])огранич[\\p{L}\\p{N}]*"""),
        Regex("""(?<![\\p{L}\\p{N}])исцелен[\\p{L}\\p{N}]*"""),
        Regex("""(?<![\\p{L}\\p{N}])тренировк[\\p{L}\\p{N}]*"""),
        Regex("""(?<![\\p{L}\\p{N}])усилени[\\p{L}\\p{N}]*""")
    )

    private data class ScreenSignals(val state: State, val patterns: List<Regex>)

    private val specificScreenSignals = listOf(
        ScreenSignals(State.SHELTER_CANDIDATE, listOf(
            Regex("""(?<![\p{L}\p{N}])убежищ[\p{L}\p{N}]*"""),
            Regex("""(?<![\p{L}\p{N}])строительств[\p{L}\p{N}]*"""),
            Regex("""(?<![\p{L}\p{N}])здани[\p{L}\p{N}]*"""),
            Regex("""(?<![\p{L}\p{N}])казарм[\p{L}\p{N}]*"""),
            Regex("""(?<![\p{L}\p{N}])госпитал[\p{L}\p{N}]*"""),
            Regex("""(?<![\p{L}\p{N}])склад[\p{L}\p{N}]*"""),
            Regex("""(?<![\p{L}\p{N}])стен[\p{L}\p{N}]*""")
        )),
        ScreenSignals(State.WORLD_MAP_CANDIDATE, listOf(
            Regex("""(?<![\p{L}\p{N}])карт[\p{L}\p{N}]*"""),
            Regex("""(?<![\p{L}\p{N}])развед[\p{L}\p{N}]*"""),
            Regex("""(?<![\p{L}\p{N}])территор[\p{L}\p{N}]*"""),
            Regex("""(?<![\p{L}\p{N}])руин[\p{L}\p{N}]*"""),
            Regex("""(?<![\p{L}\p{N}])заражен[\p{L}\p{N}]*"""),
            Regex("""(?<![\p{L}\p{N}])зомб[\p{L}\p{N}]*""")
        )),
        ScreenSignals(State.HEROES_CANDIDATE, listOf(
            Regex("""(?<![\p{L}\p{N}])геро[\p{L}\p{N}]*"""),
            Regex("""(?<![\p{L}\p{N}])навык[\p{L}\p{N}]*"""),
            Regex("""(?<![\p{L}\p{N}])талант[\p{L}\p{N}]*"""),
            Regex("""(?<![\p{L}\p{N}])оскол[\p{L}\p{N}]*"""),
            Regex("""(?<![\p{L}\p{N}])экипиров[\p{L}\p{N}]*""")
        )),
        ScreenSignals(State.ALLIANCE_CANDIDATE, listOf(
            Regex("""(?<![\p{L}\p{N}])альянс[\p{L}\p{N}]*"""),
            Regex("""(?<![\p{L}\p{N}])участник[\p{L}\p{N}]*"""),
            Regex("""(?<![\p{L}\p{N}])помощ[\p{L}\p{N}]*"""),
            Regex("""(?<![\p{L}\p{N}])технолог[\p{L}\p{N}]*"""),
            Regex("""(?<![\p{L}\p{N}])вклад[\p{L}\p{N}]*""")
        )),
        ScreenSignals(State.RESEARCH_CANDIDATE, listOf(
            Regex("""(?<![\p{L}\p{N}])исследован[\p{L}\p{N}]*"""),
            Regex("""(?<![\p{L}\p{N}])технолог[\p{L}\p{N}]*"""),
            Regex("""(?<![\p{L}\p{N}])лаборатор[\p{L}\p{N}]*"""),
            Regex("""(?<![\p{L}\p{N}])наук[\p{L}\p{N}]*""")
        )),
        ScreenSignals(State.EVENTS_CANDIDATE, listOf(
            Regex("""(?<![\p{L}\p{N}])событи[\p{L}\p{N}]*"""),
            Regex("""(?<![\p{L}\p{N}])сезон[\p{L}\p{N}]*"""),
            Regex("""(?<![\p{L}\p{N}])испытан[\p{L}\p{N}]*"""),
            Regex("""(?<![\p{L}\p{N}])ивент[\p{L}\p{N}]*"""),
            Regex("""(?<![\p{L}\p{N}])этап[\p{L}\p{N}]*""")
        ))
    )

    fun classify(rawText: String): State {
        val text = rawText.lowercase(Locale.ROOT)
            .replace('ё', 'е')
            .replace(Regex("""[^\p{L}\p{N}%]+"""), " ")
            .replace(Regex("""\s+"""), " ")
            .trim()
        if (text.isBlank()) return State.UNKNOWN

        val hasLoadingSignal = loadingSignalPatterns.any { it.containsMatchIn(text) }
        val hasProgress = progressPattern.containsMatchIn(text)
        val hasSplashIdentity = doomsdayTitlePattern.containsMatchIn(text) &&
            lastSurvivorsPattern.containsMatchIn(text) &&
            survivorsPattern.containsMatchIn(text) &&
            publisherPattern.containsMatchIn(text)

        // A percentage by itself is common in game HUDs and must not mean "loading".
        if (hasLoadingSignal || (hasProgress && hasLoadingSignal) || hasSplashIdentity) return State.LOADING

        // The trader title is a highly specific label; accept it alone because
        // OCR often misses the small offer captions around the panel.
        if (traderSignalPatterns.first().containsMatchIn(text) ||
            traderSignalPatterns.count { it.containsMatchIn(text) } >= 2
        ) return State.MYSTERIOUS_TRADER_CANDIDATE

        val scored = specificScreenSignals.map { signal ->
            signal to signal.patterns.count { it.containsMatchIn(text) }
        }.filter { it.second >= 2 }
        if (scored.isNotEmpty()) {
            val maxScore = scored.maxOf { it.second }
            val winners = scored.filter { it.second == maxScore }
            return if (winners.size == 1) winners.single().first.state else State.UNKNOWN
        }

        return if (homeSignalPatterns.count { it.containsMatchIn(text) } >= 3) {
            State.HOME_CANDIDATE
        } else {
            State.UNKNOWN
        }
    }
}
