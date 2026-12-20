package com.rotelbridge.diagnostics

/** Construction seam only. Not exposed by the wizard until physical authorization.
 * The caller must supply an explicitly approved ceiling in device volume steps.
 */
internal object PhysicalAcceptanceFactory {
    fun create(
        target: RuntimeTarget,
        ownerApproved: Boolean,
        maximumTestVolume: Int,
        post: (() -> Unit) -> Unit
    ): AcceptanceWorker? {
        if (!ownerApproved || maximumTestVolume !in 1..96) return null
        if (RuntimeTarget.parse(target.host, target.model, target.mac) != target) return null
        val admission = PhysicalAdmissionSession(target, physical = true)
        if (!admission.approve(true)) return null
        val runner = ControlledAcceptanceRunner(target, RotelDriver(target.host),
            AcceptanceObservation(target)::read, admission, maximumTestVolume)
        return AcceptanceWorker(AcceptanceExecution(AcceptanceSequence(runner, admission)), post)
    }
}
