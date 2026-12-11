package org.team9410.phoneds.protocol

// Robot -> phone reply, sent to port 1150 for every packet the robot gets.
//
//   0-1  sequence number (echo of ours)
//   2    comm version
//   3    status: 0x80 e-stopped, 0x10 brownout, 0x08 code initializing, 0x04 enabled, bits 0-1 mode
//   4    trace: 0x20 robot code, 0x10 is roboRIO, 0x08 test, 0x04 auto, 0x02 teleop, 0x01 disabled
//   5-6  battery: volts = byte 5 + byte 6 / 256
//   7    0x01 = robot wants the date and time zone tags
//   8..  tags (rumble, CPU, CAN...), not read yet
data class StatusPacket(
    val sequence: Int,
    val commVersion: Int,
    val eStopped: Boolean,
    val brownout: Boolean,
    val codeInitializing: Boolean,
    val enabled: Boolean,
    val mode: RobotMode?,
    val robotCodeRunning: Boolean,
    val isRoboRio: Boolean,
    val batteryVolts: Float,
    val dateRequested: Boolean,
) {
    companion object {
        const val HEADER_SIZE = 8

        // Returns null for anything too short. Never throws, whatever bytes arrive.
        fun decode(bytes: ByteArray, length: Int = bytes.size): StatusPacket? {
            if (length < HEADER_SIZE || length > bytes.size) return null
            fun u(i: Int) = bytes[i].toInt() and 0xFF
            val status = u(3)
            val trace = u(4)
            return StatusPacket(
                sequence = (u(0) shl 8) or u(1),
                commVersion = u(2),
                eStopped = status and 0x80 != 0,
                brownout = status and 0x10 != 0,
                codeInitializing = status and 0x08 != 0,
                enabled = status and 0x04 != 0,
                mode = RobotMode.entries.firstOrNull { it.bits == status and 0x03 },
                robotCodeRunning = trace and 0x20 != 0,
                isRoboRio = trace and 0x10 != 0,
                batteryVolts = u(5) + u(6) / 256f,
                dateRequested = u(7) == 0x01,
            )
        }
    }
}
