package com.rotelbridge.diagnostics

import org.junit.Test
import org.junit.Assert.*

class RecoveryPolicyTest {
    @Test fun idleAndSingleFlight() {
        val p = RecoveryPolicy()
        assertNull(p.nextProbe(10000))
        p.begin(0)
        assertNull(p.nextProbe(1999))
        val token = p.nextProbe(2000)!!
        assertNull(p.nextProbe(3000))
        assertTrue(p.complete(token, true, 3000))
        assertNull(p.nextProbe(100000))
    }
    @Test fun boundedBackoff() {
        val p = RecoveryPolicy()
        p.begin(0)
        listOf(2000L, 7000L, 22000L, 52000L).forEach {
            assertNull(p.nextProbe(it - 1))
            assertFalse(p.complete(p.nextProbe(it)!!, false, it))
        }
        assertNull(p.nextProbe(1000000))
    }
    @Test fun cancelInvalidatesPendingResult() {
        val p = RecoveryPolicy()
        p.begin(0)
        val token = p.nextProbe(2000)!!
        p.cancel()
        assertFalse(p.complete(token, true, 3000))
        assertNull(p.nextProbe(100000))
    }
    @Test fun newSessionRejectsOldProbe() {
        val p = RecoveryPolicy()
        p.begin(0)
        val old = p.nextProbe(2000)!!
        p.begin(3000)
        val fresh = p.nextProbe(5000)!!
        assertFalse(p.complete(old, true, 5001))
        assertTrue(p.complete(fresh, true, 5002))
    }
}
