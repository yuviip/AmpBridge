package com.rotelbridge.diagnostics

import org.junit.Assert.*
import org.junit.Test
import java.util.concurrent.CountDownLatch
import java.util.concurrent.Executors
import java.util.concurrent.TimeUnit
import java.util.concurrent.atomic.AtomicInteger

class PendingRepeatCancellationTest {
    @Test fun releaseCancelsPendingRepeatButPreservesInitialTap() {
        for (repeat in listOf(true, false)) {
            val worker = Executors.newSingleThreadExecutor()
            val release = CountDownLatch(1)
            val writes = AtomicInteger()
            worker.execute { release.await(3, TimeUnit.SECONDS) }
            try {
                SerializedCommandDispatcher<String, Int>({ writes.incrementAndGet() }, worker).use { dispatcher ->
                    assertTrue(dispatcher.armAfterVerifiedAdmission(setOf("up")))
                    assertTrue(dispatcher.offer("up", repeat))
                    dispatcher.cancelPendingRepeat("up")
                    release.countDown()
                    worker.submit {}.get(3, TimeUnit.SECONDS)
                    assertEquals(if (repeat) 0 else 1, writes.get())
                    assertTrue(dispatcher.snapshot().armed)
                    assertFalse(dispatcher.snapshot().busy)
                }
            } finally {
                release.countDown()
                worker.shutdownNow()
            }
        }
    }
}
