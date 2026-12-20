package com.rotelbridge.diagnostics

import org.junit.Assert.*
import org.junit.Test

class AdmissionRevocationTest {
    private val target = RuntimeTarget("192.168.1.10", "RC-1590MKII", "00:11:22:33:44:55")
    @Test fun withdrawnConsentCannotBeRestored() {
        val session = PhysicalAdmissionSession(target)
        assertTrue(session.approve(true))
        assertTrue(session.verifyEndpoint(target, true))
        assertFalse(session.approve(false))
        assertFalse(session.approve(true))
        assertEquals(AdmissionEvidence(), session.evidence(target))
    }
    @Test fun targetChangeCannotRestoreOldEvidence() {
        val session = PhysicalAdmissionSession(target)
        assertTrue(session.approve(true))
        assertTrue(session.verifyEndpoint(target, true))
        assertEquals(AdmissionEvidence(), session.evidence(target.copy(host="192.168.1.11")))
        assertEquals(AdmissionEvidence(), session.evidence(target))
        assertFalse(session.approve(true))
    }
}
