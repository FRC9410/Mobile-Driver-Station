package org.team9410.phoneds

import android.app.Application
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import org.team9410.phoneds.input.GamepadInput
import org.team9410.phoneds.ui.InputMode
import org.team9410.phoneds.ui.OnScreenController
import org.team9410.phoneds.ui.UiPreviewController

// Lives as long as the app process, so state like e-stop survives the activity being recreated.
// The real connection and safety controller will live here too.
class PhoneDsApp : Application() {
    val robot = UiPreviewController()
    val onScreenController = OnScreenController()
    lateinit var gamepad: GamepadInput
        private set

    // null = the Controller / Touch menu
    var inputMode by mutableStateOf<InputMode?>(null)
        private set

    override fun onCreate() {
        super.onCreate()
        // A controller unplugging, dying or leaving Bluetooth range always disables.
        // Holding BACK + START on any controller e-stops, in either mode.
        gamepad = GamepadInput(this, onControllerLost = robot::onInputLost, onEStopCombo = robot::onEStop)
    }

    fun selectMode(mode: InputMode) {
        robot.onDisable()
        inputMode = mode
    }

    // Back to the menu always disables first
    fun openMenu() {
        robot.onDisable()
        onScreenController.reset()
        inputMode = null
    }
}
