package com.doomsdaymate.nativeapp.accessibility

import android.accessibilityservice.AccessibilityService
import android.accessibilityservice.GestureDescription
import android.content.Intent
import android.graphics.Path
import android.view.accessibility.AccessibilityEvent

class GameAccessibilityService : AccessibilityService() {
    private var lastForegroundPackage: String? = null
    override fun onAccessibilityEvent(event: AccessibilityEvent?) {
        val packageName = event?.packageName?.toString()?.takeIf { it.isNotBlank() } ?: return
        if (packageName == lastForegroundPackage) return
        lastForegroundPackage = packageName
        sendBroadcast(
            Intent(ACTION_FOREGROUND_APP)
                .setPackage(this.packageName)
                .putExtra(EXTRA_FOREGROUND_PACKAGE, packageName)
        )
    }
    override fun onInterrupt() = Unit

    override fun onServiceConnected() {
        super.onServiceConnected()
        instance = this
    }

    override fun onDestroy() {
        if (instance === this) instance = null
        super.onDestroy()
    }

    fun tap(x: Float, y: Float, onComplete: ((Boolean) -> Unit)? = null) {
        val path = Path().apply { moveTo(x, y) }
        val gesture = GestureDescription.Builder()
            .addStroke(GestureDescription.StrokeDescription(path, 0, 80))
            .build()
        dispatchGesture(gesture, object : GestureResultCallback() {
            override fun onCompleted(gestureDescription: GestureDescription?) {
                onComplete?.invoke(true)
            }
            override fun onCancelled(gestureDescription: GestureDescription?) {
                onComplete?.invoke(false)
            }
        }, null)
    }

    companion object {
        const val ACTION_FOREGROUND_APP = "com.doomsdaymate.nativeapp.FOREGROUND_APP"
        const val EXTRA_FOREGROUND_PACKAGE = "foreground_package"
        @Volatile var instance: GameAccessibilityService? = null
            private set
    }
}
