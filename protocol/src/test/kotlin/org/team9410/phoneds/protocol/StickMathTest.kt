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
        assertPos(1f, -1f, StickMath.toPosition(500f, -500f, r))
    }

    @Test
    fun fullDiagonalReachesTheCorner() {
        val d = 100f / sqrt(2f)
        assertPos(1f, -1f, StickMath.toPosition(d, -d, r))
        assertPos(-1f, 1f, StickMath.toPosition(-d, d, r))
    }

    @Test
    fun halfDiagonalIsHalfOnEachAxis() {
        val d = 50f / sqrt(2f)
        assertPos(0.5f, 0.5f, StickMath.toPosition(d, d, r))
    }

    @Test
    fun keepsDirectionBetweenAxes() {
        // Full push at a shallow angle: x is full, y keeps the same ratio
        val p = StickMath.toPosition(100f * 0.9578f, 100f * 0.2873f, r)
        assertEquals(1f, p.x, 1e-3f)
        assertEquals(0.2873f / 0.9578f, p.y, 1e-3f)
    }

    @Test
    fun neverLeavesTheSquare() {
        for (deg in 0 until 360 step 5) {
            val a = Math.toRadians(deg.toDouble())
            val p = StickMath.toPosition((200 * kotlin.math.cos(a)).toFloat(), (200 * kotlin.math.sin(a)).toFloat(), r)
            assert(p.x in -1f..1f && p.y in -1f..1f) { "deg=$deg $p" }
            assertEquals(1f, maxOf(kotlin.math.abs(p.x), kotlin.math.abs(p.y)), 1e-4f, "deg=$deg")
        }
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
