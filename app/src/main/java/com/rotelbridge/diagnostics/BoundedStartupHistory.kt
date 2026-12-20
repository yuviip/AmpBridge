package com.rotelbridge.diagnostics

internal object BoundedStartupHistory {
    const val MAX_ENTRIES = 64
    const val MAX_ENTRY_CHARS = 160

    fun append(previous: String, entry: String): String =
        (previous.lineSequence().filter { it.isNotBlank() }.toList() +
            entry.replace('\n', ' ').replace('\r', ' '))
            .takeLast(MAX_ENTRIES)
            .joinToString("\n") { it.take(MAX_ENTRY_CHARS) }
}
