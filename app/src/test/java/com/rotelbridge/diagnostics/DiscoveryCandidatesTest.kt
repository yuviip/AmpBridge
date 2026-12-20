package com.rotelbridge.diagnostics

import org.junit.Assert.*
import org.junit.Test

class DiscoveryCandidatesTest {
    @Test fun excludesLocalAndReservedAddresses() {
        assertEquals(listOf("192.168.1.1", "192.168.1.3", "192.168.1.4", "192.168.1.5", "192.168.1.6"),
            DiscoveryCandidates.hosts("192.168.1.2", 29))
        assertEquals(253, DiscoveryCandidates.hosts("192.168.1.2", 24).size)
    }
    @Test fun rejectsBroadOrPublicNetworks() {
        assertTrue(runCatching { DiscoveryCandidates.hosts("192.168.1.2", 16) }.isFailure)
        assertTrue(runCatching { DiscoveryCandidates.hosts("8.8.8.8", 24) }.isFailure)
    }
    @Test fun manualSelectionRejectsWrongIdentity() {
        val verification = ManualTargetVerification(
            { RotelIdentityProbe.Evidence("RC-1590MKII", "001122334455") },
            { RotelStatusProbe.Status("on", "20", "off") })
        assertEquals(ManualTargetVerification.Result.IdentityChanged,
            verification.verify("rotel-rc1590mkii", "192.168.1.2", "001122334466"))
        assertTrue(verification.verify("rotel-rc1590mkii", "192.168.1.2") is ManualTargetVerification.Result.Candidate)
        assertEquals(ManualTargetVerification.Result.InvalidAddress,
            verification.verify("rotel-rc1590mkii", "8.8.8.8"))
    }
}
