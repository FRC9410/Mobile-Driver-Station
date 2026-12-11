package org.team9410.phoneds.protocol

// Joystick slot 1, axis 0: a counter that changes on every packet the send loop builds.
// Robot code in demo mode stops the robot if it stops changing for 0.5 s (see DemoGuard in the robot code).
// Only the send loop calls next(), so a frozen send loop means a frozen heartbeat.
class Heartbeat {
    private var count = MIN

    // -100..100 as -1.0..1.0, then wraps. Every step is a different axis byte.
    fun next(): JoystickState {
        val value = count / 100f
        count = if (count >= MAX) MIN else count + 1
        return JoystickState(axes = listOf(value))
    }

    companion object {
        // Off for now while sim driving is sorted out (2026-12-11).
        // Turn it back on before using a robot whose DEMO_MODE is true, or that robot won't move.
        const val SEND = false
        const val SLOT = 1
        private const val MIN = -100
        private const val MAX = 100
    }
}
