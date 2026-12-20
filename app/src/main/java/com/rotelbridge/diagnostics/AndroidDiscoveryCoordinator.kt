package com.rotelbridge.diagnostics

import android.content.Context
import java.util.concurrent.atomic.AtomicBoolean

/** Invoke from a worker thread; no session activation. */
internal class AndroidDiscoveryCoordinator(context: Context) {
    private val app = context.applicationContext
    fun discover(cancelled: AtomicBoolean): DiscoveryScanner.Result {
        val initial = AndroidLanDiscovery.scope(app)
            ?: return DiscoveryScanner.Result(emptyList(), true)
        val invalidated = AtomicBoolean(false)
        val scanner = DiscoveryScanner { host ->
            RotelIdentityProbe.readAddress(RotelStatusProbe.privateEndpoint(host)) {
                initial.network.socketFactory.createSocket()
            }
        }
        return scanner.scan(initial.address, initial.prefix, cancelled) {
            if (AndroidLanDiscovery.scope(app) != initial) invalidated.set(true)
            !invalidated.get()
        }
    }
}
