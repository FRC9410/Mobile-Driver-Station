package org.team9410.phoneds.protocol

import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertNotEquals
import org.junit.jupiter.api.Test

class HeartbeatTest {
    // What the robot reads back for each heartbeat
    private fun Heartbeat.wire(): Byte = Axis.toByte(next().axes.single())

    @Test
    fun everyPacketChangesTheByte() {
        val h = Heartbeat()
        var last = h.wire()
        repeat(1000) {
            val now = h.wire()
            assertNotEquals(last, now, "packet $it")
            last = now
        }
    }

    @Test
    fun wrapsFromMaxToMin() {
        val h = Heartbeat()
        val values = List(202) { h.next().axes.single() }
        assertEquals(-1f, values[0])
        assertEquals(1f, values[200])
        assertEquals(-1f, values[201])
    }

    @Test
    fun staysInRange() {
        val h = Heartbeat()
        repeat(500) { assert(h.next().axes.single() in -1f..1f) }
    }
}
