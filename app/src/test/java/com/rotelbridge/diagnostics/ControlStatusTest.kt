package com.rotelbridge.diagnostics

import org.junit.Test
import org.junit.Assert.*

class ControlStatusTest {
    @Test fun defaultIsLocked() {
        assertEquals(ControlPhase.LOCKED, ControlStatus().phase)
        assertTrue(ControlStatus().headline().contains("locked"))
    }
    @Test fun inactiveNeverDisplaysStaleFeedback() {
        ControlPhase.entries.filter { it != ControlPhase.ACTIVE }.forEach {
            val s = ControlStatus(it, ControlSettings(volume = true), "volume=22")
            assertFalse(s.detail().contains("volume=22"))
            assertFalse(s.detail().contains("Enabled:"))
        }
    }
    @Test fun activeShowsOnlyEnabledCapabilitiesAndObservedFeedback() {
        val s = ControlStatus(ControlPhase.ACTIVE, ControlSettings(mute = true), "mute=on")
        assertTrue(s.detail().contains("Enabled: Mute"))
        assertTrue(s.detail().contains("Last observed response: mute=on"))
        assertFalse(s.detail().contains("Power on"))
    }
}
