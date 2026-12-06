package com.doomsdaymate.nativeapp.vision

import android.graphics.Bitmap
import kotlin.math.max
import kotlin.math.min

/**
 * Finds neutral color regions in a game screenshot.
 *
 * A color cue is visual evidence only: red/yellow/white never identifies a
 * zombie type, danger level, button meaning, or permission to tap.
 */
object ColorCueDetector {
    enum class Kind(val label: String) {
        RED("Красная область"),
        YELLOW("Жёлтая область"),
        WHITE("Белая область"),
        BLUE("Синяя область"),
        GREEN("Зелёная область"),
        PURPLE("Фиолетовая область"),
        ORANGE("Оранжевая область")
    }

    data class Candidate(
        val kind: Kind,
        val left: Int,
        val top: Int,
        val right: Int,
        val bottom: Int,
        val confidence: Float,
        val sampledPixels: Int
    ) {
        val centerX: Int get() = (left + right) / 2
        val centerY: Int get() = (top + bottom) / 2
    }

    private const val SAMPLE_STEP = 6
    private const val MIN_SAMPLES = 4
    private const val MAX_BOX_SCREEN_RATIO = 0.18
    private const val MIN_FILL_RATIO = 0.38f

    /** Returns one neutral color family for an ARGB pixel, or null for none. */
    fun classifyPixel(color: Int): Kind? {
        val red = (color shr 16) and 0xff
        val green = (color shr 8) and 0xff
        val blue = color and 0xff

        return when {
            red >= 222 && green >= 222 && blue >= 222 &&
                max(red, max(green, blue)) - min(red, min(green, blue)) <= 24 -> Kind.WHITE
            // Purple is checked before blue/red because it contains strong red and blue channels.
            red >= 105 && blue >= 125 && red > green * 1.18 && blue > green * 1.18 -> Kind.PURPLE
            // Orange is checked before red to prevent warm orange markers being swallowed by RED.
            red >= 165 && green >= 75 && red > green * 1.24 && green > blue * 1.18 -> Kind.ORANGE
            // Require a saturated blue, not muted slate/steel UI backgrounds.
            blue >= 155 && blue > red * 1.55 && blue > green * 1.22 -> Kind.BLUE
            green >= 105 && green > red * 1.16 && green > blue * 1.08 -> Kind.GREEN
            red >= 145 && red > green * 1.45 && red > blue * 1.35 -> Kind.RED
            // Require a distinctly bright yellow rather than muted brown/gray UI pixels.
            red >= 155 && green >= 150 && blue <= 100 &&
                red > blue * 1.30 && green > blue * 1.20 -> Kind.YELLOW
            else -> null
        }
    }

    /**
     * Samples the frame, groups adjacent pixels by neutral color family and
     * returns bounded regions. Large background areas are intentionally
     * discarded. Coordinates are in the original bitmap's pixel space.
     */
    fun detect(bitmap: Bitmap, maxCandidates: Int = 18): List<Candidate> {
        if (bitmap.isRecycled || bitmap.width <= 0 || bitmap.height <= 0 ||
            maxCandidates !in 1..100
        ) return emptyList()

        val columns = (bitmap.width + SAMPLE_STEP - 1) / SAMPLE_STEP
        val rows = (bitmap.height + SAMPLE_STEP - 1) / SAMPLE_STEP
        val total = columns * rows
        if (total <= 0) return emptyList()

        val labels = arrayOfNulls<Kind>(total)
        for (gy in 0 until rows) {
            val y = min(gy * SAMPLE_STEP + SAMPLE_STEP / 2, bitmap.height - 1)
            for (gx in 0 until columns) {
                val x = min(gx * SAMPLE_STEP + SAMPLE_STEP / 2, bitmap.width - 1)
                labels[gy * columns + gx] = classifyPixel(bitmap.getPixel(x, y))
            }
        }

        val visited = BooleanArray(total)
        val found = mutableListOf<Candidate>()
        val queue = IntArray(total)
        val maxBoxSamples = (total * MAX_BOX_SCREEN_RATIO).toInt().coerceAtLeast(MIN_SAMPLES)

        for (index in 0 until total) {
            val kind = labels[index] ?: continue
            if (visited[index]) continue

            var head = 0
            var tail = 0
            queue[tail++] = index
            visited[index] = true
            var count = 0
            var minX = columns
            var minY = rows
            var maxX = -1
            var maxY = -1

            while (head < tail) {
                val current = queue[head++]
                val x = current % columns
                val y = current / columns
                count++
                minX = min(minX, x)
                minY = min(minY, y)
                maxX = max(maxX, x)
                maxY = max(maxY, y)

                for (dy in -1..1) for (dx in -1..1) {
                    if (dx == 0 && dy == 0) continue
                    val nx = x + dx
                    val ny = y + dy
                    if (nx !in 0 until columns || ny !in 0 until rows) continue
                    val next = ny * columns + nx
                    if (!visited[next] && labels[next] == kind) {
                        visited[next] = true
                        queue[tail++] = next
                    }
                }
            }

            val boxWidth = maxX - minX + 1
            val boxHeight = maxY - minY + 1
            val boxArea = boxWidth * boxHeight
            if (count < MIN_SAMPLES || boxArea > maxBoxSamples || boxArea <= 0) continue
            val fill = count.toFloat() / boxArea
            if (fill < MIN_FILL_RATIO) continue

            val left = (minX * SAMPLE_STEP).coerceAtLeast(0)
            val top = (minY * SAMPLE_STEP).coerceAtLeast(0)
            val right = min((maxX + 1) * SAMPLE_STEP, bitmap.width)
            val bottom = min((maxY + 1) * SAMPLE_STEP, bitmap.height)
            found += Candidate(kind, left, top, right, bottom, fill.coerceIn(0f, 1f), count)
        }

        return found.sortedWith(
            compareByDescending<Candidate> { it.sampledPixels }
                .thenBy { it.top }
                .thenBy { it.left }
        ).take(maxCandidates)
    }
}
