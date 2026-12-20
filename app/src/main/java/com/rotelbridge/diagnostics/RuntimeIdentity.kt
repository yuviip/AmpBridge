package com.rotelbridge.diagnostics

/** Local continuity evidence, not cryptographic authentication of the amplifier. */
internal object RuntimeIdentity {
    fun fromReceipt(target: RuntimeTarget, receipt: AcceptanceReceipt): EndpointRecoveryAdmission.Identity? {
        val evidence = receipt.evidence(target)
        if (!evidence.ownerApproved || !evidence.endpointVerified ||
            !evidence.volumeKeysVerified || !evidence.muteKeyVerified) return null
        return EndpointRecoveryAdmission.Identity(target.host, target.mac, "rotel-physical-session")
    }
}
