package com.rotelbridge.diagnostics

import org.junit.Test
import org.junit.Assert.*
import java.util.concurrent.CountDownLatch
import java.util.concurrent.TimeUnit
import com.rotelbridge.diagnostics.RotelFeedbackTransport.Operation
import com.rotelbridge.diagnostics.RotelFeedbackTransport.Outcome

class UnifiedControlEngineTest {
    @Test fun defaultsLocked() {
        UnifiedControlEngine { error("unexpected send") }.use {
            assertFalse(it.armAfterVerifiedAdmission(ControlSettings()))
            assertFalse(it.key(VolumeCommand.UP, true, 0, 1000))
            assertFalse(it.powerState(TvPowerState.AWAKE))
        }
    }

    @Test fun muteOnlyDoesNotEnableVolumeOrPower() {
        val sent = CountDownLatch(1)
        UnifiedControlEngine {
            assertEquals(Operation.MUTE, it)
            sent.countDown()
            Outcome.Observed("mute=on")
        }.use {
            assertTrue(it.armAfterVerifiedAdmission(ControlSettings(mute = true)))
            assertFalse(it.key(VolumeCommand.UP, true, 0, 1000))
            assertFalse(it.powerState(TvPowerState.AWAKE))
            assertFalse(it.powerState(TvPowerState.STANDBY))
            assertTrue(it.key(VolumeCommand.MUTE, true, 0, 1100))
            assertTrue(sent.await(2, TimeUnit.SECONDS))
        }
    }

    @Test fun missedPowerTransitionDisarmsWithoutReplay() {
        val entered = CountDownLatch(1)
        val release = CountDownLatch(1)
        UnifiedControlEngine {
            entered.countDown()
            check(release.await(3, TimeUnit.SECONDS))
            Outcome.Observed("volume=20")
        }.use {
            try {
                assertTrue(it.armAfterVerifiedAdmission(ControlSettings(volume = true, powerOff = true)))
                assertFalse(it.powerState(TvPowerState.AWAKE))
                assertTrue(it.key(VolumeCommand.UP, true, 0, 1000))
                assertTrue(entered.await(2, TimeUnit.SECONDS))
                assertFalse(it.powerState(TvPowerState.STANDBY))
                assertFalse(it.snapshot().armed)
            } finally { release.countDown() }
        }
    }
}
