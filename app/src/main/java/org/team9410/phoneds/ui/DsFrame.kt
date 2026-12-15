package org.team9410.phoneds.ui

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraintsScope
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.dp
import org.team9410.phoneds.settings.LocalTeamSettings
import org.team9410.phoneds.ui.theme.DsColors

val ShoulderHeight = 40.dp
val Gap = 8.dp

// Shared by the touch and controller screens: state-colored border, status bar,
// a buzz on every robot state change, and the space below for the screen's own layout.
// The phone's font size setting is ignored here: every button has a fixed size, so bigger text
// would only get cut off. Settings has its own slider for these screens instead.
// Menus and settings still follow the phone's setting.
@Composable
fun DsFrame(
    status: RobotStatus,
    onMenu: () -> Unit,
    showController: Boolean = false,
    controllerName: String? = null,
    content: @Composable BoxWithConstraintsScope.() -> Unit,
) {
    val density = LocalDensity.current
    val textScale = LocalTeamSettings.current.drivingTextScale
    CompositionLocalProvider(LocalDensity provides Density(density.density, fontScale = textScale)) {
        DsFrameBody(status, onMenu, showController, controllerName, content)
    }
}

@Composable
private fun DsFrameBody(
    status: RobotStatus,
    onMenu: () -> Unit,
    showController: Boolean,
    controllerName: String?,
    content: @Composable BoxWithConstraintsScope.() -> Unit,
) {
    val haptic = LocalHapticFeedback.current
    var lastMode by remember { mutableStateOf(status.mode) }
    LaunchedEffect(status.mode) {
        if (status.mode != lastMode) {
            haptic.performHapticFeedback(HapticFeedbackType.LongPress)
            lastMode = status.mode
        }
    }

    // Border follows the phone's rounded screen corners. The layout ignores the camera cutout
    // (it falls in empty space at the middle of a short edge), so nothing gets pushed sideways.
    val corner = rememberScreenCornerRadius()
    val borderWidth = 6.dp
    Box(
        Modifier
            .fillMaxSize()
            .background(Color.Black)
            .border(borderWidth, borderColor(status), RoundedCornerShape(corner))
            .padding(borderWidth)
            .clip(RoundedCornerShape((corner - borderWidth).coerceAtLeast(0.dp)))
            .background(DsColors.Background),
    ) {
        Column(Modifier.fillMaxSize()) {
            // Extra side padding keeps the MENU chip and team number clear of the rounded corners
            StatusBar(
                status,
                onMenu,
                Modifier.fillMaxWidth().height(36.dp),
                sidePadding = maxOf(12.dp, corner * 0.5f),
                showController = showController,
                controllerName = controllerName,
            )
            // Thin gold line under the status bar, from the logo's lightning bolt
            Box(Modifier.fillMaxWidth().height(2.dp).background(DsColors.Accent.copy(alpha = 0.6f)))
            BoxWithConstraints(Modifier.fillMaxWidth().weight(1f).padding(Gap), content = content)
        }
    }
}

// Grey disabled, green enabled, red e-stopped, flashing amber when the robot connection drops
@Composable
private fun borderColor(status: RobotStatus) = if (status.connectionLost && status.mode != RobotMode.EStopped) {
    val flash by rememberInfiniteTransition(label = "flash").animateFloat(
        initialValue = 0f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(tween(400), RepeatMode.Reverse),
        label = "flash",
    )
    lerp(DsColors.Warning.copy(alpha = 0.25f), DsColors.Warning, flash)
} else {
    animateColorAsState(modeColor(status.mode), label = "border").value
}
