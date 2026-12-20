package com.rotelbridge.diagnostics

/** Candidate protocol evidence, not an admission provider. */
internal class RuntimeRecoveryProbe(
    private val verify: (RuntimeTarget) -> ManualTargetVerification.Result = { target ->
        ManualTargetVerification().verify("rotel-rc1590mkii", target.host, target.mac)
    }
) {
    fun observe(target: RuntimeTarget, receipt: AcceptanceReceipt? = null): EndpointRecoveryAdmission.Observation {
        val result = try { verify(target) } catch (_: Exception) { null }
        val candidate = result as? ManualTargetVerification.Result.Candidate
        val observed = candidate?.let { RuntimeTarget.parse(it.host, it.evidence.model, it.evidence.mac) }
        if (candidate == null || observed != target)
            return EndpointRecoveryAdmission.Observation(null, false, false)
        val identity = receipt?.let { RuntimeIdentity.fromReceipt(target, it) }
        return EndpointRecoveryAdmission.Observation(identity,
            candidate.status.volume?.toIntOrNull()?.let { it in 0..96 } == true,
            candidate.status.mute in setOf("on", "off"))
    }
}
