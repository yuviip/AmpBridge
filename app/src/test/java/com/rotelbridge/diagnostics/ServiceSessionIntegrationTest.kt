package com.rotelbridge.diagnostics

import org.junit.Test
import org.junit.Assert.*

class ServiceSessionIntegrationTest {
    @Test fun defaultAdapterNeverConsumes() {
        ServiceEventBridge().use {
            assertEquals(ControlPhase.LOCKED,it.status().phase)
            assertFalse(it.key(VolumeCommand.UP,true,0,1000))
            it.power(TvPowerState.AWAKE)
            it.reset()
            assertFalse(it.key(VolumeCommand.MUTE,true,0,2000))
        }
    }
    @Test fun admittedAdapterDelegatesAndResetDisables() {
        val s = ControlSession { RotelFeedbackTransport.Outcome.Observed("volume=21") }
        ServiceEventBridge(s).use {
            assertTrue(s.activate(ControlSettings(volume=true),
                AdmissionEvidence(ownerApproved=true,endpointVerified=true,volumeKeysVerified=true)))
            assertTrue(it.key(VolumeCommand.UP,true,0,1000))
            it.reset()
            assertTrue(it.key(VolumeCommand.UP,false,0,1100))
            assertFalse(it.key(VolumeCommand.DOWN,true,0,1200))
            assertEquals(ControlPhase.DISABLED,it.status().phase)
        }
    }
}
