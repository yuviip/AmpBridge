package com.rotelbridge.diagnostics

import org.junit.Assert.*
import org.junit.Test

class AcceptanceSequenceTest {
    private val target = RuntimeTarget("192.168.1.10", "RC-1590MKII", "00:11:22:33:44:55")
    private class Fixture : AmplifierDriver {
        override val descriptor = DeviceDescriptor("fixture", "Fixture", "192.168.1.10",
            AmplifierCommand.entries.toSet(), VolumeScale(0, 96, "step"))
        var status = AmplifierStatus(5, false, true)
        var calls = 0
        override fun readStatus() = status
        override fun sendOnce(command: AmplifierCommand): AmplifierOutcome {
            calls++
            status = when (command) {
                AmplifierCommand.VOLUME_UP -> status.copy(volume = status.volume!! + 1)
                AmplifierCommand.VOLUME_DOWN -> status.copy(volume = status.volume!! - 1)
                AmplifierCommand.TOGGLE_MUTE -> status.copy(muted = !status.muted!!)
                else -> error("Unexpected power")
            }
            return AmplifierOutcome.Observed(status)
        }
    }
    @Test fun orderedSequenceRejectsSkippedStepsAndMissingConsent() {
        val driver = Fixture()
        val admission = PhysicalAdmissionSession(target)
        admission.approve(true)
        val sequence = AcceptanceSequence(ControlledAcceptanceRunner(target, driver,
            { target to driver.status }, admission, 10, DiagnosticProbeGate()), admission)
        assertFalse(sequence.submit(VolumeCommand.DOWN, true, true))
        assertFalse(sequence.submit(VolumeCommand.UP, true, false))
        assertEquals(0, driver.calls)
        assertTrue(sequence.submit(VolumeCommand.UP, true, true))
        assertTrue(sequence.submit(VolumeCommand.DOWN, true, true))
        assertTrue(sequence.submit(VolumeCommand.MUTE, true, true))
        assertEquals(AcceptanceSequence.Step.COMPLETE, sequence.current())
        assertFalse(sequence.submit(VolumeCommand.MUTE, true, true))
        assertEquals(3, driver.calls)
        sequence.cancel()
        assertEquals(AdmissionEvidence(), admission.evidence(target))
    }
    @Test fun occupiedGatePreventsNetworkTransaction() {
        val driver = Fixture()
        val admission = PhysicalAdmissionSession(target)
        admission.approve(true)
        val gate = DiagnosticProbeGate()
        assertTrue(gate.acquire())
        try {
            val sequence = AcceptanceSequence(ControlledAcceptanceRunner(target, driver,
                { error("Observation must not run") }, admission, 10, gate), admission)
            assertFalse(sequence.submit(VolumeCommand.UP, true, true))
            assertEquals(AcceptanceSequence.Step.CANCELLED, sequence.current())
            assertEquals(0, driver.calls)
            assertFalse(gate.acquire())
        } finally { gate.release() }
        assertTrue(gate.acquire())
        gate.release()
    }
    @Test fun cancellationDuringObservationPreventsWrite() {
        val driver = Fixture()
        val admission = PhysicalAdmissionSession(target)
        admission.approve(true)
        lateinit var sequence: AcceptanceSequence
        sequence = AcceptanceSequence(ControlledAcceptanceRunner(target, driver,
            { sequence.cancel(); target to driver.status }, admission, 10, DiagnosticProbeGate()), admission)
        assertFalse(sequence.submit(VolumeCommand.UP, true, true))
        assertEquals(0, driver.calls)
        assertEquals(AdmissionEvidence(), admission.evidence(target))
    }
}
