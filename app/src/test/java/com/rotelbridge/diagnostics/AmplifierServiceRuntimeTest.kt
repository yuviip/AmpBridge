package com.rotelbridge.diagnostics

import org.junit.Assert.*
import org.junit.Test

class AmplifierServiceRuntimeTest {
    private class FakeDriver : AmplifierDriver {
        var calls = 0
        override val descriptor = DeviceDescriptor("fixture", "Fixture", "192.168.1.10",
            AmplifierCommand.entries.toSet(), VolumeScale(0, 96, "step"))
        override fun readStatus(): AmplifierStatus { calls++; return AmplifierStatus() }
        override fun sendOnce(command: AmplifierCommand): AmplifierOutcome {
            calls++
            return AmplifierOutcome.Uncertain
        }
    }

    @Test fun storedPreferencesNeverArmRuntime() {
        val first = FakeDriver()
        val second = FakeDriver()
        AmplifierServiceRuntime().use { runtime ->
            val request = ControlSettings(true, true, true, true)
            runtime.replace(first, request, AdmissionEvidence())
            assertEquals(ControlPhase.LOCKED, runtime.status().phase)
            assertFalse(runtime.key(VolumeCommand.UP, true, 0, 0L))
            runtime.power(TvPowerState.AWAKE)
            runtime.power(TvPowerState.STANDBY)
            assertNull(runtime.nextRecovery(10000L))
            runtime.replace(second, request, AdmissionEvidence())
            assertFalse(runtime.key(VolumeCommand.UP, false, 0, 10001L))
            runtime.reset()
            assertFalse(runtime.key(VolumeCommand.MUTE, true, 0, 10002L))
            assertEquals(0, first.calls)
            assertEquals(0, second.calls)
        }
    }

    @Test fun closedRuntimeRejectsRecoveryAndReplacement() {
        val runtime = AmplifierServiceRuntime()
        runtime.close()
        assertEquals(ControlPhase.DISABLED, runtime.status().phase)
        assertFalse(runtime.completeRecovery(AmplifierServiceRuntime.RecoveryTicket(0, 1),
            EndpointRecoveryAdmission.Observation(null, true, true), 0))
        try {
            runtime.replace(FakeDriver(), ControlSettings(), AdmissionEvidence())
            fail("Closed runtime accepted replacement")
        } catch (_: IllegalStateException) { }
    }

    @Test fun ownedGestureDoesNotTransferToReplacement() {
        val first = FakeDriver()
        val second = FakeDriver()
        AmplifierServiceRuntime().use { runtime ->
            val request = ControlSettings(volume = true)
            val evidence = AdmissionEvidence(ownerApproved = true, endpointVerified = true,
                volumeKeysVerified = true)
            runtime.replace(first, request, evidence)
            assertTrue(runtime.key(VolumeCommand.UP, true, 0, 1000))
            runtime.replace(second, request, AdmissionEvidence())
            assertTrue(runtime.key(VolumeCommand.UP, true, 1, 1500))
            assertTrue(runtime.key(VolumeCommand.UP, false, 0, 1600))
            assertFalse(runtime.key(VolumeCommand.UP, true, 0, 2000))
            assertFalse(runtime.key(VolumeCommand.UP, false, 0, 2100))
            assertEquals(0, second.calls)
        }
    }

    @Test fun targetParsingRejectsInvalidIdentityAndPublicAddress() {
        assertNotNull(RuntimeTarget.parse("192.168.1.10", "RC-1590MKII", "001122334455"))
        assertNull(RuntimeTarget.parse("8.8.8.8", "RC-1590MKII", "001122334455"))
        assertNull(RuntimeTarget.parse("192.168.1.10", "RC-1590", "001122334455"))
        assertNull(RuntimeTarget.parse("192.168.1.10", "RC-1590MKII", "FFFFFFFFFFFF"))
    }
    @Test fun recoveryWaitsForGestureReleaseAfterUncertainWrite() {
        val sent = java.util.concurrent.CountDownLatch(1)
        val driver = object : AmplifierDriver {
            override val descriptor = DeviceDescriptor("fixture", "Fixture", "192.168.1.10",
                setOf(AmplifierCommand.VOLUME_UP, AmplifierCommand.VOLUME_DOWN), VolumeScale(0, 96, "step"))
            override fun readStatus() = AmplifierStatus()
            override fun sendOnce(command: AmplifierCommand): AmplifierOutcome {
                sent.countDown()
                return AmplifierOutcome.Uncertain
            }
        }
        AmplifierServiceRuntime().use { runtime ->
            runtime.replace(driver, ControlSettings(volume = true),
                AdmissionEvidence(ownerApproved = true, endpointVerified = true, volumeKeysVerified = true))
            assertTrue(runtime.key(VolumeCommand.UP, true, 0, 1000))
            assertTrue(sent.await(2, java.util.concurrent.TimeUnit.SECONDS))
            val deadline = System.nanoTime() + 2_000_000_000L
            while (runtime.status().phase == ControlPhase.ACTIVE && System.nanoTime() < deadline) Thread.yield()
            assertEquals(ControlPhase.UNAVAILABLE, runtime.status().phase)
            assertNull(runtime.nextRecovery(2000))
            assertTrue(runtime.key(VolumeCommand.UP, true, 1, 2100))
            assertNull(runtime.nextRecovery(2200))
            assertTrue(runtime.key(VolumeCommand.UP, false, 0, 2300))
            assertNull(runtime.nextRecovery(2400))
            assertNotNull(runtime.nextRecovery(4400))
        }
    }
}
