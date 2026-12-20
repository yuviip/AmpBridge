package com.rotelbridge.diagnostics

import java.util.concurrent.Executors

/** Owns a single test worker; closing revokes evidence and fences callbacks.
 * An already dispatched network write cannot be undone.
 */
internal class AcceptanceWorker(
    private val execution: AcceptanceExecution,
    private val post: (() -> Unit) -> Unit
) : AutoCloseable {
    private val executor = Executors.newSingleThreadExecutor()
    private var closed = false
    private var busy = false

    @Synchronized fun submit(ticket: AcceptanceUiState.Ticket, completed: (Boolean) -> Unit): Boolean {
        if (closed || busy) return false
        busy = true
        executor.execute {
            val result = try { execution.execute(ticket) } catch (_: Exception) { false }
            post {
                val deliver = synchronized(this) {
                    busy = false
                    !closed
                }
                if (deliver) completed(result)
            }
        }
        return true
    }

    @Synchronized override fun close() {
        if (closed) return
        closed = true
        execution.cancel()
        executor.shutdownNow()
    }
}
