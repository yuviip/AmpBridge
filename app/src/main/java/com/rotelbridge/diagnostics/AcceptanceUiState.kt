package com.rotelbridge.diagnostics

/** Main-thread UI policy. No network access or production admission. */
internal class AcceptanceUiState {
    private var generation = 0L
    private var expected: VolumeCommand? = null
    private var observed = false
    private var busy = false
    data class Ticket(val generation: Long, val command: VolumeCommand)

    fun begin(command: VolumeCommand) {
        generation++
        expected = command
        observed = false
        busy = false
    }
    fun observe(command: VolumeCommand) {
        if (!busy && command == expected) observed = true
    }
    fun confirm(): Ticket? {
        val command = expected ?: return null
        if (!observed || busy) return null
        busy = true
        observed = false
        return Ticket(generation, command)
    }
    fun complete(ticket: Ticket): Boolean {
        if (!busy || ticket.generation != generation || ticket.command != expected) return false
        cancel()
        return true
    }
    fun cancel() {
        generation++
        expected = null
        observed = false
        busy = false
    }
}
