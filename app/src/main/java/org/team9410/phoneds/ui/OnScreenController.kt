package org.team9410.phoneds.ui

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import org.team9410.phoneds.protocol.StickPosition
import org.team9410.phoneds.protocol.XboxButton
import org.team9410.phoneds.protocol.XboxInput
import java.util.concurrent.atomic.AtomicReference

// Holds the on-screen sticks and buttons as one Xbox controller (joystick slot 0).
class OnScreenController {
    var leftStick by mutableStateOf(StickPosition.Center)
        private set
    var rightStick by mutableStateOf(StickPosition.Center)
        private set
    var pressed by mutableStateOf(emptySet<XboxButton>())
        private set

    // Latest input for the packet sender to read every tick without waiting on the UI thread
    val latest = AtomicReference(XboxInput.Neutral)

    fun moveLeftStick(p: StickPosition) {
        leftStick = p
        publish()
    }

    fun moveRightStick(p: StickPosition) {
        rightStick = p
        publish()
    }

    fun setPressed(button: XboxButton, down: Boolean) {
        pressed = if (down) pressed + button else pressed - button
        publish()
    }

    fun reset() {
        leftStick = StickPosition.Center
        rightStick = StickPosition.Center
        pressed = emptySet()
        publish()
    }

    private fun publish() {
        latest.set(XboxInput(leftX = leftStick.x, leftY = leftStick.y, rightX = rightStick.x, rightY = rightStick.y, buttons = pressed))
    }
}
