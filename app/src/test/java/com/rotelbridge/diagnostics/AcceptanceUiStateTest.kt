package com.rotelbridge.diagnostics

import org.junit.Assert.*
import org.junit.Test

class AcceptanceUiStateTest {
    @Test fun confirmationRequiresMatchingFreshKey() {
        val state = AcceptanceUiState()
        state.begin(VolumeCommand.UP)
        assertNull(state.confirm())
        state.observe(VolumeCommand.DOWN)
        assertNull(state.confirm())
        state.observe(VolumeCommand.UP)
        val ticket = state.confirm()!!
        assertNull(state.confirm())
        assertTrue(state.complete(ticket))
        assertFalse(state.complete(ticket))
        state.begin(VolumeCommand.UP)
        assertNull(state.confirm())
    }
    @Test fun cancellationFencesOldWorkerResult() {
        val state = AcceptanceUiState()
        state.begin(VolumeCommand.UP)
        state.observe(VolumeCommand.UP)
        val old = state.confirm()!!
        state.cancel()
        state.begin(VolumeCommand.DOWN)
        state.observe(VolumeCommand.DOWN)
        val fresh = state.confirm()!!
        assertFalse(state.complete(old))
        assertTrue(state.complete(fresh))
    }
}
