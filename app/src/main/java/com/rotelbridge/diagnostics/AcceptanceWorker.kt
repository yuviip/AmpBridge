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
            val result = try { execution.execute(ticket) } catch (_: Exception) { execution.cancel(); false }
            try { post {
                val deliver = synchronized(this) {
                    busy = false
                    !closed
                }
                if (deliver) completed(result)
            } } catch (_: Exception) { close() }
        }
        return true
    }

    /** Successful handoff transfers ownership; cancellation still revokes. */
    @Synchronized fun finish(target: RuntimeTarget): AcceptanceReceipt? {
        if (closed || busy) return null
        val receipt = execution.receipt(target) ?: return null
        closed = true
        executor.shutdown()
        return receipt
    }

    @Synchronized override fun close() {
        if (closed) return
        closed = true
        execution.cancel()
        executor.shutdownNow()
    }
}
