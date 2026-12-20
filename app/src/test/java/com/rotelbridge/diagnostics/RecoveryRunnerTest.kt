package com.rotelbridge.diagnostics

import org.junit.Test
import org.junit.Assert.*

class RecoveryRunnerTest {
    @Test fun lockedSessionDoesNotProbe() {
        ControlSession { error("write") }.use { s ->
            RecoveryRunner(s, { error("probe") }, { 0L }).use { it.tick() }
            assertEquals(ControlPhase.DISABLED, s.status().phase)
        }
    }
    @Test fun runnerProbesOnlyWhenDueAndResumesAdmittedVolume() {
        ControlSession { RotelFeedbackTransport.Outcome.Uncertain }.use { s ->
            assertTrue(s.activate(ControlSettings(volume = true),
                AdmissionEvidence(ownerApproved = true, endpointVerified = true, volumeKeysVerified = true)))
            assertTrue(s.key(VolumeCommand.UP,true,0,1000))
            val deadline = System.nanoTime() + 3_000_000_000L
            while (s.status().phase == ControlPhase.ACTIVE && System.nanoTime() < deadline) Thread.sleep(5)
            assertEquals(ControlPhase.UNAVAILABLE,s.status().phase)
            var now = 0L
            var probes = 0
            RecoveryRunner(s, { probes++; true }, { now }).use {
                it.tick()
                now = 1999
                it.tick()
                assertEquals(0,probes)
                now = 2000
                it.tick()
                assertEquals(1,probes)
                assertEquals(ControlPhase.ACTIVE,s.status().phase)
                it.tick()
                assertEquals(1,probes)
            }
            assertEquals(ControlPhase.DISABLED,s.status().phase)
        }
    }
    @Test fun closedRunnerCannotStart() {
        ControlSession { error("write") }.use { s ->
            val runner = RecoveryRunner(s, { error("probe") })
            runner.close()
            assertFalse(runner.start())
            runner.tick()
        }
    }
}
