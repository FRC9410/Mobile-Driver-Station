package org.team9410.phoneds

import android.app.Application
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.graphics.Color
import org.team9410.phoneds.input.GamepadInput
import org.team9410.phoneds.net.DsConnection
import org.team9410.phoneds.protocol.JoystickState
import org.team9410.phoneds.protocol.LinkSnapshot
import org.team9410.phoneds.settings.SettingsStore
import org.team9410.phoneds.settings.TeamSettings
import org.team9410.phoneds.ui.InputMode
import org.team9410.phoneds.ui.OnScreenController
import org.team9410.phoneds.ui.RobotMode
import org.team9410.phoneds.ui.UiPreviewController
import org.team9410.phoneds.ui.theme.DsColors

// Lives as long as the app process, so state like e-stop survives the activity being recreated.
// The safety controller will live here too.
class PhoneDsApp : Application() {
    val robot = UiPreviewController()
    val onScreenController = OnScreenController()
    lateinit var gamepad: GamepadInput
        private set

    // null = the Controller / Touch menu
    var inputMode by mutableStateOf<InputMode?>(null)
        private set

    // Settings screen is only opened from the menu, where the robot is disabled
    var showSettings by mutableStateOf(false)
        private set

    // What the robot's replies say. Updated on the main thread.
    var link by mutableStateOf(LinkSnapshot())
        private set
    private lateinit var connection: DsConnection
    private var linkRunning = false

    private lateinit var settingsStore: SettingsStore
    var settings by mutableStateOf(TeamSettings())
        private set

    override fun onCreate() {
        super.onCreate()
        settingsStore = SettingsStore(this)
        settings = settingsStore.load()
        DsColors.Accent = Color(settings.accent)
        // A controller unplugging, dying or leaving Bluetooth range always disables.
        // Holding BACK + START on any controller e-stops, in either mode.
        gamepad = GamepadInput(this, onControllerLost = robot::onInputLost, onEStopCombo = robot::onEStop)
        connection = DsConnection(
            this,
            joystick = ::currentJoystick,
            eStop = { robot.status.mode == RobotMode.EStopped },
            onStatus = { link = it },
        )
    }

    // Slot 0 gets whichever input the driving screen uses. The menu sends no joystick.
    private fun currentJoystick(): JoystickState? = when (inputMode) {
        InputMode.Controller -> JoystickState.fromXbox(gamepad.latest.get())
        InputMode.Touch -> JoystickState.fromXbox(onScreenController.latest.get())
        null -> null
    }

    // Runs while the app is on screen
    fun startLink() {
        linkRunning = true
        connection.start(settings.robotAddress)
    }

    fun stopLink() {
        linkRunning = false
        connection.stop()
    }

    fun selectMode(mode: InputMode) {
        robot.onDisable()
        inputMode = mode
    }

    fun openSettings() {
        robot.onDisable()
        showSettings = true
    }

    fun closeSettings() {
        showSettings = false
    }

    fun saveSettings(new: TeamSettings) {
        settingsStore.save(new)
        settings = new
        DsColors.Accent = Color(new.accent)
        showSettings = false
        if (linkRunning) connection.start(new.robotAddress)
    }

    // Back to the menu always disables first
    fun openMenu() {
        robot.onDisable()
        onScreenController.reset()
        inputMode = null
    }
}
