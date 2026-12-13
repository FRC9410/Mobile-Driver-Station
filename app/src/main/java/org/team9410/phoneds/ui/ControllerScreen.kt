package org.team9410.phoneds.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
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
import org.team9410.phoneds.protocol.AllianceStation
import org.team9410.phoneds.protocol.DpadDirection
import org.team9410.phoneds.protocol.StickPosition
import org.team9410.phoneds.protocol.XboxButton
import org.team9410.phoneds.protocol.XboxInput
import org.team9410.phoneds.ui.controls.IndicatorChip
import org.team9410.phoneds.ui.controls.StationChooser
import org.team9410.phoneds.ui.controls.StickIndicator
import org.team9410.phoneds.ui.controls.TriggerBar
import org.team9410.phoneds.ui.theme.DriverStationTheme
import org.team9410.phoneds.ui.theme.DsColors

private val ChipHeight = 28.dp
private val ClusterGap = 12.dp

// Controller screen:  [ live controller view ]  [ ENABLE / DISABLE ]  [ STOP ]
// STOP sits on the right edge, closest to the right thumb on a Backbone or Kishi.
// ENABLE stays locked until a controller is connected.
@Composable
fun ControllerScreen(
    status: RobotStatus,
    controllerName: String?,
    input: XboxInput,
    alliance: AllianceStation,
    onAlliance: (AllianceStation) -> Unit,
    onEnableHeld: () -> Unit,
    onClearEStop: () -> Unit,
    onDisable: () -> Unit,
    onEStop: () -> Unit,
    onMenu: () -> Unit,
) {
    DsFrame(status, onMenu) {
        val safetyWidth = maxWidth * 0.2f
        val stopWidth = maxWidth * 0.22f

        Row(Modifier.fillMaxSize(), horizontalArrangement = Arrangement.spacedBy(Gap)) {
            Column(Modifier.weight(1f).fillMaxHeight()) {
                Row(
                    Modifier.fillMaxWidth().height(ChipHeight),
                    horizontalArrangement = Arrangement.Center,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    ControllerBadge(controllerName)
                }
                Spacer(Modifier.height(8.dp))
                StationChooser(
                    alliance,
                    available = status.mode != RobotMode.Enabled,
                    onSelect = onAlliance,
                    modifier = Modifier.fillMaxWidth().height(ChipHeight + 4.dp),
                )
                Box(Modifier.fillMaxWidth().weight(1f), contentAlignment = Alignment.Center) {
                    ControllerView(input)
                }
            }

            Column(Modifier.width(safetyWidth).fillMaxHeight(), verticalArrangement = Arrangement.spacedBy(Gap)) {
                EnableButton(status.mode, controllerName != null && status.canEnable, onEnableHeld, onClearEStop, Modifier.fillMaxWidth().weight(1f))
                DisableButton(onDisable, Modifier.fillMaxWidth().weight(1f))
            }

            StopButton(status.mode, onEStop, Modifier.width(stopWidth).fillMaxHeight())
        }
    }
}

// A small picture of the controller that mirrors what the real one is doing
@Composable
private fun ControllerView(input: XboxInput) {
    BoxWithConstraints(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
        // Middle row is: stick, D-pad, ABXY, stick. Each diamond is 3 * 0.3 = 0.9 stick widths.
        val byWidth = (maxWidth - ClusterGap * 3) / 3.8f
        val byHeight = maxHeight - ChipHeight - ClusterGap * 2
        val stick = minOf(byWidth, byHeight, 140.dp)
        val face = stick * 0.3f
        val chip = Modifier.width(stick * 0.55f).height(ChipHeight)
        val chipShape = RoundedCornerShape(8.dp)
        val pill = RoundedCornerShape(14.dp)
        val held = input.buttons

        Column(horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(ClusterGap)) {
            Row(
                Modifier.width(stick * 3.8f + ClusterGap * 3),
                horizontalArrangement = Arrangement.spacedBy(6.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                TriggerBar("LT", input.leftTrigger, chip)
                IndicatorChip("LB", XboxButton.LeftBumper in held, chip, shape = chipShape)
                Spacer(Modifier.weight(1f))
                IndicatorChip("BACK", XboxButton.Back in held, chip, shape = pill)
                IndicatorChip("START", XboxButton.Start in held, chip, shape = pill)
                Spacer(Modifier.weight(1f))
                IndicatorChip("RB", XboxButton.RightBumper in held, chip, shape = chipShape)
                TriggerBar("RT", input.rightTrigger, chip)
            }
            Row(horizontalArrangement = Arrangement.spacedBy(ClusterGap), verticalAlignment = Alignment.CenterVertically) {
                StickIndicator(StickPosition(input.leftX, input.leftY), Modifier.size(stick))
                DpadIndicator(input.pov, face)
                FaceIndicator(held, face)
                StickIndicator(StickPosition(input.rightX, input.rightY), Modifier.size(stick))
            }
        }
    }
}

@Composable
private fun ControllerBadge(name: String?) {
    Box(Modifier.size(10.dp).background(if (name != null) DsColors.Enabled else DsColors.Warning, CircleShape))
    Spacer(Modifier.width(8.dp))
    Text(
        name ?: "Plug in or pair a controller",
        color = if (name != null) DsColors.Text else DsColors.Warning,
        fontWeight = FontWeight.Medium,
        maxLines = 1,
        overflow = TextOverflow.Ellipsis,
    )
    if (name != null) {
        Text("  ·  hold BACK + START to e-stop", color = DsColors.TextDim, maxLines = 1)
    }
}

@Composable
private fun FaceIndicator(held: Set<XboxButton>, size: Dp) {
    Diamond(
        size, Modifier,
        top = { IndicatorChip("Y", XboxButton.Y in held, it, litColor = DsColors.FaceY) },
        left = { IndicatorChip("X", XboxButton.X in held, it, litColor = DsColors.FaceX) },
        right = { IndicatorChip("B", XboxButton.B in held, it, litColor = DsColors.FaceB) },
        bottom = { IndicatorChip("A", XboxButton.A in held, it, litColor = DsColors.FaceA) },
    )
}

@Composable
private fun DpadIndicator(pov: Int, size: Dp) {
    val shape = RoundedCornerShape(6.dp)
    Diamond(
        size, Modifier,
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

@Preview(widthDp = 860, heightDp = 390)
@Composable
private fun ControllerScreenPreview() {
    DriverStationTheme {
        ControllerScreen(
            RobotStatus(),
            "Backbone One",
            XboxInput(leftY = -0.7f, rightX = 0.5f, rightTrigger = 0.6f, buttons = setOf(XboxButton.A), pov = 90),
            AllianceStation.Red1, {},
            {}, {}, {}, {}, {},
        )
    }
}
