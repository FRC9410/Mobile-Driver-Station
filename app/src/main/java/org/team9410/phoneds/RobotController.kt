package org.team9410.phoneds

import android.os.Handler
import android.os.Looper
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import org.team9410.phoneds.protocol.DisableReason
import org.team9410.phoneds.protocol.RestartKind
import org.team9410.phoneds.protocol.RobotRestart
import org.team9410.phoneds.protocol.SafetyController
import org.team9410.phoneds.protocol.SafetyState
import org.team9410.phoneds.protocol.SafetyStatus

// The screen's handle on the SafetyController. Buttons call in here; the screen reads safetyStatus.
class RobotController(
    // Read on the main thread when the e-stop is cleared
    private val robotEStopped: () -> Boolean,
) {
    private val mainHandler = Handler(Looper.getMainLooper())

    // Updated on the main thread whenever the safety state changes
    var safetyStatus by mutableStateOf(SafetyStatus())
        private set

    val safety = SafetyController { status -> mainHandler.post { safetyStatus = status } }

    // Which restart is in progress (reboot or restart code), null when none
    var restarting by mutableStateOf<RestartKind?>(null)
        private set

    val restart = RobotRestart { value -> mainHandler.post { restarting = value } }

    private fun now() = System.nanoTime()

    // After the 1 s hold. The SafetyController may still refuse (no robot, no code...).
    fun onEnableHeld() {
        safety.requestEnable(now())
    }

    fun onDisable() = safety.disable(DisableReason.Driver, now())

    // Controller unplugged or out of Bluetooth range
    fun onInputLost() = safety.disable(DisableReason.ControllerLost, now())

    fun onEStop() = safety.eStop(now())

    // After the 5 s hold. Only ever goes back to DISABLED.
    // A roboRIO stays e-stopped until it reboots, so ask it to if it says it's e-stopped.
    fun onClearEStop() {
        safety.clearEStop(now())
        if (robotEStopped()) restart.request(now(), RestartKind.RebootRoboRio)
    }

    // Settings' reboot button. Never while enabled.
    fun onRebootRoboRio() = requestRestart(RestartKind.RebootRoboRio)

    // Settings' restart code button. Never while enabled.
    fun onRestartCode() = requestRestart(RestartKind.RestartCode)

    private fun requestRestart(kind: RestartKind) {
        if (safety.status().state != SafetyState.Enabled) restart.request(now(), kind)
    }
}
