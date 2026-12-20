package com.rotelbridge.diagnostics

/** Verification results are evidence for the wizard, not admission. */
internal class ManualTargetVerification(
    private val identity: (String) -> RotelIdentityProbe.Evidence = RotelIdentityProbe::read,
    private val status: (String) -> RotelStatusProbe.Status = RotelStatusProbe::read
) {
    sealed interface Result {
        object Busy : Result
        object InvalidAddress : Result
        object UnsupportedDriver : Result
        object Unreachable : Result
        object UnverifiedModel : Result
        object IdentityChanged : Result
        data class Candidate(val host: String, val evidence: RotelIdentityProbe.Evidence,
            val status: RotelStatusProbe.Status) : Result
    }

    fun verify(driverId: String, host: String, expectedMac: String? = null): Result {
        if (!DiagnosticProbeGate.shared.acquire()) return Result.Busy
        try { return verifyExclusive(driverId, host, expectedMac) }
        finally { DiagnosticProbeGate.shared.release() }
    }

    private fun verifyExclusive(driverId: String, host: String, expectedMac: String?): Result {
        if (driverId != "rotel-rc1590mkii") return Result.UnsupportedDriver
        val endpoint = try { RotelStatusProbe.privateEndpoint(host) }
            catch (_: IllegalArgumentException) { return Result.InvalidAddress }
        val normalized = endpoint.address.hostAddress ?: return Result.InvalidAddress
        val evidence = identity(normalized)
        if (evidence.model == null && evidence.mac == null) return Result.Unreachable
        if (!DiscoveryCandidates.supported(DiscoveryCandidates.Candidate(normalized, evidence)))
            return Result.UnverifiedModel
        if (expectedMac != null && expectedMac != evidence.mac) return Result.IdentityChanged
        val observed = status(normalized)
        if (!observed.responding) return Result.Unreachable
        return Result.Candidate(normalized, evidence, observed)
    }
}
