package org.team9410.phoneds.protocol

enum class DpadDirection { Up, Right, Down, Left }

object Dpad {
    // WPILib POV: -1 when nothing is pressed, else degrees clockwise from up (0, 45, ... 315).
    // Opposite directions held together cancel out.
    fun toPov(pressed: Set<DpadDirection>): Int {
        val up = DpadDirection.Up in pressed && DpadDirection.Down !in pressed
        val down = DpadDirection.Down in pressed && DpadDirection.Up !in pressed
        val right = DpadDirection.Right in pressed && DpadDirection.Left !in pressed
        val left = DpadDirection.Left in pressed && DpadDirection.Right !in pressed
        return when {
            up && right -> 45
            down && right -> 135
            down && left -> 225
            up && left -> 315
            up -> 0
            right -> 90
            down -> 180
            left -> 270
            else -> -1
        }
    }
}
