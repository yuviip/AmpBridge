package com.rotelbridge.diagnostics

import java.net.InetAddress
import java.net.InetSocketAddress
import java.net.ServerSocket
import java.util.concurrent.FutureTask
import java.util.concurrent.TimeUnit

/** Test-only stateful fixture, not a claim of physical protocol fidelity. */
internal class RotelLoopbackSimulator(private val script: List<Exchange>) : java.io.Closeable {
    enum class Fault { NORMAL, FRAGMENTED, DISCONNECT_AFTER_APPLY, MALFORMED, OVERSIZED, UNRELATED_FIRST, DUPLICATE, STALE_FIRST, SILENT_TIMEOUT, DELAYED }
    data class Exchange(val command: String, val fault: Fault = Fault.NORMAL)
    private val server = ServerSocket(0, 1, InetAddress.getLoopbackAddress()).apply { soTimeout = 4000 }
    val endpoint = server.localSocketAddress as InetSocketAddress
    private var volume = 20
    private var muted = false
    private val commands = mutableListOf<String>()
    private val task = FutureTask<List<String>> {
        for (exchange in script) {
            server.accept().use { socket ->
                socket.soTimeout = 2000
                val bytes = ByteArray(exchange.command.length)
                java.io.DataInputStream(socket.getInputStream()).readFully(bytes)
                val command = String(bytes, Charsets.US_ASCII)
                check(command == exchange.command) { "Unexpected fixture command" }
                commands.add(command)
                val previousVolume = volumeFrame()
                val frame = when (command) {
                    "vol_up!" -> { volume = (volume + 1).coerceAtMost(96); volumeFrame() }
                    "vol_dwn!" -> { volume = (volume - 1).coerceAtLeast(0); volumeFrame() }
                    "mute!" -> { muted = !muted; muteFrame() }
                    "volume?" -> volumeFrame()
                    "mute?" -> muteFrame()
                    "power?" -> "power=on"
                    "model?" -> "model=RC-1590MKII"
                    "mac?" -> "mac=021122334455"
                    else -> error("Unsupported fixture command")
                }
                val end = 36.toChar()
                val response = when (exchange.fault) {
                    Fault.DISCONNECT_AFTER_APPLY, Fault.SILENT_TIMEOUT -> ""
                    Fault.DUPLICATE -> frame + end + frame + end
                    Fault.STALE_FIRST -> previousVolume + end + frame + end
                    Fault.MALFORMED -> "invalid" + end
                    Fault.OVERSIZED -> "x".repeat(513) + end
                    Fault.UNRELATED_FIRST -> "source=opt1" + end + frame + end
                    else -> frame + end
                }
                if (exchange.fault == Fault.SILENT_TIMEOUT) Thread.sleep(2400)
                if (exchange.fault == Fault.DELAYED) Thread.sleep(150)
                val output = socket.getOutputStream()
                if (exchange.fault == Fault.FRAGMENTED) {
                    response.forEach { output.write(it.code); output.flush() }
                } else if (response.isNotEmpty()) {
                    output.write(response.toByteArray(Charsets.US_ASCII))
                    output.flush()
                }
            }
        }
        commands.toList()
    }
    private val worker = Thread(task, "rotel-loopback-fixture").apply { isDaemon = true; start() }
    private fun volumeFrame() = "volume=" + volume.toString().padStart(2, '0')
    private fun muteFrame() = if (muted) "mute=on" else "mute=off"
    fun completedCommands(): List<String> = task.get(10, TimeUnit.SECONDS)
    override fun close() {
        server.close()
        task.cancel(true)
        worker.join(2500)
    }
}
