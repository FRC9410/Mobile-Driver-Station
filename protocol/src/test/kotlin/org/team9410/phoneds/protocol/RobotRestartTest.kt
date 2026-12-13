package org.team9410.phoneds.protocol

import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertNull
import org.junit.jupiter.api.Test

class RobotRestartTest {
    private val up = LinkSnapshot(connected = true, robotCodeRunning = true)
    private val noCode = LinkSnapshot(connected = true, robotCodeRunning = false)
    private val down = LinkSnapshot()
    private val sec = 1_000_000_000L

    private fun bits(restart: RobotRestart, count: Int, enabled: Boolean = false) =
        (1..count).mapNotNull { restart.nextBit(enabled) }

    @Test
    fun nothingUntilAsked() {
        val restart = RobotRestart()
        assertEquals(emptyList<RestartKind>(), bits(restart, 50))
        assertNull(restart.inProgress())
    }

    @Test
    fun sendsAShortBurstOfTheRightBitThenStops() {
        for (kind in RestartKind.entries) {
            val restart = RobotRestart()
            restart.request(0, kind)
            assertEquals(List(RobotRestart.BURST_PACKETS) { kind }, bits(restart, 100))
            assertEquals(emptyList<RestartKind>(), bits(restart, 100))
        }
    }

    @Test
    fun neverOnAnEnabledPacket() {
        val restart = RobotRestart()
        restart.request(0, RestartKind.RestartCode)
        assertEquals(emptyList<RestartKind>(), bits(restart, 1, enabled = true))
        // Enabling cancels the rest of the burst too
        assertEquals(emptyList<RestartKind>(), bits(restart, 100))
    }

    @Test
    fun rebootTrackedUntilCodeIsBack() {
        val changes = mutableListOf<RestartKind?>()
        val restart = RobotRestart { changes += it }
        restart.request(0, RestartKind.RebootRoboRio)
        restart.update(1 * sec, up)
        restart.update(2 * sec, down)
        restart.update(30 * sec, noCode)
        assertEquals(RestartKind.RebootRoboRio, restart.inProgress())
        restart.update(40 * sec, up)
        assertNull(restart.inProgress())
        assertEquals(listOf(RestartKind.RebootRoboRio, null), changes)
    }

    @Test
    fun codeRestartDoneWhenCodeComesBack() {
        val restart = RobotRestart()
        restart.request(0, RestartKind.RestartCode)
        // The roboRIO stays connected; only the code bit drops
        restart.update(1 * sec, noCode)
        restart.update(8 * sec, noCode)
        assertEquals(RestartKind.RestartCode, restart.inProgress())
        restart.update(9 * sec, up)
        assertNull(restart.inProgress())
    }

    @Test
    fun givesUpIfCodeNeverStops() {
        val restart = RobotRestart()
        restart.request(0, RestartKind.RestartCode)
        restart.update(4 * sec, up)
        assertEquals(RestartKind.RestartCode, restart.inProgress())
        restart.update(6 * sec, up)
        assertNull(restart.inProgress())
    }

    @Test
    fun givesUpIfTheRobotNeverComesBack() {
        val restart = RobotRestart()
        restart.request(0, RestartKind.RebootRoboRio)
        restart.update(1 * sec, down)
        restart.update(119 * sec, down)
        assertEquals(RestartKind.RebootRoboRio, restart.inProgress())
        restart.update(121 * sec, down)
        assertNull(restart.inProgress())
    }
}
