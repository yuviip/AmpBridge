package com.rotelbridge.diagnostics

/** Worker-side bridge. No Android UI or production admission. */
internal class AcceptanceExecution(private val sequence: AcceptanceSequence) {
    private var lastGeneration = Long.MIN_VALUE
    private var cancelled = false
    private var busy = false

    fun execute(ticket: AcceptanceUiState.Ticket): Boolean {
        synchronized(this) {
            if (cancelled || busy || ticket.generation <= lastGeneration) return false
            lastGeneration = ticket.generation
            busy = true
        }
        return try {
            val result = sequence.submit(ticket.command, true, true)
            synchronized(this) { result && !cancelled }
        } finally {
            synchronized(this) { busy = false }
        }
    }

    @Synchronized fun receipt(target: RuntimeTarget): AcceptanceReceipt? =
        if (cancelled || busy) null else sequence.receipt(target)

    fun cancel() {
        synchronized(this) { cancelled = true }
        sequence.cancel()
    }
}
