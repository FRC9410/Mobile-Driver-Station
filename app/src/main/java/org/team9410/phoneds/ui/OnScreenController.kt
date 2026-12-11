package org.team9410.phoneds.ui

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import org.team9410.phoneds.protocol.Dpad
import org.team9410.phoneds.protocol.DpadDirection
import org.team9410.phoneds.protocol.StickPosition
import org.team9410.phoneds.protocol.XboxButton
import org.team9410.phoneds.protocol.XboxInput
import java.util.concurrent.atomic.AtomicReference

enum class Trigger { Left, Right }

// Holds the on-screen sticks and buttons as one Xbox controller (joystick slot 0).
class OnScreenController {
    var leftStick by mutableStateOf(StickPosition.Center)
        private set
    var rightStick by mutableStateOf(StickPosition.Center)
        private set
    var pressed by mutableStateOf(emptySet<XboxButton>())
        private set
    var triggers by mutableStateOf(emptySet<Trigger>())
        private set
    var dpad by mutableStateOf(emptySet<DpadDirection>())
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

    // Touch triggers are on/off: full pull while held
    fun setTrigger(trigger: Trigger, down: Boolean) {
        triggers = if (down) triggers + trigger else triggers - trigger
        publish()
    }

    fun setDpad(direction: DpadDirection, down: Boolean) {
        dpad = if (down) dpad + direction else dpad - direction
        publish()
    }

    fun reset() {
        leftStick = StickPosition.Center
        rightStick = StickPosition.Center
        pressed = emptySet()
        triggers = emptySet()
        dpad = emptySet()
        publish()
    }

    private fun publish() {
        latest.set(
            XboxInput(
                leftX = leftStick.x,
                leftY = leftStick.y,
                rightX = rightStick.x,
                rightY = rightStick.y,
                leftTrigger = if (Trigger.Left in triggers) 1f else 0f,
                rightTrigger = if (Trigger.Right in triggers) 1f else 0f,
                buttons = pressed,
                pov = Dpad.toPov(dpad),
            ),
        )
    }
}
