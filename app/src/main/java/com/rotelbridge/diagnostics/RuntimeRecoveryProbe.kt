package com.rotelbridge.diagnostics

/** Candidate protocol evidence, not an admission provider. */
internal class RuntimeRecoveryProbe(
    private val verify: (RuntimeTarget) -> ManualTargetVerification.Result = { target ->
        ManualTargetVerification().verify("rotel-rc1590mkii", target.host, target.mac)
    }
) {
    fun observe(target: RuntimeTarget): EndpointRecoveryAdmission.Observation {
        val result = try { verify(target) } catch (_: Exception) { null }
        val candidate = result as? ManualTargetVerification.Result.Candidate
        val observed = candidate?.let { RuntimeTarget.parse(it.host, it.evidence.model, it.evidence.mac) }
        if (candidate == null || observed != target)
            return EndpointRecoveryAdmission.Observation(null, false, false)
        // Until the protocol and physical identity gate pass, no trusted identity is emitted.
        return EndpointRecoveryAdmission.Observation(null,
            candidate.status.volume?.toIntOrNull()?.let { it in 0..96 } == true,
            candidate.status.mute in setOf("on", "off"))
    }
}
