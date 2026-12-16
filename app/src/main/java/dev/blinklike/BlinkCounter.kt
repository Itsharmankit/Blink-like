package dev.blinklike

/**
 * Turns a stream of "how open are the eyes" readings (0 = shut, 1 = open) into blink events.
 * A blink is eyes shut for at most [maxClosedMs], then open again. Two blinks within [windowMs] are a
 * DOUBLE; one blink with no second within [windowMs] is a SINGLE, reported once that window has passed.
 */
class BlinkCounter(
    private val closedBelow: Float = 0.3f,
    private val openAbove: Float = 0.7f,
    private val maxClosedMs: Long = 500,
    private val windowMs: Long = 400, // also how long a single blink waits to scroll; shorter breaks double blinks
) {
    enum class Event { SINGLE, DOUBLE }

    private var closedAt = -1L
    private var lastBlinkAt = -1L

    /** Returns the event this reading completes, or null. */
    @Synchronized // all callers (update and reset) run on the main thread today; cheap insurance if that changes
    fun update(eyesOpen: Float, nowMs: Long): Event? {
        // waiting out the window first, so the first blink of a double never fires a SINGLE
        val single = if (lastBlinkAt >= 0 && nowMs - lastBlinkAt > windowMs) Event.SINGLE else null
        if (single != null) lastBlinkAt = -1

        if (eyesOpen < closedBelow) {
            if (closedAt < 0) closedAt = nowMs
            return single
        }
        if (eyesOpen <= openAbove || closedAt < 0) return single

        val isBlink = nowMs - closedAt <= maxClosedMs // longer means eyes were deliberately closed, not a blink
        closedAt = -1
        if (!isBlink) return single
        if (lastBlinkAt >= 0) {
            lastBlinkAt = -1
            return Event.DOUBLE
        }
        lastBlinkAt = nowMs
        return single
    }

    /** Forget partial blinks, e.g. when the face leaves the frame. */
    @Synchronized
    fun reset() {
        closedAt = -1
        lastBlinkAt = -1
    }
}
