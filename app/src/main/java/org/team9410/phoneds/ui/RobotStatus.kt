package org.team9410.phoneds.ui

enum class RobotMode { Disabled, Enabled, EStopped }

// What the screen shows about the robot. Filled from robot replies once networking exists.
data class RobotStatus(
    val mode: RobotMode = RobotMode.Disabled,
    val connected: Boolean = false,
    val codeRunning: Boolean = false,
    val batteryVolts: Float? = null,
    // Was connected, then replies stopped. Makes the border flash amber.
    val connectionLost: Boolean = false,
    val teamNumber: Int = 9410,
)
