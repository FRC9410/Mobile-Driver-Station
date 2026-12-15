package org.team9410.phoneds.ui.controls

import androidx.compose.foundation.background
import androidx.compose.foundation.text.BasicText
import androidx.compose.foundation.text.TextAutoSize
import androidx.compose.foundation.border
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.gestures.waitForUpOrCancellation
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlinx.coroutines.launch
import org.team9410.phoneds.ui.theme.DsColors

const val ENABLE_HOLD_NANOS = 1_000_000_000L
const val CLEAR_ESTOP_HOLD_NANOS = 5_000_000_000L
const val REBOOT_HOLD_NANOS = 2_000_000_000L

// Fires only after a continuous hold of holdNanos (1 s for ENABLE, 5 s to clear e-stop). Releasing early cancels.
// Timed with frame timestamps, so a frozen UI can't fire it and the phone's animation speed setting can't shorten it.
// This is a UI guard only. The safety controller (Phase 3) checks the hold again on its own.
@Composable
fun HoldButton(
    available: Boolean,
    label: String,
    hint: String?,
    holdNanos: Long,
    accent: Color,
    onHoldComplete: () -> Unit,
    modifier: Modifier = Modifier,
) {
    var progress by remember { mutableFloatStateOf(0f) }
    val currentOnHoldComplete by rememberUpdatedState(onHoldComplete)
    val scope = rememberCoroutineScope()
    val shape = RoundedCornerShape(12.dp)

    Box(
        modifier
            .clip(shape)
            .background(DsColors.ControlFill)
            .border(2.dp, if (available) accent else DsColors.ControlOutline, shape)
            // Keyed on holdNanos too: when the button switches between CLEAR E-STOP and ENABLE,
            // any hold in progress is cancelled and the finger has to lift and press again.
            .pointerInput(available, holdNanos) {
                if (!available) return@pointerInput
                awaitEachGesture {
                    awaitFirstDown().consume()
                    val timer = scope.launch {
                        val start = withFrameNanos { it }
                        while (true) {
                            val elapsed = withFrameNanos { it } - start
                            progress = (elapsed.toFloat() / holdNanos).coerceAtMost(1f)
                            if (elapsed >= holdNanos) {
                                currentOnHoldComplete()
                                break
                            }
                        }
                    }
                    try {
                        waitForUpOrCancellation()
                    } finally {
                        timer.cancel()
                        progress = 0f
                    }
                }
            },
        contentAlignment = Alignment.Center,
    ) {
        Box(
            Modifier
                .align(Alignment.CenterStart)
                .fillMaxHeight()
                .fillMaxWidth(progress)
                .background(accent.copy(alpha = 0.45f)),
        )
        Column(Modifier.padding(horizontal = 6.dp), horizontalAlignment = Alignment.CenterHorizontally) {
            // Shrinks to fit so a long label like CLEAR E-STOP isn't cut off on a narrow button
            BasicText(
                label,
                style = TextStyle(
                    color = if (available) DsColors.Text else DsColors.TextDim,
                    fontWeight = FontWeight.Black,
                ),
                maxLines = 1,
                autoSize = TextAutoSize.StepBased(minFontSize = 10.sp, maxFontSize = 16.sp),
            )
            if (hint != null) {
                Text(hint, color = DsColors.TextDim, fontSize = 11.sp, maxLines = 1)
            }
        }
    }
}
