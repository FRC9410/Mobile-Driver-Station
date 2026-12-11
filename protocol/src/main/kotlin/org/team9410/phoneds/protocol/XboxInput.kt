package org.team9410.phoneds.protocol

// Indexes match WPILib's XboxController.Button and XboxController.Axis (wpilibj 2026.2.1),
// so robot code using XboxController or CommandXboxController works unchanged.
enum class XboxButton(val wpilibIndex: Int) {
    A(1), B(2), X(3), Y(4),
    LeftBumper(5), RightBumper(6),
    Back(7), Start(8),
    LeftStick(9), RightStick(10),
}

object XboxAxis {
    const val LEFT_X = 0
    const val LEFT_Y = 1
    const val LEFT_TRIGGER = 2
    const val RIGHT_TRIGGER = 3
    const val RIGHT_X = 4
    const val RIGHT_Y = 5
}

// One snapshot of controller input. Both the on-screen controls and a paired gamepad produce this.
// Sticks run -1..1 with up = negative Y (same as a real Xbox controller). Triggers run 0..1.
// pov is the D-pad as WPILib POV 0: -1 when not pressed, else degrees clockwise from up.
data class XboxInput(
    val leftX: Float = 0f,
    val leftY: Float = 0f,
    val rightX: Float = 0f,
    val rightY: Float = 0f,
    val leftTrigger: Float = 0f,
    val rightTrigger: Float = 0f,
    val buttons: Set<XboxButton> = emptySet(),
    val pov: Int = -1,
) {
    companion object {
        val Neutral = XboxInput()
    }
}
