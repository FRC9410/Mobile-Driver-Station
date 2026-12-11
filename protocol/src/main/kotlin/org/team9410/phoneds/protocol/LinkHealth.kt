package org.team9410.phoneds.protocol

// What the phone knows about the robot from its replies
data class LinkSnapshot(
    val connected: Boolean = false,
    // Was connected, then replies stopped
    val connectionLost: Boolean = false,
    val robotCodeRunning: Boolean = false,
    val batteryVolts: Float? = null,
    val robotEnabled: Boolean = false,
    val robotEStopped: Boolean = false,
    val dateRequested: Boolean = false,
)

// Tracks robot replies. Connected = a reply arrived in the last REPLY_TIMEOUT_NANOS.
// Not thread-safe: call it from one thread (the send loop).
class LinkHealth {
    private var lastReply: StatusPacket? = null
    private var lastReplyNanos = 0L
    private var everConnected = false

    fun onReply(packet: StatusPacket, nowNanos: Long) {
        lastReply = packet
        lastReplyNanos = nowNanos
        everConnected = true
    }

    // New address or network: forget the old robot
    fun reset() {
        lastReply = null
        everConnected = false
    }

    fun snapshot(nowNanos: Long): LinkSnapshot {
        val reply = lastReply
        val fresh = reply != null && nowNanos - lastReplyNanos <= REPLY_TIMEOUT_NANOS
        if (!fresh || reply == null) return LinkSnapshot(connectionLost = everConnected)
        return LinkSnapshot(
            connected = true,
            robotCodeRunning = reply.robotCodeRunning,
            batteryVolts = reply.batteryVolts,
            robotEnabled = reply.enabled,
            robotEStopped = reply.eStopped,
            dateRequested = reply.dateRequested,
        )
    }

    companion object {
        // 25 missed replies at 20 ms
        const val REPLY_TIMEOUT_NANOS = 500_000_000L
    }
}
