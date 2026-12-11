package org.team9410.phoneds

import android.app.Application
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.graphics.Color
import org.team9410.phoneds.input.GamepadInput
import org.team9410.phoneds.settings.SettingsStore
import org.team9410.phoneds.settings.TeamSettings
import org.team9410.phoneds.ui.InputMode
import org.team9410.phoneds.ui.OnScreenController
import org.team9410.phoneds.ui.UiPreviewController
import org.team9410.phoneds.ui.theme.DsColors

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

    // Settings screen is only opened from the menu, where the robot is disabled
    var showSettings by mutableStateOf(false)
        private set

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
    }

    // Back to the menu always disables first
    fun openMenu() {
        robot.onDisable()
        onScreenController.reset()
        inputMode = null
    }
}
