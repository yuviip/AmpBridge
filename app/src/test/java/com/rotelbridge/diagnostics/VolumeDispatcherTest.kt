package com.rotelbridge.diagnostics

import org.junit.Test
import org.junit.Assert.*
import java.util.concurrent.CountDownLatch
import java.util.concurrent.TimeUnit
import java.util.concurrent.atomic.AtomicInteger

class VolumeDispatcherTest {
    @Test fun disabledAndClosedReject() {
        val d = VolumeDispatcher { error("unexpected send") }
        assertFalse(d.offer(VolumeCommand.UP))
        d.close()
        assertFalse(d.arm())
        assertFalse(d.offer(VolumeCommand.UP))
    }

    @Test fun busyDropsCommandsWithoutReplay() {
        val entered = CountDownLatch(1)
        val release = CountDownLatch(1)
        val calls = AtomicInteger()
        VolumeDispatcher {
            calls.incrementAndGet()
            entered.countDown()
            check(release.await(3, TimeUnit.SECONDS))
            VolumeCommandTransport.Result.WRITTEN_UNCONFIRMED
        }.use { d ->
            try {
                assertTrue(d.arm())
                assertTrue(d.offer(VolumeCommand.UP))
                assertTrue(entered.await(2, TimeUnit.SECONDS))
                assertFalse(d.offer(VolumeCommand.DOWN))
                d.disarm()
                assertFalse(d.arm())
            } finally { release.countDown() }
            awaitIdle(d)
            assertEquals(1, calls.get())
            assertFalse(d.offer(VolumeCommand.UP))
        }
    }

    @Test fun failureRequiresExplicitRearm() {
        VolumeDispatcher { VolumeCommandTransport.Result.FAILED_OR_UNCERTAIN }.use { d ->
            assertTrue(d.arm())
            assertTrue(d.offer(VolumeCommand.UP))
            awaitIdle(d)
            assertFalse(d.isArmed())
            assertFalse(d.offer(VolumeCommand.UP))
        }
    }

    private fun awaitIdle(d: VolumeDispatcher) {
        val deadline = System.nanoTime() + 3_000_000_000L
        while (d.isBusy() && System.nanoTime() < deadline) Thread.sleep(5)
        assertFalse(d.isBusy())
    }
}
