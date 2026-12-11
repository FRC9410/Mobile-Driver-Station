package org.team9410.phoneds.protocol

import java.io.ByteArrayOutputStream
import java.time.Instant
import java.time.ZoneOffset

// Phone -> robot packet, sent every 20 ms to port 1110.
//
//   0-1  sequence number (big-endian)
//   2    comm version (0x01)
//   3    control: 0x80 e-stop, 0x08 FMS (never set), 0x04 enabled, bits 0-1 mode
//   4    request: reboot / restart code / DS attached
//   5    alliance station
//   6..  tags: [size][id][data], size counts the id byte and data
//
// REVIEW BY HAND: the control byte decides whether the robot moves.
data class ControlPacket(
    val sequence: Int,
    val eStop: Boolean,
    val enabled: Boolean,
    val mode: RobotMode = RobotMode.Teleop,
    val rebootRoboRio: Boolean = false,
    val restartCode: Boolean = false,
    val alliance: AllianceStation = AllianceStation.Red1,
    // Up to 6 slots. Missing or null slots are sent as empty tags, which clears them on the robot.
    val joysticks: List<JoystickState?> = emptyList(),
    // Only sent when the robot asks for the date (StatusPacket.dateRequested)
    val dateTime: Instant? = null,
    val timeZone: String? = null,
) {
    init {
        require(joysticks.size <= DsProtocol.MAX_JOYSTICKS) { "At most ${DsProtocol.MAX_JOYSTICKS} joysticks" }
    }

    val controlByte: Int
        get() {
            var bits = mode.bits and ControlBits.MODE_MASK
            // E-stop and enabled are separate bits. E-stop is sent as-is even if enabled is also true,
            // and the robot always lets e-stop win.
            if (eStop) bits = bits or ControlBits.ESTOP
            if (enabled) bits = bits or ControlBits.ENABLED
            return bits
        }

    val requestByte: Int
        get() {
            var bits = RequestBits.DS_ATTACHED
            if (rebootRoboRio) bits = bits or RequestBits.REBOOT_ROBORIO
            if (restartCode) bits = bits or RequestBits.RESTART_CODE
            return bits
        }

    fun encode(): ByteArray {
        val out = ByteArrayOutputStream(64)
        out.write(sequence shr 8 and 0xFF)
        out.write(sequence and 0xFF)
        out.write(DsProtocol.COMM_VERSION)
        out.write(controlByte)
        out.write(requestByte)
        out.write(alliance.wire)
        // Always all 6 slots, so the robot never keeps a stale value in an unused slot
        for (slot in 0 until DsProtocol.MAX_JOYSTICKS) {
            out.write(Tags.joystick(joysticks.getOrNull(slot)))
        }
        dateTime?.let { out.write(Tags.date(it)) }
        timeZone?.let { out.write(Tags.timeZone(it)) }
        return out.toByteArray()
    }
}

internal object Tags {
    const val JOYSTICK = 0x0c
    const val DATE = 0x0f
    const val TIME_ZONE = 0x10

    private fun tag(id: Int, data: ByteArray): ByteArray {
        require(data.size + 1 <= 0xFF) { "Tag too long" }
        return byteArrayOf((data.size + 1).toByte(), id.toByte()) + data
    }

    // [axis count][axes as int8][button count][button bytes][POV count][POVs as int16 BE].
    // null = empty tag (size 1), which resets the slot.
    fun joystick(state: JoystickState?): ByteArray {
        if (state == null) return tag(JOYSTICK, ByteArray(0))
        val out = ByteArrayOutputStream()
        out.write(state.axes.size)
        state.axes.forEach { out.write(Axis.toByte(it).toInt()) }
        out.write(state.buttons.size)
        out.write(buttonBytes(state.buttons))
        out.write(state.povs.size)
        state.povs.forEach { pov ->
            out.write(pov shr 8 and 0xFF)
            out.write(pov and 0xFF)
        }
        return tag(JOYSTICK, out.toByteArray())
    }

    // Buttons packed into ceil(count / 8) bytes, big-endian: button 1 is bit 0 of the LAST byte.
    fun buttonBytes(buttons: List<Boolean>): ByteArray {
        val byteCount = (buttons.size + 7) / 8
        val bytes = ByteArray(byteCount)
        buttons.forEachIndexed { i, pressed ->
            if (pressed) {
                val index = byteCount - 1 - i / 8
                bytes[index] = (bytes[index].toInt() or (1 shl (i % 8))).toByte()
            }
        }
        return bytes
    }

    // [microseconds u32 BE][sec][min][hour][day][month 0-11][year - 1900], all UTC
    fun date(instant: Instant): ByteArray {
        val t = instant.atOffset(ZoneOffset.UTC)
        val micros = t.nano / 1000
        val data = byteArrayOf(
            (micros shr 24).toByte(), (micros shr 16).toByte(), (micros shr 8).toByte(), micros.toByte(),
            t.second.toByte(), t.minute.toByte(), t.hour.toByte(),
            t.dayOfMonth.toByte(), (t.monthValue - 1).toByte(), (t.year - 1900).toByte(),
        )
        return tag(DATE, data)
    }

    fun timeZone(name: String): ByteArray = tag(TIME_ZONE, name.toByteArray(Charsets.US_ASCII))
}
