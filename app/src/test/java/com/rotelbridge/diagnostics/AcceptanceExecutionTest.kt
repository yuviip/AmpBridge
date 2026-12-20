package com.rotelbridge.diagnostics

import org.junit.Assert.*
import org.junit.Test

class AcceptanceExecutionTest {
    @Test fun replayAndCancellationCannotSendAnotherCommand() {
        val target = RuntimeTarget("192.168.1.10", "RC-1590MKII", "00:11:22:33:44:55")
        val driver = object : AmplifierDriver {
            override val descriptor = DeviceDescriptor("fixture", "Fixture", target.host,
                AmplifierCommand.entries.toSet(), VolumeScale(0,96,"step"))
            var status = AmplifierStatus(5,false,true)
            var calls = 0
            override fun readStatus() = status
            override fun sendOnce(command: AmplifierCommand): AmplifierOutcome {
                calls++
                check(command == AmplifierCommand.VOLUME_UP)
                status = status.copy(volume = 6)
                return AmplifierOutcome.Observed(status)
            }
        }
        val admission = PhysicalAdmissionSession(target)
        admission.approve(true)
        val sequence = AcceptanceSequence(ControlledAcceptanceRunner(target, driver,
            { target to driver.status }, admission, 10, DiagnosticProbeGate()), admission)
        val execution = AcceptanceExecution(sequence)
        val ui = AcceptanceUiState()
        ui.begin(VolumeCommand.UP)
        ui.observe(VolumeCommand.UP)
        val ticket = ui.confirm()!!
        assertTrue(execution.execute(ticket))
        assertFalse(execution.execute(ticket))
        execution.cancel()
        ui.begin(VolumeCommand.DOWN)
        ui.observe(VolumeCommand.DOWN)
        assertFalse(execution.execute(ui.confirm()!!))
        assertEquals(1, driver.calls)
        assertEquals(AdmissionEvidence(), admission.evidence(target))
    }
}
