package com.doomsdaymate.nativeapp.vision

/** Rejects invalid thresholds and non-finite OpenCV scores before a match is trusted. */
internal object TemplateMatchScore {
    fun isValidThreshold(threshold: Double): Boolean =
        threshold.isFinite() && threshold in 0.0..1.0

    fun isAccepted(score: Double, threshold: Double): Boolean =
        isValidThreshold(threshold) && score.isFinite() && score >= threshold
}
