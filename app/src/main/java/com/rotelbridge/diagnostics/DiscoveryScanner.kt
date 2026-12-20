package com.rotelbridge.diagnostics

import java.util.concurrent.Callable
import java.util.concurrent.Executors
import java.util.concurrent.TimeUnit
import java.util.concurrent.atomic.AtomicBoolean

/** Run off the UI thread. No control commands, no automatic selection. */
internal class DiscoveryScanner(
    private val probe: (String) -> RotelIdentityProbe.Evidence = RotelIdentityProbe::read
) {
    private companion object { val running = AtomicBoolean(false) }
    data class Result(val candidates: List<DiscoveryCandidates.Candidate>, val incomplete: Boolean)

    fun scan(localIp: String, prefix: Int, cancelled: AtomicBoolean, networkValid: () -> Boolean = { true }): Result {
        val hosts = DiscoveryCandidates.hosts(localIp, prefix)
        if (!networkValid()) return Result(emptyList(), true)
        if (!running.compareAndSet(false, true)) return Result(emptyList(), true)
        val pool = Executors.newFixedThreadPool(8)
        try {
            val deadline = System.nanoTime() + TimeUnit.SECONDS.toNanos(45)
            val completion = java.util.concurrent.ExecutorCompletionService<DiscoveryCandidates.Candidate?>(pool)
            var submitted = 0
            var completed = 0
            val found = mutableListOf<DiscoveryCandidates.Candidate>()
            fun submitNext() {
                if (submitted >= hosts.size || cancelled.get() || !networkValid() || System.nanoTime() >= deadline) return
                val host = hosts[submitted++]
                completion.submit(Callable {
                    if (cancelled.get() || System.nanoTime() >= deadline) null
                    else DiscoveryCandidates.Candidate(host, probe(host))
                })
            }
            repeat(8) { submitNext() }
            while (completed < submitted && !cancelled.get() && networkValid() && System.nanoTime() < deadline) {
                val future = completion.poll(100, TimeUnit.MILLISECONDS) ?: continue
                completed++
                try { future.get()?.let(found::add) }
                catch (_: java.util.concurrent.ExecutionException) { /* candidate failed */ }
                submitNext()
            }
            if (cancelled.get() || !networkValid()) return Result(emptyList(), true)
            return Result(DiscoveryCandidates.results(found), completed != hosts.size || cancelled.get())
        } finally {
            pool.shutdownNow()
            try { pool.awaitTermination(6, TimeUnit.SECONDS) }
            finally { running.set(false) }
        }
    }
}
