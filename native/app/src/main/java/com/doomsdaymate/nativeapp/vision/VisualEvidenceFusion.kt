package com.doomsdaymate.nativeapp.vision

import kotlin.math.max
import kotlin.math.sqrt

/**
 * Associates OCR button hints with nearby neutral color regions.
 *
 * The result is descriptive evidence only. It does not confirm a control's
 * meaning, state, clickability, or permission to perform an action.
 */
object VisualEvidenceFusion {
    data class Candidate(
        val label: String,
        val colorKind: ColorCueDetector.Kind,
        val buttonCenterX: Int,
        val buttonCenterY: Int,
        val colorLeft: Int,
        val colorTop: Int,
        val colorRight: Int,
        val colorBottom: Int,
        val proximity: Float
    )

    fun associate(
        buttons: List<ButtonCandidate>,
        colors: List<ColorCueDetector.Candidate>,
        maxResults: Int = 12
    ): List<Candidate> {
        if (maxResults !in 1..100 || buttons.isEmpty() || colors.isEmpty()) return emptyList()

        return buttons.mapNotNull { button ->
            val buttonWidth = button.right - button.left
            val buttonHeight = button.bottom - button.top
            if (buttonWidth <= 0 || buttonHeight <= 0) return@mapNotNull null

            val tolerance = max(24, buttonHeight * 2)
            val nearest = colors.mapNotNull { color ->
                val dx = when {
                    button.centerX < color.left -> color.left - button.centerX
                    button.centerX > color.right -> button.centerX - color.right
                    else -> 0
                }
                val dy = when {
                    button.centerY < color.top -> color.top - button.centerY
                    button.centerY > color.bottom -> button.centerY - color.bottom
                    else -> 0
                }
                val distance = sqrt(dx.toDouble() * dx + dy.toDouble() * dy)
                if (distance > tolerance) null else color to distance
            }.minByOrNull { it.second } ?: return@mapNotNull null

            val proximity = (1.0 - nearest.second / tolerance).toFloat().coerceIn(0f, 1f)
            Candidate(
                label = button.label,
                colorKind = nearest.first.kind,
                buttonCenterX = button.centerX,
                buttonCenterY = button.centerY,
                colorLeft = nearest.first.left,
                colorTop = nearest.first.top,
                colorRight = nearest.first.right,
                colorBottom = nearest.first.bottom,
                proximity = proximity
            )
        }.sortedByDescending { it.proximity }.take(maxResults)
    }
}
