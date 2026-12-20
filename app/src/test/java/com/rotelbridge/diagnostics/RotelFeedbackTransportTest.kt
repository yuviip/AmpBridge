package com.rotelbridge.diagnostics

import org.junit.Test
import org.junit.Assert.*
import java.net.*
import java.util.concurrent.FutureTask
import java.util.concurrent.TimeUnit

class RotelFeedbackTransportTest {
    private fun exchange(op: RotelFeedbackTransport.Operation, response: String): RotelFeedbackTransport.Outcome {
        ServerSocket(0, 1, InetAddress.getLoopbackAddress()).use { server ->
            server.soTimeout = 2000
            val task = FutureTask {
                server.accept().use { client ->
                    client.soTimeout = 2000
                    val bytes = ByteArray(op.wire.length)
                    java.io.DataInputStream(client.getInputStream()).readFully(bytes)
                    assertEquals(op.wire, bytes.toString(Charsets.US_ASCII))
                    client.getOutputStream().write(response.toByteArray(Charsets.US_ASCII))
                }
            }
            Thread(task).apply { isDaemon = true; start() }
            val result = RotelFeedbackTransport.fixture(server.localSocketAddress as InetSocketAddress).sendOnce(op)
            task.get(3, TimeUnit.SECONDS)
            return result
        }
    }
    @Test fun allFiveOperations() {
        val values = listOf("volume=21", "volume=19", "mute=on", "power=on", "power=standby")
        RotelFeedbackTransport.Operation.entries.zip(values).forEach { (op, value) ->
            assertEquals(RotelFeedbackTransport.Outcome.Observed(value), exchange(op, "source=opt1\$" + value + "$"))
        }
    }
    @Test fun wrongPowerStateIsUncertain() {
        assertEquals(RotelFeedbackTransport.Outcome.Uncertain,
            exchange(RotelFeedbackTransport.Operation.ON, "power=standby\$"))
    }
    @Test fun incompleteFrameIsUncertain() {
        assertEquals(RotelFeedbackTransport.Outcome.Uncertain,
            exchange(RotelFeedbackTransport.Operation.MUTE, "mute=on"))
    }
    @Test fun invalidVolumeIsUncertain() {
        assertEquals(RotelFeedbackTransport.Outcome.Uncertain,
            exchange(RotelFeedbackTransport.Operation.UP, "volume=99\$"))
    }
}
