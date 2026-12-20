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
            val delegate = RotelDriver(target.host, runtimeIdentity = identity,
                runtimeGate = DiagnosticProbeGate.shared)
            val guarded = object : AmplifierDriver {
                override val descriptor = delegate.descriptor
                override fun readStatus() = delegate.readStatus()
                override fun sendOnce(command: AmplifierCommand): AmplifierOutcome {
                    val evidence = receipt.evidence(target)
                    val allowed = evidence.ownerApproved && evidence.endpointVerified &&
                        when (command) {
                            AmplifierCommand.VOLUME_UP, AmplifierCommand.VOLUME_DOWN -> evidence.volumeKeysVerified
                            AmplifierCommand.TOGGLE_MUTE -> evidence.muteKeyVerified
                            else -> false
                        }
                    if (!allowed) return AmplifierOutcome.Unsupported
                    return delegate.sendOnce(command)
                }
            }
            return RuntimeBinding(guarded, target, receipt)
        }
    }
}
