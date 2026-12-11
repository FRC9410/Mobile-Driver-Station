package org.team9410.phoneds.protocol

import org.junit.jupiter.api.Assertions.assertArrayEquals
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertFalse
import org.junit.jupiter.api.Assertions.assertNull
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.Test
import org.junit.jupiter.api.assertThrows
import java.time.Instant

class ControlPacketTest {
    private fun bytes(vararg v: Int) = ByteArray(v.size) { v[it].toByte() }

    // 6 empty joystick tags: [01 0c] x 6
    private val emptySlots = IntArray(12) { if (it % 2 == 0) 0x01 else 0x0c }

    @Test
    fun disabledHeaderBytes() {
        val p = ControlPacket(sequence = 0x1234, eStop = false, enabled = false).encode()
        assertArrayEquals(bytes(0x12, 0x34, 0x01, 0x00, 0x10, 0x00, *emptySlots), p)
    }

    @Test
    fun controlByte() {
        assertEquals(0x00, ControlPacket(0, eStop = false, enabled = false).controlByte)
        assertEquals(0x04, ControlPacket(0, eStop = false, enabled = true).controlByte)
        assertEquals(0x80, ControlPacket(0, eStop = true, enabled = false).controlByte)
        assertEquals(0x84, ControlPacket(0, eStop = true, enabled = true).controlByte)
        assertEquals(0x01, ControlPacket(0, eStop = false, enabled = false, mode = RobotMode.Test).controlByte)
        assertEquals(0x06, ControlPacket(0, eStop = false, enabled = true, mode = RobotMode.Autonomous).controlByte)
    }

    @Test
    fun fmsBitIsNeverSet() {
        for (eStop in listOf(false, true)) for (enabled in listOf(false, true)) for (mode in RobotMode.entries) {
            val c = ControlPacket(0, eStop, enabled, mode).controlByte
            assertEquals(0, c and ControlBits.FMS_ATTACHED)
        }
    }

    @Test
    fun requestByte() {
        assertEquals(0x10, ControlPacket(0, false, false).requestByte)
        assertEquals(0x18, ControlPacket(0, false, false, rebootRoboRio = true).requestByte)
        assertEquals(0x14, ControlPacket(0, false, false, restartCode = true).requestByte)
    }

    @Test
    fun allianceByte() {
        AllianceStation.entries.forEachIndexed { i, station ->
            assertEquals(i, ControlPacket(0, false, false, alliance = station).encode()[5].toInt())
        }
    }

    @Test
    fun simSeesEnableAndEStop() {
        val view = SimStyleDecoder.read(ControlPacket(7, eStop = true, enabled = true).encode())
        assertEquals(7, view.sequence)
        assertTrue(view.eStop)
        assertTrue(view.enabled)
        assertFalse(view.test)
        assertFalse(view.autonomous)
        assertTrue(view.dsAttached)
        val disabled = SimStyleDecoder.read(ControlPacket(8, eStop = false, enabled = false).encode())
        assertFalse(disabled.enabled)
        assertFalse(disabled.eStop)
    }

    @Test
    fun joystickTagExactBytes() {
        val state = JoystickState(
            axes = listOf(0f, -1f, 1f, 0.5f),
            buttons = List(10) { it == 0 || it == 9 }, // buttons 1 and 10
            povs = listOf(90),
        )
        // data: 04 | 00 80 7F 40 | 0A | 02 01 | 01 | 00 5A  -> 11 bytes, size 12 (id + data)
        val expected = bytes(0x0c, 0x0c, 0x04, 0x00, 0x80, 0x7f, 0x40, 0x0a, 0x02, 0x01, 0x01, 0x00, 0x5a)
        assertArrayEquals(expected, Tags.joystick(state))
    }

    @Test
    fun povNotPressedIsMinusOne() {
        assertArrayEquals(bytes(0x06, 0x0c, 0x00, 0x00, 0x01, 0xff, 0xff), Tags.joystick(JoystickState(povs = listOf(-1))))
    }

    @Test
    fun emptySlotsAreEmptyTags() {
        val view = SimStyleDecoder.read(ControlPacket(0, false, false, joysticks = listOf(JoystickState(), null)).encode())
        assertEquals(JoystickState(), view.joysticks[0])
        (1 until DsProtocol.MAX_JOYSTICKS).forEach { assertNull(view.joysticks[it]) }
    }

    @Test
    fun alwaysSendsSixSlots() {
        val p = ControlPacket(0, false, false, joysticks = listOf(JoystickState(axes = listOf(0.2f)))).encode()
        var count = 0
        var pos = 6
        while (pos < p.size) {
            if (p[pos + 1].toInt() == 0x0c) count++
            pos += (p[pos].toInt() and 0xFF) + 1
        }
        assertEquals(6, count)
    }

