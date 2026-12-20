package com.rotelbridge.diagnostics

import org.junit.Test
import org.junit.Assert.*

class KeyOwnershipPolicyTest {
    @Test fun acceptedGestureStaysOwnedAfterFailure() {
        val p = KeyOwnershipPolicy()
        assertTrue(p.event(VolumeCommand.UP, true, 0) { true })
        assertTrue(p.event(VolumeCommand.UP, true, 1) { false })
        assertTrue(p.event(VolumeCommand.UP, false, 0) { error("release must not dispatch") })
        assertFalse(p.event(VolumeCommand.UP, true, 0) { false })
    }
    @Test fun rejectedGestureNeverSwitchesMidPress() {
        val p = KeyOwnershipPolicy()
        assertFalse(p.event(VolumeCommand.DOWN, true, 0) { false })
        assertFalse(p.event(VolumeCommand.DOWN, true, 1) { error("TV owns gesture") })
        assertFalse(p.event(VolumeCommand.DOWN, false, 0) { error("release") })
        assertTrue(p.event(VolumeCommand.DOWN, true, 0) { true })
    }
    @Test fun muteAndDuplicateDownNeverRepeat() {
        val p = KeyOwnershipPolicy()
        assertTrue(p.event(VolumeCommand.MUTE, true, 0) { true })
        assertTrue(p.event(VolumeCommand.MUTE, true, 1) { error("mute repeat") })
        assertTrue(p.event(VolumeCommand.MUTE, true, 0) { error("duplicate") })
        assertTrue(p.event(VolumeCommand.MUTE, false, 0) { error("release") })
    }
    @Test fun orphanRepeatPassesThrough() {
        val p = KeyOwnershipPolicy()
        assertFalse(p.event(VolumeCommand.UP, true, 2) { error("orphan repeat") })
        assertFalse(p.event(VolumeCommand.UP, false, 0) { error("release") })
    }
    @Test fun sessionResetClearsOwnership() {
        val p = KeyOwnershipPolicy()
        assertTrue(p.event(VolumeCommand.UP, true, 0) { true })
        p.resetSession()
        assertFalse(p.event(VolumeCommand.UP, false, 0) { error("release") })
    }
}
