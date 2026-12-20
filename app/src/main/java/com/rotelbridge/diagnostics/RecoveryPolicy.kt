package com.rotelbridge.diagnostics

/** Pure recovery scheduler; caller must perform read-only probe and fresh admission.
 * No commands, timers, persistent authorization or replay.
 */
internal class RecoveryPolicy(private val continuous: Boolean = false) {
    private var generation = 0L
    private var attempt = 0
    private var due: Long? = null
    private var pending = false
    private val delays = longArrayOf(2000, 5000, 15000, 30000)

    @Synchronized fun begin(nowMs: Long) {
        generation++
        attempt = 0
        pending = false
        due = nowMs + delays[0]
    }

    @Synchronized fun exhausted(): Boolean = attempt >= delays.size && !pending && due == null

    @Synchronized fun cancel() {
        generation++
        due = null
        pending = false
    }

    @Synchronized fun nextProbe(nowMs: Long): Long? {
        val deadline = due ?: return null
        if (pending || nowMs < deadline) return null
        pending = true
        due = null
        return ++generation
    }

    /** True only for a current successful probe; not permission to send commands. */
    @Synchronized fun complete(token: Long, success: Boolean, nowMs: Long): Boolean {
        if (!pending || token != generation) return false
        pending = false
        if (success) { due = null; return true }
        if (attempt < delays.size) attempt++
        due = if (attempt < delays.size) nowMs + delays[attempt]
            else if (continuous) nowMs + 60000L else null
        return false
    }
}
