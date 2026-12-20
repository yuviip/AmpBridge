package com.rotelbridge.diagnostics

import java.util.concurrent.Executors
import java.util.concurrent.TimeUnit

/** Candidate live-session adapter. Diagnostic service never starts this runner.
 * Probe must verify the session's fixed endpoint and must be read-only and bounded.
 */
internal class RecoveryRunner(
    private val session: ControlSession,
    private val probe: () -> Boolean,
    private val nowMs: () -> Long = { System.nanoTime() / 1_000_000L }
) : AutoCloseable {
    private val worker = Executors.newSingleThreadScheduledExecutor()
    private var started = false
    @Volatile private var closed = false

    @Synchronized fun start(): Boolean {
        if (closed || started) return false
        started = true
        worker.scheduleWithFixedDelay({ tick() }, 0, 500, TimeUnit.MILLISECONDS)
        return true
    }

    internal fun tick() {
        if (closed) return
        val token = session.nextRecoveryProbe(nowMs()) ?: return
        val verified = try { probe() } catch (_: Exception) { false }
        synchronized(this) {
            if (!closed) session.completeRecoveryProbe(token, verified, nowMs())
        }
    }

    @Synchronized override fun close() {
        if (closed) return
        closed = true
        session.disable()
        worker.shutdownNow()
    }
}
