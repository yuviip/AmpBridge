package com.rotelbridge.diagnostics

object DiagnosticEvents {
    private val events = ArrayDeque<String>()
    @Synchronized fun add(value: String) {
        if (events.size >= 40) events.removeFirst()
        events.addLast(value)
    }
    @Synchronized fun snapshot(): String = events.joinToString("\n")
    @Synchronized fun clear() = events.clear()
}
