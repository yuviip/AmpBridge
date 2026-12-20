package com.rotelbridge.diagnostics

/** Caller must hold DiagnosticProbeGate.shared for the whole transaction. */
internal class AcceptanceObservation(
    private val target: RuntimeTarget,
    private val identity: (String) -> RotelIdentityProbe.Evidence = RotelIdentityProbe::read,
    private val status: (String) -> RotelStatusProbe.Status = RotelStatusProbe::read
) {
    fun read(): Pair<RuntimeTarget, AmplifierStatus>? {
        val evidence = identity(target.host)
        val observed = RuntimeTarget.parse(target.host, evidence.model, evidence.mac) ?: return null
        if (observed != target) return null
        val s = status(target.host)
        if (!s.responding) return null
        return observed to AmplifierStatus(
            s.volume?.toIntOrNull()?.takeIf { it in 0..96 },
            when (s.mute) { "on" -> true; "off" -> false; else -> null },
            when (s.power) { "on" -> true; "standby" -> false; else -> null }
        )
    }
}
