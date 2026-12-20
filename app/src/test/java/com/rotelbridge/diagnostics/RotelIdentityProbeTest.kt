package com.rotelbridge.diagnostics

import org.junit.Assert.*
import org.junit.Test
import java.net.InetAddress
import java.net.InetSocketAddress
import java.net.ServerSocket
import java.util.concurrent.Executors
import java.util.concurrent.TimeUnit

class RotelIdentityProbeTest {
    @Test fun readsOnlyModelAndMacQueries() {
        ServerSocket(0, 2, InetAddress.getLoopbackAddress()).use { server ->
            server.soTimeout = 3000
            val executor = Executors.newSingleThreadExecutor()
            try {
                val fixture = executor.submit {
                    listOf("model?" to "model=RC-1590MKII", "mac?" to "mac=001122334455").forEach { (query, response) ->
                        server.accept().use { socket ->
                            socket.soTimeout = 2000
                            val bytes = ByteArray(query.length)
                            java.io.DataInputStream(socket.getInputStream()).readFully(bytes)
                            assertEquals(query, String(bytes, Charsets.US_ASCII))
                            socket.getOutputStream().write((response + 36.toChar()).toByteArray(Charsets.US_ASCII))
                            socket.getOutputStream().flush()
                        }
                    }
                }
                val evidence = RotelIdentityProbe.readAddress(InetSocketAddress(server.inetAddress, server.localPort))
                fixture.get(5, TimeUnit.SECONDS)
                assertEquals("RC-1590MKII", evidence.model)
                assertEquals("001122334455", evidence.mac)
            } finally { executor.shutdownNow() }
        }
    }
    @Test fun rejectsInvalidIdentityFrames() {
        assertNull(RotelIdentityEvidence.mac("mac=FFFFFFFFFFFF"))
        assertNull(RotelIdentityEvidence.mac("mac=000000000000"))
        assertNull(RotelIdentityEvidence.mac("mac=011122334455"))
        assertNull(RotelIdentityEvidence.model("volume=20"))
        assertEquals("001122AABBCC", RotelIdentityEvidence.mac("mac=001122aabbcc"))
    }
}
