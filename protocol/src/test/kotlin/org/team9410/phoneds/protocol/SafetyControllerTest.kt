package org.team9410.phoneds.protocol

import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertFalse
import org.junit.jupiter.api.Assertions.assertNull
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.Test
import java.util.concurrent.CountDownLatch
import java.util.concurrent.Executors
import java.util.concurrent.TimeUnit

class SafetyControllerTest {
    private val ms = 1_000_000L
    private val good = LinkSnapshot(connected = true, robotCodeRunning = true, batteryVolts = 12f)

    // A controller that is connected, ticking, focused and has a live UI at time t
    private fun ready(t: Long = 0): SafetyController {
        val s = SafetyController()
        s.focusGained(t)
        s.uiHeartbeat(t)
        s.tick(t, good)
        return s
    }

    // Runs ticks and heartbeats every 20 ms from `from` to `to`
    private fun SafetyController.run(from: Long, to: Long, link: LinkSnapshot = good, ui: Boolean = true): SafetyCommand {
        var t = from
        var last = tick(t, link)
        while (t < to) {
            t += 20 * ms
            if (ui) uiHeartbeat(t)
            last = tick(t, link)
        }
        return last
    }

    @Test
    fun startsDisabledAndSendsDisabled() {
        val s = SafetyController()
        assertEquals(SafetyState.Disabled, s.status().state)
        assertEquals(SafetyCommand(enabled = false, eStop = false), s.tick(0, good))
    }

    @Test
    fun enablesWhenReady() {
        val s = ready()
        assertTrue(s.requestEnable(1 * ms))
        assertEquals(SafetyCommand(enabled = true, eStop = false), s.tick(20 * ms, good))
        assertNull(s.status().reason)
    }

    @Test
    fun cantEnableWithoutRobot() {
        val s = SafetyController()
        s.uiHeartbeat(0)
        s.tick(0, LinkSnapshot())
        assertEquals(DisableReason.NoRobot, s.status().cantEnable)
        assertFalse(s.requestEnable(1 * ms))
        assertFalse(s.tick(20 * ms, LinkSnapshot()).enabled)
    }

    @Test
    fun cantEnableWithoutCode() {
        val s = SafetyController()
        s.uiHeartbeat(0)
        s.tick(0, good.copy(robotCodeRunning = false))
        assertEquals(DisableReason.NoCode, s.status().cantEnable)
        assertFalse(s.requestEnable(1 * ms))
    }

    @Test
    fun cantEnableWithoutUiHeartbeat() {
        val s = SafetyController()
        s.tick(0, good)
        assertEquals(DisableReason.UiFrozen, s.status().cantEnable)
        assertFalse(s.requestEnable(1 * ms))
    }

    @Test
    fun cantEnableWhenRobotEStopped() {
        val s = SafetyController()
        s.uiHeartbeat(0)
        s.tick(0, good.copy(robotEStopped = true))
        assertFalse(s.requestEnable(1 * ms))
    }

    @Test
    fun driverDisable() {
        val s = ready()
        s.requestEnable(0)
        s.disable(nowNanos = 10 * ms)
        assertFalse(s.tick(20 * ms, good).enabled)
        assertNull(s.status().reason)
    }

    @Test
    fun connectionLossDisables() {
        val s = ready()
        s.requestEnable(0)
        assertTrue(s.run(0, 200 * ms).enabled)
        assertFalse(s.tick(220 * ms, good.copy(connected = false, connectionLost = true)).enabled)
        assertEquals(DisableReason.ConnectionLost, s.status().reason)
    }

    @Test
    fun staysDisabledWhenConnectionReturns() {
        val s = ready()
        s.requestEnable(0)
        s.tick(20 * ms, LinkSnapshot(connectionLost = true))
        assertFalse(s.run(40 * ms, 1000 * ms).enabled)
    }

    @Test
    fun robotCodeStoppingDisables() {
        val s = ready()
        s.requestEnable(0)
        assertFalse(s.tick(20 * ms, good.copy(robotCodeRunning = false)).enabled)
        assertEquals(DisableReason.NoCode, s.status().reason)
    }

    @Test
    fun uiFreezeDisables() {
        val s = ready()
        s.requestEnable(0)
        // Ticks keep going but the UI stops calling in
        assertTrue(s.run(0, 240 * ms, ui = false).enabled)
        assertFalse(s.run(240 * ms, 300 * ms, ui = false).enabled)
        assertEquals(DisableReason.UiFrozen, s.status().reason)
    }

    @Test
    fun sendStallDisables() {
        val s = ready()
        s.requestEnable(0)
        s.run(0, 100 * ms)
        s.uiHeartbeat(220 * ms)
        // 120 ms since the last tick
        assertFalse(s.tick(220 * ms, good).enabled)
        assertEquals(DisableReason.SendStalled, s.status().reason)
    }

    @Test
    fun normalJitterDoesNotDisable() {
        val s = ready()
        s.requestEnable(0)
        var t = 0L
        repeat(500) { i ->
            t += (if (i % 7 == 0) 60 else 20) * ms
            s.uiHeartbeat(t)
            assertTrue(s.tick(t, good).enabled, "tick $i")
        }
    }

    @Test
    fun controllerLostAndAppHiddenDisable() {
        for (why in listOf(DisableReason.ControllerLost, DisableReason.AppHidden)) {
            val s = ready()
            s.requestEnable(0)
            s.disable(why, 10 * ms)
            assertFalse(s.tick(20 * ms, good).enabled)
            assertEquals(why, s.status().reason)
        }
    }

