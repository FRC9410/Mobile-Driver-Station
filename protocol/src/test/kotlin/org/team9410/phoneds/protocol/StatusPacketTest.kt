package org.team9410.phoneds.protocol

import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertFalse
import org.junit.jupiter.api.Assertions.assertNotNull
import org.junit.jupiter.api.Assertions.assertNull
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.Test
import kotlin.random.Random

class StatusPacketTest {
    private fun bytes(vararg v: Int) = ByteArray(v.size) { v[it].toByte() }

    // What WPILib's sim replies: echo of our control byte, 0x20 when robot code runs, 12.0 V,
    // then one 10-byte rumble tag (id 0x01) per joystick slot.
    private fun simReply(seq: Int, control: Int, codeRunning: Boolean): ByteArray {
        val header = bytes(seq shr 8, seq and 0xff, 0x01, control, if (codeRunning) 0x20 else 0x00, 12, 0, 0)
        val rumble = bytes(0x09, 0x01, 0, 0, 0, 0, 0, 0, 0, 0)
        return header + (1..6).fold(ByteArray(0)) { acc, _ -> acc + rumble }
    }

    @Test
    fun decodesSimReply() {
        val s = StatusPacket.decode(simReply(0x0102, control = 0x04, codeRunning = true))!!
        assertEquals(0x0102, s.sequence)
        assertEquals(1, s.commVersion)
        assertTrue(s.enabled)
        assertFalse(s.eStopped)
        assertEquals(RobotMode.Teleop, s.mode)
        assertTrue(s.robotCodeRunning)
        assertEquals(12f, s.batteryVolts)
        assertFalse(s.dateRequested)
    }

    @Test
    fun statusBits() {
        val s = StatusPacket.decode(bytes(0, 0, 1, 0x80 or 0x10 or 0x08 or 0x02, 0x10, 0, 0, 0))!!
        assertTrue(s.eStopped)
        assertTrue(s.brownout)
        assertTrue(s.codeInitializing)
        assertFalse(s.enabled)
        assertEquals(RobotMode.Autonomous, s.mode)
        assertTrue(s.isRoboRio)
        assertFalse(s.robotCodeRunning)
    }

    @Test
    fun battery() {
        assertEquals(12.5f, StatusPacket.decode(bytes(0, 0, 1, 0, 0, 12, 128, 0))!!.batteryVolts)
        assertEquals(0f, StatusPacket.decode(bytes(0, 0, 1, 0, 0, 0, 0, 0))!!.batteryVolts)
        assertEquals(255f + 255f / 256f, StatusPacket.decode(bytes(0, 0, 1, 0, 0, 255, 255, 0))!!.batteryVolts)
    }

    @Test
    fun dateRequest() {
        assertTrue(StatusPacket.decode(bytes(0, 0, 1, 0, 0, 0, 0, 1))!!.dateRequested)
    }

    @Test
    fun tooShortIsNull() {
        for (n in 0 until StatusPacket.HEADER_SIZE) assertNull(StatusPacket.decode(ByteArray(n)))
        assertNull(StatusPacket.decode(ByteArray(20), length = 7))
        assertNull(StatusPacket.decode(ByteArray(4), length = 8))
    }

    @Test
    fun usesOnlyTheGivenLength() {
        // A reused receive buffer can hold leftovers past the real packet length
        val buffer = simReply(5, 0x04, true) + ByteArray(100) { 0x7f }
        assertEquals(5, StatusPacket.decode(buffer, length = 68)!!.sequence)
    }

    @Test
    fun fuzzNeverThrows() {
        val rnd = Random(9410)
        repeat(10_000) {
            val data = ByteArray(rnd.nextInt(0, 200)).also(rnd::nextBytes)
            val length = rnd.nextInt(-5, data.size + 5)
            val result = runCatching { StatusPacket.decode(data, length) }
            assertTrue(result.isSuccess, "threw for size ${data.size}, length $length")
            if (length in StatusPacket.HEADER_SIZE..data.size) assertNotNull(result.getOrNull())
        }
    }
}
