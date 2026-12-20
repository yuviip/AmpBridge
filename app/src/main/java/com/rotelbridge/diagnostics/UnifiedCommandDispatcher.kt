package com.rotelbridge.diagnostics

import java.util.concurrent.Executors

/** Isolated candidate dispatcher. No service wiring or automatic activation. */
internal class UnifiedCommandDispatcher(
    private val send: (RotelFeedbackTransport.Operation) -> RotelFeedbackTransport.Outcome
) : AutoCloseable {
    data class Snapshot(val armed: Boolean, val busy: Boolean, val lastFrame: String?)
    private val worker = Executors.newSingleThreadExecutor()
    private var allowed = emptySet<RotelFeedbackTransport.Operation>()
    private var busy = false
    private var closed = false
    private var epoch = 0L
    private var lastFrame: String? = null

    @Synchronized fun armAfterVerifiedAdmission(operations: Set<RotelFeedbackTransport.Operation>): Boolean {
        if (closed || busy || operations.isEmpty()) return false
        epoch++
        allowed = operations.toSet()
        lastFrame = null
        return true
    }

    @Synchronized fun disable() {
        epoch++
        allowed = emptySet()
        lastFrame = null
    }

    @Synchronized fun snapshot() = Snapshot(allowed.isNotEmpty(), busy, lastFrame)

    @Synchronized fun offer(op: RotelFeedbackTransport.Operation): Boolean {
        if (closed || busy || op !in allowed) return false
        busy = true
        val token = epoch
        worker.execute {
            try {
                val admitted = synchronized(this) { !closed && token == epoch && op in allowed }
                if (admitted) {
                    val outcome = send(op)
                    synchronized(this) {
                        if (token == epoch) {
                            when (outcome) {
                                is RotelFeedbackTransport.Outcome.Observed -> lastFrame = outcome.frame
                                RotelFeedbackTransport.Outcome.Uncertain -> disable()
                            }
                        }
                    }
                }
            } catch (_: Exception) {
                synchronized(this) { if (token == epoch) disable() }
            } finally {
                synchronized(this) { busy = false }
            }
        }
        return true
    }

    @Synchronized override fun close() {
        closed = true
        disable()
        worker.shutdown()
    }
}
