package org.team9410.phoneds.ui

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue

// Stand-in so the screen can be tried before networking exists. It sends nothing to any robot.
// Replace it with the real connection and SafetyController in Phase 3. Don't grow it into one.
class UiPreviewController {
    var status by mutableStateOf(RobotStatus())
        private set

    fun onEnableHeld() {
        if (status.mode == RobotMode.Disabled) status = status.copy(mode = RobotMode.Enabled)
    }

    fun onDisable() {
        if (status.mode == RobotMode.Enabled) status = status.copy(mode = RobotMode.Disabled)
    }

    // Controller unplugged or out of Bluetooth range
    fun onInputLost() = onDisable()

    // E-stop sticks until it's cleared with the 5 s hold or the app restarts
    fun onEStop() {
        status = status.copy(mode = RobotMode.EStopped)
    }

    // Only ever goes back to DISABLED. Enabling still needs its own 1 s hold.
    fun onClearEStop() {
        if (status.mode == RobotMode.EStopped) status = status.copy(mode = RobotMode.Disabled)
    }
}
