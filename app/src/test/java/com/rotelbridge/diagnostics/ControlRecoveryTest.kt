package com.rotelbridge.diagnostics

import org.junit.Test
import org.junit.Assert.*

class ControlRecoveryTest {
    private val evidence = AdmissionEvidence(true,true,true,true,true,true,true,true)
    private fun fail(s: ControlSession) {
        assertTrue(s.activate(ControlSettings(true,true,true,true), evidence))
        assertTrue(s.key(VolumeCommand.UP,true,0,1000))
        val deadline = System.nanoTime() + 3_000_000_000L
        while (s.status().phase == ControlPhase.ACTIVE && System.nanoTime() < deadline) Thread.sleep(5)
        assertEquals(ControlPhase.UNAVAILABLE,s.status().phase)
        assertTrue(s.key(VolumeCommand.UP,false,0,1100))
    }
    @Test fun recoveryDoesNotResumePower() {
        ControlSession { RotelFeedbackTransport.Outcome.Uncertain }.use {
            fail(it)
            assertNull(it.nextRecoveryProbe(0))
            assertTrue(it.completeRecoveryProbe(it.nextRecoveryProbe(2000)!!,true,2001))
            assertEquals(ControlSettings(volume=true,mute=true),it.status().capabilities)
        }
    }
    @Test fun prolongedOutageKeepsNativeFallbackUntilVerifiedRecovery() {
        ControlSession { RotelFeedbackTransport.Outcome.Uncertain }.use {
            fail(it)
            assertNull(it.nextRecoveryProbe(0))
            listOf(2000L,7000L,22000L,52000L).forEach { now ->
                assertFalse(it.completeRecoveryProbe(it.nextRecoveryProbe(now)!!,false,now))
            }
            assertEquals(ControlPhase.RECOVERING,it.status().phase)
            assertFalse(it.key(VolumeCommand.UP,true,0,100000))
            assertFalse(it.key(VolumeCommand.UP,false,0,100001))
            assertNull(it.nextRecoveryProbe(111999))
            assertFalse(it.completeRecoveryProbe(it.nextRecoveryProbe(112000)!!,false,112000))
            assertNull(it.nextRecoveryProbe(171999))
            assertTrue(it.completeRecoveryProbe(it.nextRecoveryProbe(172000)!!,true,172001))
            assertEquals(ControlPhase.ACTIVE,it.status().phase)
            assertEquals(ControlSettings(volume=true,mute=true),it.status().capabilities)
        }
    }
    @Test fun disableInvalidatesProbe() {
        ControlSession { RotelFeedbackTransport.Outcome.Uncertain }.use {
            fail(it)
            it.nextRecoveryProbe(0)
            val token = it.nextRecoveryProbe(2000)!!
            it.disable()
            assertFalse(it.completeRecoveryProbe(token,true,2001))
            assertEquals(ControlPhase.DISABLED,it.status().phase)
        }
    }
}
