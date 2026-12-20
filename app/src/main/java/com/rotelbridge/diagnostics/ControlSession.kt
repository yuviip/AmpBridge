package com.rotelbridge.diagnostics

/** Candidate session, not instantiated by the diagnostic service. */
internal class ControlSession(
    send: (RotelFeedbackTransport.Operation) -> RotelFeedbackTransport.Outcome
) : AutoCloseable {
    private val engine = UnifiedControlEngine(send)
    private val ownership = KeyOwnershipPolicy()
    private var permitted = ControlSettings()
    private var phase = ControlPhase.LOCKED
    private var closed = false

    @Synchronized fun activate(request: ControlSettings, evidence: AdmissionEvidence): Boolean {
        if (closed) return false
        engine.disable()
        permitted = ControlAdmission.permitted(request, evidence)
        val active = engine.armAfterVerifiedAdmission(permitted)
        phase = if (active) ControlPhase.ACTIVE else ControlPhase.LOCKED
        if (!active) permitted = ControlSettings()
        return active
    }

    @Synchronized fun key(command: VolumeCommand, down: Boolean, repeat: Int, nowMs: Long): Boolean {
        if (closed) return false
        // Release routing state even when ownership policy suppresses dispatch.
        if (!down) engine.key(command, false, repeat, nowMs)
        return ownership.event(command, down, repeat) {
            refresh()
            phase == ControlPhase.ACTIVE && engine.key(command, true, repeat, nowMs)
        }
    }

    @Synchronized fun power(state: TvPowerState): Boolean {
        refresh()
        return !closed && phase == ControlPhase.ACTIVE && engine.powerState(state)
    }

    @Synchronized fun disable() {
        engine.disable()
        permitted = ControlSettings()
        phase = ControlPhase.DISABLED
    }

    private fun refresh() {
        if (phase == ControlPhase.ACTIVE && !engine.snapshot().armed) {
            permitted = ControlSettings()
            phase = ControlPhase.UNAVAILABLE
        }
    }

    @Synchronized fun status(): ControlStatus {
        refresh()
        return ControlStatus(phase, permitted,
            if (phase == ControlPhase.ACTIVE) engine.snapshot().lastFrame else null)
    }

    @Synchronized override fun close() {
        disable()
        closed = true
        ownership.resetSession()
        engine.close()
    }
}
