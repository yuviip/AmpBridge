package com.rotelbridge.diagnostics

import org.junit.Test
import org.junit.Assert.*
import java.net.InetAddress
import java.net.InetSocketAddress
import java.net.ServerSocket
import java.util.concurrent.FutureTask
import java.util.concurrent.TimeUnit

class VolumeCommandTransportTest {
    @Test fun exactBytesForAllCommands() {
        for ((command, expected) in listOf(
            VolumeCommand.UP to "vol_up!",
            VolumeCommand.DOWN to "vol_dwn!",
            VolumeCommand.MUTE to "mute!"
        )) {
            ServerSocket(0, 1, InetAddress.getLoopbackAddress()).use { server ->
                server.soTimeout = 2000
                val task = FutureTask {
                    server.accept().use { client ->
                        client.soTimeout = 2000
                        client.getInputStream().readBytes().toString(Charsets.US_ASCII)
                    }
                }
                Thread(task).apply { isDaemon = true; start() }
                val transport = VolumeCommandTransport.loopbackFixture(server.localSocketAddress as InetSocketAddress)
                assertEquals(VolumeCommandTransport.Result.WRITTEN_UNCONFIRMED, transport.sendOnce(command))
                assertEquals(expected, task.get(3, TimeUnit.SECONDS))
            }
        }
    }

    @Test fun closedEndpointFails() {
        val endpoint = ServerSocket(0, 1, InetAddress.getLoopbackAddress()).use {
            it.localSocketAddress as InetSocketAddress
        }
        assertEquals(VolumeCommandTransport.Result.FAILED_OR_UNCERTAIN,
            VolumeCommandTransport.loopbackFixture(endpoint).sendOnce(VolumeCommand.UP))
    }

    @Test(expected = IllegalArgumentException::class)
    fun rejectsPublicAddress() { VolumeCommandTransport.privateLan("8.8.8.8") }

    @Test(expected = IllegalArgumentException::class)
    fun rejectsHostnames() { VolumeCommandTransport.privateLan("example.com") }
}
