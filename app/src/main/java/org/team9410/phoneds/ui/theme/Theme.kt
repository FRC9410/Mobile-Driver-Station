package org.team9410.phoneds.ui.theme

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color

// Team 9410 Powerhouse: black, white and lightning-bolt gold (from the logo kit)
object DsColors {
    val Gold = Color(0xFFEFCC3C)
    val Background = Color(0xFF0D0E10)
    val Bar = Color(0xFF181B1F)
    val ControlFill = Color(0xFF1E2227)
    val ControlPressed = Color(0xFF353B43)
    val ControlOutline = Color(0xFF3A4048)
    val Knob = Color(0xFF59616B)
    val KnobActive = Color(0xFFB8C0CA)
    val Text = Color(0xFFECEFF3)
    val TextDim = Color(0xFF8A929C)

    // Robot state colors, also used for the screen border
    val Disabled = Color(0xFF5F6670)
    val Enabled = Color(0xFF2ECC71)
    val EStop = Color(0xFFE53935)
    // Orange, not gold, so a warning never looks like team branding
    val Warning = Color(0xFFFF8A00)

    // Face button letters, muted so STOP is the only big red thing on screen
    val FaceA = Color(0xFF6CCF7F)
    val FaceB = Color(0xFFE57373)
    val FaceX = Color(0xFF64B5F6)
    val FaceY = Color(0xFFFFD54F)
}

// Dark by default so it's readable in a bright gym and easy on battery
@Composable
fun DriverStationTheme(content: @Composable () -> Unit) {
    MaterialTheme(
        colorScheme = darkColorScheme(
            primary = DsColors.Gold,
            onPrimary = DsColors.Background,
            background = DsColors.Background,
            surface = DsColors.Background,
        ),
        content = content,
    )
}
