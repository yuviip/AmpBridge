package com.rotelbridge.diagnostics

internal enum class VolumeCommand(val wire: String) {
    UP("vol_up!"), DOWN("vol_dwn!"), MUTE("mute!")
}

/** Pure policy only. No socket, accessibility integration or live activation. */
internal class VolumeRoutingPolicy {
    private var enabled = false
    private var ready = false
    private var lastSent: Long? = null
    private val held = mutableSetOf<VolumeCommand>()

    @Synchronized fun configure(enabled: Boolean, ready: Boolean) {
        this.enabled = enabled
        this.ready = ready
        held.clear()
        lastSent = null
    }

    @Synchronized fun event(command: VolumeCommand, down: Boolean, repeat: Int, nowMs: Long): VolumeCommand? {
        if (!down) {
            held.remove(command)
            return null
        }
        if (!enabled || !ready || repeat < 0) return null
        if (repeat == 0) {
            if (!held.add(command)) return null
        } else {
            if (command !in held || command == VolumeCommand.MUTE) return null
        }
        val previous = lastSent
        if (previous != null && (nowMs < previous || nowMs - previous < 250)) return null
        lastSent = nowMs
        return command
    }
}
