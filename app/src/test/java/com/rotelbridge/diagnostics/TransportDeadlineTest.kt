package com.rotelbridge.diagnostics

import org.junit.Test
import org.junit.Assert.*
import java.net.InetAddress
import java.net.InetSocketAddress
import java.net.ServerSocket
import java.util.concurrent.CountDownLatch
import java.util.concurrent.TimeUnit

class TransportDeadlineTest {
    @Test fun silentPeerDoesNotHangOrRetry() {
        ServerSocket(0, 1, InetAddress.getLoopbackAddress()).use { server ->
            val release = CountDownLatch(1)
            val received = java.util.concurrent.atomic.AtomicInteger()
            val peer = Thread {
                try {
                    server.accept().use { socket ->
                        val bytes = ByteArray(7)
                        java.io.DataInputStream(socket.getInputStream()).readFully(bytes)
                        if (String(bytes, Charsets.US_ASCII) == "vol_up!") received.incrementAndGet()
                        release.await(6, TimeUnit.SECONDS)
                    }
                } catch (_: java.io.IOException) {}
            }.apply { isDaemon = true; start() }
            try {
                val transport = RotelFeedbackTransport.fixture(InetSocketAddress(server.inetAddress,server.localPort))
                val start = System.nanoTime()
                assertEquals(RotelFeedbackTransport.Outcome.Uncertain,transport.sendOnce(RotelFeedbackTransport.Operation.UP))
                assertTrue(System.nanoTime()-start < 5_000_000_000L)
                assertEquals(1,received.get())
            } finally { release.countDown(); peer.join(1000) }
        }
    }
}
