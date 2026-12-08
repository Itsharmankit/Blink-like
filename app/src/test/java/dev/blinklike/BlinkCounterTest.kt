package dev.blinklike

import org.junit.Assert.assertEquals
import org.junit.Test

class BlinkCounterTest {

    /** Feeds (eyesOpen, timeMs) readings and returns the times a double blink fired. */
    private fun fires(vararg readings: Pair<Float, Long>): List<Long> {
        val counter = BlinkCounter()
        return readings.filter { (open, t) -> counter.update(open, t) }.map { it.second }
    }

    @Test fun twoQuickBlinksFire() =
        assertEquals(listOf(400L), fires(1f to 0, 0f to 100, 1f to 200, 0f to 300, 1f to 400))

    @Test fun singleBlinkDoesNot() =
        assertEquals(emptyList<Long>(), fires(1f to 0, 0f to 100, 1f to 200, 1f to 2000))

    @Test fun blinksTooFarApartDoNot() =
        assertEquals(emptyList<Long>(), fires(0f to 0, 1f to 100, 0f to 1500, 1f to 1600))

    @Test fun longEyeClosureIsNotABlink() =
        assertEquals(emptyList<Long>(), fires(0f to 0, 1f to 900, 0f to 1000, 1f to 1100))

    @Test fun halfOpenReadingsAreIgnored() =
        assertEquals(listOf(500L), fires(0f to 0, 0.5f to 50, 1f to 100, 0f to 300, 1f to 500))
}
