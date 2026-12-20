package com.rotelbridge.diagnostics

import org.junit.Test
import org.junit.Assert.*
import java.net.*
import java.io.DataInputStream
import java.util.concurrent.FutureTask
import java.util.concurrent.TimeUnit

class RotelStatusProbeTest {
    @Test fun strictParsing() {
        assertEquals("standby", RotelStatusProbe.parse(RotelStatusProbe.Field.POWER, "power=standby"))
        assertEquals("off", RotelStatusProbe.parse(RotelStatusProbe.Field.MUTE, "mute=off"))
        assertEquals("00", RotelStatusProbe.parse(RotelStatusProbe.Field.VOLUME, "volume=00"))
        assertNull(RotelStatusProbe.parse(RotelStatusProbe.Field.VOLUME, "volume=97"))
        assertNull(RotelStatusProbe.parse(RotelStatusProbe.Field.POWER, "mute=on"))
    }
    @Test fun partialStatusUsesOnlyQueries() {
        ServerSocket(0, 3, InetAddress.getLoopbackAddress()).use { server ->
            server.soTimeout = 3000
            val task = FutureTask {
                listOf("power?" to "power=on\$", "volume?" to "volume=22\$", "mute?" to "invalid\$").forEach { (query, reply) ->
                    server.accept().use { client ->
                        client.soTimeout = 2000
                        val bytes = ByteArray(query.length)
                        DataInputStream(client.getInputStream()).readFully(bytes)
                        assertEquals(query, bytes.toString(Charsets.US_ASCII))
                        client.getOutputStream().write(reply.toByteArray(Charsets.US_ASCII))
                    }
                }
            }
            Thread(task).apply { isDaemon = true; start() }
            val result = RotelStatusProbe.readAddress(server.localSocketAddress as InetSocketAddress)
            task.get(4, TimeUnit.SECONDS)
            assertEquals(RotelStatusProbe.Status("on", "22", null), result)
            assertTrue(result.responding)
        }
    }
}
