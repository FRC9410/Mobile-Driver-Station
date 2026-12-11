package org.team9410.phoneds.ui

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraintsScope
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.unit.dp
import org.team9410.phoneds.ui.theme.DsColors

val ShoulderHeight = 40.dp
val Gap = 8.dp

// Shared by the touch and controller screens: state-colored border, status bar,
// a buzz on every robot state change, and the space below for the screen's own layout.
@Composable
fun DsFrame(
    status: RobotStatus,
    onMenu: () -> Unit,
    content: @Composable BoxWithConstraintsScope.() -> Unit,
) {
    val haptic = LocalHapticFeedback.current
    var lastMode by remember { mutableStateOf(status.mode) }
    LaunchedEffect(status.mode) {
        if (status.mode != lastMode) {
            haptic.performHapticFeedback(HapticFeedbackType.LongPress)
            lastMode = status.mode
        }
    }

    Box(
        Modifier
            .fillMaxSize()
            .background(DsColors.Background)
            .border(6.dp, borderColor(status))
            .padding(6.dp)
            .safeDrawingPadding(),
    ) {
        Column(Modifier.fillMaxSize()) {
            StatusBar(status, onMenu, Modifier.fillMaxWidth().height(36.dp))
            BoxWithConstraints(Modifier.fillMaxWidth().weight(1f).padding(Gap), content = content)
        }
    }
}

// Grey disabled, green enabled, red e-stopped, flashing amber when the robot connection drops
@Composable
private fun borderColor(status: RobotStatus) = if (status.connectionLost && status.mode != RobotMode.EStopped) {
    val flash by rememberInfiniteTransition(label = "flash").animateFloat(
        initialValue = 0f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(tween(400), RepeatMode.Reverse),
        label = "flash",
    )
    lerp(DsColors.Warning.copy(alpha = 0.25f), DsColors.Warning, flash)
} else {
    animateColorAsState(modeColor(status.mode), label = "border").value
}
