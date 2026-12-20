package com.rotelbridge.diagnostics

/** Candidate facade; not wired to the diagnostic service. */
internal class AmplifierSession(private val driver: AmplifierDriver) : AutoCloseable {
    private val core = SessionCore(ControlEngineCore<AmplifierStatus>(
        { command -> (driver.sendOnce(command) as? AmplifierOutcome.Observed)?.status },
        { commands -> driver.descriptor.capabilities.containsAll(commands) }
    ))
    fun activate(request: ControlSettings, evidence: AdmissionEvidence) = core.activate(request,evidence)
    fun key(command: VolumeCommand, down: Boolean, repeat: Int, nowMs: Long) = core.key(command,down,repeat,nowMs)
    fun power(state: TvPowerState) = core.power(state)
    fun disable() = core.disable()
    fun idleActive() = core.idleActive()
    fun connectionLost() = core.connectionLost()
    fun nextRecoveryProbe(nowMs: Long) = core.nextRecoveryProbe(nowMs)
    fun completeRecoveryProbe(token: Long, observation: EndpointRecoveryAdmission.Observation, nowMs: Long) =
        core.completeRecoveryProbe(token, { requested -> EndpointRecoveryAdmission.permits(driver.descriptor.identity, observation, requested) }, nowMs)
    fun status(): AmplifierSessionStatus = core.status().let { AmplifierSessionStatus(it.phase,it.capabilities,it.observed) }
    override fun close() = core.close()
}
internal data class AmplifierSessionStatus(val phase: ControlPhase, val capabilities: ControlSettings, val observed: AmplifierStatus?)
