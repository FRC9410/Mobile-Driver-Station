package org.team9410.phoneds.ui.controls

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlin.math.hypot
import org.team9410.phoneds.protocol.StickPosition
import org.team9410.phoneds.ui.theme.DsColors

const val KNOB_FRACTION = 0.38f

// Stick base and knob, shared by the touch thumbstick and the controller view
fun DrawScope.drawStick(position: StickPosition) {
    val baseRadius = size.minDimension / 2f
    val knobRadius = baseRadius * KNOB_FRACTION
    val travel = baseRadius - knobRadius
    val stroke = 2.dp.toPx()
    drawCircle(DsColors.ControlFill, baseRadius)
    drawCircle(DsColors.ControlOutline, baseRadius - stroke / 2, style = Stroke(stroke))
    // Stick values can reach the corners of a square; keep the knob inside the round base
    val length = hypot(position.x, position.y)
    val scale = if (length > 1f) travel / length else travel
    drawCircle(
        color = if (position == StickPosition.Center) DsColors.Knob else DsColors.KnobActive,
        radius = knobRadius,
        center = center + Offset(position.x * scale, position.y * scale),
    )
}

// Shows where a real controller's stick is. Not touchable.
@Composable
fun StickIndicator(position: StickPosition, modifier: Modifier = Modifier) {
    Box(modifier.drawBehind { drawStick(position) })
}

// Lights up while a controller button is held
@Composable
fun IndicatorChip(
    label: String,
    lit: Boolean,
    modifier: Modifier = Modifier,
    litColor: Color = DsColors.KnobActive,
    shape: Shape = CircleShape,
) {
    Box(
        modifier
            .clip(shape)
            .background(if (lit) litColor.copy(alpha = 0.35f) else DsColors.ControlFill)
            .border(2.dp, if (lit) litColor else DsColors.ControlOutline, shape),
        contentAlignment = Alignment.Center,
    ) {
        Text(label, color = if (lit) DsColors.Text else DsColors.TextDim, fontWeight = FontWeight.Bold, fontSize = 13.sp)
    }
}

// Trigger pull from 0 to 1, filled left to right
@Composable
fun TriggerBar(label: String, value: Float, modifier: Modifier = Modifier) {
    val shape = RoundedCornerShape(10.dp)
    Box(
        modifier
            .clip(shape)
            .background(DsColors.ControlFill)
            .border(2.dp, if (value > 0f) DsColors.KnobActive else DsColors.ControlOutline, shape),
        contentAlignment = Alignment.Center,
    ) {
        Box(
            Modifier
                .align(Alignment.CenterStart)
                .fillMaxHeight()
                .fillMaxWidth(value.coerceIn(0f, 1f))
                .background(DsColors.KnobActive.copy(alpha = 0.35f)),
        )
        Text(label, color = DsColors.Text, fontWeight = FontWeight.Bold)
    }
}
