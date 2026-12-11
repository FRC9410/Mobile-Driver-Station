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
import androidx.compose.ui.input.pointer.pointerInput
import org.team9410.phoneds.protocol.StickMath
import org.team9410.phoneds.protocol.StickPosition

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
            .drawBehind { drawStick(position) },
    )
}
