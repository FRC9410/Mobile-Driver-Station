package org.team9410.phoneds.input

import android.content.Context
import android.hardware.input.InputManager
import android.os.Handler
import android.os.Looper
import android.view.InputDevice
import android.view.KeyEvent
import android.view.MotionEvent
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import org.team9410.phoneds.protocol.ComboHold
import org.team9410.phoneds.protocol.Dpad
import org.team9410.phoneds.protocol.DpadDirection
import org.team9410.phoneds.protocol.StickMath
import org.team9410.phoneds.protocol.StickPosition
import org.team9410.phoneds.protocol.XboxButton
import org.team9410.phoneds.protocol.XboxInput
import java.util.concurrent.atomic.AtomicReference

// Reads a plugged-in or paired gamepad (Backbone, Kishi, Xbox...) as one Xbox controller.
// The activity forwards its key and motion events here. onControllerLost runs when a gamepad disconnects.
// onEStopCombo runs when BACK + START are held together for 0.3 s, in any mode.
class GamepadInput(
    context: Context,
    private val onControllerLost: () -> Unit,
    private val onEStopCombo: () -> Unit,
) : InputManager.InputDeviceListener {
    private val gamepadIds = mutableSetOf<Int>()
    private val handler = Handler(Looper.getMainLooper())
    private val eStopCombo = ComboHold(ComboHold.ESTOP_HOLD_NANOS)
    private val checkEStopLater = Runnable { checkEStopCombo() }

    // Name of the connected controller, or null when none is plugged in
    var controllerName by mutableStateOf<String?>(null)
        private set
    var input by mutableStateOf(XboxInput.Neutral)
        private set

    // Latest input for the packet sender to read every tick without waiting on the UI thread
    val latest = AtomicReference(XboxInput.Neutral)

    private var left = StickPosition.Center
    private var right = StickPosition.Center
    private var leftTriggerAxis = 0f
    private var rightTriggerAxis = 0f
    private var buttons = emptySet<XboxButton>()
    private var hatDpad = emptySet<DpadDirection>()
    private var keyDpad = emptySet<DpadDirection>()
    // For controllers whose triggers are buttons, not axes
    private var leftTriggerKey = false
    private var rightTriggerKey = false

    init {
        context.getSystemService(InputManager::class.java).registerInputDeviceListener(this, null)
        InputDevice.getDeviceIds().forEach(::onInputDeviceAdded)
    }

    fun onMotion(event: MotionEvent): Boolean {
        if (event.deviceId !in gamepadIds || event.action != MotionEvent.ACTION_MOVE) return false
        // Some controllers show up as more than one device (e.g. gamepad plus motion sensor or touchpad).
        // Only read axes this device actually has, so events from the other part can't reset them to 0.
        val device = event.device
        fun axis(a: Int): Float? = if (device?.getMotionRange(a) != null) event.getAxisValue(a) else null

        val x = axis(MotionEvent.AXIS_X)
        val y = axis(MotionEvent.AXIS_Y)
        if (x != null && y != null) left = StickMath.toPosition(x, y, 1f)
        // Most controllers put the right stick on Z / RZ, some on RX / RY
        val rx = axis(MotionEvent.AXIS_Z) ?: axis(MotionEvent.AXIS_RX)
        val ry = axis(MotionEvent.AXIS_RZ) ?: axis(MotionEvent.AXIS_RY)
        if (rx != null && ry != null) right = StickMath.toPosition(rx, ry, 1f)
        listOfNotNull(axis(MotionEvent.AXIS_LTRIGGER), axis(MotionEvent.AXIS_BRAKE)).maxOrNull()?.let { leftTriggerAxis = it }
        listOfNotNull(axis(MotionEvent.AXIS_RTRIGGER), axis(MotionEvent.AXIS_GAS)).maxOrNull()?.let { rightTriggerAxis = it }
        val hatX = axis(MotionEvent.AXIS_HAT_X)
        val hatY = axis(MotionEvent.AXIS_HAT_Y)
        if (hatX != null && hatY != null) hatDpad = Dpad.fromHat(hatX, hatY)
        publish()
        return true
    }

    // Swallows every gamepad key, even unmapped ones, so B or the controller's home button can't leave the app
    fun onKey(event: KeyEvent): Boolean {
        if (event.deviceId !in gamepadIds) return false
        val down = when (event.action) {
            KeyEvent.ACTION_DOWN -> true
            KeyEvent.ACTION_UP -> false
            else -> return true
        }
        buttonFor(event.keyCode)?.let { buttons = if (down) buttons + it else buttons - it }
        dpadFor(event.keyCode)?.let { keyDpad = if (down) keyDpad + it else keyDpad - it }
        when (event.keyCode) {
            KeyEvent.KEYCODE_BUTTON_L2 -> leftTriggerKey = down
            KeyEvent.KEYCODE_BUTTON_R2 -> rightTriggerKey = down
        }
        publish()
        checkEStopCombo()
        return true
    }

    // No key event arrives while both buttons stay held, so a timer runs the check again
    // at the exact moment the hold time is up.
    private fun checkEStopCombo() {
        handler.removeCallbacks(checkEStopLater)
        val now = System.nanoTime()
        val held = XboxButton.Back in buttons && XboxButton.Start in buttons
        if (eStopCombo.update(held, now)) {
            onEStopCombo()
            return
        }
        eStopCombo.remainingNanos(now)?.let { nanos ->
            handler.postDelayed(checkEStopLater, nanos / 1_000_000 + 1)
        }
    }

    // Lets go of everything, e.g. when the app leaves the screen
    fun reset() {
        left = StickPosition.Center
        right = StickPosition.Center
        leftTriggerAxis = 0f
        rightTriggerAxis = 0f
        buttons = emptySet()
        hatDpad = emptySet()
        keyDpad = emptySet()
        leftTriggerKey = false
        rightTriggerKey = false
        publish()
        checkEStopCombo()
    }

    override fun onInputDeviceAdded(deviceId: Int) {
        if (isGamepad(InputDevice.getDevice(deviceId))) {
            gamepadIds += deviceId
            updateName()
        }
    }

    override fun onInputDeviceRemoved(deviceId: Int) {
        if (gamepadIds.remove(deviceId)) {
            reset()
            updateName()
            onControllerLost()
        }
    }

    override fun onInputDeviceChanged(deviceId: Int) {
        val nowGamepad = isGamepad(InputDevice.getDevice(deviceId))
        if (nowGamepad && deviceId !in gamepadIds) onInputDeviceAdded(deviceId)
        if (!nowGamepad && deviceId in gamepadIds) onInputDeviceRemoved(deviceId)
    }

    private fun updateName() {
        controllerName = gamepadIds.firstOrNull()?.let { InputDevice.getDevice(it)?.name ?: "Controller" }
    }

    private fun publish() {
        val next = XboxInput(
            leftX = left.x,
            leftY = left.y,
            rightX = right.x,
            rightY = right.y,
            leftTrigger = if (leftTriggerKey) 1f else leftTriggerAxis.coerceIn(0f, 1f),
            rightTrigger = if (rightTriggerKey) 1f else rightTriggerAxis.coerceIn(0f, 1f),
            buttons = buttons,
            pov = Dpad.toPov(hatDpad + keyDpad),
        )
        input = next
        latest.set(next)
    }

    private companion object {
        fun isGamepad(device: InputDevice?): Boolean {
            if (device == null || device.isVirtual) return false
            val s = device.sources
            return s and InputDevice.SOURCE_GAMEPAD == InputDevice.SOURCE_GAMEPAD ||
                s and InputDevice.SOURCE_JOYSTICK == InputDevice.SOURCE_JOYSTICK
        }

        // Android gamepad keys to WPILib Xbox buttons 1-10
        fun buttonFor(keyCode: Int): XboxButton? = when (keyCode) {
            KeyEvent.KEYCODE_BUTTON_A -> XboxButton.A
            KeyEvent.KEYCODE_BUTTON_B -> XboxButton.B
            KeyEvent.KEYCODE_BUTTON_X -> XboxButton.X
            KeyEvent.KEYCODE_BUTTON_Y -> XboxButton.Y
            KeyEvent.KEYCODE_BUTTON_L1 -> XboxButton.LeftBumper
            KeyEvent.KEYCODE_BUTTON_R1 -> XboxButton.RightBumper
            KeyEvent.KEYCODE_BUTTON_SELECT, KeyEvent.KEYCODE_BACK -> XboxButton.Back
            KeyEvent.KEYCODE_BUTTON_START -> XboxButton.Start
            KeyEvent.KEYCODE_BUTTON_THUMBL -> XboxButton.LeftStick
            KeyEvent.KEYCODE_BUTTON_THUMBR -> XboxButton.RightStick
            else -> null
        }

        // Some controllers send the D-pad as keys instead of hat axes
        fun dpadFor(keyCode: Int): DpadDirection? = when (keyCode) {
            KeyEvent.KEYCODE_DPAD_UP -> DpadDirection.Up
            KeyEvent.KEYCODE_DPAD_DOWN -> DpadDirection.Down
            KeyEvent.KEYCODE_DPAD_LEFT -> DpadDirection.Left
            KeyEvent.KEYCODE_DPAD_RIGHT -> DpadDirection.Right
            else -> null
        }
    }
}
