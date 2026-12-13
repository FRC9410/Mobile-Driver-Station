package org.team9410.phoneds.protocol

import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Test

class BatteryLevelTest {
    @Test
    fun fullAt13Point5() {
        assertEquals(1f, BatteryLevel.fraction(13.5f))
        assertEquals(1f, BatteryLevel.fraction(14.2f))
        assertEquals(0.5f, BatteryLevel.fraction(12.25f), 0.001f)
        assertEquals(0f, BatteryLevel.fraction(11.0f))
        assertEquals(0f, BatteryLevel.fraction(7.0f))
        assertEquals(0f, BatteryLevel.fraction(Float.NaN))
    }

    @Test
    fun states() {
        assertEquals(BatteryState.Good, BatteryLevel.state(12.5f))
        assertEquals(BatteryState.Low, BatteryLevel.state(12.49f))
        assertEquals(BatteryState.Low, BatteryLevel.state(11.5f))
        assertEquals(BatteryState.Critical, BatteryLevel.state(11.49f))
    }
}
