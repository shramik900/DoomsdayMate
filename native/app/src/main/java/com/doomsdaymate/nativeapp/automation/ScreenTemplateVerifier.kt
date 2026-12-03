package com.doomsdaymate.nativeapp.automation

/**
 * Issues short-lived screen proof only from the app's fixed, reviewed anchor
 * catalog. OCR text and caller-supplied screen profiles are never accepted.
 *
 * Evidence must be created by the visual template matcher after matching
 * actual packaged template bitmaps against the current captured frame.
 */
internal object ScreenTemplateVerifier {
    private data class Profile(
        val screenId: String,
        val requiredAnchorIds: Set<String>,
        val minimumMatchedAnchors: Int = 2
    )

    internal data class Evidence(
        val screenId: String,
        val anchorId: String,
        val confidence: Float
    )

    private val profiles = listOf(
        Profile("home", setOf("home_top_bar", "home_bottom_navigation", "home_base_panel")),
        Profile("alliance", setOf("alliance_header", "alliance_member_panel")),
        Profile("world_map", setOf("map_header", "map_coordinates_panel")),
        Profile("shelter", setOf("shelter_header", "shelter_building_panel"))
    )

    /**
     * Returns proof only when at least two distinct, pre-registered anchors
     * from one screen profile match at the fixed high-confidence threshold.
     */
    internal fun verify(
        packageName: String?,
        evidence: List<Evidence>,
        capturedAtElapsedMs: Long
    ): VerifiedScreen? {
        val gamePackage = packageName?.takeIf { it.isNotBlank() } ?: return null
        if (capturedAtElapsedMs <= 0L || evidence.isEmpty()) return null

        val matches = profiles.mapNotNull { profile ->
            val bestByAnchor = evidence.asSequence()
                .filter { it.screenId == profile.screenId }
                .filter { it.anchorId in profile.requiredAnchorIds }
                .filter { it.confidence.isFinite() && it.confidence in VerifiedScreen.MIN_CONFIDENCE..1f }
                .groupBy { it.anchorId }
                .mapValues { (_, values) -> values.maxOf { it.confidence } }

            if (bestByAnchor.size < profile.minimumMatchedAnchors) return@mapNotNull null
            val confidence = bestByAnchor.values.average().toFloat()
            VerifiedScreen(gamePackage, profile.screenId, confidence, capturedAtElapsedMs)
        }

        return matches.maxByOrNull { it.confidence }
    }
}
