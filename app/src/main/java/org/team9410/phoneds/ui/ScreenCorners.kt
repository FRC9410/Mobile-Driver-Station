package org.team9410.phoneds.ui

import android.os.Build
import android.view.RoundedCorner
import android.view.View
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.unit.Dp

// Radius of the phone's physical screen corners (e.g. a Galaxy S25+), so the border can follow them.
// Android reports this from version 12 on. Older phones get 0, a square border.
@Composable
fun rememberScreenCornerRadius(): Dp {
    val view = LocalView.current
    var radiusPx by remember { mutableIntStateOf(0) }

    DisposableEffect(view) {
        fun read() {
            if (Build.VERSION.SDK_INT < Build.VERSION_CODES.S) return
            val insets = view.rootWindowInsets ?: return
            radiusPx = listOf(
                RoundedCorner.POSITION_TOP_LEFT,
                RoundedCorner.POSITION_TOP_RIGHT,
                RoundedCorner.POSITION_BOTTOM_LEFT,
                RoundedCorner.POSITION_BOTTOM_RIGHT,
            ).maxOf { insets.getRoundedCorner(it)?.radius ?: 0 }
        }
        read()
        // Insets aren't ready until the view is laid out, and change if the phone flips over
        val listener = View.OnLayoutChangeListener { _, _, _, _, _, _, _, _, _ -> read() }
        view.addOnLayoutChangeListener(listener)
        onDispose { view.removeOnLayoutChangeListener(listener) }
    }

    return with(LocalDensity.current) { radiusPx.toDp() }
}
