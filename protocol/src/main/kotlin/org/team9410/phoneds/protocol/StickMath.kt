package org.team9410.phoneds.protocol

import kotlin.math.abs
import kotlin.math.max
import kotlin.math.sqrt

data class StickPosition(val x: Float, val y: Float) {
    companion object {
        val Center = StickPosition(0f, 0f)
    }
}

object StickMath {
    // Small phone-side deadband. Robot code keeps its own.
    const val DEADBAND = 0.05f

    // Turns a finger offset (pixels from where the touch started) into stick values.
    // Screen Y grows downward, so pushing up gives negative Y, like a real Xbox stick.
    // The finger moves in a circle, but the output fills a square, so a full diagonal is (1, 1) like a
    // real stick's corners. Robot code that cubes each axis would otherwise make diagonals very weak.
    fun toPosition(dx: Float, dy: Float, radius: Float, deadband: Float = DEADBAND): StickPosition {
        if (radius <= 0f || !dx.isFinite() || !dy.isFinite()) return StickPosition.Center
        var x = dx / radius
        var y = dy / radius
        val magnitude = sqrt(x * x + y * y)
        if (magnitude < deadband) return StickPosition.Center
        // Clamp to the unit circle, keeping the direction
        if (magnitude > 1f) {
            x /= magnitude
            y /= magnitude
        }
        // Stretch the circle to the square: same direction, longest axis reaches the full magnitude
        val stretch = sqrt(x * x + y * y) / max(abs(x), abs(y))
        return StickPosition((x * stretch).coerceIn(-1f, 1f), (y * stretch).coerceIn(-1f, 1f))
    }
}
