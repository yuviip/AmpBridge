package com.rotelbridge.diagnostics

/** Compatibility facade over the shared single-flight core. */
internal class AmplifierCommandDispatcher(send: (AmplifierCommand) -> AmplifierOutcome) : AutoCloseable {
    data class Snapshot(val armed: Boolean, val busy: Boolean, val lastStatus: AmplifierStatus?)
    private val core = SerializedCommandDispatcher<AmplifierCommand, AmplifierStatus>(send = { command ->
        (send(command) as? AmplifierOutcome.Observed)?.status
    })
    fun armAfterVerifiedAdmission(operations: Set<AmplifierCommand>) = core.armAfterVerifiedAdmission(operations)
    fun disable() = core.disable()
    fun offer(op: AmplifierCommand) = core.offer(op)
    fun snapshot(): Snapshot = core.snapshot().let { Snapshot(it.armed,it.busy,it.lastStatus) }
    override fun close() = core.close()
}
