package com.rotelbridge.diagnostics

import org.junit.Assert.*
import org.junit.Test

class AccessibilityPermissionStateTest {
    @Test fun distinguishesStatesAndFailsClosed() {
        assertEquals(AccessibilityPermissionState.NOT_REGISTERED, AccessibilityPermissionState.classify(false, false, false))
        assertEquals(AccessibilityPermissionState.DISABLED, AccessibilityPermissionState.classify(true, false, true))
        assertEquals(AccessibilityPermissionState.WAITING, AccessibilityPermissionState.classify(true, true, false))
        assertEquals(AccessibilityPermissionState.CONNECTED, AccessibilityPermissionState.classify(true, true, true))
        assertEquals(AccessibilityPermissionState.UNKNOWN, AccessibilityPermissionState.classify(null, true, true))
    }
}
