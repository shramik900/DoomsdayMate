package com.doomsdaymate.nativeapp.accessibility

/** Validates a tap point against the current display before dispatching a gesture. */
internal object SafeTapBounds {
    fun contains(x: Float, y: Float, width: Int, height: Int): Boolean {
        if (!x.isFinite() || !y.isFinite() || width <= 0 || height <= 0) return false
        return x >= 0f && y >= 0f && x < width.toFloat() && y < height.toFloat()
    }
}
