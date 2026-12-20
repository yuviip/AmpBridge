package com.rotelbridge.diagnostics

import org.junit.Assert.*
import org.junit.Test
import com.rotelbridge.diagnostics.RotelLoopbackSimulator.Exchange
import com.rotelbridge.diagnostics.RotelLoopbackSimulator.Fault

class RuntimeLoopbackRecoveryTest {
    @Test fun uncertainHeldGestureNeverReplaysAndRecoveryRequiresIdentity() {
        val script = listOf(Exchange("vol_up!", Fault.DISCONNECT_AFTER_APPLY),
            Exchange("vol_up!"), Exchange("volume?"))
        RotelLoopbackSimulator(script).use { sim ->
            val identity = EndpointRecoveryAdmission.Identity("fixture", "device-a", "test")
            val driver = RotelDriver("192.168.1.20",
                send = RotelFeedbackTransport.fixture(sim.endpoint)::sendOnce,
                runtimeIdentity = identity,
                readField = { RotelStatusProbe.readFieldAddress(sim.endpoint, it) })
            AmplifierServiceRuntime().use { runtime ->
                runtime.replace(driver, ControlSettings(volume = true),
                    AdmissionEvidence(ownerApproved = true, endpointVerified = true, volumeKeysVerified = true))
                assertTrue(runtime.key(VolumeCommand.UP, true, 0, 1000))
                await { runtime.status().phase == ControlPhase.UNAVAILABLE }
                assertTrue(runtime.key(VolumeCommand.UP, true, 1, 1500))
                assertNull(runtime.nextRecovery(1600))
                assertTrue(runtime.key(VolumeCommand.UP, false, 0, 1700))
                assertFalse(runtime.key(VolumeCommand.UP, true, 0, 1800))
                assertFalse(runtime.key(VolumeCommand.UP, false, 0, 1900))
                assertNull(runtime.nextRecovery(2000))
                val wrong = requireNotNull(runtime.nextRecovery(4000))
                assertFalse(runtime.completeRecovery(wrong,
                    EndpointRecoveryAdmission.Observation(identity.copy(deviceId = "device-b"), true, true), 4000))
                val right = requireNotNull(runtime.nextRecovery(9000))
                assertTrue(runtime.completeRecovery(right,
                    EndpointRecoveryAdmission.Observation(identity, true, true), 9000))
                assertTrue(runtime.key(VolumeCommand.UP, true, 0, 10000))
                assertTrue(runtime.key(VolumeCommand.UP, false, 0, 10100))
                await { runtime.status().observed?.volume == 22 }
                assertEquals(script.map { it.command }, sim.completedCommands())
            }
        }
    }

    private fun await(condition: () -> Boolean) {
        val deadline = System.nanoTime() + 4_000_000_000L
        while (!condition() && System.nanoTime() < deadline) Thread.sleep(5)
        assertTrue("Runtime did not reach expected state", condition())
    }
}
