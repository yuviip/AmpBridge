package com.rotelbridge.diagnostics

/** Worker-side admission only; never call armAfterProbe on the UI thread.
 * No accessibility integration. Readiness is a point-in-time observation.
 */
internal class VolumeController(
    private val probe: () -> String,
    send: (VolumeCommand) -> VolumeCommandTransport.Result
) : AutoCloseable {
    private val policy = VolumeRoutingPolicy()
    private val dispatcher = VolumeDispatcher(send)
    private var generation = 0L
    private var closed = false

    fun armAfterProbe(): Boolean {
        val token = synchronized(this) {
            if (closed || dispatcher.isBusy()) return false
            disable()
            generation
        }
        val valid = try {
            val response = probe()
            response.matches(Regex("volume=[0-9]{2}")) &&
                response.substringAfter('=').toInt() in 0..96
        } catch (_: Exception) { false }
        return synchronized(this) {
            if (closed || generation != token || !valid || !dispatcher.arm()) false
            else {
                policy.configure(true, true)
                true
            }
        }
    }

    @Synchronized fun event(command: VolumeCommand, down: Boolean, repeat: Int, nowMs: Long): Boolean {
        if (closed || !dispatcher.isArmed()) {
            policy.configure(false, false)
            return false
        }
        val selected = policy.event(command, down, repeat, nowMs) ?: return false
        return dispatcher.offer(selected)
    }

    @Synchronized fun disable() {
        generation++
        policy.configure(false, false)
        dispatcher.disarm()
    }

    @Synchronized override fun close() {
        closed = true
        disable()
        dispatcher.close()
    }
}
