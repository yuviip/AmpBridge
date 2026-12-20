package com.rotelbridge.diagnostics

internal data class RuntimeTarget(val host: String, val model: String, val mac: String) {
    companion object {
        fun parse(host: String?, model: String?, mac: String?): RuntimeTarget? {
            if (host == null || model == null || mac == null) return null
            val endpoint = try { RotelStatusProbe.privateEndpoint(host) }
                catch (_: IllegalArgumentException) { return null }
            val normalized = endpoint.address.hostAddress ?: return null
            val identity = RotelIdentityProbe.Evidence(model, mac)
            if (!DiscoveryCandidates.supported(DiscoveryCandidates.Candidate(normalized, identity))) return null
            val validMac = RotelIdentityEvidence.mac("mac=$mac") ?: return null
            return RuntimeTarget(normalized, model, validMac)
        }
    }
}
