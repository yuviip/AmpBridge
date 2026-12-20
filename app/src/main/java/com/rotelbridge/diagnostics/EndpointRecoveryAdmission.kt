package com.rotelbridge.diagnostics

/** Evidence contract for a future verified identity provider.
 * A status response, IP address or model name alone is not device identity.
 * No identity provider is enabled in the diagnostic build.
 */
internal object EndpointRecoveryAdmission {
    data class Identity(val endpoint: String, val deviceId: String, val provenance: String)
    data class Observation(
        val identity: Identity?,
        val volumeReadable: Boolean,
        val muteReadable: Boolean
    )

    fun permits(expected: Identity?, observed: Observation, requested: ControlSettings): Boolean {
        if (expected == null || observed.identity == null) return false
        if (expected.endpoint.isBlank() || expected.deviceId.isBlank() || expected.provenance.isBlank()) return false
        if (expected != observed.identity) return false
        if (requested.powerOn || requested.powerOff) return false
        if (!requested.volume && !requested.mute) return false
        return (!requested.volume || observed.volumeReadable) &&
            (!requested.mute || observed.muteReadable)
    }
}
