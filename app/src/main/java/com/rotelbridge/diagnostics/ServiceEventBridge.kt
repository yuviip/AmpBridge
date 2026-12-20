package com.rotelbridge.diagnostics

/** Diagnostic build deliberately has no admission or transport factory.
 * Events may reach this adapter, but cannot cause network writes.
 */
internal class ServiceEventBridge : AutoCloseable {
    private var engine: UnifiedControlEngine? = null

    @Synchronized fun key(command: VolumeCommand, down: Boolean, repeat: Int, nowMs: Long): Boolean {
        engine?.key(command, down, repeat, nowMs)
        // Diagnostic build never consumes keys.
        return false
    }

    @Synchronized fun power(state: TvPowerState) {
        engine?.powerState(state)
    }

    @Synchronized fun reset() {
        engine?.close()
        engine = null
    }

    @Synchronized override fun close() = reset()
}
