package com.rotelbridge.diagnostics

import org.junit.Assert.*
import org.junit.Test

class VolumeOverlayStateTest {
    @Test fun driverScaleAndFreshFeedbackExtendVisibility() {
        val state = VolumeOverlayState()
        val scale = VolumeScale(-80, 20, "dB")
        val first = state.observe(AmplifierStatus(volume = -30), scale, 100L)!!
        assertEquals(0.5f, first.fraction!!, 0.001f)
        assertEquals(-30, first.volume!!)
        state.observe(AmplifierStatus(volume = -20), scale, 2000L)
        assertNotNull(state.current(4999L))
        assertNull(state.current(5000L))
    }

    @Test fun partialFeedbackNeverInventsVolumeOrMute() {
        val state = VolumeOverlayState()
        val scale = VolumeScale(0, 96, "step")
        state.observe(AmplifierStatus(volume = 38), scale, 0L)
        val mute = state.observe(AmplifierStatus(muted = true), scale, 100L)!!
        assertNull(mute.volume)
        assertNull(mute.fraction)
        assertEquals(true, mute.muted)
        val volume = state.observe(AmplifierStatus(volume = 39), scale, 200L)!!
        assertNull(volume.muted)
        state.clear()
        assertNull(state.current(201L))
    }

    @Test fun invalidOrPowerOnlyFeedbackDoesNotExtendVisibility() {
        val state = VolumeOverlayState()
        val scale = VolumeScale(0, 96, "step")
        assertNull(state.observe(AmplifierStatus(volume = 97), scale, 0L))
        state.observe(AmplifierStatus(volume = 10), scale, 100L)
        assertNull(state.observe(AmplifierStatus(poweredOn = true), scale, 2000L))
        assertNull(state.observe(AmplifierStatus(volume = 97), scale, 2100L))
        assertEquals(10, state.current(2200L)?.volume)
        assertNull(state.current(3100L))
    }
}
