package com.rotelbridge.diagnostics

import java.net.InetAddress
import java.net.InetSocketAddress
import java.net.Socket
import java.io.IOException
import java.util.concurrent.TimeUnit

internal class RotelFeedbackTransport private constructor(private val endpoint: InetSocketAddress) {
    enum class Operation(val wire: String) {
        UP("vol_up!"), DOWN("vol_dwn!"), MUTE("mute!"), ON("power_on!"), OFF("power_off!")
    }
    sealed interface Outcome {
        data class Observed(val frame: String) : Outcome
        object Uncertain : Outcome
    }

    fun sendOnce(operation: Operation): Outcome = sendGuarded(operation) { true }

    @Synchronized fun sendGuarded(operation: Operation, permitted: () -> Boolean): Outcome {
        return try {
            if (Thread.currentThread().isInterrupted || !permitted()) return Outcome.Uncertain
            Socket().use { socket ->
                val watchdog = deadlineWorker.schedule({
                    try { socket.close() } catch (_: IOException) {}
                }, 3500, TimeUnit.MILLISECONDS)
                try {
                socket.connect(endpoint, 1000)
                socket.getOutputStream().apply {
                    if (Thread.currentThread().isInterrupted || !permitted()) return Outcome.Uncertain
                    write(operation.wire.toByteArray(Charsets.US_ASCII))
                    flush()
                }
                val deadline = System.nanoTime() + 2_000_000_000L
                val frame = StringBuilder()
                val input = socket.getInputStream()
                repeat(4096) {
                    val remaining = deadline - System.nanoTime()
                    if (remaining <= 0) return Outcome.Uncertain
                    socket.soTimeout = ((remaining + 999999) / 1000000).toInt().coerceAtLeast(1)
                    val b = input.read()
                    if (b < 0) return Outcome.Uncertain
                    if (b == 36) {
                        val value = frame.toString()
                        if (matches(operation, value)) return Outcome.Observed(value)
                        frame.clear()
                    } else {
                        if (frame.length >= 512) return Outcome.Uncertain
                        frame.append(b.toChar())
                    }
                }
                Outcome.Uncertain
                } finally { watchdog.cancel(false) }
            }
        } catch (_: IOException) { Outcome.Uncertain }
    }

    private fun matches(op: Operation, value: String): Boolean = when (op) {
        Operation.UP, Operation.DOWN -> value.matches(Regex("volume=[0-9]{2}")) &&
            value.substringAfter('=').toInt() in 0..96
        Operation.MUTE -> value == "mute=on" || value == "mute=off"
        Operation.ON -> value == "power=on"
        Operation.OFF -> value == "power=standby"
    }

    companion object {
        private val deadlineWorker = java.util.concurrent.ScheduledThreadPoolExecutor(1) { task ->
            Thread(task, "rotel-socket-deadline").apply { isDaemon = true }
        }.apply { removeOnCancelPolicy = true }
        fun privateLan(host: String): RotelFeedbackTransport {
            val parts = host.trim().split(".")
            require(parts.size == 4 && parts.all {
                it.matches(Regex("[0-9]{1,3}")) && it.toInt() in 0..255
            })
            val address = InetAddress.getByAddress(parts.map { it.toInt().toByte() }.toByteArray())
            require(address.isSiteLocalAddress)
            return RotelFeedbackTransport(InetSocketAddress(address, 9590))
        }
        internal fun fixture(endpoint: InetSocketAddress): RotelFeedbackTransport {
            require(endpoint.address?.isLoopbackAddress == true)
            return RotelFeedbackTransport(endpoint)
        }
    }
}
