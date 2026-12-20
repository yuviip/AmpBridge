package com.rotelbridge.diagnostics

import org.junit.Test
import org.junit.Assert.*
import java.net.ServerSocket
import java.net.InetAddress
import java.net.InetSocketAddress
import java.util.concurrent.FutureTask

class RotelProbeTest {
    private fun fixture(response: String, check: (InetSocketAddress) -> Unit) {
        ServerSocket(0, 1, InetAddress.getLoopbackAddress()).use { server ->
            server.soTimeout = 4000
            val task = FutureTask {
                server.accept().use { socket ->
                    socket.soTimeout = 3000
                    val command = socket.getInputStream().readNBytes(7)
                    assertEquals("volume?", String(command, Charsets.US_ASCII))
                    socket.getOutputStream().apply {
                        write(response.toByteArray(Charsets.US_ASCII))
                        flush()
                    }
                }
            }
            Thread(task).apply { isDaemon = true; start() }
            try { check(InetSocketAddress(server.inetAddress, server.localPort)) }
            finally { task.get(5, java.util.concurrent.TimeUnit.SECONDS) }
        }
    }

    @Test fun validVolume() = fixture("volume=25$") {
        assertEquals("volume=25", RotelProbe.queryAddress(it))
    }
    @Test fun skipsUnrelatedFrame() = fixture("power=on$" + "volume=00$") {
        assertEquals("volume=00", RotelProbe.queryAddress(it))
    }
    @Test fun rejectsMalformedResponse() = fixture("volume=abc$") {
        assertThrows(IllegalStateException::class.java) { RotelProbe.queryAddress(it) }
    }
    @Test fun rejectsOversizedFrame() = fixture("x".repeat(513)) {
        assertThrows(IllegalStateException::class.java) { RotelProbe.queryAddress(it) }
    }
    @Test fun rejectsPublicAddress() {
        assertThrows(IllegalArgumentException::class.java) { RotelProbe.queryVolume("8.8.8.8") }
    }
    @Test fun rejectsInvalidAddress() {
        assertThrows(IllegalArgumentException::class.java) { RotelProbe.queryVolume("192.168.1.999") }
    }
}
