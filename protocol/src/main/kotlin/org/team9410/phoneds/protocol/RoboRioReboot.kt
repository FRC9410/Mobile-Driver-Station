package org.team9410.phoneds.protocol

// Asks the roboRIO to reboot (request bit 0x08) in a short burst of packets, then tracks it
// until robot code is back. A roboRIO stays e-stopped until it reboots.
// REVIEW BY HAND: sits next to the stop path. Never sets the bit on an enabled packet.
//
// Synchronized: the UI asks for a reboot, the send thread reads the bit.
class RoboRioReboot(
    // Called when "rebooting" turns on or off, from whichever thread caused it
    private val onChange: (Boolean) -> Unit = {},
) {
    private var packetsLeft = 0
    private var requestedAt: Long? = null
    private var sawLinkDrop = false
    private var rebooting = false

    @Synchronized
    fun isRebooting(): Boolean = rebooting

    @Synchronized
    fun request(nowNanos: Long) {
        packetsLeft = BURST_PACKETS
        requestedAt = nowNanos
        sawLinkDrop = false
        set(true)
    }

    // The send loop calls this for every packet. True = set the reboot bit on this one.
    @Synchronized
    fun nextBit(enabled: Boolean): Boolean {
        if (enabled) {
            packetsLeft = 0
            return false
        }
        if (packetsLeft == 0) return false
        packetsLeft--
        return true
    }

    // The send loop calls this every tick. Rebooting ends when the robot drops off and comes back
    // with code running, when it never drops (it ignored the request, like the sim), or after a long time.
    @Synchronized
    fun update(nowNanos: Long, link: LinkSnapshot) {
        val start = requestedAt ?: return
        val elapsed = nowNanos - start
        if (!link.connected) sawLinkDrop = true
        val done = when {
            sawLinkDrop -> link.connected && link.robotCodeRunning
            else -> elapsed > IGNORED_NANOS
        } || elapsed > GIVE_UP_NANOS
        if (done) {
            requestedAt = null
            packetsLeft = 0
            set(false)
        }
    }

    private fun set(value: Boolean) {
        if (rebooting != value) {
            rebooting = value
            onChange(value)
        }
    }

    companion object {
        // 0.2 s of packets: enough that one gets through, short enough that the rebooted roboRIO never sees it
        const val BURST_PACKETS = 10
        // A roboRIO that's rebooting stops replying well before this
        const val IGNORED_NANOS = 5_000_000_000L
        // Boot plus robot code start usually takes under a minute
        const val GIVE_UP_NANOS = 120_000_000_000L
    }
}
