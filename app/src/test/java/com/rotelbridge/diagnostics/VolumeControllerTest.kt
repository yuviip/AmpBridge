package com.rotelbridge.diagnostics

import org.junit.Test
import org.junit.Assert.*
import java.util.concurrent.CountDownLatch
import java.util.concurrent.FutureTask
import java.util.concurrent.TimeUnit

class VolumeControllerTest {
    @Test fun invalidProbeBlocksRouting() {
        VolumeController({ "invalid" }, { error("unexpected send") }).use {
            assertFalse(it.armAfterProbe())
            assertFalse(it.event(VolumeCommand.UP, true, 0, 1000))
        }
    }

    @Test fun validProbeAllowsFreshPress() {
        val sent = CountDownLatch(1)
        VolumeController({ "volume=20" }, {
            assertEquals(VolumeCommand.DOWN, it)
            sent.countDown()
            VolumeCommandTransport.Result.WRITTEN_UNCONFIRMED
        }).use {
            assertFalse(it.event(VolumeCommand.DOWN, true, 0, 1000))
            assertTrue(it.armAfterProbe())
            assertFalse(it.event(VolumeCommand.DOWN, true, 1, 1200))
            assertTrue(it.event(VolumeCommand.DOWN, true, 0, 1500))
            assertTrue(sent.await(2, TimeUnit.SECONDS))
            it.disable()
            assertFalse(it.event(VolumeCommand.UP, true, 0, 2000))
        }
    }

    @Test fun disableInvalidatesPendingProbe() {
        val entered = CountDownLatch(1)
        val release = CountDownLatch(1)
        VolumeController({
            entered.countDown()
            check(release.await(3, TimeUnit.SECONDS))
            "volume=20"
        }, { error("unexpected send") }).use {
            val task = FutureTask { it.armAfterProbe() }
            Thread(task).apply { isDaemon = true; start() }
            try {
                assertTrue(entered.await(2, TimeUnit.SECONDS))
                it.disable()
            } finally { release.countDown() }
            assertFalse(task.get(3, TimeUnit.SECONDS))
            assertFalse(it.event(VolumeCommand.UP, true, 0, 1000))
        }
    }
}
