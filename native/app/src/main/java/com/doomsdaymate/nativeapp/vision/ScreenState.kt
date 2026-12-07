package com.doomsdaymate.nativeapp.vision

import kotlin.math.hypot
import kotlin.math.max
import kotlin.math.min

/** Normalized screen-space rectangle in captured-frame pixels. */
data class ScreenRect(
    val left: Int,
    val top: Int,
    val right: Int,
    val bottom: Int
) {
    val centerX: Float get() = (left + right) / 2f
    val centerY: Float get() = (top + bottom) / 2f
    val width: Int get() = (right - left).coerceAtLeast(0)
    val height: Int get() = (bottom - top).coerceAtLeast(0)

    fun iou(other: ScreenRect): Float {
        val intersectionWidth = (min(right, other.right) - max(left, other.left)).coerceAtLeast(0)
        val intersectionHeight = (min(bottom, other.bottom) - max(top, other.top)).coerceAtLeast(0)
        val intersection = intersectionWidth.toFloat() * intersectionHeight
        val union = width.toFloat() * height + other.width.toFloat() * other.height - intersection
        return if (union <= 0f) 0f else intersection / union
    }

    fun distanceTo(other: ScreenRect): Float =
        hypot((centerX - other.centerX).toDouble(), (centerY - other.centerY).toDouble()).toFloat()
}

data class ScreenText(
    val text: String,
    val bounds: ScreenRect,
    val confidence: Float? = null
)

data class ScreenIcon(
    val label: String,
    val bounds: ScreenRect,
    val confidence: Float
)

data class ScreenElement(
    val icon: ScreenIcon,
    val relatedTexts: List<ScreenText>
)

data class ScreenState(
    val timestampMs: Long,
    val width: Int,
    val height: Int,
    val texts: List<ScreenText>,
    val icons: List<ScreenIcon>,
    val elements: List<ScreenElement>,
    val stable: Boolean,
    val visualScreen: String = "UNKNOWN",
    val visualConfidence: Float = 0f,
    val visualSignals: List<String> = emptyList(),
    val visualDetectionAvailable: Boolean = false
)

/**
 * Joins OCR and object detections from the same captured frame.
 * Coordinates always refer to the original, unscaled capture bitmap.
 */
class ScreenStateAggregator(
    private val maxAssociationDistanceRatio: Float = 0.18f,
    private val debounceFrames: Int = 2
) {
    private val debouncer = FrameDebouncer(debounceFrames)

    fun aggregate(
        timestampMs: Long,
        width: Int,
        height: Int,
        textRegions: List<DetectedTextRegion>,
        iconDetections: List<ScreenIcon>
    ): ScreenState {
        require(width > 0 && height > 0)
        val texts = textRegions.mapNotNull { region ->
            if (region.text.isBlank() || region.left < 0 || region.top < 0 ||
                region.right <= region.left || region.bottom <= region.top ||
                region.right > width || region.bottom > height
            ) null else ScreenText(
                text = region.text.trim(),
                bounds = ScreenRect(region.left, region.top, region.right, region.bottom)
            )
        }
        val icons = iconDetections.filter {
            it.label.isNotBlank() && it.confidence in 0f..1f &&
                it.bounds.left >= 0 && it.bounds.top >= 0 &&
                it.bounds.right > it.bounds.left && it.bounds.bottom > it.bounds.top &&
                it.bounds.right <= width && it.bounds.bottom <= height
        }

        val maxDistance = hypot(width.toDouble(), height.toDouble()).toFloat() * maxAssociationDistanceRatio
        val elements = icons.map { icon ->
            val related = texts.map { text ->
                text to icon.bounds.distanceTo(text.bounds)
            }.filter { it.second <= maxDistance }
                .sortedBy { it.second }
                .take(3)
                .map { it.first }
            ScreenElement(icon, related)
        }

        val stable = debouncer.accept(texts, icons)
        return ScreenState(timestampMs, width, height, texts, icons, elements, stable)
    }

    fun reset() = debouncer.reset()
}

/**
 * Requires a matching text/icon observation in consecutive analyzed frames.
 * A missing frame resets the consecutive count; no long-lived stale detections.
 */
private class FrameDebouncer(private val requiredFrames: Int) {
    private data class Track(val rect: ScreenRect, val count: Int)
    private var previousIcons = mutableMapOf<String, MutableList<Track>>()
    private var previousTexts = mutableMapOf<String, MutableList<Track>>()

    init {
        require(requiredFrames >= 2)
    }

    fun accept(texts: List<ScreenText>, icons: List<ScreenIcon>): Boolean {
        val iconTracks = updateTracks(
            previousIcons,
            icons.map { it.label to it.bounds }
        )
        val textTracks = updateTracks(
            previousTexts,
            texts.map { normalize(it.text) to it.bounds }.filter { it.first.isNotEmpty() }
        )
        previousIcons = iconTracks
        previousTexts = textTracks
        val iconStable = iconTracks.values.flatten().any { it.count >= requiredFrames }
        val textStable = textTracks.values.flatten().any { it.count >= requiredFrames }
        return iconStable || textStable
    }

    private fun updateTracks(
        previous: Map<String, List<Track>>,
        current: List<Pair<String, ScreenRect>>
    ): MutableMap<String, MutableList<Track>> {
        val next = mutableMapOf<String, MutableList<Track>>()
        current.forEach { (key, rect) ->
            val old = previous[key].orEmpty()
            val match = old.maxByOrNull { it.rect.iou(rect) }
            val count = if (match != null && match.rect.iou(rect) >= 0.30f) match.count + 1 else 1
            next.getOrPut(key) { mutableListOf() }.add(Track(rect, count))
        }
        return next
    }

    fun reset() {
        previousIcons.clear()
        previousTexts.clear()
    }

    private fun normalize(value: String): String =
        value.lowercase().replace('ё', 'е').replace(Regex("\\s+"), " ").trim()
}
