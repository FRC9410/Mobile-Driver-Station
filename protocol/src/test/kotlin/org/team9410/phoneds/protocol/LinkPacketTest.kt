package org.team9410.phoneds.protocol

import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertFalse
import org.junit.jupiter.api.Assertions.assertNull
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.Test
import java.time.Instant

class LinkPacketTest {
    private fun packet(
        enabled: Boolean = false,
        eStop: Boolean = false,
        date: Boolean = false,
        joystick: JoystickState? = null,
        restart: RestartKind? = null,
    ) = LinkPacket.build(3, SafetyCommand(enabled, eStop), joystick, JoystickState(axes = listOf(0.3f)), date, Instant.EPOCH, "UTC", restart)

    @Test
    fun followsTheCommand() {
        assertFalse(SimStyleDecoder.read(packet(enabled = false).encode()).enabled)
        assertTrue(SimStyleDecoder.read(packet(enabled = true).encode()).enabled)
        assertTrue(SimStyleDecoder.read(packet(eStop = true).encode()).eStop)
    }

    @Test
    fun eStopNeverSendsEnabled() {
        val view = SimStyleDecoder.read(packet(enabled = true, eStop = true).encode())
        assertTrue(view.eStop)
        assertFalse(view.enabled)
    }

    @Test
    fun joystickGoesInSlotZero() {
        val view = SimStyleDecoder.read(packet(joystick = JoystickState(axes = listOf(0.5f))).encode())
        assertEquals(0.5f, view.joysticks[0]!!.axes[0], 0.01f)
        assertEquals(0.3f, view.joysticks[Heartbeat.SLOT]!!.axes[0], 0.01f)
        assertNull(view.joysticks[2])
    }

    @Test
    fun dateOnlyWhenAsked() {
        assertEquals(emptyList<Int>(), SimStyleDecoder.read(packet(date = false).encode()).otherTagIds)
        assertEquals(listOf(0x0f, 0x10), SimStyleDecoder.read(packet(date = true).encode()).otherTagIds)
    }

    @Test
    fun restartRequestsOnlyWhenNotEnabled() {
        assertFalse(packet().rebootRoboRio)
        assertFalse(packet().restartCode)
        assertTrue(packet(restart = RestartKind.RebootRoboRio).rebootRoboRio)
        assertFalse(packet(restart = RestartKind.RebootRoboRio).restartCode)
        assertTrue(packet(restart = RestartKind.RestartCode).restartCode)
        assertFalse(packet(restart = RestartKind.RestartCode).rebootRoboRio)
        assertTrue(packet(eStop = true, restart = RestartKind.RebootRoboRio).rebootRoboRio)
        assertFalse(packet(enabled = true, restart = RestartKind.RebootRoboRio).rebootRoboRio)
        assertFalse(packet(enabled = true, restart = RestartKind.RestartCode).restartCode)
    }

    @Test
    fun sendsTheChosenAlliance() {
        val red = LinkPacket.build(0, SafetyCommand(false, false), null, null, false, Instant.EPOCH, "UTC")
        assertEquals(AllianceStation.Red1.wire, SimStyleDecoder.read(red.encode()).allianceWire)
        val blue = LinkPacket.build(0, SafetyCommand(false, false), null, null, false, Instant.EPOCH, "UTC", alliance = AllianceStation.Blue2)
        assertEquals(AllianceStation.Blue2.wire, SimStyleDecoder.read(blue.encode()).allianceWire)
    }
}
