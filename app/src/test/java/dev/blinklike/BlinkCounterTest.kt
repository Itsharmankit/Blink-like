package dev.blinklike

import dev.blinklike.BlinkCounter.Event.DOUBLE
import dev.blinklike.BlinkCounter.Event.SINGLE
import org.junit.Assert.assertEquals
import org.junit.Test

class BlinkCounterTest {

    /** Feeds (eyesOpen, timeMs) readings and returns each event with the time it fired. */
    private fun fires(vararg readings: Pair<Float, Long>): List<Pair<BlinkCounter.Event, Long>> {
        val counter = BlinkCounter()
        return readings.mapNotNull { (open, t) -> counter.update(open, t)?.let { it to t } }
    }

    @Test fun twoQuickBlinksAreADouble() =
        assertEquals(listOf(DOUBLE to 400L), fires(1f to 0, 0f to 100, 1f to 200, 0f to 300, 1f to 400, 1f to 2000))

    @Test fun oneBlinkIsASingleAfterTheWindow() =
        assertEquals(listOf(SINGLE to 700L), fires(1f to 0, 0f to 100, 1f to 200, 1f to 500, 1f to 700))

    @Test fun blinksTooFarApartAreTwoSingles() =
        assertEquals(
            listOf(SINGLE to 1500L, SINGLE to 2500L),
            fires(0f to 0, 1f to 100, 0f to 1500, 1f to 1600, 1f to 2500),
        )

    @Test fun longEyeClosureIsNotABlink() =
        assertEquals(emptyList<Any>(), fires(0f to 0, 1f to 900, 1f to 3000))

    @Test fun halfOpenReadingsAreIgnored() =
        assertEquals(listOf(DOUBLE to 500L), fires(0f to 0, 0.5f to 50, 1f to 100, 0f to 300, 1f to 500))

    @Test fun resetDropsAPendingSingle() {
        val counter = BlinkCounter()
        counter.update(0f, 0); counter.update(1f, 100)
        counter.reset()
        assertEquals(null, counter.update(1f, 2000))
    }
}
