package org.team9410.phoneds.ui

import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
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
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import org.team9410.phoneds.R
import org.team9410.phoneds.protocol.AllianceStation
import org.team9410.phoneds.settings.POWERHOUSE_TEAM
import org.team9410.phoneds.ui.theme.DriverStationTheme
import org.team9410.phoneds.ui.theme.DsColors

enum class InputMode { Controller, Touch }

// First screen: logo on the left, how to drive on the right. The robot is always disabled here.
@Composable
fun ModeSelectScreen(
    controllerName: String?,
    teamNumber: Int,
    connectionText: String,
    alliance: AllianceStation,
    onAlliance: (AllianceStation) -> Unit,
    onSelect: (InputMode) -> Unit,
    onPairBluetooth: () -> Unit,
    onSettings: () -> Unit,
) {
    Row(
        Modifier
            .fillMaxSize()
            .background(DsColors.Background)
            .padding(horizontal = 40.dp, vertical = 24.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(40.dp),
    ) {
        Column(Modifier.weight(1f), horizontalAlignment = Alignment.CenterHorizontally) {
            if (teamNumber == POWERHOUSE_TEAM) {
                Image(
                    painterResource(R.drawable.powerhouse_logo),
                    contentDescription = "Team 9410 Powerhouse",
                    modifier = Modifier.fillMaxWidth().widthIn(max = 360.dp),
                )
            } else {
                // Other teams get their number in place of the Powerhouse logo
                Text("TEAM", color = DsColors.TextDim, fontWeight = FontWeight.Bold, fontSize = 16.sp, letterSpacing = 4.sp)
                Text("$teamNumber", color = DsColors.Text, fontWeight = FontWeight.Black, fontSize = 96.sp)
            }
            Spacer(Modifier.height(12.dp))
            Text("DRIVER STATION", color = DsColors.Accent, fontWeight = FontWeight.Black, fontSize = 18.sp, letterSpacing = 4.sp)
        }

        Column(Modifier.weight(1f).fillMaxHeight(), verticalArrangement = Arrangement.Center) {
            StationChooser(alliance, onAlliance)
            Spacer(Modifier.height(10.dp))
            ModeCard(
                title = "Controller",
                description = "USB-C or Bluetooth: Xbox, PlayStation",
                statusText = controllerName ?: "No controller connected",
                statusColor = if (controllerName != null) DsColors.Enabled else DsColors.TextDim,
                onClick = { onSelect(InputMode.Controller) },
                // Pairing is only offered while nothing is connected
                action = if (controllerName == null) {
                    { PillButton("Pair Bluetooth controller", onPairBluetooth) }
                } else {
                    null
                },
            )
            Spacer(Modifier.height(10.dp))
            ModeCard(
                title = "Touch",
                description = "On-screen sticks and buttons",
                statusText = null,
                statusColor = DsColors.TextDim,
                onClick = { onSelect(InputMode.Touch) },
            )
            Spacer(Modifier.height(10.dp))
            SettingsButton(teamNumber, connectionText, onSettings)
        }
    }
}

@Composable
private fun ModeCard(
    title: String,
    description: String,
    statusText: String?,
    statusColor: Color,
    onClick: () -> Unit,
    action: (@Composable () -> Unit)? = null,
) {
    val shape = RoundedCornerShape(14.dp)
    Row(
        Modifier
            .fillMaxWidth()
            .height(IntrinsicSize.Min)
            .clip(shape)
            .background(DsColors.ControlFill)
            .border(1.dp, DsColors.ControlOutline, shape)
            .clickable(onClick = onClick),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        // Gold edge, like the logo's lightning bolt
        Box(Modifier.width(6.dp).fillMaxHeight().background(DsColors.Accent))
        Column(Modifier.weight(1f).padding(horizontal = 16.dp, vertical = 12.dp)) {
            Text(title, color = DsColors.Text, fontSize = 22.sp, fontWeight = FontWeight.Black)
            Text(description, color = DsColors.TextDim, fontSize = 13.sp)
            if (statusText != null) {
                Spacer(Modifier.height(4.dp))
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Box(Modifier.size(8.dp).background(statusColor, CircleShape))
                    Spacer(Modifier.width(6.dp))
                    Text(statusText, color = statusColor, fontSize = 13.sp, fontWeight = FontWeight.Medium, maxLines = 1)
                }
            }
            if (action != null) {
                Spacer(Modifier.height(8.dp))
                action()
            }
        }
        Text("›", color = DsColors.Accent, fontSize = 32.sp, modifier = Modifier.padding(end = 16.dp))
    }
}

// Which side and station the robot is on. Robot code reads it as the alliance.
@Composable
private fun StationChooser(selected: AllianceStation, onSelect: (AllianceStation) -> Unit) {
    Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
        Text("Station", color = DsColors.TextDim, fontSize = 13.sp, fontWeight = FontWeight.Bold)
        Spacer(Modifier.width(10.dp))
        AllianceStation.entries.forEach { station ->
            val red = station.wire < AllianceStation.Blue1.wire
            val color = if (red) DsColors.AllianceRed else DsColors.AllianceBlue
            val isSelected = station == selected
            val shape = RoundedCornerShape(10.dp)
            Box(
                Modifier
                    .weight(1f)
                    .padding(horizontal = 3.dp)
                    .clip(shape)
                    .background(if (isSelected) color else DsColors.ControlFill)
                    .border(1.5.dp, color, shape)
                    .clickable { onSelect(station) }
                    .padding(vertical = 8.dp),
                contentAlignment = Alignment.Center,
            ) {
                Text(
                    station.label,
                    color = if (isSelected) Color.White else DsColors.Text,
                    fontWeight = FontWeight.Black,
                    fontSize = 13.sp,
                    maxLines = 1,
                )
            }
        }
    }
}

@Composable
private fun PillButton(text: String, onClick: () -> Unit) {
    val shape = RoundedCornerShape(16.dp)
    Text(
        text,
        color = DsColors.Accent,
        fontWeight = FontWeight.Bold,
        fontSize = 13.sp,
        maxLines = 1,
        modifier = Modifier
            .clip(shape)
            .border(1.5.dp, DsColors.Accent, shape)
            .clickable(onClick = onClick)
            .padding(horizontal = 14.dp, vertical = 6.dp),
    )
}

// Gold-outlined row so Settings is easy to find, with the current team and robot address
@Composable
private fun SettingsButton(teamNumber: Int, connectionText: String, onClick: () -> Unit) {
    val shape = RoundedCornerShape(14.dp)
    Row(
        Modifier
            .fillMaxWidth()
            .clip(shape)
            .background(DsColors.Accent.copy(alpha = 0.10f))
            .border(2.dp, DsColors.Accent, shape)
            .clickable(onClick = onClick)
            .padding(horizontal = 16.dp, vertical = 10.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        // \uFE0E keeps the gear a plain symbol, not an emoji
        Text("⚙\uFE0E", color = DsColors.Accent, fontSize = 26.sp)
        Spacer(Modifier.width(12.dp))
        Column(Modifier.weight(1f)) {
            Text("Settings", color = DsColors.Text, fontSize = 18.sp, fontWeight = FontWeight.Black)
            Text("Team $teamNumber · $connectionText", color = DsColors.TextDim, fontSize = 13.sp, maxLines = 1)
        }
        Text("›", color = DsColors.Accent, fontSize = 28.sp)
    }
}

@Preview(widthDp = 860, heightDp = 390)
@Composable
private fun ModeSelectScreenPreview() {
    DriverStationTheme { ModeSelectScreen(null, 9410, "10.94.10.2", AllianceStation.Red1, {}, {}, {}, {}) }
}
