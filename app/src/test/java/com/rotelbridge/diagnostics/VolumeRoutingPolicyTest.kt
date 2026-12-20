package com.rotelbridge.diagnostics

import org.junit.Test
import org.junit.Assert.*

class VolumeRoutingPolicyTest {
    private val p = VolumeRoutingPolicy()
    private val up = VolumeCommand.UP
    private val mute = VolumeCommand.MUTE

    @Test fun disabledByDefault() { assertNull(p.event(up, true, 0, 1000)) }
    @Test fun requiresReady() {
        p.configure(true, false)
        assertNull(p.event(up, true, 0, 1000))
    }
    @Test fun duplicateAndRelease() {
        p.configure(true, true)
        assertEquals(up, p.event(up, true, 0, 1000))
        assertNull(p.event(up, true, 0, 1300))
        assertNull(p.event(up, false, 0, 1400))
        assertEquals(up, p.event(up, true, 0, 1500))
    }
    @Test fun throttlesRepeats() {
        p.configure(true, true)
        assertEquals(up, p.event(up, true, 0, 1000))
        assertNull(p.event(up, true, 1, 1100))
        assertEquals(up, p.event(up, true, 2, 1250))
    }
    @Test fun muteNeverRepeats() {
        p.configure(true, true)
        assertEquals(mute, p.event(mute, true, 0, 1000))
        assertNull(p.event(mute, true, 1, 1500))
    }
    @Test fun reconnectDoesNotReplayHeldKey() {
        p.configure(true, true)
        assertEquals(up, p.event(up, true, 0, 1000))
        p.configure(true, false)
        p.configure(true, true)
        assertNull(p.event(up, true, 2, 2000))
    }
}
