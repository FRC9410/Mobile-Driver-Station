package org.team9410.phoneds.ui

import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.Layout
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import org.team9410.phoneds.R
import org.team9410.phoneds.protocol.ControllerName
import org.team9410.phoneds.protocol.BatteryState
import org.team9410.phoneds.protocol.BatteryLevel
import org.team9410.phoneds.settings.LocalTeamSettings
import org.team9410.phoneds.ui.theme.DsColors
import java.util.Locale

@Composable
fun StatusBar(
    status: RobotStatus,
    onMenu: () -> Unit,
    modifier: Modifier = Modifier,
    sidePadding: Dp = 12.dp,
    // Controller screen only: which controller is connected (null = none)
    showController: Boolean = false,
    controllerName: String? = null,
) {
    // Sides first, then the state label in the true center. If the sides are too wide for that,
    // the label moves into the gap between them and the controller name shortens to fit.
    Layout(
        content = {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(16.dp),
            ) {
                StatusLight(status.connected, if (status.connected) "Robot" else "No robot")
                StatusLight(status.codeRunning, "Code")
                if (showController) ControllerLight(controllerName, Modifier.weight(1f, fill = false))
                BatteryGauge(status.batteryVolts)
            }
            Text(
                modeLabel(status.mode),
                color = modeColor(status.mode),
                fontWeight = FontWeight.Black,
                fontSize = 18.sp,
                letterSpacing = 1.sp,
                maxLines = 1,
            )
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(16.dp),
            ) {
                // Why it disabled on its own, or why ENABLE won't work
                status.note?.let { note ->
                    Text(
                        note.uppercase(),
                        color = DsColors.Warning,
                        fontSize = 11.sp,
                        fontWeight = FontWeight.Bold,
                        maxLines = 1,
                        modifier = Modifier
                            .background(DsColors.Warning.copy(alpha = 0.15f), RoundedCornerShape(4.dp))
                            .padding(horizontal = 6.dp, vertical = 2.dp),
                    )
                }
                // The team number is the menu button. Going back to the menu always disables first.
                Row(
                    Modifier
                        .clip(RoundedCornerShape(6.dp))
                        .background(DsColors.ControlFill)
                        .clickable(onClick = onMenu)
                        .padding(horizontal = 8.dp, vertical = 3.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    val team = LocalTeamSettings.current
                    if (team.isPowerhouse) {
                        Image(
                            painterResource(R.drawable.powerhouse_logo),
                            contentDescription = null,
                            modifier = Modifier.height(24.dp),
                        )
                        Spacer(Modifier.width(6.dp))
                    }
                    Text("${team.teamNumber}", color = DsColors.Accent, fontWeight = FontWeight.Black)
                    Text("  ‹ MENU", color = DsColors.TextDim, fontSize = 11.sp, fontWeight = FontWeight.Bold)
                }
            }
        },
        modifier = modifier.background(DsColors.Bar).padding(horizontal = sidePadding),
    ) { measurables, constraints ->
        val (leftM, modeM, rightM) = measurables
        val loose = constraints.copy(minWidth = 0, minHeight = 0)
        val gap = 16.dp.roundToPx()
        val width = constraints.maxWidth
        val right = rightM.measure(loose)
        val mode = modeM.measure(loose)
        val left = leftM.measure(loose.copy(maxWidth = (width - right.width - mode.width - 2 * gap).coerceAtLeast(0)))
        val height = maxOf(left.height, mode.height, right.height).coerceIn(constraints.minHeight, constraints.maxHeight)
        val leftEnd = left.width + gap
        val rightStart = width - right.width - gap
        val modeX = ((width - mode.width) / 2).coerceIn(leftEnd, maxOf(leftEnd, rightStart - mode.width))
        layout(width, height) {
            left.place(0, (height - left.height) / 2)
            mode.place(modeX, (height - mode.height) / 2)
            right.place(width - right.width, (height - right.height) / 2)
        }
    }
}

@Composable
private fun StatusLight(on: Boolean, label: String) {
    Row(verticalAlignment = Alignment.CenterVertically) {
        Box(
            Modifier
                .size(10.dp)
                .background(if (on) DsColors.Enabled else DsColors.EStop, CircleShape),
        )
        Spacer(Modifier.width(6.dp))
        Text(label, color = DsColors.Text)
    }
}

// Battery icon that fills up to BatteryLevel.FULL_VOLTS (13.5 V), with the voltage next to it
@Composable
private fun BatteryGauge(volts: Float?) {
    val color = when (volts?.let(BatteryLevel::state)) {
        null -> DsColors.TextDim
        BatteryState.Good -> DsColors.Enabled
        BatteryState.Low -> DsColors.Warning
        BatteryState.Critical -> DsColors.EStop
    }
    val shape = RoundedCornerShape(3.dp)
    Row(verticalAlignment = Alignment.CenterVertically) {
        Box(
            Modifier
                .size(width = 24.dp, height = 12.dp)
                .border(1.5.dp, color, shape)
                .padding(2.dp),
        ) {
            Box(
                Modifier
                    .fillMaxHeight()
                    .fillMaxWidth(volts?.let(BatteryLevel::fraction) ?: 0f)
                    .background(color, RoundedCornerShape(1.dp)),
            )
        }
        // Battery tip
        Box(Modifier.size(width = 2.dp, height = 6.dp).background(color, RoundedCornerShape(topEnd = 1.dp, bottomEnd = 1.dp)))
        Spacer(Modifier.width(6.dp))
        Text(
            volts?.let { String.format(Locale.US, "%.1f V", it) } ?: "-- V",
            color = DsColors.Text,
            fontWeight = FontWeight.Medium,
        )
    }
}

// Green with the controller's name, or amber when none is connected
@Composable
private fun ControllerLight(name: String?, modifier: Modifier = Modifier) {
    Row(modifier, verticalAlignment = Alignment.CenterVertically) {
        Box(Modifier.size(10.dp).background(if (name != null) DsColors.Enabled else DsColors.Warning, CircleShape))
        Spacer(Modifier.width(6.dp))
        Text(
            name?.let(ControllerName::short) ?: "No controller",
            color = if (name != null) DsColors.Text else DsColors.Warning,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier.widthIn(max = 150.dp),
        )
    }
}

fun modeLabel(mode: RobotMode): String = when (mode) {
    RobotMode.Disabled -> "DISABLED"
    RobotMode.Enabled -> "ENABLED"
    RobotMode.EStopped -> "E-STOPPED"
}

fun modeColor(mode: RobotMode): Color = when (mode) {
    RobotMode.Disabled -> DsColors.Disabled
    RobotMode.Enabled -> DsColors.Enabled
    RobotMode.EStopped -> DsColors.EStop
}
