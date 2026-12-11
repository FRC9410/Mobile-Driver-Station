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
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import org.team9410.phoneds.protocol.XboxButton
import org.team9410.phoneds.ui.controls.GamepadButton
import org.team9410.phoneds.ui.controls.Thumbstick
import org.team9410.phoneds.ui.theme.DriverStationTheme
import org.team9410.phoneds.ui.theme.DsColors

// Landscape driver screen: left stick + LB | safety panel | ABXY, RB + right stick.
// Sizes come from the available space, so it fits any phone without scrolling.
@Composable
fun DriverStationScreen(
    status: RobotStatus,
    controller: OnScreenController,
    onEnableHeld: () -> Unit,
    onDisable: () -> Unit,
    onEStop: () -> Unit,
) {
    // Vibrate on every robot state change
    val haptic = LocalHapticFeedback.current
    var lastMode by remember { mutableStateOf(status.mode) }
    LaunchedEffect(status.mode) {
        if (status.mode != lastMode) {
            haptic.performHapticFeedback(HapticFeedbackType.LongPress)
            lastMode = status.mode
        }
    }

    Box(
        Modifier
            .fillMaxSize()
            .background(DsColors.Background)
            .border(6.dp, borderColor(status))
            .padding(6.dp)
            .safeDrawingPadding(),
    ) {
        Column(Modifier.fillMaxSize()) {
            StatusBar(status, Modifier.fillMaxWidth().height(36.dp))
            BoxWithConstraints(Modifier.fillMaxWidth().weight(1f).padding(8.dp)) {
                val centerWidth = maxWidth * 0.28f
                val sideWidth = (maxWidth - centerWidth) / 2
                val stickSize = minOf(maxHeight * 0.52f, sideWidth * 0.55f)
                val faceSize = stickSize * 0.28f
                val bumperModifier = Modifier.width(faceSize * 1.8f).height(faceSize * 0.85f)
                val bumperShape = RoundedCornerShape(10.dp)

                Row(Modifier.fillMaxSize()) {
                    Box(Modifier.weight(1f).fillMaxHeight()) {
                        GamepadButton(
                            "LB", { controller.setPressed(XboxButton.LeftBumper, it) },
                            bumperModifier.align(Alignment.TopStart), shape = bumperShape,
                        )
                        Thumbstick(controller::moveLeftStick, Modifier.align(Alignment.BottomStart).size(stickSize))
                    }

                    SafetyPanel(
                        mode = status.mode,
                        onEnableHeld = onEnableHeld,
                        onDisable = onDisable,
                        onEStop = onEStop,
                        onButton = controller::setPressed,
                        modifier = Modifier.width(centerWidth).fillMaxHeight().padding(horizontal = 8.dp),
                    )

                    Box(Modifier.weight(1f).fillMaxHeight()) {
                        GamepadButton(
                            "RB", { controller.setPressed(XboxButton.RightBumper, it) },
                            bumperModifier.align(Alignment.TopEnd), shape = bumperShape,
                        )
                        FaceButtons(
                            controller,
                            faceSize,
                            Modifier.align(Alignment.TopEnd).padding(top = faceSize * 0.85f + 8.dp),
                        )
                        Thumbstick(controller::moveRightStick, Modifier.align(Alignment.BottomStart).size(stickSize))
                    }
                }
            }
        }
    }
}

// A, B, X, Y in the usual diamond
@Composable
private fun FaceButtons(controller: OnScreenController, buttonSize: Dp, modifier: Modifier = Modifier) {
    Box(modifier.size(buttonSize * 3)) {
        GamepadButton("Y", { controller.setPressed(XboxButton.Y, it) },
            Modifier.align(Alignment.TopCenter).size(buttonSize), labelColor = DsColors.FaceY)
        GamepadButton("X", { controller.setPressed(XboxButton.X, it) },
            Modifier.align(Alignment.CenterStart).size(buttonSize), labelColor = DsColors.FaceX)
        GamepadButton("B", { controller.setPressed(XboxButton.B, it) },
            Modifier.align(Alignment.CenterEnd).size(buttonSize), labelColor = DsColors.FaceB)
        GamepadButton("A", { controller.setPressed(XboxButton.A, it) },
            Modifier.align(Alignment.BottomCenter).size(buttonSize), labelColor = DsColors.FaceA)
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

@Preview(widthDp = 800, heightDp = 360)
@Composable
private fun DriverStationScreenPreview() {
    DriverStationTheme {
        DriverStationScreen(RobotStatus(), OnScreenController(), {}, {}, {})
    }
}
