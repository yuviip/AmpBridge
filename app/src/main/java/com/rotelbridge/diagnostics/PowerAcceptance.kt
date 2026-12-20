package com.rotelbridge.diagnostics

/** Physical observations, not screen broadcasts or stored user preferences alone. */
internal data class PowerAcceptance(
    val target: RuntimeTarget,
    val ownerConfirmed: Boolean,
    val actualWakeSignal: Boolean,
    val actualStandbySignal: Boolean,
    val networkWakeObserved: Boolean,
    val standbyObserved: Boolean,
    val recoveryObserved: Boolean
) {
    fun applyTo(current: RuntimeTarget, base: AdmissionEvidence): AdmissionEvidence {
        if (target != current || !ownerConfirmed || !base.ownerApproved || !base.endpointVerified)
            return base.copy(wakeSignalVerified = false, standbySignalVerified = false,
                networkWakeVerified = false, standbyRecoveryVerified = false)
        return base.copy(
            wakeSignalVerified = actualWakeSignal,
            standbySignalVerified = actualStandbySignal,
            networkWakeVerified = networkWakeObserved,
            standbyRecoveryVerified = standbyObserved && recoveryObserved
        )
    }
}
