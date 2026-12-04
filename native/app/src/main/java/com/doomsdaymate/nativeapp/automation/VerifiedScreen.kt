package com.doomsdaymate.nativeapp.automation

/**
 * A short-lived proof that a specific game screen was visually verified.
 * OCR hints alone must never create this value. It is issued only by a future
 * screen-template verifier after a confident match.
 */
/** A proof object that cannot be constructed or copied by external app modules. */
class VerifiedScreen internal constructor(
    val packageName: String,
    val screenId: String,
    val confidence: Float,
    val capturedAtElapsedMs: Long
) {
    /** Test and internal policy helper; external modules cannot mint proof objects. */
    internal fun copy(
        packageName: String = this.packageName,
        screenId: String = this.screenId,
        confidence: Float = this.confidence,
        capturedAtElapsedMs: Long = this.capturedAtElapsedMs
    ): VerifiedScreen = VerifiedScreen(packageName, screenId, confidence, capturedAtElapsedMs)

    fun isFreshFor(
        foregroundPackage: String?,
        nowElapsedMs: Long,
        maxAgeMs: Long = DEFAULT_MAX_AGE_MS
    ): Boolean {
        if (packageName.isBlank() || screenId.isBlank()) return false
        // Float comparisons alone do not reject NaN: both NaN < x and NaN > x are false.
        if (!confidence.isFinite() || confidence !in MIN_CONFIDENCE..1f) return false
        if (capturedAtElapsedMs <= 0L || nowElapsedMs < capturedAtElapsedMs) return false
        if (maxAgeMs < 0L || nowElapsedMs - capturedAtElapsedMs > maxAgeMs) return false
        return packageName == foregroundPackage
    }

    companion object {
        const val MIN_CONFIDENCE = 0.95f
        const val DEFAULT_MAX_AGE_MS = 2_500L
    }
}
