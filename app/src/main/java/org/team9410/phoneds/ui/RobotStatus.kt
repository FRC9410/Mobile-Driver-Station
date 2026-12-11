package org.team9410.phoneds.ui

import org.team9410.phoneds.protocol.LinkSnapshot

enum class RobotMode { Disabled, Enabled, EStopped }

// What the screen shows about the robot
data class RobotStatus(
    val mode: RobotMode = RobotMode.Disabled,
    val connected: Boolean = false,
    val codeRunning: Boolean = false,
    val batteryVolts: Float? = null,
    // Was connected, then replies stopped. Makes the border flash amber.
    val connectionLost: Boolean = false,
)

// Lights and battery come from the robot's replies. mode stays the phone's own until the safety controller exists.
fun RobotStatus.withLink(link: LinkSnapshot) = copy(
    connected = link.connected,
    codeRunning = link.robotCodeRunning,
    batteryVolts = link.batteryVolts,
    connectionLost = link.connectionLost,
)
