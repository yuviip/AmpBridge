package com.rotelbridge.diagnostics

import org.junit.Assert.*
import org.junit.Test

class AcceptanceReceiptTest {
    private val target = RuntimeTarget("192.168.1.10", "RC-1590MKII", "00:11:22:33:44:55")
    private fun completed(physical: Boolean): PhysicalAdmissionSession {
        val session = PhysicalAdmissionSession(target, physical)
        assertTrue(session.approve(true))
        assertTrue(session.verifyEndpoint(target, true))
        for (command in VolumeCommand.entries)
            assertTrue(session.record(command, target, true, true))
        return session
    }

    @Test fun rehearsalCannotIssueReceipt() {
        assertNull(AcceptanceReceipt.issue(target, completed(false)))
    }

    @Test fun incompletePhysicalSessionCannotIssueReceipt() {
        val session = PhysicalAdmissionSession(target, true)
        session.approve(true)
        session.verifyEndpoint(target, true)
        assertNull(AcceptanceReceipt.issue(target, session))
    }

    @Test fun revocationInvalidatesPreviouslyIssuedReceipt() {
        val session = completed(true)
        val receipt = AcceptanceReceipt.issue(target, session)!!
        assertTrue(receipt.evidence(target).volumeKeysVerified)
        assertFalse(receipt.evidence(target).networkWakeVerified)
        session.revoke()
        assertEquals(AdmissionEvidence(), receipt.evidence(target))
    }

    @Test fun differentTargetPermanentlyInvalidatesReceipt() {
        val receipt = AcceptanceReceipt.issue(target, completed(true))!!
        assertEquals(AdmissionEvidence(), receipt.evidence(target.copy(host = "192.168.1.11")))
        assertEquals(AdmissionEvidence(), receipt.evidence(target))
    }
}
