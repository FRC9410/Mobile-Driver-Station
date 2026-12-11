package org.team9410.phoneds.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import org.team9410.phoneds.ui.theme.DriverStationTheme
import org.team9410.phoneds.ui.theme.DsColors

enum class InputMode { Controller, Touch }

// First screen: pick how to drive. The robot is always disabled here.
@Composable
fun ModeSelectScreen(
    controllerName: String?,
    teamNumber: Int,
    onSelect: (InputMode) -> Unit,
    onPairBluetooth: () -> Unit,
) {
    Column(
        Modifier
            .fillMaxSize()
            .background(DsColors.Background)
            .safeDrawingPadding()
            .padding(24.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center,
    ) {
        Text("Driver Station", color = DsColors.Text, fontSize = 28.sp, fontWeight = FontWeight.Black)
        Text("Team $teamNumber · How do you want to drive?", color = DsColors.TextDim)
        Spacer(Modifier.height(24.dp))

        Row(Modifier.height(180.dp), horizontalArrangement = Arrangement.spacedBy(16.dp)) {
            ModeCard(
                title = "Controller",
                description = "USB-C (Backbone, Kishi) or Bluetooth gamepad",
                statusText = controllerName ?: "No controller connected",
                statusColor = if (controllerName != null) DsColors.Enabled else DsColors.TextDim,
                onClick = { onSelect(InputMode.Controller) },
                modifier = Modifier.width(280.dp).fillMaxHeight(),
            )
            ModeCard(
                title = "Touch",
                description = "On-screen sticks and buttons",
                statusText = null,
                statusColor = DsColors.TextDim,
                onClick = { onSelect(InputMode.Touch) },
                modifier = Modifier.width(280.dp).fillMaxHeight(),
            )
        }

        Spacer(Modifier.height(16.dp))
        Text(
            "Pair Bluetooth controller",
            color = DsColors.FaceX,
            fontWeight = FontWeight.Bold,
            modifier = Modifier
                .clip(RoundedCornerShape(8.dp))
                .clickable(onClick = onPairBluetooth)
                .padding(horizontal = 12.dp, vertical = 8.dp),
        )
    }
}

@Composable
private fun ModeCard(
    title: String,
    description: String,
    statusText: String?,
    statusColor: Color,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val shape = RoundedCornerShape(16.dp)
    Column(
        modifier
            .clip(shape)
            .background(DsColors.ControlFill)
            .border(2.dp, DsColors.ControlOutline, shape)
            .clickable(onClick = onClick)
            .padding(20.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center,
    ) {
        Text(title, color = DsColors.Text, fontSize = 24.sp, fontWeight = FontWeight.Black)
        Spacer(Modifier.height(6.dp))
        Text(description, color = DsColors.TextDim, textAlign = TextAlign.Center)
        if (statusText != null) {
            Spacer(Modifier.height(14.dp))
            Row(verticalAlignment = Alignment.CenterVertically) {
                Box(Modifier.size(10.dp).background(statusColor, CircleShape))
                Spacer(Modifier.width(6.dp))
                Text(statusText, color = statusColor, fontWeight = FontWeight.Medium, maxLines = 1)
            }
        }
    }
}

@Preview(widthDp = 800, heightDp = 360)
@Composable
private fun ModeSelectScreenPreview() {
    DriverStationTheme { ModeSelectScreen("Backbone One", 9410, {}, {}) }
}
