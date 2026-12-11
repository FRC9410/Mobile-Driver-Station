package org.team9410.phoneds

import android.annotation.SuppressLint
import android.content.ActivityNotFoundException
import android.content.Intent
import android.os.Build
import android.os.Bundle
import android.provider.Settings
import android.view.KeyEvent
import android.view.MotionEvent
import android.view.WindowManager
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.runtime.CompositionLocalProvider
import androidx.core.view.WindowCompat
import androidx.core.view.WindowInsetsCompat
import androidx.core.view.WindowInsetsControllerCompat
import org.team9410.phoneds.settings.LocalTeamSettings
import org.team9410.phoneds.ui.ControllerScreen
import org.team9410.phoneds.ui.DriverStationScreen
import org.team9410.phoneds.ui.InputMode
import org.team9410.phoneds.ui.ModeSelectScreen
import org.team9410.phoneds.ui.SettingsScreen
import org.team9410.phoneds.ui.theme.DriverStationTheme

class MainActivity : ComponentActivity() {
    private val app get() = application as PhoneDsApp

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        hideSystemBars()
        drawUnderCameraCutout()
        setContent {
            DriverStationTheme {
                val robot = app.robot
                CompositionLocalProvider(LocalTeamSettings provides app.settings) {
                    when {
                        app.showSettings -> SettingsScreen(
                            current = app.settings,
                            onSave = app::saveSettings,
                            onBack = app::closeSettings,
                        )
                        app.inputMode == null -> ModeSelectScreen(
                            controllerName = app.gamepad.controllerName,
                            teamNumber = app.settings.teamNumber,
                            robotAddress = app.settings.robotAddress,
                            onSelect = app::selectMode,
                            onPairBluetooth = ::openBluetoothSettings,
                            onSettings = app::openSettings,
                        )
                        app.inputMode == InputMode.Controller -> ControllerScreen(
                            status = robot.status,
                            controllerName = app.gamepad.controllerName,
                            input = app.gamepad.input,
                            onEnableHeld = robot::onEnableHeld,
                            onClearEStop = robot::onClearEStop,
                            onDisable = robot::onDisable,
                            onEStop = robot::onEStop,
                            onMenu = app::openMenu,
                        )
                        else -> DriverStationScreen(
                            status = robot.status,
                            controller = app.onScreenController,
                            onEnableHeld = robot::onEnableHeld,
                            onClearEStop = robot::onClearEStop,
                            onDisable = robot::onDisable,
                            onEStop = robot::onEStop,
                            onMenu = app::openMenu,
                        )
                    }
                }
            }
        }
    }

    // Gamepad sticks, triggers and D-pad hats
    override fun dispatchGenericMotionEvent(event: MotionEvent): Boolean =
        app.gamepad.onMotion(event) || super.dispatchGenericMotionEvent(event)

    // Gamepad buttons. Every gamepad key is swallowed so none of them can leave the app.
    // Done here, not in onKeyDown, so D-pad keys reach us before Compose uses them to move focus.
    // Lint mistakes this for androidx's restricted override; Activity.dispatchKeyEvent is public.
    @SuppressLint("RestrictedApi")
    override fun dispatchKeyEvent(event: KeyEvent): Boolean =
        app.gamepad.onKey(event) || super.dispatchKeyEvent(event)

    // Leaving the screen always disables and lets go of every control
    override fun onStop() {
        super.onStop()
        app.robot.onDisable()
        app.onScreenController.reset()
        app.gamepad.reset()
    }

    // Pairing happens in Android's own Bluetooth settings. A paired controller then shows up like a plugged-in one.
    private fun openBluetoothSettings() {
        try {
            startActivity(Intent(Settings.ACTION_BLUETOOTH_SETTINGS))
        } catch (_: ActivityNotFoundException) {
            // No Bluetooth settings screen on this device
        }
    }

    // Use the whole screen, including the strip beside the camera hole, so the layout stays centered
    private fun drawUnderCameraCutout() {
        val mode = when {
            Build.VERSION.SDK_INT >= Build.VERSION_CODES.R -> WindowManager.LayoutParams.LAYOUT_IN_DISPLAY_CUTOUT_MODE_ALWAYS
            Build.VERSION.SDK_INT >= Build.VERSION_CODES.P -> WindowManager.LayoutParams.LAYOUT_IN_DISPLAY_CUTOUT_MODE_SHORT_EDGES
            else -> return
        }
        window.attributes = window.attributes.apply { layoutInDisplayCutoutMode = mode }
    }

    // Full screen so a stray swipe is less likely to pull up the system bars
    private fun hideSystemBars() {
        WindowCompat.getInsetsController(window, window.decorView).apply {
            hide(WindowInsetsCompat.Type.systemBars())
            systemBarsBehavior = WindowInsetsControllerCompat.BEHAVIOR_SHOW_TRANSIENT_BARS_BY_SWIPE
        }
    }
}
