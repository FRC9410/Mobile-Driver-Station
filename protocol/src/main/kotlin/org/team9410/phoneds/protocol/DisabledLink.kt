package org.team9410.phoneds.protocol

import java.time.Instant

// Builds each 20 ms packet while the app can't enable the robot yet (before the SafetyController).
// enabled is always false here. E-stop is passed through so STOP still reaches the robot.
// REVIEW BY HAND: this is the only place packets are built for now.
object DisabledLink {
    fun packet(
        sequence: Int,
        eStop: Boolean,
        joystick: JoystickState?,
        dateRequested: Boolean,
        now: Instant,
        timeZone: String,
    ): ControlPacket = ControlPacket(
        sequence = sequence,
        eStop = eStop,
        enabled = false,
        joysticks = listOf(joystick),
        dateTime = if (dateRequested) now else null,
        timeZone = if (dateRequested) timeZone else null,
    )
}
