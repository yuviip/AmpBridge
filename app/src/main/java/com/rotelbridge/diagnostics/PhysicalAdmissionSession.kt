package com.rotelbridge.diagnostics

/** In-memory acceptance state. No preference can manufacture physical evidence.
 * Observations must come from the controlled test runner, not wizard completion.
 */
internal class PhysicalAdmissionSession(private val target: RuntimeTarget, private val physical: Boolean = false) {
    private var approved = false
    private var endpoint = false
    private var up = false
    private var down = false
    private var mute = false
    private var closed = false
    private var powerAcceptance: PowerAcceptance? = null

    @Synchronized fun approve(lowVolumeConfirmed: Boolean): Boolean {
        if (closed) return false
        if (!lowVolumeConfirmed) { revoke(); return false }
        approved = true
        return true
    }

    @Synchronized fun verifyEndpoint(observed: RuntimeTarget?, readableVolume: Boolean): Boolean {
        if (closed || !approved || observed != target || !readableVolume) {
            revoke()
            return false
        }
        endpoint = true
        return true
    }

    @Synchronized fun record(command: VolumeCommand, observed: RuntimeTarget,
        keyVerified: Boolean, feedbackVerified: Boolean): Boolean {
        if (closed || !approved || !endpoint || observed != target || !keyVerified || !feedbackVerified) {
            revoke()
            return false
        }
        when (command) {
            VolumeCommand.UP -> up = true
            VolumeCommand.DOWN -> down = true
            VolumeCommand.MUTE -> mute = true
        }
        return true
    }

    @Synchronized fun recordPower(acceptance: PowerAcceptance): Boolean {
        if (closed || !physical || !approved || !endpoint ||
            acceptance.target != target || !acceptance.ownerConfirmed) return false
        powerAcceptance = acceptance
        return true
    }

    @Synchronized fun evidence(current: RuntimeTarget?): AdmissionEvidence {
        if (current != target) revoke()
        if (closed) return AdmissionEvidence()
        val base = AdmissionEvidence(ownerApproved = approved, endpointVerified = endpoint,
            volumeKeysVerified = up && down, muteKeyVerified = mute)
        return powerAcceptance?.applyTo(target, base) ?: base
    }

    @Synchronized fun physicalEvidence(current: RuntimeTarget): AdmissionEvidence {
        return if (physical) evidence(current) else AdmissionEvidence()
    }

    @Synchronized fun revoke() {
        closed = true
        powerAcceptance = null
        approved = false
        endpoint = false
        up = false
        down = false
        mute = false
    }
}
