package org.team9410.phoneds.protocol

enum class DpadDirection { Up, Right, Down, Left }

object Dpad {
    // Gamepads report the D-pad as two "hat" axes, each -1, 0 or 1. Up is negative Y.
    fun fromHat(hatX: Float, hatY: Float): Set<DpadDirection> = buildSet {
        if (hatX < -0.5f) add(DpadDirection.Left)
        if (hatX > 0.5f) add(DpadDirection.Right)
        if (hatY < -0.5f) add(DpadDirection.Up)
        if (hatY > 0.5f) add(DpadDirection.Down)
    }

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
