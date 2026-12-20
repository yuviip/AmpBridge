package com.rotelbridge.diagnostics

import java.net.InetAddress
import java.net.InetSocketAddress
import java.net.Socket
import java.io.IOException

/** Not wired to the diagnostic app. A write is not an amplifier acknowledgement. */
internal class VolumeCommandTransport private constructor(private val endpoint: InetSocketAddress) {
    enum class Result { WRITTEN_UNCONFIRMED, FAILED_OR_UNCERTAIN }

    @Synchronized fun sendOnce(command: VolumeCommand): Result {
        return try {
            Socket().use { socket ->
                socket.connect(endpoint, 1000)
                socket.getOutputStream().apply {
                    write(command.wire.toByteArray(Charsets.US_ASCII))
                    flush()
                }
            }
            Result.WRITTEN_UNCONFIRMED
        } catch (_: IOException) {
            Result.FAILED_OR_UNCERTAIN
        }
    }

    companion object {
        fun privateLan(host: String): VolumeCommandTransport {
            val parts = host.trim().split(".")
            require(parts.size == 4 && parts.all {
                it.matches(Regex("[0-9]{1,3}")) && it.toInt() in 0..255
            })
            val address = InetAddress.getByAddress(parts.map { it.toInt().toByte() }.toByteArray())
            require(address.isSiteLocalAddress)
            return VolumeCommandTransport(InetSocketAddress(address, 9590))
        }

        internal fun loopbackFixture(endpoint: InetSocketAddress): VolumeCommandTransport {
            require(endpoint.address?.isLoopbackAddress == true)
            return VolumeCommandTransport(endpoint)
        }
    }
}
