package com.rotelbridge.diagnostics

/** Default diagnostic instance has no session factory and cannot write.
 * Candidate sessions are injected only by a separately admitted composition root.
 */
internal class ServiceEventBridge(
    private val session: ControlSession? = null,
    private val recovery: RecoveryRunner? = null
) : AutoCloseable {
    private var closed = false

    @Synchronized fun key(command: VolumeCommand, down: Boolean, repeat: Int, nowMs: Long): Boolean =
        if (closed) false else session?.key(command, down, repeat, nowMs) ?: false

    @Synchronized fun power(state: TvPowerState) {
        if (!closed) session?.power(state)
    }

    @Synchronized fun status(): ControlStatus =
        if (closed) ControlStatus(ControlPhase.DISABLED) else session?.status() ?: ControlStatus()

    @Synchronized fun reset() {
        recovery?.close()
        session?.disable()
    }

    @Synchronized override fun close() {
        if (closed) return
        closed = true
        recovery?.close()
        session?.close()
    }
}
