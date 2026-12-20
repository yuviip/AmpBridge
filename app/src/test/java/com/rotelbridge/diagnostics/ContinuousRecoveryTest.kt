package com.rotelbridge.diagnostics

import org.junit.Assert.*
import org.junit.Test

class ContinuousRecoveryTest {
    @Test fun prolongedOutageKeepsBoundedRetriesUntilCancelled() {
        val policy = RecoveryPolicy(continuous = true)
        policy.begin(0L)
        var now = 0L
        for (delay in listOf(2000L, 5000L, 15000L, 30000L, 60000L, 60000L)) {
            now += delay
            assertNull(policy.nextProbe(now - 1))
            val token = policy.nextProbe(now)!!
            assertNull(policy.nextProbe(now))
            assertFalse(policy.complete(token, false, now))
            assertFalse(policy.exhausted())
        }
        policy.cancel()
        assertNull(policy.nextProbe(now + 3600000L))
    }
}
