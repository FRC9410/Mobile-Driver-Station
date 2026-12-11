package org.team9410.phoneds.ui.controls

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import org.team9410.phoneds.ui.theme.DsColors

// Momentary controller button: pressed while a finger is on it.
@Composable
fun GamepadButton(
    label: String,
    onPressedChange: (Boolean) -> Unit,
    modifier: Modifier = Modifier,
    labelColor: Color = DsColors.Text,
    shape: Shape = CircleShape,
) {
    var pressed by remember { mutableStateOf(false) }
    val currentOnPressedChange by rememberUpdatedState(onPressedChange)
    val haptic = LocalHapticFeedback.current

    Box(
        modifier
            .clip(shape)
            .background(if (pressed) DsColors.ControlPressed else DsColors.ControlFill)
            .border(2.dp, if (pressed) labelColor else DsColors.ControlOutline, shape)
            .pointerInput(Unit) {
                awaitEachGesture {
                    val down = awaitFirstDown()
                    down.consume()
                    pressed = true
                    currentOnPressedChange(true)
                    haptic.performHapticFeedback(HapticFeedbackType.VirtualKey)
                    try {
                        // Held until that finger lifts, even if it slides off the button,
                        // like a real trigger. (waitForUpOrCancellation would let go at the edge.)
                        while (true) {
                            val change = awaitPointerEvent().changes.firstOrNull { it.id == down.id }
                            if (change == null || !change.pressed) break
                            change.consume()
                        }
                    } finally {
                        pressed = false
                        currentOnPressedChange(false)
                    }
                }
            },
        contentAlignment = Alignment.Center,
    ) {
        Text(label, color = labelColor, fontWeight = FontWeight.Bold)
    }
}
