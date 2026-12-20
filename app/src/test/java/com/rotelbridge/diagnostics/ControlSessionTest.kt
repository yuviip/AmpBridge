package com.rotelbridge.diagnostics

import org.junit.Test
import org.junit.Assert.*
import java.util.concurrent.CountDownLatch
import java.util.concurrent.TimeUnit

class ControlSessionTest {
    private val evidence = AdmissionEvidence(ownerApproved = true, endpointVerified = true, volumeKeysVerified = true)
    @Test fun lockedWithoutEvidence() {
        ControlSession { error("unexpected write") }.use {
            assertFalse(it.activate(ControlSettings(volume = true), AdmissionEvidence()))
            assertFalse(it.key(VolumeCommand.UP, true, 0, 1000))
            assertEquals(ControlPhase.LOCKED, it.status().phase)
        }
    }
    @Test fun admittedGestureAndRelease() {
        val sent = CountDownLatch(1)
        ControlSession {
            assertEquals(RotelFeedbackTransport.Operation.UP, it)
            sent.countDown()
            RotelFeedbackTransport.Outcome.Observed("volume=21")
        }.use {
            assertTrue(it.activate(ControlSettings(volume = true, mute = true), evidence))
            assertFalse(it.status().capabilities.mute)
            assertTrue(it.key(VolumeCommand.UP, true, 0, 1000))
            assertTrue(sent.await(2, TimeUnit.SECONDS))
            it.disable()
            assertTrue(it.key(VolumeCommand.UP, false, 0, 1100))
            assertFalse(it.key(VolumeCommand.UP, true, 0, 1200))
        }
    }
    @Test fun failureReturnsNewGesturesToTv() {
        ControlSession { RotelFeedbackTransport.Outcome.Uncertain }.use {
            assertTrue(it.activate(ControlSettings(volume = true), evidence))
            assertTrue(it.key(VolumeCommand.UP, true, 0, 1000))
            val deadline = System.nanoTime() + 3_000_000_000L
            while (it.status().phase == ControlPhase.ACTIVE && System.nanoTime() < deadline) Thread.sleep(5)
            assertEquals(ControlPhase.UNAVAILABLE, it.status().phase)
            assertTrue(it.key(VolumeCommand.UP, false, 0, 1100))
            assertFalse(it.key(VolumeCommand.DOWN, true, 0, 1200))
        }
    }
}
