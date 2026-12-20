package com.rotelbridge.diagnostics

import java.io.IOException
import java.net.InetSocketAddress

/** Candidate evidence, not authentication or control admission. */
internal object RotelIdentityProbe {
    data class Evidence(val model: String?, val mac: String?)
    fun read(host: String): Evidence = readAddress(RotelStatusProbe.privateEndpoint(host))
    internal fun readAddress(endpoint: InetSocketAddress, socketFactory: () -> java.net.Socket = { java.net.Socket() }): Evidence {
        fun query(wire: String, parse: (String) -> String?): String? =
            try { RotelStatusProbe.readQuery(endpoint, wire, socketFactory, parse) }
            catch (_: IOException) { null }
        return Evidence(
            query("model?", RotelIdentityEvidence::model),
            query("mac?", RotelIdentityEvidence::mac)
        )
    }
}
