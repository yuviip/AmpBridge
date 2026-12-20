package com.rotelbridge.diagnostics

import org.junit.Assert.*
import org.junit.Test

class RestoreCallbackFenceTest {
    @Test fun onlyReadyCurrentGenerationMayPublish() {
        assertTrue(RestoreCallbackFence.current(3, 3, true))
        assertFalse(RestoreCallbackFence.current(3, 3, false))
        assertFalse(RestoreCallbackFence.current(3, 4, true))
        assertFalse(RestoreCallbackFence.current(3, 4, false))
    }
}
