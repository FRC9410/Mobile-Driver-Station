package org.team9410.phoneds.ui

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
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
import org.team9410.phoneds.protocol.DpadDirection
import org.team9410.phoneds.protocol.XboxButton
import org.team9410.phoneds.ui.controls.GamepadButton
import org.team9410.phoneds.ui.controls.Thumbstick
import org.team9410.phoneds.ui.theme.DriverStationTheme
import org.team9410.phoneds.ui.theme.DsColors

private val ShoulderHeight = 40.dp
private val Gap = 8.dp

// Landscape driver screen, mirrored left to right:
//   LT LB ............ BACK START ............ RB RT
//         D-pad          STOP          A B X Y
//   left stick      DISABLE  ENABLE      right stick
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
            BoxWithConstraints(Modifier.fillMaxWidth().weight(1f).padding(Gap)) {
                val centerWidth = maxWidth * 0.28f
                val sideWidth = (maxWidth - centerWidth) / 2
                // Stick and button cluster sit side by side (3 * 0.28 + 1 = 1.84 stick widths)
                val stickSize = minOf(sideWidth / 1.84f, maxHeight - ShoulderHeight - Gap)
                val faceSize = stickSize * 0.28f
                val shoulderModifier = Modifier.width(faceSize * 1.7f).height(ShoulderHeight)
                val shoulderShape = RoundedCornerShape(10.dp)
                val clusterTop = ShoulderHeight + Gap

                Row(Modifier.fillMaxSize()) {
                    // Left side: LT LB on top, D-pad toward the middle, stick in the corner
                    Box(Modifier.weight(1f).fillMaxHeight()) {
                        Row(Modifier.align(Alignment.TopStart), horizontalArrangement = Arrangement.spacedBy(Gap)) {
                            GamepadButton("LT", { controller.setTrigger(Trigger.Left, it) }, shoulderModifier, shape = shoulderShape)
                            GamepadButton("LB", { controller.setPressed(XboxButton.LeftBumper, it) }, shoulderModifier, shape = shoulderShape)
                        }
                        Dpad(controller, faceSize, Modifier.align(Alignment.TopEnd).padding(top = clusterTop))
                        Thumbstick(controller::moveLeftStick, Modifier.align(Alignment.BottomStart).size(stickSize))
                    }

                    SafetyPanel(
                        mode = status.mode,
                        onEnableHeld = onEnableHeld,
                        onDisable = onDisable,
                        onEStop = onEStop,
                        onButton = controller::setPressed,
                        modifier = Modifier.width(centerWidth).fillMaxHeight().padding(horizontal = Gap),
                    )

                    // Right side, mirrored: RB RT on top, ABXY toward the middle, stick in the corner
                    Box(Modifier.weight(1f).fillMaxHeight()) {
                        Row(Modifier.align(Alignment.TopEnd), horizontalArrangement = Arrangement.spacedBy(Gap)) {
                            GamepadButton("RB", { controller.setPressed(XboxButton.RightBumper, it) }, shoulderModifier, shape = shoulderShape)
                            GamepadButton("RT", { controller.setTrigger(Trigger.Right, it) }, shoulderModifier, shape = shoulderShape)
                        }
                        FaceButtons(controller, faceSize, Modifier.align(Alignment.TopStart).padding(top = clusterTop))
                        Thumbstick(controller::moveRightStick, Modifier.align(Alignment.BottomEnd).size(stickSize))
                    }
                }
            }
        }
    }
}

// Four buttons in a diamond, used for both the D-pad and ABXY
@Composable
private fun Diamond(
    buttonSize: Dp,
    modifier: Modifier,
    top: @Composable (Modifier) -> Unit,
    left: @Composable (Modifier) -> Unit,
    right: @Composable (Modifier) -> Unit,
    bottom: @Composable (Modifier) -> Unit,
) {
    Box(modifier.size(buttonSize * 3)) {
        top(Modifier.align(Alignment.TopCenter).size(buttonSize))
        left(Modifier.align(Alignment.CenterStart).size(buttonSize))
        right(Modifier.align(Alignment.CenterEnd).size(buttonSize))
        bottom(Modifier.align(Alignment.BottomCenter).size(buttonSize))
    }
}

@Composable
private fun FaceButtons(controller: OnScreenController, buttonSize: Dp, modifier: Modifier = Modifier) {
    Diamond(
        buttonSize, modifier,
        top = { GamepadButton("Y", { down -> controller.setPressed(XboxButton.Y, down) }, it, labelColor = DsColors.FaceY) },
        left = { GamepadButton("X", { down -> controller.setPressed(XboxButton.X, down) }, it, labelColor = DsColors.FaceX) },
        right = { GamepadButton("B", { down -> controller.setPressed(XboxButton.B, down) }, it, labelColor = DsColors.FaceB) },
        bottom = { GamepadButton("A", { down -> controller.setPressed(XboxButton.A, down) }, it, labelColor = DsColors.FaceA) },
    )
}

@Composable
private fun Dpad(controller: OnScreenController, buttonSize: Dp, modifier: Modifier = Modifier) {
    val shape = RoundedCornerShape(8.dp)
    Diamond(
        buttonSize, modifier,
        top = { GamepadButton("▲\uFE0E", { down -> controller.setDpad(DpadDirection.Up, down) }, it, shape = shape) },
        left = { GamepadButton("◀\uFE0E", { down -> controller.setDpad(DpadDirection.Left, down) }, it, shape = shape) },
        right = { GamepadButton("▶\uFE0E", { down -> controller.setDpad(DpadDirection.Right, down) }, it, shape = shape) },
        bottom = { GamepadButton("▼\uFE0E", { down -> controller.setDpad(DpadDirection.Down, down) }, it, shape = shape) },
    )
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
