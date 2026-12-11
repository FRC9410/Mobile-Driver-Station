package org.team9410.phoneds.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import org.team9410.phoneds.protocol.DpadDirection
import org.team9410.phoneds.protocol.StickPosition
import org.team9410.phoneds.protocol.XboxButton
import org.team9410.phoneds.protocol.XboxInput
import org.team9410.phoneds.ui.controls.IndicatorChip
import org.team9410.phoneds.ui.controls.StickIndicator
import org.team9410.phoneds.ui.controls.TriggerBar
import org.team9410.phoneds.ui.theme.DriverStationTheme
import org.team9410.phoneds.ui.theme.DsColors

// Controller screen: same layout as touch, but the sides only show what the real controller is doing.
// ENABLE stays locked until a controller is connected.
@Composable
fun ControllerScreen(
    status: RobotStatus,
    controllerName: String?,
    input: XboxInput,
    onEnableHeld: () -> Unit,
    onDisable: () -> Unit,
    onEStop: () -> Unit,
    onMenu: () -> Unit,
) {
    DsFrame(status, onMenu) {
        val layout = SideLayout(maxWidth, maxHeight)
        val shoulderModifier = Modifier.width(layout.shoulderWidth).height(ShoulderHeight)
        val shoulderShape = RoundedCornerShape(10.dp)
        val pill = RoundedCornerShape(17.dp)
        val smallButton = Modifier.width(layout.shoulderWidth).height(34.dp)
        val held = input.buttons

        Row(Modifier.fillMaxSize()) {
            Box(Modifier.weight(1f).fillMaxHeight()) {
                Row(Modifier.align(Alignment.TopStart), horizontalArrangement = Arrangement.spacedBy(Gap)) {
                    TriggerBar("LT", input.leftTrigger, shoulderModifier)
                    IndicatorChip("LB", XboxButton.LeftBumper in held, shoulderModifier, shape = shoulderShape)
                }
                DpadIndicator(input.pov, layout.faceSize, Modifier.align(Alignment.TopEnd).padding(top = layout.clusterTop))
                StickIndicator(
                    StickPosition(input.leftX, input.leftY),
                    Modifier.align(Alignment.BottomStart).size(layout.stickSize),
                )
                IndicatorChip("BACK", XboxButton.Back in held, smallButton.align(Alignment.BottomEnd), shape = pill)
            }

            SafetyPanel(
                mode = status.mode,
                canEnable = controllerName != null,
                onEnableHeld = onEnableHeld,
                onDisable = onDisable,
                onEStop = onEStop,
                modifier = Modifier.width(layout.centerWidth).fillMaxHeight().padding(horizontal = Gap),
            ) {
                ControllerBadge(controllerName)
            }

            Box(Modifier.weight(1f).fillMaxHeight()) {
                Row(Modifier.align(Alignment.TopEnd), horizontalArrangement = Arrangement.spacedBy(Gap)) {
                    IndicatorChip("RB", XboxButton.RightBumper in held, shoulderModifier, shape = shoulderShape)
                    TriggerBar("RT", input.rightTrigger, shoulderModifier)
                }
                FaceIndicator(held, layout.faceSize, Modifier.align(Alignment.TopStart).padding(top = layout.clusterTop))
                StickIndicator(
                    StickPosition(input.rightX, input.rightY),
                    Modifier.align(Alignment.BottomEnd).size(layout.stickSize),
                )
                IndicatorChip("START", XboxButton.Start in held, smallButton.align(Alignment.BottomStart), shape = pill)
            }
        }
    }
}

@Composable
private fun ControllerBadge(name: String?) {
    Box(Modifier.size(10.dp).background(if (name != null) DsColors.Enabled else DsColors.Warning, CircleShape))
    Spacer(Modifier.width(2.dp))
    Text(
        name ?: "Plug in or pair a controller",
        color = if (name != null) DsColors.Text else DsColors.Warning,
        fontWeight = FontWeight.Medium,
        maxLines = 1,
        overflow = TextOverflow.Ellipsis,
    )
}

@Composable
private fun FaceIndicator(held: Set<XboxButton>, size: Dp, modifier: Modifier) {
    Diamond(
        size, modifier,
        top = { IndicatorChip("Y", XboxButton.Y in held, it, litColor = DsColors.FaceY) },
        left = { IndicatorChip("X", XboxButton.X in held, it, litColor = DsColors.FaceX) },
        right = { IndicatorChip("B", XboxButton.B in held, it, litColor = DsColors.FaceB) },
        bottom = { IndicatorChip("A", XboxButton.A in held, it, litColor = DsColors.FaceA) },
    )
}

@Composable
private fun DpadIndicator(pov: Int, size: Dp, modifier: Modifier) {
    val shape = RoundedCornerShape(8.dp)
    Diamond(
        size, modifier,
        top = { IndicatorChip(ARROW_UP, povIncludes(pov, DpadDirection.Up), it, shape = shape) },
        left = { IndicatorChip(ARROW_LEFT, povIncludes(pov, DpadDirection.Left), it, shape = shape) },
        right = { IndicatorChip(ARROW_RIGHT, povIncludes(pov, DpadDirection.Right), it, shape = shape) },
        bottom = { IndicatorChip(ARROW_DOWN, povIncludes(pov, DpadDirection.Down), it, shape = shape) },
    )
}

// Which arrows to light for a POV angle (diagonals light two)
private fun povIncludes(pov: Int, direction: DpadDirection): Boolean = when (direction) {
    DpadDirection.Up -> pov == 315 || pov == 0 || pov == 45
    DpadDirection.Right -> pov in 45..135
    DpadDirection.Down -> pov in 135..225
    DpadDirection.Left -> pov in 225..315
}

@Preview(widthDp = 800, heightDp = 360)
@Composable
private fun ControllerScreenPreview() {
    DriverStationTheme {
        ControllerScreen(
            RobotStatus(),
            "Backbone One",
            XboxInput(leftY = -0.7f, rightX = 0.5f, rightTrigger = 0.6f, buttons = setOf(XboxButton.A), pov = 90),
            {}, {}, {}, {},
        )
    }
}
