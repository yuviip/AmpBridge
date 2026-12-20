package com.rotelbridge.diagnostics

import org.junit.Test
import org.junit.Assert.*
import java.util.concurrent.CountDownLatch
import java.util.concurrent.TimeUnit
import com.rotelbridge.diagnostics.RotelFeedbackTransport.Operation
import com.rotelbridge.diagnostics.RotelFeedbackTransport.Outcome

class UnifiedCommandDispatcherTest {
    @Test fun defaultAndIndependentPermissions() {
        UnifiedCommandDispatcher { Outcome.Observed("volume=20") }.use {
            assertFalse(it.offer(Operation.ON))
            assertTrue(it.armAfterVerifiedAdmission(setOf(Operation.UP)))
            assertFalse(it.offer(Operation.MUTE))
            assertFalse(it.offer(Operation.OFF))
            assertTrue(it.offer(Operation.UP))
            idle(it)
            assertEquals("volume=20", it.snapshot().lastFrame)
        }
    }

    @Test fun powerAndVolumeCannotOverlapAndDisableInvalidatesFeedback() {
        val entered = CountDownLatch(1)
        val release = CountDownLatch(1)
        UnifiedCommandDispatcher {
            entered.countDown()
            check(release.await(3, TimeUnit.SECONDS))
            Outcome.Observed("power=on")
        }.use {
            try {
                assertTrue(it.armAfterVerifiedAdmission(Operation.entries.toSet()))
                assertTrue(it.offer(Operation.ON))
                assertTrue(entered.await(2, TimeUnit.SECONDS))
                assertFalse(it.offer(Operation.UP))
                it.disable()
                assertFalse(it.armAfterVerifiedAdmission(setOf(Operation.UP)))
            } finally { release.countDown() }
            idle(it)
            assertNull(it.snapshot().lastFrame)
            assertFalse(it.snapshot().armed)
        }
    }

    @Test fun uncertainDisarmsAllOperations() {
        UnifiedCommandDispatcher { Outcome.Uncertain }.use {
            assertTrue(it.armAfterVerifiedAdmission(Operation.entries.toSet()))
            assertTrue(it.offer(Operation.OFF))
            idle(it)
            assertFalse(it.snapshot().armed)
            assertFalse(it.offer(Operation.ON))
        }
    }

    private fun idle(d: UnifiedCommandDispatcher) {
        val deadline = System.nanoTime() + 3_000_000_000L
        while (d.snapshot().busy && System.nanoTime() < deadline) Thread.sleep(5)
        assertFalse(d.snapshot().busy)
    }
}
