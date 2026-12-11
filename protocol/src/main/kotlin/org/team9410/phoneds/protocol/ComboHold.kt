package org.team9410.phoneds.protocol

// Detects a button combo held for a set time, e.g. BACK + START for the controller e-stop.
// Call update() whenever the buttons change and again when the hold time is up.
// Returns true exactly once per hold; letting go resets it.
class ComboHold(private val holdNanos: Long) {
    private var heldSince: Long? = null
    private var fired = false

    fun update(held: Boolean, nowNanos: Long): Boolean {
        if (!held) {
            heldSince = null
            fired = false
            return false
        }
        val since = heldSince ?: nowNanos.also { heldSince = it }
        if (!fired && nowNanos - since >= holdNanos) {
            fired = true
            return true
        }
        return false
    }

    // Time left until the combo fires, or null if it isn't being held or already fired.
    // Use it to schedule the next update() so the hold is never checked late.
    fun remainingNanos(nowNanos: Long): Long? {
        val since = heldSince ?: return null
        if (fired) return null
        return (holdNanos - (nowNanos - since)).coerceAtLeast(0)
    }

    companion object {
        // Controller e-stop hold time. Long enough to ignore a brush of both buttons, well under the 0.5 s stop-path limit.
        const val ESTOP_HOLD_NANOS = 300_000_000L
    }
}
