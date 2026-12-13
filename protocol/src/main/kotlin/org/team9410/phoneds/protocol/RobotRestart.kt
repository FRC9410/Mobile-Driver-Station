package org.team9410.phoneds.protocol

enum class RestartKind(val busyLabel: String) {
    // Request bit 0x08. A roboRIO stays e-stopped until it reboots.
    RebootRoboRio("Rebooting roboRIO"),
    // Request bit 0x04. Restarts only the robot program; the roboRIO stays up.
    RestartCode("Restarting robot code"),
}

// Asks the robot to reboot or restart its code with the request bit set in a short burst of packets,
// then tracks it until robot code is back.
// REVIEW BY HAND: sits next to the stop path. Never sets a request bit on an enabled packet.
//
// Synchronized: the UI asks, the send thread reads the bit.
class RobotRestart(
    // Called when the restart in progress changes (null = none), from whichever thread caused it
    private val onChange: (RestartKind?) -> Unit = {},
) {
    private var packetsLeft = 0
    private var requestedAt: Long? = null
    private var sawCodeStop = false
    private var current: RestartKind? = null

    @Synchronized
    fun inProgress(): RestartKind? = current

    @Synchronized
    fun request(nowNanos: Long, kind: RestartKind) {
        packetsLeft = BURST_PACKETS
        requestedAt = nowNanos
        sawCodeStop = false
        set(kind)
    }

    // The send loop calls this for every packet. Non-null = set that request bit on this one.
    @Synchronized
    fun nextBit(enabled: Boolean): RestartKind? {
        if (enabled) {
            packetsLeft = 0
            return null
        }
        if (packetsLeft == 0) return null
        packetsLeft--
        return current
    }

    // The send loop calls this every tick. Done once robot code has stopped and is running again,
    // when it never stops (the robot ignored the request, like the sim), or after a long time.
    @Synchronized
    fun update(nowNanos: Long, link: LinkSnapshot) {
        val start = requestedAt ?: return
        val elapsed = nowNanos - start
        val codeUp = link.connected && link.robotCodeRunning
        if (!codeUp) sawCodeStop = true
        val done = (if (sawCodeStop) codeUp else elapsed > IGNORED_NANOS) || elapsed > GIVE_UP_NANOS
        if (done) {
            requestedAt = null
            packetsLeft = 0
            set(null)
        }
    }

    private fun set(value: RestartKind?) {
        if (current != value) {
            current = value
            onChange(value)
        }
    }

    companion object {
        // 0.2 s of packets: enough that one gets through, short enough that the restarted robot never sees it
        const val BURST_PACKETS = 10
        // Robot code stops well before this when it restarts
        const val IGNORED_NANOS = 5_000_000_000L
        // Boot plus robot code start usually takes under a minute
        const val GIVE_UP_NANOS = 120_000_000_000L
    }
}
