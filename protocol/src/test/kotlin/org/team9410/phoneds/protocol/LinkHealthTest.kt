package org.team9410.phoneds.protocol

import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertFalse
import org.junit.jupiter.api.Assertions.assertNull
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.Test

class LinkHealthTest {
    private val ms = 1_000_000L

    private fun reply(code: Boolean = true, volts: Int = 12) = StatusPacket.decode(
        byteArrayOf(0, 1, 1, 0, if (code) 0x20 else 0, volts.toByte(), 0, 0),
    )!!

    @Test
    fun startsDisconnected() {
        val s = LinkHealth().snapshot(0)
        assertFalse(s.connected)
        assertFalse(s.connectionLost)
        assertNull(s.batteryVolts)
    }

    @Test
    fun replyConnects() {
        val h = LinkHealth()
        h.onReply(reply(volts = 11), 1000 * ms)
        val s = h.snapshot(1010 * ms)
        assertTrue(s.connected)
        assertTrue(s.robotCodeRunning)
        assertEquals(11f, s.batteryVolts)
    }

    @Test
    fun timesOutAfterHalfASecond() {
        val h = LinkHealth()
        h.onReply(reply(), 1000 * ms)
        assertTrue(h.snapshot(1500 * ms).connected)
        val lost = h.snapshot(1501 * ms)
        assertFalse(lost.connected)
        assertTrue(lost.connectionLost)
        assertFalse(lost.robotCodeRunning)
        assertNull(lost.batteryVolts)
    }

    @Test
    fun reconnects() {
        val h = LinkHealth()
        h.onReply(reply(), 0)
        assertTrue(h.snapshot(2000 * ms).connectionLost)
        h.onReply(reply(), 2000 * ms)
        val s = h.snapshot(2001 * ms)
        assertTrue(s.connected)
        assertFalse(s.connectionLost)
    }

    @Test
    fun resetForgetsTheRobot() {
        val h = LinkHealth()
        h.onReply(reply(), 0)
        h.reset()
        val s = h.snapshot(1 * ms)
        assertFalse(s.connected)
        assertFalse(s.connectionLost)
    }
}
