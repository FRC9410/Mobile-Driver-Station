package org.team9410.phoneds.protocol

import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertFalse
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.Test

class ComboHoldTest {
    private val ms = 1_000_000L
    private val hold = ComboHold.ESTOP_HOLD_NANOS

    @Test
    fun holdTimeIsUnderStopPathLimit() = assertTrue(hold <= 500 * ms)

    @Test
    fun firesAfterFullHold() {
        val combo = ComboHold(hold)
        assertFalse(combo.update(true, 0))
        assertFalse(combo.update(true, 299 * ms))
        assertTrue(combo.update(true, 300 * ms))
    }

    @Test
    fun firesOnlyOncePerHold() {
        val combo = ComboHold(hold)
        combo.update(true, 0)
        assertTrue(combo.update(true, 301 * ms))
        assertFalse(combo.update(true, 400 * ms))
        assertFalse(combo.update(true, 5_000 * ms))
    }

    @Test
    fun releasingEarlyCancels() {
        val combo = ComboHold(hold)
        combo.update(true, 0)
        assertFalse(combo.update(false, 200 * ms))
        // Pressed again: the timer starts over
        assertFalse(combo.update(true, 250 * ms))
        assertFalse(combo.update(true, 500 * ms))
        assertTrue(combo.update(true, 550 * ms))
    }

    @Test
    fun firesAgainAfterReleaseAndNewHold() {
        val combo = ComboHold(hold)
        combo.update(true, 0)
        assertTrue(combo.update(true, 300 * ms))
        combo.update(false, 350 * ms)
        combo.update(true, 400 * ms)
        assertTrue(combo.update(true, 700 * ms))
    }

    @Test
    fun remainingTime() {
        val combo = ComboHold(hold)
        assertEquals(null, combo.remainingNanos(0))
        combo.update(true, 0)
        assertEquals(300 * ms, combo.remainingNanos(0))
        assertEquals(100 * ms, combo.remainingNanos(200 * ms))
        assertEquals(0L, combo.remainingNanos(400 * ms))
        combo.update(true, 400 * ms)
        assertEquals(null, combo.remainingNanos(400 * ms))
        combo.update(false, 450 * ms)
        assertEquals(null, combo.remainingNanos(450 * ms))
    }

    @Test
    fun neverFiresWhenNotHeld() {
        val combo = ComboHold(hold)
        assertFalse(combo.update(false, 0))
        assertFalse(combo.update(false, 10_000 * ms))
    }
}
