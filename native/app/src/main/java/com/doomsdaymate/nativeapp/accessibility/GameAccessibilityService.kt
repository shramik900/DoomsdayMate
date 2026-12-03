package com.doomsdaymate.nativeapp.accessibility

import android.accessibilityservice.AccessibilityService
import android.accessibilityservice.GestureDescription
import android.content.Intent
import android.graphics.Path
import android.view.accessibility.AccessibilityEvent
import com.doomsdaymate.nativeapp.automation.SafeActionGate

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

    /**
     * The only public gesture entry point. Every future game tap must pass the
     * fail-closed policy with fresh caller-provided foreground/screen/action checks.
     * A blocked action reports false and never dispatches a gesture.
     */
    fun performSafeTap(
        x: Float,
        y: Float,
        action: SafeActionGate.ActionType,
        context: SafeActionGate.Context,
        onComplete: ((Boolean) -> Unit)? = null
    ) {
        // Do not trust a caller's foreground boolean/package: bind the proof to
        // the package most recently observed by this AccessibilityService.
        val metrics = resources.displayMetrics
        if (!SafeTapBounds.contains(x, y, metrics.widthPixels, metrics.heightPixels)) {
            onComplete?.invoke(false)
            return
        }
        val serviceVerifiedContext = context.copy(
            gameIsForeground = context.gameIsForeground &&
                lastForegroundPackage != null &&
                context.foregroundPackage == lastForegroundPackage
        )
        if (SafeActionGate.evaluate(action, serviceVerifiedContext) != SafeActionGate.Decision.Allow) {
            onComplete?.invoke(false)
            return
        }
        dispatchTap(x, y, onComplete)
    }

    private fun dispatchTap(x: Float, y: Float, onComplete: ((Boolean) -> Unit)? = null) {
        val path = Path().apply { moveTo(x, y) }
        val gesture = GestureDescription.Builder()
            .addStroke(GestureDescription.StrokeDescription(path, 0, 80))
            .build()
        val accepted = dispatchGesture(gesture, object : GestureResultCallback() {
            override fun onCompleted(gestureDescription: GestureDescription?) {
                onComplete?.invoke(true)
            }
            override fun onCancelled(gestureDescription: GestureDescription?) {
                onComplete?.invoke(false)
            }
        }, null)
        if (!accepted) onComplete?.invoke(false)
    }

    companion object {
        const val ACTION_FOREGROUND_APP = "com.doomsdaymate.nativeapp.FOREGROUND_APP"
        const val EXTRA_FOREGROUND_PACKAGE = "foreground_package"
        @Volatile var instance: GameAccessibilityService? = null
            private set
    }
}
