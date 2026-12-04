package com.doomsdaymate.nativeapp.vision

/** Pure geometry helpers for suppressing duplicate hits in an OpenCV response map. */
internal object TemplateMatchSelection {
    data class Region(val left: Int, val top: Int, val right: Int, val bottom: Int) {
        val width: Int get() = right - left
        val height: Int get() = bottom - top
        val isValid: Boolean get() = left >= 0 && top >= 0 && right > left && bottom > top
    }

    fun suppressionRegion(
        left: Int,
        top: Int,
        templateWidth: Int,
        templateHeight: Int,
        responseWidth: Int,
        responseHeight: Int
    ): Region? {
        if (left < 0 || top < 0 || templateWidth <= 0 || templateHeight <= 0) return null
        if (responseWidth <= 0 || responseHeight <= 0) return null
        val x0 = (left - templateWidth / 2).coerceAtLeast(0)
        val y0 = (top - templateHeight / 2).coerceAtLeast(0)
        val x1 = (left.toLong() + templateWidth + templateWidth / 2)
            .coerceAtMost(responseWidth.toLong()).toInt()
        val y1 = (top.toLong() + templateHeight + templateHeight / 2)
            .coerceAtMost(responseHeight.toLong()).toInt()
        return Region(x0, y0, x1, y1).takeIf { it.isValid }
    }
}
