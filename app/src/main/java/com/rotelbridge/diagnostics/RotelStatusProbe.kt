package com.rotelbridge.diagnostics

import java.net.InetAddress
import java.net.InetSocketAddress
import java.net.Socket

internal object RotelStatusProbe {
    enum class Field(val query: String) {
        POWER("power?"), VOLUME("volume?"), MUTE("mute?")
    }
    data class Status(val power: String?, val volume: String?, val mute: String?) {
        val responding: Boolean get() = power != null || volume != null || mute != null
    }
    internal fun privateEndpoint(host: String): InetSocketAddress {
        val parts = host.trim().split(".")
        require(parts.size == 4 && parts.all { it.matches(Regex("[0-9]{1,3}")) && it.toInt() in 0..255 })
        val address = InetAddress.getByAddress(parts.map { it.toInt().toByte() }.toByteArray())
        require(address.isSiteLocalAddress) { "Private LAN IPv4 required" }
        return InetSocketAddress(address, 9590)
    }
    fun read(host: String): Status = readAddress(privateEndpoint(host))
    fun readField(host: String, field: Field): String? = readFieldAddress(privateEndpoint(host), field)
    internal fun readFieldAddress(endpoint: InetSocketAddress, field: Field): String? =
        try { query(endpoint, field) } catch (_: java.io.IOException) { null }

    internal fun readAddress(endpoint: InetSocketAddress): Status {
        val values = Field.entries.associateWith { field ->
            try { query(endpoint, field) } catch (_: java.io.IOException) { null }
        }
        return Status(values[Field.POWER], values[Field.VOLUME], values[Field.MUTE])
    }
    internal fun parse(field: Field, frame: String): String? = when (field) {
        Field.POWER -> frame.takeIf { it == "power=on" || it == "power=standby" }
        Field.MUTE -> frame.takeIf { it == "mute=on" || it == "mute=off" }
        Field.VOLUME -> frame.takeIf { it.matches(Regex("volume=[0-9]{2}")) && it.substringAfter('=').toInt() in 0..96 }
    }?.substringAfter('=')
    private fun query(endpoint: InetSocketAddress, field: Field): String? =
        readQuery(endpoint, field.query) { parse(field, it) }

    internal fun readQuery(endpoint: InetSocketAddress, query: String, socketFactory: () -> Socket = { Socket() }, parseFrame: (String) -> String?): String? {
        require(query in setOf("power?", "volume?", "mute?", "model?", "mac?"))
        socketFactory().use { socket ->
            socket.connect(endpoint, 1000)
            socket.getOutputStream().apply { write(query.toByteArray(Charsets.US_ASCII)); flush() }
            val input = socket.getInputStream()
            val deadline = System.nanoTime() + 1_500_000_000L
            val frame = StringBuilder()
            repeat(4096) {
                val remaining = deadline - System.nanoTime()
                if (remaining <= 0) return null
                socket.soTimeout = ((remaining + 999999) / 1000000).toInt().coerceAtLeast(1)
                val b = input.read()
                if (b < 0) return null
                if (b == 36) {
                    parseFrame(frame.toString())?.let { return it }
                    frame.clear()
                } else {
                    if (frame.length >= 512) return null
                    frame.append(b.toChar())
                }
            }
            return null
        }
    }
}
