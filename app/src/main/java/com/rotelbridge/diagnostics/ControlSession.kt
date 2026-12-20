package com.rotelbridge.diagnostics

/** Candidate facade; not wired to the diagnostic service. */
internal class ControlSession(send: (RotelFeedbackTransport.Operation) -> RotelFeedbackTransport.Outcome) : AutoCloseable {
    private val core = SessionCore(ControlEngineCore<String>(
        { command ->
            val op = when(command) {
                AmplifierCommand.VOLUME_UP -> RotelFeedbackTransport.Operation.UP
                AmplifierCommand.VOLUME_DOWN -> RotelFeedbackTransport.Operation.DOWN
                AmplifierCommand.TOGGLE_MUTE -> RotelFeedbackTransport.Operation.MUTE
                AmplifierCommand.POWER_ON -> RotelFeedbackTransport.Operation.ON
                AmplifierCommand.POWER_OFF -> RotelFeedbackTransport.Operation.OFF
            }
            (send(op) as? RotelFeedbackTransport.Outcome.Observed)?.frame
        }, { true }
    ))
    fun activate(request: ControlSettings, evidence: AdmissionEvidence) = core.activate(request,evidence)
    fun key(command: VolumeCommand, down: Boolean, repeat: Int, nowMs: Long) = core.key(command,down,repeat,nowMs)
    fun power(state: TvPowerState) = core.power(state)
    fun disable() = core.disable()
    fun nextRecoveryProbe(nowMs: Long) = core.nextRecoveryProbe(nowMs)
    fun completeRecoveryProbe(token: Long, verifiedEndpoint: Boolean, nowMs: Long) =
        core.completeRecoveryProbe(token, { verifiedEndpoint }, nowMs)
    fun status(): ControlStatus = core.status().let { ControlStatus(it.phase,it.capabilities,it.observed) }
    override fun close() = core.close()
}

