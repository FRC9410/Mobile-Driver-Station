package org.team9410.phoneds

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.core.view.WindowCompat
import androidx.core.view.WindowInsetsCompat
import androidx.core.view.WindowInsetsControllerCompat
import org.team9410.phoneds.ui.DriverStationScreen
import org.team9410.phoneds.ui.theme.DriverStationTheme

class MainActivity : ComponentActivity() {
    private val app get() = application as PhoneDsApp

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        hideSystemBars()
        setContent {
            DriverStationTheme {
                DriverStationScreen(
                    status = app.robot.status,
                    controller = app.onScreenController,
                    onEnableHeld = app.robot::onEnableHeld,
                    onDisable = app.robot::onDisable,
                    onEStop = app.robot::onEStop,
                )
            }
        }
    }

    // Leaving the screen always disables and lets go of every control
    override fun onStop() {
        super.onStop()
        app.robot.onDisable()
        app.onScreenController.reset()
    }

    // Full screen so a stray swipe is less likely to pull up the system bars
    private fun hideSystemBars() {
        WindowCompat.getInsetsController(window, window.decorView).apply {
            hide(WindowInsetsCompat.Type.systemBars())
            systemBarsBehavior = WindowInsetsControllerCompat.BEHAVIOR_SHOW_TRANSIENT_BARS_BY_SWIPE
        }
    }
}
