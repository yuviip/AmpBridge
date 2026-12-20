package com.rotelbridge.diagnostics

import org.junit.Test
import org.junit.Assert.*

class ContinuousVolumeTest {
    @Test fun holdRepeatsAtBoundedCadenceInBothDirections() {
        for (key in listOf(VolumeCommand.UP, VolumeCommand.DOWN)) {
            val p = VolumeRoutingPolicy()
            p.configure(true,true)
            assertEquals(key,p.event(key,true,0,1000))
            assertNull(p.event(key,true,1,1100))
            assertEquals(key,p.event(key,true,2,1250))
            assertEquals(key,p.event(key,true,3,1500))
            assertNull(p.event(key,false,0,1550))
            assertNull(p.event(key,true,4,1800))
        }
    }
    @Test fun busyAndThrottledGesturesRemainOwned() {
        val release = java.util.concurrent.CountDownLatch(1)
        ControlSession {
            release.await(2,java.util.concurrent.TimeUnit.SECONDS)
            RotelFeedbackTransport.Outcome.Observed("volume=21")
        }.use { s ->
            try {
                assertTrue(s.activate(ControlSettings(volume=true),
                    AdmissionEvidence(ownerApproved=true,endpointVerified=true,volumeKeysVerified=true)))
                assertTrue(s.key(VolumeCommand.UP,true,0,1000))
                assertTrue(s.key(VolumeCommand.UP,false,0,1010))
                assertTrue(s.key(VolumeCommand.DOWN,true,0,1020))
                assertTrue(s.key(VolumeCommand.DOWN,true,1,1300))
                assertTrue(s.key(VolumeCommand.DOWN,false,0,1310))
            } finally { release.countDown() }
        }
    }
}
