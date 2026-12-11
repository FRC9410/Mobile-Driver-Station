package org.team9410.phoneds.protocol

import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertFalse
import org.junit.jupiter.api.Assertions.assertNull
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.Test
import java.time.Instant

class DisabledLinkTest {
    private fun packet(eStop: Boolean = false, date: Boolean = false, joystick: JoystickState? = null) =
        DisabledLink.packet(3, eStop, joystick, date, Instant.EPOCH, "UTC")

    @Test
    fun neverEnabled() {
        for (eStop in listOf(false, true)) for (date in listOf(false, true)) {
            val p = packet(eStop, date, JoystickState.fromXbox(XboxInput.Neutral))
            assertFalse(p.enabled)
            assertEquals(0, p.controlByte and ControlBits.ENABLED)
            assertFalse(SimStyleDecoder.read(p.encode()).enabled)
        }
    }

    @Test
    fun eStopPassesThrough() {
        assertTrue(SimStyleDecoder.read(packet(eStop = true).encode()).eStop)
        assertFalse(SimStyleDecoder.read(packet(eStop = false).encode()).eStop)
    }

    @Test
    fun joystickGoesInSlotZero() {
        val stick = JoystickState(axes = listOf(0.5f))
        val view = SimStyleDecoder.read(packet(joystick = stick).encode())
        assertEquals(0.5f, view.joysticks[0]!!.axes[0], 0.01f)
        assertNull(view.joysticks[1])
    }

    @Test
    fun dateOnlyWhenAsked() {
        assertEquals(emptyList<Int>(), SimStyleDecoder.read(packet(date = false).encode()).otherTagIds)
        assertEquals(listOf(0x0f, 0x10), SimStyleDecoder.read(packet(date = true).encode()).otherTagIds)
    }
}
