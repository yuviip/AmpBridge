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
    private val generation = runtime.generationToken()
    private var nextHealthAt = now() + 5000L
    private fun readObservation() = try { observe() } catch (_: Exception) {
        EndpointRecoveryAdmission.Observation(null, false, false)
    }
    init {
        executor.scheduleWithFixedDelay({
            if (!closed) {
                val ticket = runtime.nextRecoveryFor(generation, now())
                if (ticket != null) {
                    val result = readObservation()
                    if (!closed) runtime.completeRecovery(ticket, result, now())
                } else if (now() >= nextHealthAt) {
                    val health = runtime.healthTicket(generation)
                    if (health != null && !closed) {
                        val result = readObservation()
                        if (!closed) runtime.completeHealth(health, result)
                    }
                    nextHealthAt = now() + 5000L
                }
            }
        }, 500, 500, TimeUnit.MILLISECONDS)
    }
    override fun close() {
        closed = true
        executor.shutdownNow()
    }
}
