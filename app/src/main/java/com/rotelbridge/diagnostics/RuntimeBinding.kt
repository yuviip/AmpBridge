package com.rotelbridge.diagnostics

/** Composition seam; callers must revoke/reset when target or consent changes. */
internal class RuntimeBinding private constructor(
    val driver: AmplifierDriver,
    private val target: RuntimeTarget,
    private val receipt: AcceptanceReceipt
) {
    fun evidence(): AdmissionEvidence = receipt.evidence(target)
    fun observe(): EndpointRecoveryAdmission.Observation = RuntimeRecoveryProbe().observe(target, receipt)

    companion object {
        fun create(target: RuntimeTarget, receipt: AcceptanceReceipt): RuntimeBinding? {
            val identity = RuntimeIdentity.fromReceipt(target, receipt) ?: return null
            val driver = RotelDriver(target.host, runtimeIdentity = identity,
                runtimeGate = DiagnosticProbeGate.shared, maySend = { command ->
                    val evidence = receipt.evidence(target)
                    evidence.ownerApproved && evidence.endpointVerified &&
                        when (command) {
                            AmplifierCommand.VOLUME_UP, AmplifierCommand.VOLUME_DOWN -> evidence.volumeKeysVerified
                            AmplifierCommand.TOGGLE_MUTE -> evidence.muteKeyVerified
                            AmplifierCommand.POWER_ON -> evidence.wakeSignalVerified && evidence.networkWakeVerified
                            AmplifierCommand.POWER_OFF -> evidence.standbySignalVerified &&
                                evidence.standbyRecoveryVerified && evidence.networkWakeVerified
                        }
                })
            return RuntimeBinding(driver, target, receipt)
        }
    }
}
