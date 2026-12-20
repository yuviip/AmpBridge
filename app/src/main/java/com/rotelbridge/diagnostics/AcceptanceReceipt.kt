package com.rotelbridge.diagnostics

/** Session-bound receipt; never persist or cache returned evidence as authorization. */
internal class AcceptanceReceipt private constructor(
    val target: RuntimeTarget,
    private val session: PhysicalAdmissionSession
) {
    fun revoke() = session.revoke()

    fun recordPower(acceptance: PowerAcceptance): Boolean {
        if (acceptance.target != target || !complete(evidence(target))) return false
        return session.recordPower(acceptance)
    }

    fun evidence(current: RuntimeTarget): AdmissionEvidence {
        if (current != target) {
            session.revoke()
            return AdmissionEvidence()
        }
        val e = session.physicalEvidence(current)
        return if (complete(e)) e else AdmissionEvidence()
    }

    companion object {
        private fun complete(e: AdmissionEvidence) =
            e.ownerApproved && e.endpointVerified && e.volumeKeysVerified && e.muteKeyVerified

        fun issue(target: RuntimeTarget, session: PhysicalAdmissionSession): AcceptanceReceipt? {
            if (!complete(session.physicalEvidence(target))) return null
            return AcceptanceReceipt(target, session)
        }
    }
}
