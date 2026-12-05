package com.doomsdaymate.nativeapp.vision

/**
 * Conservative shape-only grouping for colored regions in game screenshots.
 *
 * Names describe geometry, not game semantics. A marker-like region is not
 * proof of a player, enemy, resource, or actionable button.
 */
object VisualObjectHeuristics {
    enum class ShapeKind(val label: String) {
        COMPACT_ICON_LIKE("Компактный значок"),
        TALL_MARKER_LIKE("Вертикальный маркер"),
        WIDE_BADGE_LIKE("Широкая эмблема"),
        LARGE_PANEL_LIKE("Крупная панель"),
        UNKNOWN_REGION("Неизвестная область")
    }

    data class Candidate(
        val shapeKind: ShapeKind,
        val colorKind: ColorCueDetector.Kind,
        val left: Int,
        val top: Int,
        val right: Int,
        val bottom: Int,
        val confidence: Float
    )

    fun classify(
        regions: List<ColorCueDetector.Candidate>,
        screenWidth: Int,
        screenHeight: Int,
        maxResults: Int = 40
    ): List<Candidate> {
        if (screenWidth <= 0 || screenHeight <= 0 || maxResults !in 1..200) return emptyList()
        return regions.mapNotNull { region ->
            val width = region.right - region.left
            val height = region.bottom - region.top
            if (width <= 0 || height <= 0 || region.left < 0 || region.top < 0 ||
                region.right > screenWidth || region.bottom > screenHeight ||
                !region.confidence.isFinite() || region.confidence !in 0f..1f
            ) return@mapNotNull null

            val w = width.toFloat() / screenWidth
            val h = height.toFloat() / screenHeight
            val aspect = width.toFloat() / height
            val shape = when {
                w >= 0.25f && h >= 0.12f -> ShapeKind.LARGE_PANEL_LIKE
                aspect in 0.48f..0.88f && h in 0.045f..0.30f -> ShapeKind.TALL_MARKER_LIKE
                aspect >= 1.55f && w in 0.035f..0.32f -> ShapeKind.WIDE_BADGE_LIKE
                maxOf(w, h) <= 0.14f && aspect in 0.62f..1.55f -> ShapeKind.COMPACT_ICON_LIKE
                else -> ShapeKind.UNKNOWN_REGION
            }
            Candidate(
                shapeKind = shape,
                colorKind = region.kind,
                left = region.left,
                top = region.top,
                right = region.right,
                bottom = region.bottom,
                confidence = (region.confidence * 0.75f).coerceIn(0f, 0.75f)
            )
        }.sortedByDescending { it.confidence }.take(maxResults)
    }
}
