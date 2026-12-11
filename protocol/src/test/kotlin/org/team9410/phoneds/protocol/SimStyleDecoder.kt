package org.team9410.phoneds.protocol

// Test-only reader that follows the steps WPILib's sim uses to read a DS packet
// (allwpilib v2026.2.1 halsim_ds_socket), so tests can check what the robot side would see.
// Written from a description of that code, not copied from it.
data class SimView(
    val sequence: Int,
    val enabled: Boolean,
    val eStop: Boolean,
    val test: Boolean,
    val autonomous: Boolean,
    val dsAttached: Boolean,
    val allianceWire: Int,
    val joysticks: List<JoystickState?>,
    val otherTagIds: List<Int>,
)

object SimStyleDecoder {
    fun read(packet: ByteArray): SimView {
        fun u(i: Int) = packet[i].toInt() and 0xFF
        val control = u(3)
        val joysticks = MutableList<JoystickState?>(DsProtocol.MAX_JOYSTICKS) { null }
        val other = mutableListOf<Int>()
        var slot = 0
        var pos = 6
        while (pos < packet.size) {
            val size = u(pos)
            val id = u(pos + 1)
            if (id == Tags.JOYSTICK) {
                joysticks[slot++] = if (size == 1) null else readJoystick(packet, pos + 2)
            } else {
                other += id
            }
            pos += size + 1
        }
        return SimView(
            sequence = (u(0) shl 8) or u(1),
            enabled = control and 0x04 != 0,
            eStop = control and 0x80 != 0,
            test = control and 0x01 != 0,
            autonomous = control and 0x02 != 0,
            dsAttached = u(4) and 0xF0 != 0,
            allianceWire = u(5),
            joysticks = joysticks,
            otherTagIds = other,
        )
    }

    private fun readJoystick(p: ByteArray, start: Int): JoystickState {
        var i = start
        val axisCount = p[i++].toInt() and 0xFF
        val axes = List(axisCount) { Axis.fromByte(p[i++]) }
        val buttonCount = p[i++].toInt() and 0xFF
        val byteCount = (buttonCount + 7) / 8
        var combined = 0L
        repeat(byteCount) { combined = (combined shl 8) or (p[i++].toLong() and 0xFF) }
        val buttons = List(buttonCount) { b -> combined shr b and 1L == 1L }
        val povCount = p[i++].toInt() and 0xFF
        val povs = List(povCount) {
            val v = ((p[i].toInt() and 0xFF) shl 8) or (p[i + 1].toInt() and 0xFF)
            i += 2
            v.toShort().toInt()
        }
        return JoystickState(axes, buttons, povs)
    }
}
