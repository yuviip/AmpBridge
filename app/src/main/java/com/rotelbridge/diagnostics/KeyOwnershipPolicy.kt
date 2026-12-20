package com.rotelbridge.diagnostics

/** Candidate live policy only. Ownership is fixed for a whole key gesture.
 * An admitted asynchronous send can still fail; never replay to the TV.
 */
internal class KeyOwnershipPolicy {
    private val held = mutableMapOf<VolumeCommand, Boolean>()

    @Synchronized fun event(
        command: VolumeCommand,
        down: Boolean,
        repeat: Int,
        tryDispatch: () -> Boolean
    ): Boolean {
        if (!down) return held.remove(command) ?: false
        val existing = held[command]
        if (existing != null) {
            if (existing && repeat > 0 && command != VolumeCommand.MUTE) tryDispatch()
            return existing
        }
        // A repeat without its initial down cannot establish ownership.
        if (repeat != 0) {
            held[command] = false
            return false
        }
        val owned = tryDispatch()
        held[command] = owned
        return owned
    }

    /** Use only when the service session ends, not on transient network loss. */
    @Synchronized fun resetSession() { held.clear() }
}
