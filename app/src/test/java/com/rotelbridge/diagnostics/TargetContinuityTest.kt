package com.rotelbridge.diagnostics

import org.junit.Assert.*
import org.junit.Test

class TargetContinuityTest {
    private fun candidate(host: String, mac: String? = "001122334455") =
        DiscoveryCandidates.Candidate(host, RotelIdentityProbe.Evidence("RC-1590MKII", mac))
    @Test fun changedAddressRequiresReselection() {
        val old = candidate("192.168.1.2")
        val moved = candidate("192.168.1.3")
        assertEquals(TargetContinuity.Decision.MOVED_RESELECT, TargetContinuity.classify(old,listOf(moved)))
        assertEquals(TargetContinuity.Decision.SAME_ENDPOINT_REVERIFY, TargetContinuity.classify(old,listOf(old)))
        assertEquals(TargetContinuity.Decision.AMBIGUOUS, TargetContinuity.classify(old,listOf(old,moved)))
        assertEquals(TargetContinuity.Decision.NOT_FOUND, TargetContinuity.classify(old,emptyList()))
        assertEquals(TargetContinuity.Decision.MISSING_IDENTITY, TargetContinuity.classify(candidate(old.host,null),listOf(old)))
    }
}
