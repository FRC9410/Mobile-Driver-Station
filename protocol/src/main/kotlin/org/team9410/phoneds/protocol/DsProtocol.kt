package org.team9410.phoneds.protocol

import kotlin.math.roundToInt

// roboRIO driver station UDP protocol (2015+ "comm version 1").
// Sources: frcture community docs, the ds-rs library, and WPILib's own sim decoder
// (allwpilib v2026.2.1, simulation/halsim_ds_socket DSCommPacket.cpp). Used to understand the layout only.
object DsProtocol {
    const val ROBOT_PORT = 1110 // phone -> robot
    const val DS_PORT = 1150 // robot -> phone
    // TCP: the official DS keeps this open. WPILib's sim only turns off the Sim GUI's own
    // driver station (which would overwrite our joysticks) while a client is connected here.
    const val TCP_PORT = 1740
    const val SEND_PERIOD_MS = 20L
    const val COMM_VERSION = 0x01

    // WPILib HAL limits, from hal/DriverStationTypes.h (2026.2.1)
    const val MAX_JOYSTICKS = 6 // HAL_kMaxJoysticks
    const val MAX_AXES = 12 // HAL_kMaxJoystickAxes
    const val MAX_POVS = 12 // HAL_kMaxJoystickPOVs
    const val MAX_BUTTONS = 32 // HAL_JoystickButtons stores buttons in a uint32
}

// Control byte (offset 3) bits
object ControlBits {
    const val ESTOP = 0x80
    const val FMS_ATTACHED = 0x08 // always 0: this app is never on a field
    const val ENABLED = 0x04
    const val MODE_MASK = 0x03
}

// Request byte (offset 4) bits
object RequestBits {
    const val REBOOT_ROBORIO = 0x08
    const val RESTART_CODE = 0x04

    // WPILib's sim only reports the DS as attached when a bit in the top half is set.
    // 0x10 is our best guess at what the official DS sends. VERIFY with a packet capture.
    const val DS_ATTACHED = 0x10
}

enum class RobotMode(val bits: Int) {
    Teleop(0),
    Test(1),
    Autonomous(2),
}

enum class AllianceStation(val wire: Int, val label: String) {
    Red1(0, "Red 1"), Red2(1, "Red 2"), Red3(2, "Red 3"),
    Blue1(3, "Blue 1"), Blue2(4, "Blue 2"), Blue3(5, "Blue 3"),
}

object Axis {
    // -1.0..1.0 -> -128..127, the inverse of WPILib's decoder (negative / 128, positive / 127).
    // Values outside -1..1 are clamped. NaN becomes 0.
    fun toByte(value: Float): Byte {
        if (value.isNaN()) return 0
        val v = value.coerceIn(-1f, 1f)
        val raw = if (v < 0f) (v * 128f).roundToInt() else (v * 127f).roundToInt()
        return raw.coerceIn(-128, 127).toByte()
    }

    // What WPILib will read back for a sent byte
    fun fromByte(raw: Byte): Float = if (raw < 0) raw / 128f else raw / 127f
}

// Sequence number for outgoing packets: 0, 1, ... 65535, then back to 0
class SequenceCounter(start: Int = 0) {
    private var value = start and 0xFFFF

    fun next(): Int {
        val current = value
        value = (value + 1) and 0xFFFF
        return current
    }
}
