package org.team9410.phoneds.protocol

import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertNotEquals
import org.junit.jupiter.api.Test

class HeartbeatTest {
    // What the robot reads back for each heartbeat
    private fun Heartbeat.wire(): Byte = Axis.toByte(next(false).axes.single())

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
        val values = List(202) { h.next(false).axes.single() }
        assertEquals(-1f, values[0])
        assertEquals(1f, values[200])
        assertEquals(-1f, values[201])
    }

    @Test
    fun staysInRange() {
        val h = Heartbeat()
        repeat(500) { assert(h.next(false).axes.single() in -1f..1f) }
    }

    @Test
    fun buttonOneSaysControllerMode() {
        val h = Heartbeat()
        assertEquals(listOf(true), h.next(true).buttons)
        assertEquals(listOf(false), h.next(false).buttons)
        val view = SimStyleDecoder.read(
            LinkPacket.build(0, SafetyCommand(false, false), null, h.next(true), false, java.time.Instant.EPOCH, "UTC").encode(),
        )
        assertEquals(listOf(true), view.joysticks[Heartbeat.SLOT]!!.buttons)
    }
}
