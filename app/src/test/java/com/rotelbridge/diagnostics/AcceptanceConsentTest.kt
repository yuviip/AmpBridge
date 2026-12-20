package com.rotelbridge.diagnostics

import org.junit.Assert.*
import org.junit.Test

class AcceptanceConsentTest {
    @Test fun requiresExplicitConsentAndValidCeiling() {
        assertNull(AcceptanceConsent.ceiling(false, "10"))
        for (input in listOf("", "0", "97", "-1", "1.5", " 5", "999", "abc"))
            assertNull(AcceptanceConsent.ceiling(true, input))
        assertEquals(1, AcceptanceConsent.ceiling(true, "1"))
        assertEquals(96, AcceptanceConsent.ceiling(true, "96"))
    }
}
