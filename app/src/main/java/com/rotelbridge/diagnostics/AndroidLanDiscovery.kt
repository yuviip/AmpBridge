package com.rotelbridge.diagnostics

import android.content.Context
import android.net.ConnectivityManager
import android.net.NetworkCapabilities
import java.net.Inet4Address

/** Never guesses a subnet or scans a VPN/cellular network. */
internal object AndroidLanDiscovery {
    data class Scope(val address: String, val prefix: Int, val network: android.net.Network)
    fun scope(context: Context): Scope? {
        val manager = context.getSystemService(ConnectivityManager::class.java) ?: return null
        val network = manager.activeNetwork ?: return null
        val caps = manager.getNetworkCapabilities(network) ?: return null
        if (caps.hasTransport(NetworkCapabilities.TRANSPORT_VPN)) return null
        if (!caps.hasTransport(NetworkCapabilities.TRANSPORT_WIFI) &&
            !caps.hasTransport(NetworkCapabilities.TRANSPORT_ETHERNET)) return null
        val links = manager.getLinkProperties(network) ?: return null
        val candidates = links.linkAddresses.mapNotNull { link ->
            val address = link.address
            if (address !is Inet4Address || !address.isSiteLocalAddress || link.prefixLength !in 24..30)
                null
            else address.hostAddress?.let { Scope(it, link.prefixLength, network) }
        }.distinct()
        val scope = candidates.singleOrNull() ?: return null
        if (manager.activeNetwork != network) return null
        return scope
    }
}
