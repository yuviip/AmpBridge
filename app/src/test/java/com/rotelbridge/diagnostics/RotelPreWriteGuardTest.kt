package com.rotelbridge.diagnostics

import org.junit.Assert.*
import org.junit.Test
import java.net.InetAddress
import java.net.InetSocketAddress
import java.net.ServerSocket
import java.util.concurrent.FutureTask
import java.util.concurrent.TimeUnit

class RotelPreWriteGuardTest {
    @Test fun revocationAfterConnectPreventsAnyCommandBytes() {
        ServerSocket(0, 1, InetAddress.getLoopbackAddress()).use { server ->
            server.soTimeout = 3000
            val received = FutureTask<Int> {
                server.accept().use { socket ->
                    socket.soTimeout = 3000
                    socket.getInputStream().read()
                }
            }
            Thread(received).apply { isDaemon = true; start() }
            var checks = 0
            val transport = RotelFeedbackTransport.fixture(server.localSocketAddress as InetSocketAddress)
            assertEquals(RotelFeedbackTransport.Outcome.Uncertain,
                transport.sendGuarded(RotelFeedbackTransport.Operation.UP) { ++checks == 1 })
            assertEquals(2, checks)
            assertEquals(-1, received.get(4, TimeUnit.SECONDS).toInt())
        }
    }
}
