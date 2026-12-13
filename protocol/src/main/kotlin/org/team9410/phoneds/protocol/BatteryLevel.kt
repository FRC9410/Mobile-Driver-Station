package org.team9410.phoneds.protocol

enum class BatteryState { Good, Low, Critical }

// Robot battery gauge: empty at EMPTY_VOLTS, full at FULL_VOLTS.
object BatteryLevel {
    const val FULL_VOLTS = 13.5f
    const val EMPTY_VOLTS = 11.0f
    // A rested battery under 12.5 V needs charging soon; under 11.5 V swap it
    const val LOW_VOLTS = 12.5f
    const val CRITICAL_VOLTS = 11.5f

    // 0..1 for the gauge fill
    fun fraction(volts: Float): Float {
        if (volts.isNaN()) return 0f
        return ((volts - EMPTY_VOLTS) / (FULL_VOLTS - EMPTY_VOLTS)).coerceIn(0f, 1f)
    }

    fun state(volts: Float): BatteryState = when {
        volts.isNaN() || volts < CRITICAL_VOLTS -> BatteryState.Critical
        volts < LOW_VOLTS -> BatteryState.Low
        else -> BatteryState.Good
    }
}
