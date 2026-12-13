package org.team9410.phoneds

import android.Manifest
import android.annotation.SuppressLint
import android.content.ActivityNotFoundException
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Build
import android.os.Bundle
import android.provider.Settings
import android.view.Choreographer
import android.view.KeyEvent
import android.view.MotionEvent
import android.view.WindowManager
import androidx.activity.ComponentActivity
import androidx.activity.result.contract.ActivityResultContracts
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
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
import org.team9410.phoneds.ui.robotStatus

class MainActivity : ComponentActivity() {
    private val app get() = application as PhoneDsApp

    // Android 17 asks the user before an app can reach devices on the local network (the robot).
    // The link starts either way; without the permission nothing gets through.
    private val askLocalNetwork = registerForActivityResult(ActivityResultContracts.RequestPermission()) { granted ->
        if (granted) app.restartLink()
    }
    private var isStarted = false

    // Tells the SafetyController the UI is alive every frame. If the UI freezes, the robot disables.
    private val heartbeat = object : Choreographer.FrameCallback {
        override fun doFrame(frameTimeNanos: Long) {
            if (!isStarted) return
            app.robot.safety.uiHeartbeat(System.nanoTime())
            Choreographer.getInstance().postFrameCallback(this)
        }
    }

    override fun onStart() {
        super.onStart()
        isStarted = true
        Choreographer.getInstance().postFrameCallback(heartbeat)
        app.onScreenStarted()
        if (Build.VERSION.SDK_INT >= 37 &&
            checkSelfPermission(Manifest.permission.ACCESS_LOCAL_NETWORK) != PackageManager.PERMISSION_GRANTED
        ) {
            askLocalNetwork.launch(Manifest.permission.ACCESS_LOCAL_NETWORK)
        }
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        hideSystemBars()
        drawUnderCameraCutout()
        setContent {
            DriverStationTheme {
                val robot = app.robot
                // Keep the screen on while the robot is replying, so the phone doesn't sleep mid-drive
                val connected = app.link.connected
                LaunchedEffect(connected) {
                    if (connected) window.addFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON)
                    else window.clearFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON)
                }
                CompositionLocalProvider(LocalTeamSettings provides app.settings) {
                    when {
                        app.showSettings -> SettingsScreen(
                            current = app.settings,
                            onSave = app::saveSettings,
                            onBack = app::closeSettings,
                            robotConnected = app.link.connected,
                            restarting = robot.restarting,
                            onReboot = robot::onRebootRoboRio,
                            onRestartCode = robot::onRestartCode,
                        )
                        app.inputMode == null -> ModeSelectScreen(
                            controllerName = app.gamepad.controllerName,
                            teamNumber = app.settings.teamNumber,
                            connectionText = "${app.settings.connectionSummary} · ${app.settings.alliance.label}",
                            onSelect = app::selectMode,
                            onPairBluetooth = ::openBluetoothSettings,
                            onSettings = app::openSettings,
                        )
                        app.inputMode == InputMode.Controller -> ControllerScreen(
                            status = robotStatus(robot.safetyStatus, app.link, robot.restarting),
                            controllerName = app.gamepad.controllerName,
                            input = app.gamepad.input,
                            alliance = app.settings.alliance,
                            onAlliance = app::selectAlliance,
                            onEnableHeld = robot::onEnableHeld,
                            onClearEStop = robot::onClearEStop,
                            onDisable = robot::onDisable,
                            onEStop = robot::onEStop,
                            onMenu = app::openMenu,
                        )
                        else -> DriverStationScreen(
                            status = robotStatus(robot.safetyStatus, app.link, robot.restarting),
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

    // Volume buttons first (e-stop), then gamepad buttons. Every gamepad key is swallowed so none of them can leave the app.
    // Done here, not in onKeyDown, so keys reach us before Compose uses them to move focus.
    // Lint mistakes this for androidx's restricted override; Activity.dispatchKeyEvent is public.
    @SuppressLint("RestrictedApi")
    override fun dispatchKeyEvent(event: KeyEvent): Boolean =
        handleVolumeEStop(event) || app.gamepad.onKey(event) || super.dispatchKeyEvent(event)

    // On the driving screens either volume button e-stops the moment it's pressed, and the volume never changes.
    // On the menu and settings (robot always disabled) the buttons work as normal volume keys.
    private fun handleVolumeEStop(event: KeyEvent): Boolean {
        val isVolumeKey = event.keyCode == KeyEvent.KEYCODE_VOLUME_UP ||
            event.keyCode == KeyEvent.KEYCODE_VOLUME_DOWN ||
            event.keyCode == KeyEvent.KEYCODE_VOLUME_MUTE
        if (!isVolumeKey || app.inputMode == null) return false
        if (event.action == KeyEvent.ACTION_DOWN) app.robot.onEStop()
        // Swallow down, repeat and up so the phone volume doesn't move
        return true
    }

    // Notification shade, call screen or a system dialog took focus: disable. Getting it back never re-enables.
    // A heads-up notification banner doesn't take focus.
    override fun onWindowFocusChanged(hasFocus: Boolean) {
        super.onWindowFocusChanged(hasFocus)
        if (hasFocus) {
            app.robot.safety.focusGained(System.nanoTime())
            // The system bars come back after the shade closes
            hideSystemBars()
        } else {
            app.robot.safety.focusLost(System.nanoTime())
        }
    }

    // When the last app screen leaves, the app disables and lets go of every control
    override fun onStop() {
        super.onStop()
        isStarted = false
        Choreographer.getInstance().removeFrameCallback(heartbeat)
        app.onScreenStopped()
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
