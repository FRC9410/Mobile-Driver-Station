package org.team9410.phoneds.protocol

import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertFalse
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.Test

class RoboRioRebootTest {
    private val up = LinkSnapshot(connected = true, robotCodeRunning = true)
    private val noCode = LinkSnapshot(connected = true, robotCodeRunning = false)
    private val down = LinkSnapshot()
    private val sec = 1_000_000_000L

    private fun bits(reboot: RoboRioReboot, count: Int, enabled: Boolean = false) =
        (1..count).count { reboot.nextBit(enabled) }

    @Test
    fun nothingUntilAsked() {
        val reboot = RoboRioReboot()
        assertEquals(0, bits(reboot, 50))
        assertFalse(reboot.isRebooting())
    }

    @Test
    fun sendsAShortBurstThenStops() {
        val reboot = RoboRioReboot()
        reboot.request(0)
        assertEquals(RoboRioReboot.BURST_PACKETS, bits(reboot, 100))
        assertEquals(0, bits(reboot, 100))
    }

    @Test
    fun neverOnAnEnabledPacket() {
        val reboot = RoboRioReboot()
        reboot.request(0)
        assertEquals(0, bits(reboot, 1, enabled = true))
        // Enabling cancels the rest of the burst too
        assertEquals(0, bits(reboot, 100))
    }

    @Test
    fun rebootingUntilCodeIsBack() {
        val changes = mutableListOf<Boolean>()
        val reboot = RoboRioReboot { changes += it }
        reboot.request(0)
        assertTrue(reboot.isRebooting())
        reboot.update(1 * sec, up)
        reboot.update(2 * sec, down)
        reboot.update(30 * sec, noCode)
        assertTrue(reboot.isRebooting())
        reboot.update(40 * sec, up)
        assertFalse(reboot.isRebooting())
        assertEquals(listOf(true, false), changes)
    }

    @Test
    fun givesUpIfTheRobotNeverDrops() {
        val reboot = RoboRioReboot()
        reboot.request(0)
        reboot.update(4 * sec, up)
        assertTrue(reboot.isRebooting())
        reboot.update(6 * sec, up)
        assertFalse(reboot.isRebooting())
    }

    @Test
    fun givesUpIfTheRobotNeverComesBack() {
        val reboot = RoboRioReboot()
        reboot.request(0)
        reboot.update(1 * sec, down)
        reboot.update(119 * sec, down)
        assertTrue(reboot.isRebooting())
        reboot.update(121 * sec, down)
        assertFalse(reboot.isRebooting())
    }
}
