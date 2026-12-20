package com.rotelbridge.diagnostics

import org.junit.Test
import org.junit.Assert.*
import java.util.concurrent.LinkedBlockingQueue
import java.util.concurrent.TimeUnit

class AmplifierSessionTest {
    private class FakeDriver(
        capabilities: Set<AmplifierCommand> = AmplifierCommand.entries.toSet(),
        private val outcome: AmplifierOutcome = AmplifierOutcome.Observed(AmplifierStatus(volume = 21))
    ) : AmplifierDriver {
        override val descriptor = DeviceDescriptor("fixture","Fixture","fixture",capabilities,VolumeScale(0,100,"step"))
        val commands = LinkedBlockingQueue<AmplifierCommand>()
        override fun readStatus() = AmplifierStatus(volume = 20)
        override fun sendOnce(command: AmplifierCommand): AmplifierOutcome {
            commands.add(command)
            return outcome
        }
    }
    private val approved = AdmissionEvidence(ownerApproved=true,endpointVerified=true,volumeKeysVerified=true)
    @Test fun lockedSessionDoesNotDispatch() {
        val d = FakeDriver()
        AmplifierSession(d).use { s ->
            assertFalse(s.activate(ControlSettings(volume=true),AdmissionEvidence()))
            assertFalse(s.key(VolumeCommand.UP,true,0,1000))
            assertTrue(d.commands.isEmpty())
        }
    }
    @Test fun unsupportedCapabilitiesCannotArm() {
        val d = FakeDriver(emptySet())
        AmplifierSession(d).use { s ->
            assertFalse(s.activate(ControlSettings(volume=true),approved))
            assertEquals(ControlPhase.LOCKED,s.status().phase)
        }
    }
    @Test fun admittedGestureUsesGenericCommand() {
        val d = FakeDriver()
        AmplifierSession(d).use { s ->
            assertTrue(s.activate(ControlSettings(volume=true),approved))
            assertTrue(s.key(VolumeCommand.UP,true,0,1000))
            assertEquals(AmplifierCommand.VOLUME_UP,d.commands.poll(2,TimeUnit.SECONDS))
            assertTrue(s.key(VolumeCommand.UP,false,0,1100))
            assertNull(d.commands.poll(100,TimeUnit.MILLISECONDS))
        }
    }
    @Test fun missingIdentityCannotAuthorizeRecovery() {
        val d = FakeDriver()
        assertFalse(EndpointRecoveryAdmission.permits(d.descriptor.identity,
            EndpointRecoveryAdmission.Observation(null,true,true),ControlSettings(volume=true)))
    }
    private fun awaitPhase(s: AmplifierSession, phase: ControlPhase) {
        val deadline = System.nanoTime() + TimeUnit.SECONDS.toNanos(2)
        while (s.status().phase != phase && System.nanoTime() < deadline) Thread.sleep(1)
        assertEquals(phase,s.status().phase)
    }
    @Test fun heldVolumeRepeatsAtBoundedCadenceAndStopsOnRelease() {
        val d = FakeDriver()
        AmplifierSession(d).use { s ->
            assertTrue(s.activate(ControlSettings(volume=true),approved))
            assertTrue(s.key(VolumeCommand.UP,true,0,1000))
            assertEquals(AmplifierCommand.VOLUME_UP,d.commands.poll(2,TimeUnit.SECONDS))
            val deadline = System.nanoTime() + TimeUnit.SECONDS.toNanos(2)
            while (s.status().observed == null && System.nanoTime() < deadline) Thread.sleep(1)
            assertNotNull(s.status().observed)
            assertTrue(s.key(VolumeCommand.UP,true,1,1100))
            assertNull(d.commands.poll(100,TimeUnit.MILLISECONDS))
            assertTrue(s.key(VolumeCommand.UP,true,2,1300))
            assertEquals(AmplifierCommand.VOLUME_UP,d.commands.poll(2,TimeUnit.SECONDS))
            assertTrue(s.key(VolumeCommand.UP,false,0,1400))
            assertFalse(s.key(VolumeCommand.UP,true,3,1700))
            assertNull(d.commands.poll(100,TimeUnit.MILLISECONDS))
        }
    }
    @Test fun failedCommandCannotRecoverFromReadableStatusWithoutIdentity() {
        val d = FakeDriver(outcome=AmplifierOutcome.Uncertain)
        AmplifierSession(d).use { s ->
            assertTrue(s.activate(ControlSettings(volume=true),approved))
            assertTrue(s.key(VolumeCommand.UP,true,0,1000))
            awaitPhase(s,ControlPhase.UNAVAILABLE)
            assertTrue(s.key(VolumeCommand.UP,false,0,1100))
            assertNull(s.nextRecoveryProbe(2000))
            val token = requireNotNull(s.nextRecoveryProbe(4000))
            assertFalse(s.completeRecoveryProbe(token,EndpointRecoveryAdmission.Observation(null,true,true),4000))
            assertEquals(ControlPhase.RECOVERING,s.status().phase)
            assertFalse(s.key(VolumeCommand.DOWN,true,0,4100))
            assertEquals(AmplifierCommand.VOLUME_UP,d.commands.poll(2,TimeUnit.SECONDS))
            assertNull(d.commands.poll(100,TimeUnit.MILLISECONDS))
        }
    }
}
