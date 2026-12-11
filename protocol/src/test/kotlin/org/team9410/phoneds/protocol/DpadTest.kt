package org.team9410.phoneds.protocol

import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Test
import org.team9410.phoneds.protocol.DpadDirection.Down
import org.team9410.phoneds.protocol.DpadDirection.Left
import org.team9410.phoneds.protocol.DpadDirection.Right
import org.team9410.phoneds.protocol.DpadDirection.Up

class DpadTest {
    @Test
    fun nothingPressedIsMinusOne() = assertEquals(-1, Dpad.toPov(emptySet()))

    @Test
    fun singleDirections() {
        assertEquals(0, Dpad.toPov(setOf(Up)))
        assertEquals(90, Dpad.toPov(setOf(Right)))
        assertEquals(180, Dpad.toPov(setOf(Down)))
        assertEquals(270, Dpad.toPov(setOf(Left)))
    }

    @Test
    fun diagonals() {
        assertEquals(45, Dpad.toPov(setOf(Up, Right)))
        assertEquals(135, Dpad.toPov(setOf(Down, Right)))
        assertEquals(225, Dpad.toPov(setOf(Down, Left)))
        assertEquals(315, Dpad.toPov(setOf(Up, Left)))
    }

    @Test
    fun oppositesCancel() {
        assertEquals(-1, Dpad.toPov(setOf(Up, Down)))
        assertEquals(-1, Dpad.toPov(setOf(Left, Right)))
        assertEquals(90, Dpad.toPov(setOf(Up, Down, Right)))
        assertEquals(-1, Dpad.toPov(setOf(Up, Down, Left, Right)))
    }
}
