package com.doomsdaymate.nativeapp.capture

import android.content.Context
import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Paint
import android.graphics.Rect

/**
 * Paints the helper's own overlay bounds out of the captured frame before
 * OCR and object detection. Bounds are stored in physical screen pixels.
 */
object OverlayMasker {
    private val paint = Paint().apply { color = android.graphics.Color.BLACK }

    fun apply(context: Context, frame: Bitmap) {
        val prefs = context.getSharedPreferences("doomsdaymate_overlay_mask", Context.MODE_PRIVATE)
        val canvas = Canvas(frame)
        listOf("bubble", "panel").forEach { key ->
            val left = prefs.getInt("${key}_left", -1)
            val top = prefs.getInt("${key}_top", -1)
            val right = prefs.getInt("${key}_right", -1)
            val bottom = prefs.getInt("${key}_bottom", -1)
            if (left >= 0 && top >= 0 && right > left && bottom > top) {
                val rect = Rect(
                    left.coerceIn(0, frame.width),
                    top.coerceIn(0, frame.height),
                    right.coerceIn(0, frame.width),
                    bottom.coerceIn(0, frame.height)
                )
                if (!rect.isEmpty) canvas.drawRect(rect, paint)
            }
        }
    }

    fun clear(context: Context) {
        context.getSharedPreferences("doomsdaymate_overlay_mask", Context.MODE_PRIVATE)
            .edit().clear().apply()
    }
}
