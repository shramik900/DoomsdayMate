package com.doomsdaymate.nativeapp.vision

/**
 * Groups OCR-derived button candidates by coarse screen position.
 * Zones describe layout only; they do not identify controls or authorize actions.
 */
object ScreenLayoutAnalyzer {
    enum class Zone(val label: String) {
        TOP_BAR("Верхняя панель"),
        LEFT_SIDE("Левая зона"),
        CENTER("Центральная область"),
        RIGHT_SIDE("Правая зона"),
        BOTTOM_BAR("Нижняя панель")
    }

    data class ZoneSummary(val zone: Zone, val count: Int, val labels: List<String>)

    fun summarize(
        candidates: List<ButtonCandidate>,
        screenWidth: Int,
        screenHeight: Int
    ): List<ZoneSummary> {
        if (screenWidth <= 0 || screenHeight <= 0 || candidates.isEmpty()) return emptyList()
        val grouped = Zone.values().associateWith { mutableListOf<ButtonCandidate>() }

        candidates.forEach { candidate ->
            if (candidate.left < 0 || candidate.top < 0 ||
                candidate.right > screenWidth || candidate.bottom > screenHeight ||
                candidate.right <= candidate.left || candidate.bottom <= candidate.top
            ) return@forEach

            val x = candidate.centerX.toFloat() / screenWidth
            val y = candidate.centerY.toFloat() / screenHeight
            val zone = when {
                y <= 0.16f -> Zone.TOP_BAR
                y >= 0.84f -> Zone.BOTTOM_BAR
                x <= 0.14f -> Zone.LEFT_SIDE
                x >= 0.86f -> Zone.RIGHT_SIDE
                else -> Zone.CENTER
            }
            grouped.getValue(zone).add(candidate)
        }

        return Zone.values().mapNotNull { zone ->
            val items = grouped.getValue(zone)
            if (items.isEmpty()) null else ZoneSummary(
                zone = zone,
                count = items.size,
                labels = items.map { it.label }.distinct().take(5)
            )
        }
    }
}
