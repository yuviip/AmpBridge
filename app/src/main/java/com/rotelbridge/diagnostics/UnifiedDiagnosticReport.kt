package com.rotelbridge.diagnostics

/** Explicit allowlist: no target address, raw network responses, or key history. */
internal object UnifiedDiagnosticReport {
    fun compose(service: String, exits: String, android: String, patch: String, version: String): String =
        "AmpBridge diagnostic report v1\nApp version: $version\nAndroid: $android\nSecurity patch: $patch\n" +
            "Service snapshot:\n$service\n\n$exits\n" +
            "Historical exits are not proof of an accessibility failure."
}
