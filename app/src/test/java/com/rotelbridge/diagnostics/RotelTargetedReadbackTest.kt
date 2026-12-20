package com.rotelbridge.diagnostics

import org.junit.Assert.*
import org.junit.Test
import com.rotelbridge.diagnostics.RotelLoopbackSimulator.Exchange

class RotelTargetedReadbackTest {
    @Test fun onlyRelevantFieldIsQueriedAfterEachWrite() {
        val script = listOf(Exchange("vol_up!"), Exchange("volume?"),
            Exchange("vol_dwn!"), Exchange("volume?"), Exchange("mute!"), Exchange("mute?"))
        RotelLoopbackSimulator(script).use { sim ->
            val driver = RotelDriver("192.168.1.20",
                read = { error("Full status read must not run") },
                send = RotelFeedbackTransport.fixture(sim.endpoint)::sendOnce,
                readField = { RotelStatusProbe.readFieldAddress(sim.endpoint, it) })
            assertEquals(AmplifierOutcome.Observed(AmplifierStatus(volume = 21)), driver.sendOnce(AmplifierCommand.VOLUME_UP))
            assertEquals(AmplifierOutcome.Observed(AmplifierStatus(volume = 20)), driver.sendOnce(AmplifierCommand.VOLUME_DOWN))
            assertEquals(AmplifierOutcome.Observed(AmplifierStatus(muted = true)), driver.sendOnce(AmplifierCommand.TOGGLE_MUTE))
            assertEquals(script.map { it.command }, sim.completedCommands())
        }
    }

    @Test fun missingTargetedReadDoesNotFallBackOrReplay() {
        var writes = 0
        var reads = 0
        val driver = RotelDriver("192.168.1.20",
            read = { error("No fallback") },
            send = { writes++; RotelFeedbackTransport.Outcome.Observed("volume=21") },
            readField = { reads++; null })
        assertEquals(AmplifierOutcome.Uncertain, driver.sendOnce(AmplifierCommand.VOLUME_UP))
        assertEquals(1, writes)
        assertEquals(1, reads)
    }
}
