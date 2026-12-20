package com.rotelbridge.diagnostics

import java.util.concurrent.Executors
import java.util.concurrent.TimeUnit

/** Own one runner per target; close before replacing the runtime session. */
internal class AmplifierRecoveryRunner(
    private val runtime: AmplifierServiceRuntime,
    private val observe: () -> EndpointRecoveryAdmission.Observation,
    private val now: () -> Long
) : AutoCloseable {
    private val executor = Executors.newSingleThreadScheduledExecutor()
    @Volatile private var closed = false
    init {
        executor.scheduleWithFixedDelay({
            if (!closed) {
                val ticket = runtime.nextRecovery(now())
                if (ticket != null) {
                    val result = try { observe() } catch (_: Exception) {
                        EndpointRecoveryAdmission.Observation(null, false, false)
                    }
                    if (!closed) runtime.completeRecovery(ticket, result, now())
                }
            }
        }, 500, 500, TimeUnit.MILLISECONDS)
    }
    override fun close() {
        closed = true
        executor.shutdownNow()
    }
}
