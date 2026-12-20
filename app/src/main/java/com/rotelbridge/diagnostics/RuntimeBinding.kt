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
            return RuntimeBinding(RotelDriver(target.host, runtimeIdentity = identity,
                runtimeGate = DiagnosticProbeGate.shared), target, receipt)
        }
    }
}
