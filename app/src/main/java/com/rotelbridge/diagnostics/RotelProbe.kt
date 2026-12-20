package com.rotelbridge.diagnostics

import java.net.Socket
import java.net.InetSocketAddress
import java.net.InetAddress

object RotelProbe {
    fun queryVolume(host: String): String {
        val parts = host.trim().split(".")
        require(parts.size == 4 && parts.all { it.matches(Regex("[0-9]{1,3}")) && it.toInt() in 0..255 }) { "Enter an IPv4 address" }
        val address = InetAddress.getByAddress(parts.map { it.toInt().toByte() }.toByteArray())
        require(address.isSiteLocalAddress) { "Use a private LAN IPv4 address" }
        return queryAddress(InetSocketAddress(address, 9590))
    }

    internal fun queryAddress(endpoint: InetSocketAddress): String {
        Socket().use { socket ->
            socket.connect(endpoint, 2000)
            socket.soTimeout = 1000
            socket.getOutputStream().apply { write("volume?".toByteArray(Charsets.US_ASCII)); flush() }
            val input = socket.getInputStream()
            val frame = StringBuilder()
            val deadline = System.nanoTime() + 3_000_000_000L
            repeat(4096) {
                if (System.nanoTime() >= deadline) error("Response deadline exceeded")
                val b = input.read()
                if (b < 0) error("Connection closed before volume response")
                if (b == 36) {
                    val value = frame.toString()
                    if (value.matches(Regex("volume=[0-9]{2}")) && value.substringAfter('=').toInt() in 0..96) return value
                    frame.clear()
                } else {
                    if (frame.length >= 512) error("Oversized response")
                    frame.append(b.toChar())
                }
            }
            error("Response limit exceeded")
        }
    }
}
