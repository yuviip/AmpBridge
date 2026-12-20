package com.rotelbridge.diagnostics

import java.util.concurrent.Executors

/** Isolated candidate dispatcher. No service wiring or automatic activation. */
internal class AmplifierCommandDispatcher(
    private val send: (AmplifierCommand) -> AmplifierOutcome
) : AutoCloseable {
    data class Snapshot(val armed: Boolean, val busy: Boolean, val lastStatus: AmplifierStatus?)
    private val worker = Executors.newSingleThreadExecutor()
    private var allowed = emptySet<AmplifierCommand>()
    private var busy = false
    private var closed = false
    private var epoch = 0L
    private var lastStatus: AmplifierStatus? = null

    @Synchronized fun armAfterVerifiedAdmission(operations: Set<AmplifierCommand>): Boolean {
        if (closed || busy || operations.isEmpty()) return false
        epoch++
        allowed = operations.toSet()
        lastStatus = null
        return true
    }

    @Synchronized fun disable() {
        epoch++
        allowed = emptySet()
        lastStatus = null
    }

    @Synchronized fun snapshot() = Snapshot(allowed.isNotEmpty(), busy, lastStatus)

    @Synchronized fun offer(op: AmplifierCommand): Boolean {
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
                                is AmplifierOutcome.Observed -> lastStatus = outcome.status
                                AmplifierOutcome.Uncertain, AmplifierOutcome.Unsupported -> disable()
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
