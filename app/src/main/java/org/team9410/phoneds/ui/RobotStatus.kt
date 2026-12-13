package org.team9410.phoneds.ui

import org.team9410.phoneds.protocol.LinkSnapshot
import org.team9410.phoneds.protocol.RestartKind
import org.team9410.phoneds.protocol.SafetyState
import org.team9410.phoneds.protocol.SafetyStatus

enum class RobotMode { Disabled, Enabled, EStopped }

// What the screen shows about the robot
data class RobotStatus(
    val mode: RobotMode = RobotMode.Disabled,
    val connected: Boolean = false,
    val codeRunning: Boolean = false,
    val batteryVolts: Float? = null,
    // Was connected, then replies stopped. Makes the border flash amber.
    val connectionLost: Boolean = false,
    // Short note shown in the status bar, e.g. "Connection lost" or "No robot code"
    val note: String? = null,
    // False when ENABLE would be refused
    val canEnable: Boolean = false,
)

// Mode from the SafetyController, lights and battery from the robot's replies
fun robotStatus(safety: SafetyStatus, link: LinkSnapshot, restarting: RestartKind? = null) = RobotStatus(
    mode = when (safety.state) {
        SafetyState.Disabled -> RobotMode.Disabled
        SafetyState.Enabled -> RobotMode.Enabled
        SafetyState.EStopped -> RobotMode.EStopped
    },
    connected = link.connected,
    codeRunning = link.robotCodeRunning,
    batteryVolts = link.batteryVolts,
    connectionLost = link.connectionLost,
    // Restarting, else why it disabled on its own, else why ENABLE won't work
    note = when {
        safety.state != SafetyState.Disabled -> null
        restarting != null -> restarting.busyLabel
        else -> (safety.reason ?: safety.cantEnable)?.label
    },
    canEnable = safety.cantEnable == null,
)