    @Test
    fun uiStoppedDisablesAndNeedsFreshHeartbeat() {
        val s = ready()
        s.requestEnable(0)
        s.uiStopped(10 * ms)
        assertFalse(s.tick(20 * ms, good).enabled)
        assertFalse(s.requestEnable(30 * ms))
        s.uiHeartbeat(40 * ms)
        assertTrue(s.requestEnable(40 * ms))
    }

    @Test
    fun focusLostDisablesAndRegainingDoesNotEnable() {
        val s = ready()
        s.requestEnable(0)
        s.focusLost(10 * ms)
        assertFalse(s.tick(20 * ms, good).enabled)
        assertEquals(DisableReason.FocusLost, s.status().reason)
        s.focusGained(30 * ms)
        assertFalse(s.run(30 * ms, 1000 * ms).enabled)
        assertEquals(SafetyState.Disabled, s.status().state)
        // Enabling still needs its own request
        assertTrue(s.requestEnable(1000 * ms))
    }

    @Test
    fun cantEnableBeforeFirstFocus() {
        val s = SafetyController()
        s.uiHeartbeat(0)
        s.tick(0, good)
        assertEquals(DisableReason.FocusLost, s.status().cantEnable)
        assertFalse(s.requestEnable(1 * ms))
        s.focusGained(2 * ms)
        assertNull(s.status().cantEnable)
        assertTrue(s.requestEnable(3 * ms))
    }

    @Test
    fun cantEnableWhileUnfocused() {
        val s = ready()
        s.focusLost(0)
        s.run(0, 500 * ms)
        assertEquals(DisableReason.FocusLost, s.status().cantEnable)
        assertFalse(s.requestEnable(500 * ms))
    }

    @Test
    fun focusLostKeepsEStop() {
        val s = ready()
        s.eStop(0)
        s.focusLost(10 * ms)
        s.focusGained(20 * ms)
        assertTrue(s.tick(30 * ms, good).eStop)
        assertEquals(SafetyState.EStopped, s.status().state)
    }

    @Test
    fun linkStoppedDisablesAndGapIsNotAStall() {
        val s = ready()
        s.requestEnable(0)
        s.linkStopped(10 * ms)
        assertEquals(SafetyState.Disabled, s.status().state)
        // Restarted 5 s later: no stall reason, and enabling works again
        s.uiHeartbeat(5000 * ms)
        s.tick(5000 * ms, good)
        assertTrue(s.requestEnable(5001 * ms))
        assertTrue(s.tick(5020 * ms, good).enabled)
    }

    @Test
    fun eStopWinsAndLatches() {
        val s = ready()
        s.requestEnable(0)
        s.eStop(10 * ms)
        assertEquals(SafetyCommand(enabled = false, eStop = true), s.tick(20 * ms, good))
        assertFalse(s.requestEnable(30 * ms))
        s.disable(nowNanos = 40 * ms)
        assertEquals(SafetyState.EStopped, s.status().state)
        assertTrue(s.run(40 * ms, 2000 * ms).eStop)
    }

    @Test
    fun eStopWorksWhileDisabledAndDisconnected() {
        val s = SafetyController()
        s.eStop(0)
        assertTrue(s.tick(20 * ms, LinkSnapshot()).eStop)
    }

    @Test
    fun clearEStopOnlyGoesToDisabled() {
        val s = ready()
        s.eStop(0)
        s.clearEStop(10 * ms)
        assertEquals(SafetyCommand(enabled = false, eStop = false), s.tick(20 * ms, good))
        assertEquals(SafetyState.Disabled, s.status().state)
        // Enabling still needs its own request
        assertTrue(s.requestEnable(30 * ms))
    }

    @Test
    fun clearEStopDoesNothingUnlessEStopped() {
        val s = ready()
        s.requestEnable(0)
        s.clearEStop(10 * ms)
        assertEquals(SafetyState.Enabled, s.status().state)
    }

    @Test
    fun robotReportingEStopDisables() {
        val s = ready()
        s.requestEnable(0)
        assertFalse(s.tick(20 * ms, good.copy(robotEStopped = true)).enabled)
        assertEquals(DisableReason.RobotEStopped, s.status().reason)
    }

    @Test
    fun onChangeReportsTransitions() {
        val seen = mutableListOf<SafetyState>()
        val s = SafetyController { seen += it.state }
        s.focusGained(0)
        s.uiHeartbeat(0)
        s.tick(0, good)
        s.requestEnable(1 * ms)
        s.tick(20 * ms, good)
        s.eStop(30 * ms)
        s.clearEStop(40 * ms)
        assertEquals(listOf(SafetyState.Disabled, SafetyState.Enabled, SafetyState.EStopped, SafetyState.Disabled), seen)
    }

    @Test
    fun eStopFromAnotherThreadIsNeverLost() {
        repeat(50) {
            val s = ready()
            s.requestEnable(0)
            val pool = Executors.newFixedThreadPool(2)
            val go = CountDownLatch(1)
            pool.submit {
                go.await()
                var t = 0L
                repeat(200) { t += 20 * ms; s.uiHeartbeat(t); s.tick(t, good) }
            }
            pool.submit {
                go.await()
                s.eStop(1 * ms)
            }
            go.countDown()
            pool.shutdown()
            assertTrue(pool.awaitTermination(5, TimeUnit.SECONDS))
            assertTrue(s.tick(10_000 * ms, good).eStop)
        }
    }
}
