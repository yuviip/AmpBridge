package com.rotelbridge.diagnostics

/** Synchronous worker-only seam. Not connected to production key routing. */
internal class ControlledAcceptanceRunner(
    private val target: RuntimeTarget,
    private val driver: AmplifierDriver,
    private val observe: () -> Pair<RuntimeTarget, AmplifierStatus>?,
    private val session: PhysicalAdmissionSession,
    private val maximumTestVolume: Int,
    private val gate: DiagnosticProbeGate = DiagnosticProbeGate.shared
) {
    private var stopped = false

    @Synchronized fun test(command: VolumeCommand, keyVerified: Boolean,
        explicitlyConfirmed: Boolean): Boolean {
        if (stopped) return false
        if (!explicitlyConfirmed || !keyVerified) return stop()
        if (!gate.acquire()) return stop()
        return try {
            val (identity, before) = observe() ?: return stop()
            val scale = driver.descriptor.volumeScale ?: return stop()
            val volume = before.volume ?: return stop()
            if (identity != target || driver.descriptor.endpoint != target.host ||
                !scale.contains(volume) || volume > maximumTestVolume ||
                before.poweredOn != true || !session.evidence(target).ownerApproved) return stop()
            if (command == VolumeCommand.UP && (volume >= maximumTestVolume || volume >= scale.maximum)) return stop()
            if (command == VolumeCommand.DOWN && volume <= scale.minimum) return stop()
            if (command == VolumeCommand.MUTE && before.muted == null) return stop()
            if (!session.verifyEndpoint(identity, true)) return stop()
            val operation = when (command) {
                VolumeCommand.UP -> AmplifierCommand.VOLUME_UP
                VolumeCommand.DOWN -> AmplifierCommand.VOLUME_DOWN
                VolumeCommand.MUTE -> AmplifierCommand.TOGGLE_MUTE
            }
            if (!session.evidence(target).ownerApproved || Thread.currentThread().isInterrupted) return stop()
            val result = driver.sendOnce(operation) as? AmplifierOutcome.Observed ?: return stop()
            val (afterIdentity, after) = observe() ?: return stop()
            val verified = afterIdentity == target && after.poweredOn == true &&
                after.volume?.let { scale.contains(it) && it <= maximumTestVolume } == true &&
                when (command) {
                    VolumeCommand.UP -> after.volume == volume + 1 && result.status.volume == after.volume
                    VolumeCommand.DOWN -> after.volume == volume - 1 && result.status.volume == after.volume
                    VolumeCommand.MUTE -> after.volume == volume && after.muted == !before.muted!! &&
                        result.status.muted == after.muted
                }
            if (!verified) return stop()
            session.record(command, afterIdentity, keyVerified, true)
        } catch (_: Exception) { stop() }
        finally { gate.release() }
    }

    private fun stop(): Boolean {
        stopped = true
        session.revoke()
        return false
    }
}
