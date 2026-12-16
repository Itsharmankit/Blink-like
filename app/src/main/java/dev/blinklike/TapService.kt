package dev.blinklike

import android.accessibilityservice.AccessibilityService
import android.accessibilityservice.GestureDescription
import android.content.Intent
import android.graphics.Path
import android.view.accessibility.AccessibilityEvent

/** Accessibility service: performs Instagram's own double-tap-to-like at the screen center. */
class TapService : AccessibilityService() {

    override fun onServiceConnected() {
        instance = this
    }

    override fun onUnbind(intent: Intent?): Boolean {
        instance = null
        return super.onUnbind(intent)
    }

    override fun onAccessibilityEvent(event: AccessibilityEvent?) = Unit

    override fun onInterrupt() = Unit

    fun isInstagramInFront(): Boolean = rootInActiveWindow?.packageName?.toString() == INSTAGRAM

    /** Double-taps the screen center, only if Instagram is the app in front. Double-tap never unlikes. */
    fun likeIfInstagram(): Boolean {
        if (!isInstagramInFront()) return false
        val metrics = resources.displayMetrics
        val x = metrics.widthPixels / 2f
        val y = metrics.heightPixels / 2f
        fun tap(startMs: Long) =
            GestureDescription.StrokeDescription(Path().apply { moveTo(x, y) }, startMs, 40)
        return dispatchGesture(
            GestureDescription.Builder().addStroke(tap(0)).addStroke(tap(120)).build(),
            null,
            null,
        )
    }

    /** Swipes up to the next post or Reel, only if Instagram is the app in front. */
    fun nextIfInstagram(): Boolean {
        if (!isInstagramInFront()) return false
        val metrics = resources.displayMetrics
        val x = metrics.widthPixels / 2f
        val path = Path().apply {
            moveTo(x, metrics.heightPixels * 0.75f)
            lineTo(x, metrics.heightPixels * 0.25f)
        }
        return dispatchGesture(
            GestureDescription.Builder().addStroke(GestureDescription.StrokeDescription(path, 0, 200)).build(),
            null,
            null,
        )
    }

    companion object {
        const val INSTAGRAM = "com.instagram.android"

        @Volatile
        var instance: TapService? = null
            private set
    }
}
