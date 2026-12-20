package com.rotelbridge.diagnostics

/** Candidate session, not instantiated by the diagnostic service. */
internal class SessionCore<F>(
    private val engine: ControlEngineCore<F>
) : AutoCloseable {
    private val ownership = KeyOwnershipPolicy()
    private var permitted = ControlSettings()
    private var phase = ControlPhase.LOCKED
    private var closed = false
    private val recovery = RecoveryPolicy(continuous = true)
    private var recoverySettings = ControlSettings()
    private var recoveryEvidence = AdmissionEvidence()

    @Synchronized fun activate(request: ControlSettings, evidence: AdmissionEvidence): Boolean {
        if (closed) return false
        recovery.cancel()
        recoverySettings = ControlSettings()
        recoveryEvidence = AdmissionEvidence()
        engine.disable()
        permitted = ControlAdmission.permitted(request, evidence)
        val active = engine.armAfterVerifiedAdmission(AmplifierControlSettings(permitted.volume, permitted.mute, permitted.powerOn, permitted.powerOff))
        phase = if (active) ControlPhase.ACTIVE else ControlPhase.LOCKED
        if (!active) permitted = ControlSettings()
        else {
            // Recovery may only restore capabilities actually admitted in this session.
            recoverySettings = permitted
            recoveryEvidence = evidence
        }
        return active
    }

    @Synchronized fun key(command: VolumeCommand, down: Boolean, repeat: Int, nowMs: Long): Boolean {
        if (closed) return false
        // Release routing state even when ownership policy suppresses dispatch.
        if (!down) engine.key(command, false, repeat, nowMs)
        return ownership.event(command, down, repeat) {
            refresh()
            val allowed = when (command) {
                VolumeCommand.UP, VolumeCommand.DOWN -> permitted.volume
                VolumeCommand.MUTE -> permitted.mute
            }
            if (phase != ControlPhase.ACTIVE || !allowed) false
            else {
                engine.key(command, true, repeat, nowMs)
                // Busy or throttled is not a reason to route the gesture to the TV.
                true
            }
        }
    }

    @Synchronized fun power(state: TvPowerState): Boolean {
        refresh()
        return !closed && phase == ControlPhase.ACTIVE && engine.powerState(state)
    }

    @Synchronized fun disable() {
        recovery.cancel()
        recoverySettings = ControlSettings()
        recoveryEvidence = AdmissionEvidence()
        engine.disable()
        permitted = ControlSettings()
        phase = ControlPhase.DISABLED
    }

    @Synchronized fun idleActive(): Boolean {
        refresh()
        return phase == ControlPhase.ACTIVE && !engine.snapshot().busy
    }

    @Synchronized fun connectionLost() {
        if (!idleActive()) return
        engine.disable()
        refresh()
    }

    private fun refresh() {
        if (phase == ControlPhase.ACTIVE && !engine.snapshot().armed) {
            permitted = ControlSettings()
            phase = ControlPhase.UNAVAILABLE
        }
    }

    /** Caller supplies monotonic time and performs a fresh read-only endpoint probe.
     * A probe token is valid only within this session. No automatic power replay.
     */
    @Synchronized fun nextRecoveryProbe(nowMs: Long): Long? {
        if (closed) return null
        refresh()
        if (phase == ControlPhase.UNAVAILABLE && recoveryEvidence.ownerApproved) {
            recovery.begin(nowMs)
            phase = ControlPhase.RECOVERING
        }
        return if (phase == ControlPhase.RECOVERING) recovery.nextProbe(nowMs) else null
    }

    @Synchronized fun completeRecoveryProbe(token: Long, verify: (ControlSettings) -> Boolean, nowMs: Long): Boolean {
        if (closed || phase != ControlPhase.RECOVERING) return false
        val requested = recoverySettings.copy(powerOn = false, powerOff = false)
        val verifiedEndpoint = verify(requested)
        if (!recovery.complete(token, verifiedEndpoint, nowMs)) {
            if (recovery.exhausted()) {
                recoveryEvidence = AdmissionEvidence()
                recoverySettings = ControlSettings()
                phase = ControlPhase.UNAVAILABLE
            }
            return false
        }
        // Never resume power synchronization automatically after an uncertain command.
        val request = recoverySettings.copy(powerOn = false, powerOff = false)
        val evidence = recoveryEvidence.copy(endpointVerified = true)
        if (!activate(request, evidence)) {
            phase = ControlPhase.UNAVAILABLE
            return false
        }
        return true
    }

    @Synchronized fun status(): SessionCoreStatus<F> {
        refresh()
        return SessionCoreStatus(phase, permitted,
            if (phase == ControlPhase.ACTIVE) engine.snapshot().lastStatus else null)
    }

    @Synchronized override fun close() {
        disable()
        closed = true
        ownership.resetSession()
        engine.close()
    }
}

internal data class SessionCoreStatus<F>(val phase: ControlPhase, val capabilities: ControlSettings, val observed: F?)
