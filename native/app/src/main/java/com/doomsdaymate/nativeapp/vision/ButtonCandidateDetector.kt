package com.doomsdaymate.nativeapp.vision

/**
 * OCR-only button hints. These coordinates are informational and MUST NOT authorize a tap.
 * A candidate still requires screen proof and an explicit safe-action decision.
 */
data class DetectedTextRegion(
    val text: String,
    val left: Int,
    val top: Int,
    val right: Int,
    val bottom: Int
)

data class ButtonCandidate(
    val label: String,
    val centerX: Int,
    val centerY: Int,
    val left: Int,
    val top: Int,
    val right: Int,
    val bottom: Int
)

object ButtonCandidateDetector {
    private val knownLabels = listOf(
        "Собрать", "Collect", "Claim", "Получить", "Забрать", "Gather"
    )

    fun detect(regions: List<DetectedTextRegion>, screenWidth: Int, screenHeight: Int): List<ButtonCandidate> {
        if (screenWidth <= 0 || screenHeight <= 0) return emptyList()
        return regions.mapNotNull { region ->
            val boundsValid = region.left >= 0 && region.top >= 0 &&
                region.right > region.left && region.bottom > region.top &&
                region.right <= screenWidth && region.bottom <= screenHeight
            if (!boundsValid) return@mapNotNull null

            val normalized = normalize(region.text)
            val label = knownLabels.firstOrNull { target ->
                normalized == normalize(target) ||
                    normalized.contains(" ${normalize(target)} ") ||
                    normalized.startsWith("${normalize(target)} ") ||
                    normalized.endsWith(" ${normalize(target)}")
            } ?: return@mapNotNull null

            ButtonCandidate(
                label = label,
                centerX = region.left + (region.right - region.left) / 2,
                centerY = region.top + (region.bottom - region.top) / 2,
                left = region.left,
                top = region.top,
                right = region.right,
                bottom = region.bottom
            )
        }.distinctBy { "${it.label}:${it.centerX}:${it.centerY}" }
    }

    private fun normalize(value: String): String =
        value.lowercase()
            .replace('ё', 'е')
            .replace(Regex("[^\\p{L}\\p{N}]+"), " ")
            .trim()
            .replace(Regex("\\s+"), " ")
}
