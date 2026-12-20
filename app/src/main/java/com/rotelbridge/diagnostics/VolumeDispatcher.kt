package com.rotelbridge.diagnostics

import java.util.concurrent.Executors
import java.util.concurrent.RejectedExecutionException

/** One in-flight attempt, no queued commands, no retries. Not connected to UI. */
internal class VolumeDispatcher(
    private val send: (VolumeCommand) -> VolumeCommandTransport.Result
) : AutoCloseable {
    private val executor = Executors.newSingleThreadExecutor()
    private var armed = false
    private var busy = false
    private var closed = false
    private var generation = 0L

    @Synchronized fun arm(): Boolean {
        if (closed || busy) return false
        generation++
        armed = true
        return true
    }

    @Synchronized fun disarm() {
        armed = false
        generation++
    }

    @Synchronized fun offer(command: VolumeCommand): Boolean {
        if (closed || !armed || busy) return false
        busy = true
        val token = generation
        try {
            executor.execute {
                try {
                    val allowed = synchronized(this) { armed && !closed && generation == token }
                    if (allowed && send(command) != VolumeCommandTransport.Result.WRITTEN_UNCONFIRMED) {
                        disarm()
                    }
                } catch (_: Exception) {
                    disarm()
                } finally {
                    synchronized(this) { busy = false }
                }
            }
        } catch (_: RejectedExecutionException) {
            busy = false
            disarm()
            return false
        }
        return true
    }

    @Synchronized fun isArmed(): Boolean = armed
    @Synchronized fun isBusy(): Boolean = busy

    @Synchronized override fun close() {
        closed = true
        disarm()
        executor.shutdown()
    }
}
