package com.rotelbridge.diagnostics

import org.junit.Assert.*
import org.junit.Test

class RotelReadbackAgreementTest {
    @Test fun staleFeedbackDoesNotBecomeObserved() {
        var writes = 0
        val driver = RotelDriver("192.168.1.20",
            read = { RotelStatusProbe.Status("on", "21", "off") },
            send = { writes++; RotelFeedbackTransport.Outcome.Observed("volume=20") })
        assertEquals(AmplifierOutcome.Uncertain, driver.sendOnce(AmplifierCommand.VOLUME_UP))
        assertEquals(1, writes)
    }

    @Test fun missingMuteReadbackIsUncertain() {
        assertFalse(RotelReadbackAgreement.matches(AmplifierStatus(muted = true), AmplifierStatus()))
    }

    @Test fun agreementIsLimitedToObservedField() {
        assertTrue(RotelReadbackAgreement.matches(AmplifierStatus(volume = 21), AmplifierStatus(21, false, true)))
        assertFalse(RotelReadbackAgreement.matches(AmplifierStatus(), AmplifierStatus()))
    }
}
