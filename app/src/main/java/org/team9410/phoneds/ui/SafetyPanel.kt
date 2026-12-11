package org.team9410.phoneds.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import org.team9410.phoneds.ui.controls.HoldToEnableButton
import org.team9410.phoneds.ui.theme.DsColors

// Center column: a top row (BACK / START, or the controller name), the big STOP, then DISABLE / ENABLE.
// canEnable is false when the input isn't ready, e.g. controller mode with no controller.
@Composable
fun SafetyPanel(
    mode: RobotMode,
    canEnable: Boolean,
    onEnableHeld: () -> Unit,
    onDisable: () -> Unit,
    onEStop: () -> Unit,
    modifier: Modifier = Modifier,
    top: @Composable RowScope.() -> Unit,
) {
    Column(modifier, verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Row(
            Modifier.fillMaxWidth().height(34.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalAlignment = Alignment.CenterVertically,
            content = top,
        )

        StopButton(mode, onEStop, Modifier.fillMaxWidth().weight(1f))

        Row(Modifier.fillMaxWidth().height(56.dp), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            DisableButton(onDisable, Modifier.weight(1f).fillMaxHeight())
            EnableButton(mode, canEnable, onEnableHeld, Modifier.weight(1f).fillMaxHeight())
        }
    }
}

// The pieces below are shared with the controller screen, which lays them out differently

@Composable
fun StopButton(mode: RobotMode, onEStop: () -> Unit, modifier: Modifier = Modifier) {
    ActOnTouchButton(
        label = if (mode == RobotMode.EStopped) "E-STOPPED\nrestart app\nto clear" else "STOP",
        color = DsColors.EStop,
        filled = true,
        fontSizeSp = if (mode == RobotMode.EStopped) 18 else 40,
        onTouch = onEStop,
        modifier = modifier,
    )
}

@Composable
fun DisableButton(onDisable: () -> Unit, modifier: Modifier = Modifier) {
    ActOnTouchButton(label = "DISABLE", color = DsColors.Disabled, onTouch = onDisable, modifier = modifier)
}

@Composable
fun EnableButton(mode: RobotMode, canEnable: Boolean, onEnableHeld: () -> Unit, modifier: Modifier = Modifier) {
    HoldToEnableButton(
        available = mode == RobotMode.Disabled && canEnable,
        label = when (mode) {
            RobotMode.Disabled -> if (canEnable) "ENABLE" else "NO INPUT"
            RobotMode.Enabled -> "ENABLED"
            RobotMode.EStopped -> "LOCKED"
        },
        hint = if (mode == RobotMode.Disabled && canEnable) "hold 1 s" else null,
        onHoldComplete = onEnableHeld,
        modifier = modifier,
    )
}

// Fires the moment a finger lands, not on release, so stopping is never delayed
@Composable
private fun ActOnTouchButton(
    label: String,
    color: Color,
    onTouch: () -> Unit,
    modifier: Modifier = Modifier,
    filled: Boolean = false,
    fontSizeSp: Int = 16,
) {
    val currentOnTouch by rememberUpdatedState(onTouch)
    val haptic = LocalHapticFeedback.current
    val shape = RoundedCornerShape(12.dp)
    Box(
        modifier
            .clip(shape)
            .background(if (filled) color else DsColors.ControlFill)
            .border(2.dp, color, shape)
            .pointerInput(Unit) {
                awaitEachGesture {
                    awaitFirstDown().consume()
                    currentOnTouch()
                    haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                }
            },
        contentAlignment = Alignment.Center,
    ) {
        Text(
            label,
            color = DsColors.Text,
            fontWeight = FontWeight.Black,
            fontSize = fontSizeSp.sp,
            textAlign = TextAlign.Center,
            maxLines = 3,
        )
    }
}
