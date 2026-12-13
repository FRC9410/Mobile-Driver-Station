package org.team9410.phoneds.ui.controls

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import org.team9410.phoneds.protocol.AllianceStation
import org.team9410.phoneds.ui.theme.DsColors

// Which side and station the robot is on. Robot code reads it as the alliance.
// Locked while enabled, since changing sides flips which way the robot drives.
@Composable
fun StationChooser(
    selected: AllianceStation,
    available: Boolean,
    onSelect: (AllianceStation) -> Unit,
    modifier: Modifier = Modifier,
) {
    Row(modifier.alpha(if (available) 1f else 0.45f), verticalAlignment = Alignment.CenterVertically) {
        Text("Station", color = DsColors.TextDim, fontSize = 13.sp, fontWeight = FontWeight.Bold)
        Spacer(Modifier.width(8.dp))
        AllianceStation.entries.forEach { station ->
            val red = station.wire < AllianceStation.Blue1.wire
            val color = if (red) DsColors.AllianceRed else DsColors.AllianceBlue
            val isSelected = station == selected
            val shape = RoundedCornerShape(8.dp)
            Box(
                Modifier
                    .weight(1f)
                    .fillMaxHeight()
                    .padding(horizontal = 3.dp)
                    .clip(shape)
                    .background(if (isSelected) color else DsColors.ControlFill)
                    .border(1.5.dp, color, shape)
                    .clickable(enabled = available) { onSelect(station) },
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
