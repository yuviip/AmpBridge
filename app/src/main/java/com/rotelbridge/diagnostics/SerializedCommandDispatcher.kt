package com.rotelbridge.diagnostics

import java.util.concurrent.Executors

/** Isolated candidate dispatcher. No service wiring or automatic activation. */
internal class SerializedCommandDispatcher<C, F>(
    private val send: (C) -> F?,
    private val worker: java.util.concurrent.ExecutorService = Executors.newSingleThreadExecutor()
) : AutoCloseable {
    data class Snapshot<F>(val armed: Boolean, val busy: Boolean, val lastStatus: F?)
    private var allowed = emptySet<C>()
    private var busy = false
    private var closed = false
    private var epoch = 0L
    private var lastStatus: F? = null
    private var pendingRepeat: C? = null
    private var cancelled = false

    @Synchronized fun armAfterVerifiedAdmission(operations: Set<C>): Boolean {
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

    @Synchronized fun cancelPendingRepeat(op: C) {
        if (pendingRepeat == op) cancelled = true
    }

    @Synchronized fun offer(op: C, repeat: Boolean = false): Boolean {
        if (closed || busy || op !in allowed) return false
        busy = true
        pendingRepeat = if (repeat) op else null
        cancelled = false
        val token = epoch
        worker.execute {
            try {
                val admitted = synchronized(this) {
                    val valid = !closed && token == epoch && op in allowed && !cancelled
                    pendingRepeat = null
                    valid
                }
                if (admitted) {
                    val outcome = send(op)
                    synchronized(this) {
                        if (token == epoch) {
                            if (outcome == null) disable() else lastStatus = outcome
                        }
                    }
                }
            } catch (_: Exception) {
                synchronized(this) { if (token == epoch) disable() }
            } finally {
                synchronized(this) { busy = false; pendingRepeat = null; cancelled = false }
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