    @Test
    fun buttonRoundTrips() {
        for (n in listOf(0, 1, 8, 9, 16, 32)) {
            // Every pattern bit by bit, plus all pressed
            val patterns = (0 until n).map { pressed -> List(n) { it == pressed } } + listOf(List(n) { true })
            for (buttons in patterns) {
                val sent = JoystickState(buttons = buttons)
                val read = SimStyleDecoder.read(ControlPacket(0, false, false, joysticks = listOf(sent)).encode()).joysticks[0]
                assertEquals(buttons, read?.buttons, "n=$n")
            }
        }
    }

    @Test
    fun buttonOneIsLowBitOfLastByte() {
        assertArrayEquals(bytes(0x00, 0x01), Tags.buttonBytes(List(9) { it == 0 }))
        assertArrayEquals(bytes(0x01, 0x00), Tags.buttonBytes(List(9) { it == 8 }))
        assertArrayEquals(bytes(0x80, 0x00, 0x00, 0x00), Tags.buttonBytes(List(32) { it == 31 }))
    }

    @Test
    fun xboxInputReachesTheRightIndexes() {
        val input = XboxInput(
            leftX = 1f, leftY = -1f, rightX = -0.5f, rightY = 0.5f, leftTrigger = 1f, rightTrigger = 0f,
            buttons = setOf(XboxButton.A, XboxButton.Start), pov = 270,
        )
        val sent = JoystickState.fromXbox(input)
        val read = SimStyleDecoder.read(ControlPacket(0, false, false, joysticks = listOf(sent)).encode()).joysticks[0]!!
        assertEquals(1f, read.axes[XboxAxis.LEFT_X], 0.01f)
        assertEquals(-1f, read.axes[XboxAxis.LEFT_Y], 0.01f)
        assertEquals(1f, read.axes[XboxAxis.LEFT_TRIGGER], 0.01f)
        assertEquals(0f, read.axes[XboxAxis.RIGHT_TRIGGER], 0.01f)
        assertEquals(-0.5f, read.axes[XboxAxis.RIGHT_X], 0.01f)
        assertEquals(0.5f, read.axes[XboxAxis.RIGHT_Y], 0.01f)
        assertTrue(read.buttons[XboxButton.A.wpilibIndex - 1])
        assertTrue(read.buttons[XboxButton.Start.wpilibIndex - 1])
        assertEquals(2, read.buttons.count { it })
        assertEquals(listOf(270), read.povs)
    }

    @Test
    fun neutralXboxIsAllZero() {
        val read = SimStyleDecoder.read(
            ControlPacket(0, false, false, joysticks = listOf(JoystickState.fromXbox(XboxInput.Neutral))).encode(),
        ).joysticks[0]!!
        assertTrue(read.axes.all { it == 0f })
        assertTrue(read.buttons.none { it })
        assertEquals(listOf(-1), read.povs)
    }

    @Test
    fun dateTag() {
        // 2026-12-11 15:04:05.123456 UTC
        val t = Instant.parse("2026-12-11T15:04:05.123456Z")
        val micros = 123456
        val expected = bytes(
            0x0b, 0x0f,
            micros shr 24 and 0xff, micros shr 16 and 0xff, micros shr 8 and 0xff, micros and 0xff,
            5, 4, 15, 11, 11, 126,
        )
        assertArrayEquals(expected, Tags.date(t))
    }

    @Test
    fun dateAndTimeZoneComeAfterJoysticks() {
        val p = ControlPacket(0, false, false, dateTime = Instant.EPOCH, timeZone = "UTC").encode()
        val view = SimStyleDecoder.read(p)
        assertEquals(listOf(0x0f, 0x10), view.otherTagIds)
        assertArrayEquals(bytes(0x04, 0x10, 'U'.code, 'T'.code, 'C'.code), p.copyOfRange(p.size - 5, p.size))
    }

    @Test
    fun limits() {
        assertThrows<IllegalArgumentException> { JoystickState(axes = List(13) { 0f }) }
        assertThrows<IllegalArgumentException> { JoystickState(buttons = List(33) { false }) }
        assertThrows<IllegalArgumentException> { JoystickState(povs = List(13) { -1 }) }
        assertThrows<IllegalArgumentException> { ControlPacket(0, false, false, joysticks = List(7) { null }) }
    }

    @Test
    fun biggestPacketStillFits() {
        val full = JoystickState(List(12) { 1f }, List(32) { true }, List(12) { 0 })
        val p = ControlPacket(0, false, false, joysticks = List(6) { full }).encode()
        assertEquals(List(6) { full.copy(axes = List(12) { 1f }) }, SimStyleDecoder.read(p).joysticks)
    }
}
