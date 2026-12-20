package com.rotelbridge.diagnostics

/** Candidate composition seam. No production evidence provider exists yet. */
internal class AmplifierServiceRuntime : AutoCloseable {
    private var session: AmplifierSession? = null
    private var closed = false
    private var generation = 0L
    private var activity = 0L
    private var expectedIdentity: EndpointRecoveryAdmission.Identity? = null
    data class HealthTicket(val generation: Long, val activity: Long, val capabilities: ControlSettings)

    @Synchronized fun healthTicket(expectedGeneration: Long): HealthTicket? {
        if (closed || generation != expectedGeneration || gestures.isNotEmpty() || session?.idleActive() != true) return null
        val capabilities = session?.status()?.capabilities ?: return null
        if (!capabilities.volume && !capabilities.mute) return null
        return HealthTicket(generation, activity, capabilities)
    }

    @Synchronized fun completeHealth(ticket: HealthTicket, observation: EndpointRecoveryAdmission.Observation) {
        if (closed || ticket.generation != generation || ticket.activity != activity) return
        if ((expectedIdentity != null && observation.identity != expectedIdentity) ||
            (ticket.capabilities.volume && !observation.volumeReadable) ||
            (ticket.capabilities.mute && !observation.muteReadable)) session?.connectionLost()
    }

    @Synchronized fun generationToken() = generation
    @Synchronized fun nextRecoveryFor(expectedGeneration: Long, nowMs: Long): RecoveryTicket? =
        if (expectedGeneration == generation) nextRecovery(nowMs) else null

    private data class Gesture(val generation: Long, val owned: Boolean)
    private val gestures = mutableMapOf<VolumeCommand, Gesture>()
    data class RecoveryTicket(val generation: Long, val token: Long)

    @Synchronized fun nextRecovery(nowMs: Long): RecoveryTicket? =
        if (closed || gestures.isNotEmpty()) null
        else session?.nextRecoveryProbe(nowMs)?.let { RecoveryTicket(generation, it) }

    @Synchronized fun completeRecovery(ticket: RecoveryTicket,
        observation: EndpointRecoveryAdmission.Observation, nowMs: Long): Boolean {
        if (closed || ticket.generation != generation) return false
        val safeObservation = if (gestures.isEmpty()) observation
            else EndpointRecoveryAdmission.Observation(null, false, false)
        return session?.completeRecoveryProbe(ticket.token, safeObservation, nowMs) ?: false
    }

    @Synchronized fun replace(driver: AmplifierDriver, request: ControlSettings, evidence: AdmissionEvidence) {
        check(!closed)
        reset()
        val next = AmplifierSession(driver)
        try {
            next.activate(request, evidence)
            session = next
            expectedIdentity = driver.descriptor.identity
        } catch (failure: Exception) {
            next.close()
            throw failure
        }
    }

    @Synchronized fun key(command: VolumeCommand, down: Boolean, repeat: Int, nowMs: Long): Boolean {
        if (closed) return false
        activity++
        val held = gestures[command]
        if (!down) {
            gestures.remove(command)
            if (held?.generation == generation) session?.key(command, false, repeat, nowMs)
            return held?.owned ?: false
        }
        if (held != null) {
            if (held.generation == generation && held.owned && repeat > 0)
                session?.key(command, true, repeat, nowMs)
            return held.owned
        }
        val owned = repeat == 0 && session?.key(command, true, repeat, nowMs) == true
        gestures[command] = Gesture(generation, owned)
        return owned
    }

    @Synchronized fun power(state: TvPowerState) { activity++; session?.power(state) }

    @Synchronized fun status(): AmplifierSessionStatus =
        session?.status() ?: AmplifierSessionStatus(
            if (closed) ControlPhase.DISABLED else ControlPhase.LOCKED, ControlSettings(), null)

    @Synchronized fun reset() {
        generation++
        session?.close()
        session = null
        expectedIdentity = null
    }

    @Synchronized override fun close() {
        closed = true
        gestures.clear()
        reset()
    }
}
