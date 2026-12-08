package dev.blinklike

/**
 * Turns a stream of "how open are the eyes" readings (0 = shut, 1 = open) into double-blink events.
 * A blink is eyes shut for at most [maxClosedMs], then open again; two blinks within [windowMs] fire.
 */
class BlinkCounter(
    private val closedBelow: Float = 0.3f,
    private val openAbove: Float = 0.7f,
    private val maxClosedMs: Long = 500,
    private val windowMs: Long = 800,
) {
    private var closedAt = -1L
    private var lastBlinkAt = -1L

    /** Returns true when this reading completes a double blink. */
    @Synchronized // all callers (update and reset) run on the main thread today; cheap insurance if that changes
    fun update(eyesOpen: Float, nowMs: Long): Boolean {
        if (eyesOpen < closedBelow) {
            if (closedAt < 0) closedAt = nowMs
            return false
        }
        if (eyesOpen <= openAbove || closedAt < 0) return false

        val isBlink = nowMs - closedAt <= maxClosedMs // longer means eyes were deliberately closed, not a blink
        closedAt = -1
        if (!isBlink) return false
        if (lastBlinkAt >= 0 && nowMs - lastBlinkAt <= windowMs) {
            lastBlinkAt = -1
            return true
        }
        lastBlinkAt = nowMs
        return false
    }

    /** Forget partial blinks, e.g. when the face leaves the frame. */
    @Synchronized
    fun reset() {
        closedAt = -1
        lastBlinkAt = -1
    }
}
