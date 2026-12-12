package org.team9410.phoneds.protocol

// The only thing that decides whether packets say "enabled".
// REVIEW BY HAND: every path that stops the robot goes through here.
//
// Rules:
//  - Enabling needs the 1 s hold, a robot that replied in the last 0.5 s with code running,
//    a live UI, window focus, and no e-stop.
//  - While enabled, any of these disables: driver disable, robot replies stop for 0.5 s,
//    robot code stops, controller lost, app hidden, focus lost, UI frozen 250 ms, send loop stalled 100 ms.
//  - Getting focus back never re-enables.
//  - E-stop wins over everything and stays until the 5 s clear, which only goes back to Disabled.
//
// All methods are synchronized: the UI, gamepad and send threads all call in.

enum class SafetyState { Disabled, Enabled, EStopped }

enum class DisableReason(val label: String) {
    Driver("Disabled"),
    NoRobot("No robot"),
    NoCode("No robot code"),
    ConnectionLost("Connection lost"),
    ControllerLost("Controller lost"),
    AppHidden("App left"),
    FocusLost("App lost focus"),
    UiFrozen("App froze"),
    SendStalled("Packets stalled"),
    RobotEStopped("Robot e-stopped"),
}

// What the next packet sends
data class SafetyCommand(val enabled: Boolean, val eStop: Boolean)

data class SafetyStatus(
    val state: SafetyState = SafetyState.Disabled,
    // Why it last went to Disabled (null at start or after a normal driver disable)
    val reason: DisableReason? = null,
    // Why ENABLE is greyed out right now, or null if it would work
    val cantEnable: DisableReason? = DisableReason.NoRobot,
)

class SafetyController(
    // Called after every change of state, reason or cantEnable, from whichever thread caused it
    private val onChange: (SafetyStatus) -> Unit = {},
) {
    private var state = SafetyState.Disabled
    private var reason: DisableReason? = null
    private var link = LinkSnapshot()
    private var lastTickNanos: Long? = null
    private var lastUiNanos: Long? = null
    // False until Android says the window has focus
    private var hasFocus = false
    private var published = SafetyStatus()

    @Synchronized
    fun status(): SafetyStatus = published

    // Called by the UI when the 1 s ENABLE hold completes. Returns true if it enabled.
    @Synchronized
    fun requestEnable(nowNanos: Long): Boolean {
        if (state != SafetyState.Disabled || cantEnable(nowNanos) != null) return false
        state = SafetyState.Enabled
        reason = null
        publish(nowNanos)
        return true
    }

    @Synchronized
    fun disable(why: DisableReason = DisableReason.Driver, nowNanos: Long) {
        if (state == SafetyState.Enabled) {
            state = SafetyState.Disabled
            reason = why.takeIf { it != DisableReason.Driver }
        }
        publish(nowNanos)
    }

    @Synchronized
    fun eStop(nowNanos: Long) {
        state = SafetyState.EStopped
        publish(nowNanos)
    }

    // After the 5 s hold. Only ever back to Disabled.
    @Synchronized
    fun clearEStop(nowNanos: Long) {
        if (state == SafetyState.EStopped) {
            state = SafetyState.Disabled
            reason = null
        }
        publish(nowNanos)
    }

    // The UI thread calls this every frame. If it stops, the UI is frozen and the driver can't press DISABLE.
    @Synchronized
    fun uiHeartbeat(nowNanos: Long) {
        lastUiNanos = nowNanos
    }

    // The UI is gone (app hidden). Forget the heartbeat so enabling needs a fresh one.
    @Synchronized
    fun uiStopped(nowNanos: Long) {
        lastUiNanos = null
        disable(DisableReason.AppHidden, nowNanos)
    }

    // Something covered the app (notification shade, call screen, system dialog)
    @Synchronized
    fun focusLost(nowNanos: Long) {
        hasFocus = false
        disable(DisableReason.FocusLost, nowNanos)
    }

    // Only allows enabling again. Never enables by itself.
    @Synchronized
    fun focusGained(nowNanos: Long) {
        hasFocus = true
        publish(nowNanos)
    }

    // Called by the send loop every 20 ms, just before building the packet
    @Synchronized
    fun tick(nowNanos: Long, link: LinkSnapshot): SafetyCommand {
        val previousTick = lastTickNanos
        lastTickNanos = nowNanos
        this.link = link

        if (state == SafetyState.Enabled) {
            val why = when {
                link.robotEStopped -> DisableReason.RobotEStopped
                previousTick != null && nowNanos - previousTick > SEND_STALL_NANOS -> DisableReason.SendStalled
                uiFrozen(nowNanos) -> DisableReason.UiFrozen
                !link.connected -> DisableReason.ConnectionLost
                !link.robotCodeRunning -> DisableReason.NoCode
                else -> null
            }
            if (why != null) {
                state = SafetyState.Disabled
                reason = why
            }
        }
        publish(nowNanos)
        return SafetyCommand(enabled = state == SafetyState.Enabled, eStop = state == SafetyState.EStopped)
    }

    // The send loop stopped (app hidden, new address). Next tick must not count the gap as a stall.
    @Synchronized
    fun linkStopped(nowNanos: Long) {
        lastTickNanos = null
        link = LinkSnapshot()
        disable(DisableReason.AppHidden, nowNanos)
    }

    private fun uiFrozen(nowNanos: Long): Boolean {
        val last = lastUiNanos ?: return true
        return nowNanos - last > UI_FREEZE_NANOS
    }

    private fun cantEnable(nowNanos: Long): DisableReason? = when {
        link.robotEStopped -> DisableReason.RobotEStopped
        !link.connected -> DisableReason.NoRobot
        !link.robotCodeRunning -> DisableReason.NoCode
        uiFrozen(nowNanos) -> DisableReason.UiFrozen
        !hasFocus -> DisableReason.FocusLost
        else -> null
    }

    private fun publish(nowNanos: Long) {
        val next = SafetyStatus(state, reason, cantEnable(nowNanos))
        if (next != published) {
            published = next
            onChange(next)
        }
    }

    companion object {
        const val UI_FREEZE_NANOS = 250_000_000L
        const val SEND_STALL_NANOS = 100_000_000L
    }
}
