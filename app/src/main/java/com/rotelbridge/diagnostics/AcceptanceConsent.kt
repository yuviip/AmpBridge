package com.rotelbridge.diagnostics

internal object AcceptanceConsent {
    fun ceiling(confirmed: Boolean, input: String): Int? {
        if (!confirmed || input.length !in 1..2 || input.any { it !in '0'..'9' }) return null
        return input.toIntOrNull()?.takeIf { it in 1..96 }
    }
}
