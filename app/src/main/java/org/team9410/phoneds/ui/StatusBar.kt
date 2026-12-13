package org.team9410.phoneds.ui

import androidx.compose.foundation.Image
import androidx.compose.foundation.background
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
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import org.team9410.phoneds.R
import org.team9410.phoneds.protocol.ControllerName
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
    // A Box, not a Row, so the state label sits in the true center no matter how wide the sides are
    Box(modifier.background(DsColors.Bar).padding(horizontal = sidePadding)) {
        Row(
            Modifier.align(Alignment.CenterStart),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(16.dp),
        ) {
            // Going back to the menu always disables first
            Text(
                "MENU",
                color = DsColors.Text,
                fontSize = 12.sp,
                fontWeight = FontWeight.Bold,
                modifier = Modifier
                    .clip(RoundedCornerShape(6.dp))
                    .background(DsColors.ControlFill)
                    .clickable(onClick = onMenu)
                    .padding(horizontal = 10.dp, vertical = 5.dp),
            )
            StatusLight(status.connected, if (status.connected) "Robot" else "No robot")
            StatusLight(status.codeRunning, "Code")
            Text(
                status.batteryVolts?.let { String.format(Locale.US, "%.1f V", it) } ?: "-- V",
                color = DsColors.Text,
                fontWeight = FontWeight.Medium,
            )
            if (showController) ControllerLight(controllerName)
        }
        Text(
            modeLabel(status.mode),
            color = modeColor(status.mode),
            fontWeight = FontWeight.Black,
            fontSize = 18.sp,
            letterSpacing = 1.sp,
            modifier = Modifier.align(Alignment.Center),
        )
        Row(
            Modifier.align(Alignment.CenterEnd),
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
            Row(verticalAlignment = Alignment.CenterVertically) {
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
            }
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

// Green with the controller's name, or amber when none is connected
@Composable
private fun ControllerLight(name: String?) {
    Row(verticalAlignment = Alignment.CenterVertically) {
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
