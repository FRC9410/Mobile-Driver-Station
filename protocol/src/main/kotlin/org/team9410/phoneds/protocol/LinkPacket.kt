package org.team9410.phoneds.protocol

import java.time.Instant

// Builds each 20 ms packet. Enable and e-stop come only from the SafetyController's command.
object LinkPacket {
    fun build(
        sequence: Int,
        command: SafetyCommand,
        joystick: JoystickState?,
        // Slot 1, for the robot-side demo guard. null sends an empty slot.
        heartbeat: JoystickState?,
        dateRequested: Boolean,
        now: Instant,
        timeZone: String,
        // From RobotRestart. Dropped on an enabled packet.
        restart: RestartKind? = null,
        alliance: AllianceStation = AllianceStation.Red1,
    ): ControlPacket = ControlPacket(
        sequence = sequence,
        eStop = command.eStop,
        // E-stop always wins, even if a bug ever asked for both
        enabled = command.enabled && !command.eStop,
        joysticks = listOf(joystick, heartbeat),
        rebootRoboRio = restart == RestartKind.RebootRoboRio && !command.enabled,
        restartCode = restart == RestartKind.RestartCode && !command.enabled,
        alliance = alliance,
        dateTime = if (dateRequested) now else null,
        timeZone = if (dateRequested) timeZone else null,
    )
}
