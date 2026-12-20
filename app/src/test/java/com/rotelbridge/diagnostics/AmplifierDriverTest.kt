package com.rotelbridge.diagnostics

import org.junit.Test
import org.junit.Assert.*

class AmplifierDriverTest {
    private fun driver(frame: String = "volume=32") = RotelDriver("192.168.1.20",
        read = { RotelStatusProbe.Status("on","32","off") },
        send = { RotelFeedbackTransport.Outcome.Observed(frame) })
    @Test fun selectsKnownDriverOnly() {
        val d = driver()
        val registry = DriverRegistry(listOf(d))
        assertSame(d,registry.select("rotel-rc1590mkii"))
        assertNull(registry.select("unknown"))
    }
    @Test fun statusAndVolumeAreTyped() {
        val d = driver()
        assertEquals(AmplifierStatus(32,false,true),d.readStatus())
        assertEquals(AmplifierOutcome.Observed(AmplifierStatus(volume=32)),d.sendOnce(AmplifierCommand.VOLUME_UP))
    }
    @Test fun mismatchedFeedbackIsUncertain() {
        assertEquals(AmplifierOutcome.Uncertain,driver("power=standby").sendOnce(AmplifierCommand.POWER_ON))
        assertEquals(AmplifierOutcome.Uncertain,driver("volume=99").sendOnce(AmplifierCommand.VOLUME_DOWN))
    }
    @Test fun scaleIsDriverSpecific() {
        val scale = VolumeScale(-80,10,"dB")
        assertTrue(scale.contains(-40))
        assertFalse(scale.contains(32))
    }
}
