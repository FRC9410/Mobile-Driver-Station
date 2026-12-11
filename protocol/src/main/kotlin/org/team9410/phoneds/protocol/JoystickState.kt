package org.team9410.phoneds.protocol

// One joystick slot as the robot sees it.
// axes: -1.0..1.0. buttons[0] is WPILib button 1. povs: -1 when not pressed, else 0..315 degrees.
data class JoystickState(
    val axes: List<Float> = emptyList(),
    val buttons: List<Boolean> = emptyList(),
    val povs: List<Int> = emptyList(),
) {
    init {
        require(axes.size <= DsProtocol.MAX_AXES) { "At most ${DsProtocol.MAX_AXES} axes" }
        require(buttons.size <= DsProtocol.MAX_BUTTONS) { "At most ${DsProtocol.MAX_BUTTONS} buttons" }
        require(povs.size <= DsProtocol.MAX_POVS) { "At most ${DsProtocol.MAX_POVS} POVs" }
    }

    companion object {
        // The phone's controller as an Xbox controller: 6 axes, 10 buttons, 1 POV,
        // in WPILib's XboxController order so robot code works unchanged.
        fun fromXbox(input: XboxInput): JoystickState {
            val axes = MutableList(6) { 0f }
            axes[XboxAxis.LEFT_X] = input.leftX
            axes[XboxAxis.LEFT_Y] = input.leftY
            axes[XboxAxis.LEFT_TRIGGER] = input.leftTrigger
            axes[XboxAxis.RIGHT_TRIGGER] = input.rightTrigger
            axes[XboxAxis.RIGHT_X] = input.rightX
            axes[XboxAxis.RIGHT_Y] = input.rightY
            val buttons = List(XboxButton.entries.size) { i ->
                XboxButton.entries.first { it.wpilibIndex == i + 1 } in input.buttons
            }
            return JoystickState(axes, buttons, listOf(input.pov))
        }
    }
}
