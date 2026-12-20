package com.rotelbridge.diagnostics

import org.junit.Assert.*
import org.junit.Test
import java.util.concurrent.LinkedBlockingQueue
import java.util.concurrent.TimeUnit

class AcceptanceWorkerTest {
    @Test fun closeRevokesEvidenceAndSuppressesQueuedCompletion() {
        val target = RuntimeTarget("192.168.1.10", "RC-1590MKII", "00:11:22:33:44:55")
        val driver = object : AmplifierDriver {
            override val descriptor = DeviceDescriptor("fixture", "Fixture", target.host,
                AmplifierCommand.entries.toSet(), VolumeScale(0,96,"step"))
            var status = AmplifierStatus(5,false,true)
            var calls = 0
            override fun readStatus() = status
            override fun sendOnce(command: AmplifierCommand): AmplifierOutcome {
                calls++
                status = status.copy(volume = 6)
                return AmplifierOutcome.Observed(status)
            }
        }
        val admission = PhysicalAdmissionSession(target)
        admission.approve(true)
        val sequence = AcceptanceSequence(ControlledAcceptanceRunner(target, driver,
            { target to driver.status }, admission, 10, DiagnosticProbeGate()), admission)
        val callbacks = LinkedBlockingQueue<() -> Unit>()
        val worker = AcceptanceWorker(AcceptanceExecution(sequence)) { callbacks.add(it) }
        val ui = AcceptanceUiState()
        ui.begin(VolumeCommand.UP)
        ui.observe(VolumeCommand.UP)
        val ticket = ui.confirm()!!
        var delivered = false
        try {
            assertTrue(worker.submit(ticket) { delivered = true })
            val callback = callbacks.poll(5, TimeUnit.SECONDS)
            assertNotNull(callback)
            assertFalse(worker.submit(ticket) { delivered = true })
            assertEquals(1, driver.calls)
            worker.close()
            callback!!.invoke()
            assertFalse(delivered)
            assertFalse(worker.submit(ticket) { delivered = true })
            assertEquals(AdmissionEvidence(), admission.evidence(target))
        } finally { worker.close() }
    }
}
