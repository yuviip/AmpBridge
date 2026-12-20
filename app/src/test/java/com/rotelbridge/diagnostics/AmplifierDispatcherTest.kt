package com.rotelbridge.diagnostics

import org.junit.Test
import org.junit.Assert.*
import java.util.concurrent.CountDownLatch
import java.util.concurrent.TimeUnit

class AmplifierDispatcherTest {
    private val up = AmplifierCommand.VOLUME_UP
    private fun awaitIdle(d: AmplifierCommandDispatcher) {
        val deadline = System.nanoTime() + TimeUnit.SECONDS.toNanos(2)
        while (d.snapshot().busy && System.nanoTime() < deadline) Thread.sleep(1)
        assertFalse(d.snapshot().busy)
    }
    @Test fun busyCommandsAreDroppedAndStaleFeedbackIgnored() {
        val entered = CountDownLatch(1)
        val release = CountDownLatch(1)
        AmplifierCommandDispatcher {
            entered.countDown()
            check(release.await(2, TimeUnit.SECONDS))
            AmplifierOutcome.Observed(AmplifierStatus(volume=22))
        }.use { d ->
            try {
                assertTrue(d.armAfterVerifiedAdmission(setOf(up)))
                assertTrue(d.offer(up))
                assertTrue(entered.await(2,TimeUnit.SECONDS))
                assertFalse(d.offer(up))
                d.disable()
                assertFalse(d.armAfterVerifiedAdmission(setOf(up)))
                release.countDown()
                awaitIdle(d)
                assertFalse(d.snapshot().armed)
                assertNull(d.snapshot().lastStatus)
            } finally { release.countDown() }
        }
    }
    @Test fun uncertainAndUnsupportedBothDisarm() {
        for (outcome in listOf(AmplifierOutcome.Uncertain,AmplifierOutcome.Unsupported)) {
            AmplifierCommandDispatcher { outcome }.use { d ->
                assertTrue(d.armAfterVerifiedAdmission(setOf(up)))
                assertTrue(d.offer(up))
                awaitIdle(d)
                assertFalse(d.snapshot().armed)
                assertFalse(d.offer(up))
            }
        }
    }
    @Test fun observedFeedbackIsTyped() {
        val status = AmplifierStatus(volume=42)
        AmplifierCommandDispatcher { AmplifierOutcome.Observed(status) }.use { d ->
            assertTrue(d.armAfterVerifiedAdmission(setOf(up)))
            assertTrue(d.offer(up))
            awaitIdle(d)
            assertEquals(status,d.snapshot().lastStatus)
            assertTrue(d.snapshot().armed)
        }
    }
}
