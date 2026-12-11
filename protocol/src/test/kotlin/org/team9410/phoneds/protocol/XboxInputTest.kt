package org.team9410.phoneds.protocol

import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Test

class XboxInputTest {
    // Guards the WPILib mapping from accidental edits
    @Test
    fun buttonIndexesMatchWpilib() {
        val expected = listOf(1, 2, 3, 4, 5, 6, 7, 8, 9, 10)
        assertEquals(expected, XboxButton.entries.map { it.wpilibIndex })
    }

    @Test
    fun axisIndexesMatchWpilib() {
        assertEquals(
            listOf(0, 1, 2, 3, 4, 5),
            listOf(XboxAxis.LEFT_X, XboxAxis.LEFT_Y, XboxAxis.LEFT_TRIGGER, XboxAxis.RIGHT_TRIGGER, XboxAxis.RIGHT_X, XboxAxis.RIGHT_Y),
        )
    }

    @Test
    fun neutralIsAllZero() {
        val n = XboxInput.Neutral
        assertEquals(listOf(0f, 0f, 0f, 0f, 0f, 0f), listOf(n.leftX, n.leftY, n.rightX, n.rightY, n.leftTrigger, n.rightTrigger))
        assertEquals(emptySet<XboxButton>(), n.buttons)
        assertEquals(-1, n.pov)
    }
}
