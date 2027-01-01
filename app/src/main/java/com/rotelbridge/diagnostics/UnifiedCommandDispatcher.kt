package com.rotelbridge.diagnostics

/** Compatibility facade over the shared single-flight core. */
internal class UnifiedCommandDispatcher(send: (RotelFeedbackTransport.Operation) -> RotelFeedbackTransport.Outcome) : AutoCloseable {
    data class Snapshot(val armed: Boolean, val busy: Boolean, val lastFrame: String?)
    private val core = SerializedCommandDispatcher<RotelFeedbackTransport.Operation, String>(send = { command ->
        (send(command) as? RotelFeedbackTransport.Outcome.Observed)?.frame
    })
    fun armAfterVerifiedAdmission(operations: Set<RotelFeedbackTransport.Operation>) = core.armAfterVerifiedAdmission(operations)
    fun disable() = core.disable()
    fun offer(op: RotelFeedbackTransport.Operation) = core.offer(op)
    fun snapshot(): Snapshot = core.snapshot().let { Snapshot(it.armed,it.busy,it.lastStatus) }
    override fun close() = core.close()
}
