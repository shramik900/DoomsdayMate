package com.doomsdaymate.nativeapp.vision

/**
 * Prevents one noisy detector frame from changing the published visual screen.
 * Recognition is evidence only and never authorizes an automation action.
 */
class VisualScreenStabilityGate(
    private val requiredFrames: Int = 2,
    private val minimumConfidence: Float = 0.72f
) {
    private var candidate = GameVisualScreenClassifier.Screen.UNKNOWN
    private var consecutiveFrames = 0

    init {
        require(requiredFrames >= 2)
        require(minimumConfidence.isFinite() && minimumConfidence in 0f..1f)
    }

    fun update(icons: List<ScreenIcon>, frameStable: Boolean): GameVisualScreenClassifier.Result {
        if (!frameStable) return resetAndUnknown()

        val result = GameVisualScreenClassifier.classify(icons, minimumConfidence)
        if (!result.recognized) return resetAndUnknown()

        if (result.screen == candidate) {
            consecutiveFrames += 1
        } else {
            candidate = result.screen
            consecutiveFrames = 1
        }

        return if (consecutiveFrames >= requiredFrames) result else unknown()
    }

    fun reset() {
        candidate = GameVisualScreenClassifier.Screen.UNKNOWN
        consecutiveFrames = 0
    }

    private fun resetAndUnknown(): GameVisualScreenClassifier.Result {
        reset()
        return unknown()
    }

    private fun unknown() = GameVisualScreenClassifier.Result(
        GameVisualScreenClassifier.Screen.UNKNOWN,
        0f,
        emptySet()
    )
}
