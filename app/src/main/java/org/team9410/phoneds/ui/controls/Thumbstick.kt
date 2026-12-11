package org.team9410.phoneds.ui.controls

import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.layout.Box
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.unit.dp
import org.team9410.phoneds.protocol.StickMath
import org.team9410.phoneds.protocol.StickPosition
import org.team9410.phoneds.ui.theme.DsColors

private const val KNOB_FRACTION = 0.38f

// On-screen thumbstick. The value is the finger's offset from where it first touched,
// so the driver doesn't have to land exactly on the center. Lifting or losing the finger snaps it to 0.
@Composable
fun Thumbstick(onChange: (StickPosition) -> Unit, modifier: Modifier = Modifier) {
    var position by remember { mutableStateOf(StickPosition.Center) }
    val currentOnChange by rememberUpdatedState(onChange)

    fun update(p: StickPosition) {
        position = p
        currentOnChange(p)
    }

    Box(
        modifier
            .pointerInput(Unit) {
                awaitEachGesture {
                    val down = awaitFirstDown()
                    down.consume()
                    val baseRadius = size.width.coerceAtMost(size.height) / 2f
                    val travel = baseRadius * (1f - KNOB_FRACTION)
                    try {
                        while (true) {
                            val event = awaitPointerEvent()
                            // Follow only the finger that started this gesture
                            val change = event.changes.firstOrNull { it.id == down.id }
                            if (change == null || !change.pressed) break
                            val d = change.position - down.position
                            update(StickMath.toPosition(d.x, d.y, travel))
                            change.consume()
                        }
                    } finally {
                        update(StickPosition.Center)
                    }
                }
            }
            .drawBehind {
                val baseRadius = size.minDimension / 2f
                val knobRadius = baseRadius * KNOB_FRACTION
                val travel = baseRadius - knobRadius
                val stroke = 2.dp.toPx()
                drawCircle(DsColors.ControlFill, baseRadius)
                drawCircle(DsColors.ControlOutline, baseRadius - stroke / 2, style = Stroke(stroke))
                drawCircle(
                    color = if (position == StickPosition.Center) DsColors.Knob else DsColors.KnobActive,
                    radius = knobRadius,
                    center = center + Offset(position.x * travel, position.y * travel),
                )
            },
    )
}
