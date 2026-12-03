package com.doomsdaymate.nativeapp.automation

/**
 * A screen can be verified only by multiple independent visual anchors from
 * one known profile. OCR text and caller-provided screen names are not evidence.
 *
 * This is deliberately separate from bitmap matching: callers must populate
 * evidence only from real template matches against the current captured frame.
 */
object ScreenTemplateVerifier {
    data class Profile(
        val screenId: String,
        val requiredAnchorIds: Set<String>,
        val minimumConfidence: Float = VerifiedScreen.MIN_CONFIDENCE,
        val minimumMatchedAnchors: Int = 2
    )

    data class Evidence(
        val screenId: String,
        val anchorId: String,
        val confidence: Float
    )

    val profiles: List<Profile> = listOf(
        Profile("home", setOf("home_top_bar", "home_bottom_navigation", "home_base_panel"), minimumMatchedAnchors = 2),
        Profile("alliance", setOf("alliance_header", "alliance_member_panel"), minimumMatchedAnchors = 2),
        Profile("world_map", setOf("map_header", "map_coordinates_panel"), minimumMatchedAnchors = 2),
        Profile("shelter", setOf("shelter_header", "shelter_building_panel"), minimumMatchedAnchors = 2)
    )

    /**
     * Returns short-lived proof only when at least two distinct anchors from
     * one profile match at the profile's high confidence threshold.
     */
    fun verify(
        packageName: String?,
        evidence: List<Evidence>,
        capturedAtElapsedMs: Long,
        knownProfiles: List<Profile> = profiles
    ): VerifiedScreen? {
        val gamePackage = packageName?.takeIf { it.isNotBlank() } ?: return null
        if (capturedAtElapsedMs <= 0L) return null
        if (evidence.isEmpty()) return null

        val validProfiles = knownProfiles.filter { profile ->
            profile.screenId.isNotBlank() &&
                profile.requiredAnchorIds.size >= 2 &&
                profile.minimumMatchedAnchors in 2..profile.requiredAnchorIds.size &&
                profile.minimumConfidence >= VerifiedScreen.MIN_CONFIDENCE &&
                profile.minimumConfidence <= 1f
        }

        val matches = validProfiles.mapNotNull { profile ->
            val bestByAnchor = evidence.asSequence()
                .filter { it.screenId == profile.screenId }
                .filter { it.anchorId in profile.requiredAnchorIds }
                .filter { it.confidence.isFinite() && it.confidence in profile.minimumConfidence..1f }
                .groupBy { it.anchorId }
                .mapValues { (_, values) -> values.maxOf { it.confidence } }

            if (bestByAnchor.size < profile.minimumMatchedAnchors) return@mapNotNull null
            val confidence = bestByAnchor.values.average().toFloat()
            VerifiedScreen(gamePackage, profile.screenId, confidence, capturedAtElapsedMs)
        }

        return matches.maxByOrNull { it.confidence }
    }
}
