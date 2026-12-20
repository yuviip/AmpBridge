package com.rotelbridge.diagnostics

/** Candidate composition seam. No production evidence provider exists yet. */
internal class AmplifierServiceRuntime : AutoCloseable {
    private var session: AmplifierSession? = null
    private var closed = false

    @Synchronized fun replace(driver: AmplifierDriver, request: ControlSettings, evidence: AdmissionEvidence) {
        check(!closed)
        session?.close()
        session = null
        val next = AmplifierSession(driver)
        try {
            next.activate(request, evidence)
            session = next
        } catch (failure: Exception) {
            next.close()
            throw failure
        }
    }

    @Synchronized fun key(command: VolumeCommand, down: Boolean, repeat: Int, nowMs: Long): Boolean =
        session?.key(command, down, repeat, nowMs) ?: false

    @Synchronized fun power(state: TvPowerState) { session?.power(state) }

    @Synchronized fun status(): AmplifierSessionStatus =
        session?.status() ?: AmplifierSessionStatus(
            if (closed) ControlPhase.DISABLED else ControlPhase.LOCKED, ControlSettings(), null)

    @Synchronized fun reset() {
        session?.close()
        session = null
    }

    @Synchronized override fun close() {
        closed = true
        reset()
    }
}
