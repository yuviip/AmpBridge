package com.rotelbridge.diagnostics

/** Rehearsal only: no sockets, real target or persisted admission. */
internal object AcceptanceRehearsal {
    fun create(target: RuntimeTarget, post: (() -> Unit) -> Unit): AcceptanceWorker {
        val driver = object : AmplifierDriver {
            override val descriptor = DeviceDescriptor("fixture", "Rehearsal", target.host,
                AmplifierCommand.entries.toSet(), VolumeScale(0,96,"step"))
            var status = AmplifierStatus(5,false,true)
            override fun readStatus() = status
            override fun sendOnce(command: AmplifierCommand): AmplifierOutcome {
                status = when (command) {
                    AmplifierCommand.VOLUME_UP -> status.copy(volume = status.volume!! + 1)
                    AmplifierCommand.VOLUME_DOWN -> status.copy(volume = status.volume!! - 1)
                    AmplifierCommand.MUTE_TOGGLE -> status.copy(muted = !status.muted!!)
                    else -> return AmplifierOutcome.Unsupported
                }
                return AmplifierOutcome.Observed(status)
            }
        }
        val admission = PhysicalAdmissionSession(target)
        admission.approve(true)
        val runner = ControlledAcceptanceRunner(target, driver, { target to driver.status },
            admission, 10, DiagnosticProbeGate())
        return AcceptanceWorker(AcceptanceExecution(AcceptanceSequence(runner, admission)), post)
    }
}
