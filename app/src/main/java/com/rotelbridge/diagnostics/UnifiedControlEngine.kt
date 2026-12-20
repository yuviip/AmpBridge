package com.rotelbridge.diagnostics

import com.rotelbridge.diagnostics.RotelFeedbackTransport.Operation

internal data class ControlSettings(
    val volume: Boolean = false,
    val mute: Boolean = false,
    val powerOn: Boolean = false,
    val powerOff: Boolean = false
) {
    fun operations(): Set<Operation> = buildSet {
        if (volume) { add(Operation.UP); add(Operation.DOWN) }
        if (mute) add(Operation.MUTE)
        if (powerOn) add(Operation.ON)
        if (powerOff) add(Operation.OFF)
    }
}

/** Candidate engine only. Caller must independently establish physical admission.
 * No Android service or persistent activation wiring.
 */
internal class UnifiedControlEngine(
    send: (Operation) -> RotelFeedbackTransport.Outcome
) : AutoCloseable {
    private val dispatcher = UnifiedCommandDispatcher(send)
    private val volume = VolumeRoutingPolicy()
    private val power = PowerSyncPolicy()
    private var settings = ControlSettings()

    @Synchronized fun armAfterVerifiedAdmission(config: ControlSettings): Boolean {
        disable()
        if (!dispatcher.armAfterVerifiedAdmission(config.operations())) return false
        settings = config
        volume.configure(config.volume || config.mute, true)
        power.configure(config.powerOn, config.powerOff)
        return true
    }

    @Synchronized fun key(command: VolumeCommand, down: Boolean, repeat: Int, nowMs: Long): Boolean {
        if (!dispatcher.snapshot().armed) { disable(); return false }
        val op = when (command) {
            VolumeCommand.UP -> Operation.UP
            VolumeCommand.DOWN -> Operation.DOWN
            VolumeCommand.MUTE -> Operation.MUTE
        }
        if (op !in settings.operations()) return false
        if (volume.event(command, down, repeat, nowMs) == null) return false
        return dispatcher.offer(op)
    }

    @Synchronized fun powerState(state: TvPowerState): Boolean {
        if (!dispatcher.snapshot().armed) { disable(); return false }
        val intent = power.observe(state) ?: return false
        val accepted = dispatcher.offer(if (intent == PowerIntent.ON) Operation.ON else Operation.OFF)
        // A missed transition must not silently leave synchronization armed.
        if (!accepted) disable()
        return accepted
    }

    @Synchronized fun disable() {
        settings = ControlSettings()
        volume.configure(false, false)
        power.configure(false, false)
        dispatcher.disable()
    }

    @Synchronized fun snapshot() = dispatcher.snapshot()

    @Synchronized override fun close() {
        disable()
        dispatcher.close()
    }
}
