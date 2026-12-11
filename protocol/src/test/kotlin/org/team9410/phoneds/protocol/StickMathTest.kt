package org.team9410.phoneds.protocol

import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Test
import kotlin.math.sqrt

class StickMathTest {
    private val r = 100f
    private val eps = 1e-5f

    private fun assertPos(expectedX: Float, expectedY: Float, actual: StickPosition) {
        assertEquals(expectedX, actual.x, eps, "x")
        assertEquals(expectedY, actual.y, eps, "y")
    }

    @Test
    fun centerIsZero() = assertPos(0f, 0f, StickMath.toPosition(0f, 0f, r))

    @Test
    fun edgesAreFullScale() {
        assertPos(1f, 0f, StickMath.toPosition(100f, 0f, r))
        assertPos(-1f, 0f, StickMath.toPosition(-100f, 0f, r))
        assertPos(0f, 1f, StickMath.toPosition(0f, 100f, r))
    }

    @Test
    fun pushingUpIsNegativeY() = assertPos(0f, -1f, StickMath.toPosition(0f, -100f, r))

    @Test
    fun halfwayIsHalf() = assertPos(0.5f, 0f, StickMath.toPosition(50f, 0f, r))

    @Test
    fun outsideCircleClampsAndKeepsDirection() {
        assertPos(1f, 0f, StickMath.toPosition(300f, 0f, r))
        val d = 1f / sqrt(2f)
        assertPos(d, -d, StickMath.toPosition(500f, -500f, r))
    }

    @Test
    fun insideDeadbandIsZero() = assertPos(0f, 0f, StickMath.toPosition(4.9f, 0f, r))

    @Test
    fun justOutsideDeadbandPassesThrough() = assertPos(0.051f, 0f, StickMath.toPosition(5.1f, 0f, r))

    @Test
    fun badInputIsZero() {
        assertPos(0f, 0f, StickMath.toPosition(50f, 0f, 0f))
        assertPos(0f, 0f, StickMath.toPosition(Float.NaN, 0f, r))
        assertPos(0f, 0f, StickMath.toPosition(0f, Float.POSITIVE_INFINITY, r))
    }
}
