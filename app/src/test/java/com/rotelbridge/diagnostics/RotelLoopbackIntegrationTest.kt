package com.rotelbridge.diagnostics

import org.junit.Assert.*
import org.junit.Test
import com.rotelbridge.diagnostics.RotelLoopbackSimulator.Exchange
import com.rotelbridge.diagnostics.RotelLoopbackSimulator.Fault
import com.rotelbridge.diagnostics.RotelFeedbackTransport.Operation
import com.rotelbridge.diagnostics.RotelFeedbackTransport.Outcome

class RotelLoopbackIntegrationTest {
    @Test fun statefulVolumeMuteAndReadback() {
        val script = listOf(Exchange("vol_up!", Fault.FRAGMENTED), Exchange("vol_dwn!"),
            Exchange("mute!", Fault.UNRELATED_FIRST), Exchange("power?"), Exchange("volume?"), Exchange("mute?"))
        RotelLoopbackSimulator(script).use { sim ->
            val transport = RotelFeedbackTransport.fixture(sim.endpoint)
            assertEquals(Outcome.Observed("volume=21"), transport.sendOnce(Operation.UP))
            assertEquals(Outcome.Observed("volume=20"), transport.sendOnce(Operation.DOWN))
            assertEquals(Outcome.Observed("mute=on"), transport.sendOnce(Operation.MUTE))
            assertEquals(RotelStatusProbe.Status("on", "20", "on"), RotelStatusProbe.readAddress(sim.endpoint))
            assertEquals(script.map { it.command }, sim.completedCommands())
        }
    }

    @Test fun lostAcknowledgementDoesNotReplayWrite() {
        val script = listOf(Exchange("vol_up!", Fault.DISCONNECT_AFTER_APPLY), Exchange("volume?"))
        RotelLoopbackSimulator(script).use { sim ->
            assertEquals(Outcome.Uncertain, RotelFeedbackTransport.fixture(sim.endpoint).sendOnce(Operation.UP))
            assertEquals("volume=21", RotelProbe.queryAddress(sim.endpoint))
            assertEquals(script.map { it.command }, sim.completedCommands())
        }
    }

    @Test fun malformedAndOversizedFeedbackAreUncertain() {
        for (fault in listOf(Fault.MALFORMED, Fault.OVERSIZED)) {
            RotelLoopbackSimulator(listOf(Exchange("mute!", fault))).use { sim ->
                assertEquals(Outcome.Uncertain, RotelFeedbackTransport.fixture(sim.endpoint).sendOnce(Operation.MUTE))
                assertEquals(listOf("mute!"), sim.completedCommands())
            }
        }
    }
    @Test fun delayedAndDuplicateFeedbackDoNotDuplicateWrites() {
        val script = listOf(Exchange("vol_up!", Fault.DELAYED), Exchange("vol_up!", Fault.DUPLICATE), Exchange("volume?"))
        RotelLoopbackSimulator(script).use { sim ->
            val transport = RotelFeedbackTransport.fixture(sim.endpoint)
            assertEquals(Outcome.Observed("volume=21"), transport.sendOnce(Operation.UP))
            assertEquals(Outcome.Observed("volume=22"), transport.sendOnce(Operation.UP))
            assertEquals("volume=22", RotelProbe.queryAddress(sim.endpoint))
            assertEquals(script.map { it.command }, sim.completedCommands())
        }
    }

    @Test fun silentTimeoutLeavesAppliedWriteUncertain() {
        val script = listOf(Exchange("mute!", Fault.SILENT_TIMEOUT), Exchange("mute?"))
        RotelLoopbackSimulator(script).use { sim ->
            assertEquals(Outcome.Uncertain, RotelFeedbackTransport.fixture(sim.endpoint).sendOnce(Operation.MUTE))
            assertEquals("on", RotelStatusProbe.readQuery(sim.endpoint, "mute?") {
                RotelStatusProbe.parse(RotelStatusProbe.Field.MUTE, it)
            })
            assertEquals(script.map { it.command }, sim.completedCommands())
        }
    }

    // Characterization, not acceptance: the current parser cannot attribute same-field feedback.
    @Test fun staleSameFieldFeedbackExposesCurrentAmbiguity() {
        val script = listOf(Exchange("vol_up!", Fault.STALE_FIRST), Exchange("volume?"))
        RotelLoopbackSimulator(script).use { sim ->
            assertEquals(Outcome.Observed("volume=20"), RotelFeedbackTransport.fixture(sim.endpoint).sendOnce(Operation.UP))
            assertEquals("volume=21", RotelProbe.queryAddress(sim.endpoint))
            assertEquals(script.map { it.command }, sim.completedCommands())
        }
    }
}
