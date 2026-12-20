package com.rotelbridge.diagnostics

/** A completed acceptance snapshot, not a runtime admission or persistence format.
 * Only a physical session may issue one; a rehearsal must never export it.
 */
internal class AcceptanceReceipt private constructor(
    val target: RuntimeTarget,
    val evidence: AdmissionEvidence
) {
    companion object {
        fun fromEvidence(target: RuntimeTarget, evidence: AdmissionEvidence): AcceptanceReceipt? {
            if (!evidence.ownerApproved || !evidence.endpointVerified ||
                !evidence.volumeKeysVerified || !evidence.muteKeyVerified) return null
            return AcceptanceReceipt(target, AdmissionEvidence(
                ownerApproved = true, endpointVerified = true,
                volumeKeysVerified = true, muteKeyVerified = true))
        }
    }
}
